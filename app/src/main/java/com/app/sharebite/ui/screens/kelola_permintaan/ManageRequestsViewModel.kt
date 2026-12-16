package com.app.sharebite.ui.screens.kelola_permintaan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.sharebite.data.model.ManageRequestItem
import com.app.sharebite.data.model.PickupStatus
import com.app.sharebite.data.model.RequestDirection
import com.app.sharebite.data.repository.ManageRequestsRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RequestStatusFilter {
    ALL,
    PENDING,
    CONFIRMED
}

data class ManageRequestsUiState(
    val isLoading: Boolean = false,
    val items: List<ManageRequestItem> = emptyList(),
    val selectedDirection: RequestDirection = RequestDirection.INCOMING,
    val selectedFilter: RequestStatusFilter = RequestStatusFilter.ALL,
    val selectedRequest: ManageRequestItem? = null,
    val isCompletingPickup: Boolean = false,
    val rejectionReasons: Map<Long, String> = emptyMap(),
    val processingPickupIds: Set<Long> = emptySet(),
    val errorMessage: String? = null
) {
    val directionItems: List<ManageRequestItem>
        get() = items.filter { item ->
            item.direction == selectedDirection &&
                    (
                            item.status.equals(PickupStatus.PENDING, ignoreCase = true) ||
                                    item.status.equals(PickupStatus.CONFIRMED, ignoreCase = true)
                            )
        }

    val filteredItems: List<ManageRequestItem>
        get() = when (selectedFilter) {
            RequestStatusFilter.ALL -> directionItems
            RequestStatusFilter.PENDING -> directionItems.filter {
                it.status.equals(PickupStatus.PENDING, ignoreCase = true)
            }
            RequestStatusFilter.CONFIRMED -> directionItems.filter {
                it.status.equals(PickupStatus.CONFIRMED, ignoreCase = true)
            }
        }

    val pendingCount: Int
        get() = directionItems.count { it.status.equals(PickupStatus.PENDING, ignoreCase = true) }

    val confirmedCount: Int
        get() = directionItems.count { it.status.equals(PickupStatus.CONFIRMED, ignoreCase = true) }
}

