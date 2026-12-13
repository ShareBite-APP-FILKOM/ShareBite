package com.app.sharebite.ui.screens.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.app.sharebite.data.common.ApiErrorType
import com.app.sharebite.data.common.ApiResult
import com.app.sharebite.data.model.NotificationItem
import com.app.sharebite.data.model.NotificationType
import com.app.sharebite.data.remote.ApiProvider
import com.app.sharebite.data.repository.NotificationRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ---------------- UI State ----------------

data class NotificationSection(
    val group: NotificationGroup,
    val items: List<NotificationItem>
) {
    val unreadCount: Int get() = items.count { !it.isRead }
}

data class NotificationErrorState(
    val type: ApiErrorType,
    val message: String
)

data class NotificationUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val items: List<NotificationItem> = emptyList(),
    val sections: List<NotificationSection> = emptyList(),
    val error: NotificationErrorState? = null,
    val processingIds: Set<String> = emptySet(),
    val isMarkingAll: Boolean = false
) {
    val unreadCount: Int get() = items.count { !it.isRead }
    val isSessionExpired: Boolean get() = error?.type == ApiErrorType.UNAUTHORIZED
}

// ---------------- One-shot events (navigasi & pesan) ----------------

sealed interface NotificationEvent {
    data class OpenRequestDetail(val requestId: String) : NotificationEvent
    data class OpenPickupStatus(val requestId: String) : NotificationEvent
    data class ShowMessage(val message: String) : NotificationEvent
}

// ---------------- ViewModel ----------------

class NotificationViewModel(
    private val repository: NotificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationUiState())
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()

    private val _events = Channel<NotificationEvent>(Channel.BUFFERED)
    val events: Flow<NotificationEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null

    init {
        loadNotifications()
    }

    /** GET notifications -> tampilkan daftar. */
    fun loadNotifications() {
        if (loadJob?.isActive == true) return

        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = it.items.isEmpty(),
                    isRefreshing = it.items.isNotEmpty(),
                    error = null
                )
            }

            when (val result = repository.getNotifications()) {
                is ApiResult.Success -> {
                    val sorted = result.data.sortedByDescending { it.createdAt }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            items = sorted,
                            sections = buildSections(sorted),
                            error = null
                        )
                    }
                }

                is ApiResult.Error -> {
                    val hadItems = _uiState.value.items.isNotEmpty()
                    val keepList = hadItems && result.type != ApiErrorType.UNAUTHORIZED

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = if (keepList) null
                            else NotificationErrorState(result.type, result.message)
                        )
                    }
                    // Jika daftar lama masih ada, cukup beri tahu lewat snackbar.
                    if (keepList) {
                        _events.send(NotificationEvent.ShowMessage(result.message))
                    }
                }
            }
        }
    }

    /** Dipanggil saat pengguna menekan salah satu notifikasi. */
    fun onNotificationClicked(item: NotificationItem) {
        if (item.id in _uiState.value.processingIds) return

        viewModelScope.launch {
            if (!item.isRead) {
                _uiState.update { it.copy(processingIds = it.processingIds + item.id) }
                val result = repository.markAsRead(item.id)
                _uiState.update { it.copy(processingIds = it.processingIds - item.id) }

                when (result) {
                    is ApiResult.Success -> setItemRead(item.id)

                    is ApiResult.Error -> {
                        if (result.type == ApiErrorType.UNAUTHORIZED) {
                            _uiState.update {
                                it.copy(error = NotificationErrorState(result.type, result.message))
                            }
                            return@launch
                        }
                        _events.send(
                            NotificationEvent.ShowMessage(
                                "Gagal menandai sebagai dibaca. ${result.message}"
                            )
                        )
                    }
                }
            }

            resolveDestination(item)?.let { _events.send(it) }
        }
    }

    /** PATCH notifications/read-all (hanya dipakai jika backend mendukung). */
    fun markAllAsRead() {
        val state = _uiState.value
        if (state.isMarkingAll || state.unreadCount == 0) return

        viewModelScope.launch {
            _uiState.update { it.copy(isMarkingAll = true) }

            when (val result = repository.markAllAsRead()) {
                is ApiResult.Success -> {
                    updateItems { list -> list.map { it.copy(isRead = true) } }
                    _events.send(
                        NotificationEvent.ShowMessage("Semua notifikasi sudah ditandai dibaca.")
                    )
                }

                is ApiResult.Error -> {
                    if (result.type == ApiErrorType.UNAUTHORIZED) {
                        _uiState.update {
                            it.copy(error = NotificationErrorState(result.type, result.message))
                        }
                    } else {
                        _events.send(NotificationEvent.ShowMessage(result.message))
                    }
                }
            }

            _uiState.update { it.copy(isMarkingAll = false) }
        }
    }

    // ---------------- helper ----------------

    /** Menentukan halaman tujuan berdasarkan tipe notifikasi. */
    private fun resolveDestination(item: NotificationItem): NotificationEvent? {
        val requestId = item.requestId ?: return null
        return when (item.type) {
            NotificationType.NEW_REQUEST ->
                NotificationEvent.OpenRequestDetail(requestId)

            NotificationType.REQUEST_APPROVED,
            NotificationType.REQUEST_REJECTED,
            NotificationType.PICKUP_REMINDER,
            NotificationType.PICKUP_COMPLETED ->
                NotificationEvent.OpenPickupStatus(requestId)

            NotificationType.OTHER -> null
        }
    }

    private fun setItemRead(id: String) {
        updateItems { list ->
            list.map { if (it.id == id) it.copy(isRead = true) else it }
        }
    }

    private fun updateItems(transform: (List<NotificationItem>) -> List<NotificationItem>) {
        _uiState.update { state ->
            val newItems = transform(state.items)
            state.copy(items = newItems, sections = buildSections(newItems))
        }
    }

    private fun buildSections(items: List<NotificationItem>): List<NotificationSection> {
        val now = System.currentTimeMillis()
        val grouped = items.groupBy { notificationGroupOf(it.createdAt, now) }
        return NotificationGroup.entries.mapNotNull { group ->
            grouped[group]?.let { NotificationSection(group, it) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                NotificationViewModel(NotificationRepository(ApiProvider.api))
            }
        }
    }
}