class ManageRequestsViewModel(
    private val repository: ManageRequestsRepository = ManageRequestsRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ManageRequestsUiState(isLoading = true))
    val uiState: StateFlow<ManageRequestsUiState> = _uiState.asStateFlow()

    private val _favoriteIds = MutableStateFlow<Set<Long>>(emptySet())
    val favoriteIds: StateFlow<Set<Long>> = _favoriteIds.asStateFlow()

    private val _feedbackEvent = MutableSharedFlow<String>()
    val feedbackEvent: SharedFlow<String> = _feedbackEvent.asSharedFlow()

    init {
        loadRequests()
    }

    fun loadRequests() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.getRequestsForCurrentUser()
                .onSuccess { list ->
                    _uiState.update { state ->
                        val syncedSelected = state.selectedRequest?.let { currentSelected ->
                            list.firstOrNull { it.pickupId == currentSelected.pickupId }
                        }
                        state.copy(
                            isLoading = false,
                            items = list,
                            selectedRequest = syncedSelected,
                            rejectionReasons = list.mapNotNull { item ->
                                item.rejectionReason?.let { item.pickupId to it }
                            }.toMap(),
                            errorMessage = null
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            items = emptyList(),
                            selectedRequest = null,
                            rejectionReasons = emptyMap(),
                            isCompletingPickup = false,
                            errorMessage = throwable.message ?: "Gagal memuat daftar permintaan."
                        )
                    }
                }
        }
    }

    fun selectDirection(direction: RequestDirection) {
        _uiState.update {
            it.copy(
                selectedDirection = direction,
                selectedFilter = RequestStatusFilter.ALL
            )
        }
    }

    fun selectFilter(filter: RequestStatusFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun openDetail(item: ManageRequestItem) {
        _uiState.update { it.copy(selectedRequest = item, isCompletingPickup = false) }
    }

    fun closeDetail() {
        _uiState.update { it.copy(selectedRequest = null, isCompletingPickup = false) }
    }

    fun openCompletePickup() {
        _uiState.update { it.copy(isCompletingPickup = true) }
    }

    fun closeCompletePickup() {
        _uiState.update { it.copy(isCompletingPickup = false) }
    }

    fun confirmRequest(pickupId: Long) {
        submitStatusChange(
            pickupId = pickupId,
            newStatus = PickupStatus.CONFIRMED,
            reason = null,
            successMessage = "Permintaan berhasil disetujui."
        )
    }

    fun cancelRequest(pickupId: Long, reason: String) {
        submitStatusChange(
            pickupId = pickupId,
            newStatus = PickupStatus.REJECTED,
            reason = reason.trim().ifBlank { null },
            successMessage = "Permintaan berhasil ditolak."
        )
    }

    fun completeRequest(pickupId: Long) {
        submitStatusChange(
            pickupId = pickupId,
            newStatus = PickupStatus.COMPLETED,
            reason = null,
            successMessage = "Pengambilan makanan berhasil diselesaikan."
        )
    }

    fun deleteRequest(pickupId: Long, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            repository.deletePickup(pickupId)
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(items = state.items.filter { it.pickupId != pickupId })
                    }
                    onResult(Result.success(Unit))
                    _feedbackEvent.emit("Riwayat berhasil dihapus.")
                }
                .onFailure { throwable ->
                    onResult(Result.failure(throwable))
                    _feedbackEvent.emit(throwable.message ?: "Gagal menghapus riwayat.")
                }
        }
    }

    fun toggleFavorite(pickupId: Long) {
        viewModelScope.launch {
            val current = _favoriteIds.value
            val isFav = current.contains(pickupId)
            val updated = if (isFav) current - pickupId else current + pickupId
            _favoriteIds.value = updated
            repository.setFavorite(pickupId, !isFav)
        }
    }

    private fun submitStatusChange(
        pickupId: Long,
        newStatus: String,
        reason: String?,
        successMessage: String
    ) {
        val currentItem = _uiState.value.items.firstOrNull { it.pickupId == pickupId } ?: return
        if (_uiState.value.processingPickupIds.contains(pickupId)) return

        // UC03: only the food owner can approve, reject or complete.
        // The RPC checks ownership and status again on the server.
        val canUpdate = currentItem.isOwner && when (newStatus) {
            PickupStatus.CONFIRMED, PickupStatus.REJECTED ->
                currentItem.status.equals(PickupStatus.PENDING, ignoreCase = true)
            PickupStatus.COMPLETED ->
                currentItem.status.equals(PickupStatus.CONFIRMED, ignoreCase = true)
            else -> false
        }

        if (newStatus == PickupStatus.REJECTED && reason.isNullOrBlank()) {
            viewModelScope.launch {
                _feedbackEvent.emit("Alasan penolakan wajib diisi.")
            }
            return
        }

        if (!canUpdate) {
            viewModelScope.launch {
                _feedbackEvent.emit(
                    "Status permintaan ini tidak dapat diubah pada tahap saat ini."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(processingPickupIds = it.processingPickupIds + pickupId) }

            try {
                repository.updateRequestStatus(
                    pickupId = pickupId,
                    newStatus = newStatus,
                    reason = reason
                )
                    .onSuccess { updatedItem ->
                        _uiState.update { state ->
                            val nextList = state.items.map { item ->
                                when {
                                    item.pickupId == pickupId -> updatedItem
                                    item.foodId == updatedItem.foodId ->
                                        item.copy(availableQuantity = updatedItem.availableQuantity)
                                    else -> item
                                }
                            }
                            val nextSelected = if (state.selectedRequest?.pickupId == pickupId) {
                                updatedItem
                            } else {
                                state.selectedRequest
                            }
                            val nextReasons = updatedItem.rejectionReason?.let {
                                state.rejectionReasons + (pickupId to it)
                            } ?: (state.rejectionReasons - pickupId)
                            state.copy(
                                items = nextList,
                                selectedRequest = nextSelected,
                                rejectionReasons = nextReasons
                            )
                        }
                        _feedbackEvent.emit(successMessage)
                    }
                    .onFailure { throwable ->
                        _feedbackEvent.emit(
                            throwable.message ?: "Gagal memperbarui status permintaan."
                        )
                    }
            } finally {
                _uiState.update { state ->
                    state.copy(processingPickupIds = state.processingPickupIds - pickupId)
                }
            }
        }
    }
}
