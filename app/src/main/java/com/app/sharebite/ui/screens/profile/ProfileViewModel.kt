package com.app.sharebite.ui.screens.profile

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.app.sharebite.data.common.ApiErrorType
import com.app.sharebite.data.common.ApiResult
import com.app.sharebite.data.model.UserProfile
import com.app.sharebite.data.model.UserStats
import com.app.sharebite.data.repository.ProfileRepository
import com.app.sharebite.data.session.SessionManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ProfileErrorState(
    val type: ApiErrorType,
    val message: String
)

data class ProfileUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val profile: UserProfile? = null,
    val stats: UserStats? = null,
    val statsFailed: Boolean = false,
    val error: ProfileErrorState? = null,
    val showLogoutDialog: Boolean = false
) {
    val isSessionInvalid: Boolean get() = error?.type == ApiErrorType.UNAUTHORIZED
}

sealed interface ProfileEvent {
    data class ShowMessage(val message: String) : ProfileEvent
    data object LoggedOut : ProfileEvent
}

class ProfileViewModel(
    private val repository: ProfileRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events: Flow<ProfileEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null

    private fun isValidUuid(value: String): Boolean =
        runCatching { UUID.fromString(value) }.isSuccess

    /**
     * Mengambil profil + statistik dari Supabase.
     * Dipanggil setiap layar Profil aktif (ON_RESUME), sehingga setelah Edit Profil
     * tampilan otomatis terbarui.
     */
    fun loadProfile() {
        if (loadJob?.isActive == true) return

        val userId = sessionManager.getActiveUserId()
        if (userId == null) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    error = ProfileErrorState(
                        ApiErrorType.UNAUTHORIZED,
                        "Sesi login tidak ditemukan. Silakan masuk kembali."
                    )
                )
            }
            return
        }

        val localName = sessionManager.getActiveUserName()
        val localEmail = sessionManager.getActiveUserEmail()

        if (!isValidUuid(userId)) {
            val name = localName ?: "Pengguna ShareBite"
            val email = localEmail ?: "user@sharebite.id"
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    profile = UserProfile(
                        id = userId,
                        name = name,
                        email = email,
                        phone = "+62 812-3456-7890",
                        photoUrl = null
                    ),
                    stats = UserStats(sharedPortions = 3, receivedPortions = 2, savedFoodKg = 1.5),
                    error = null
                )
            }
            return
        }

        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = it.profile == null,
                    isRefreshing = it.profile != null,
                    error = null
                )
            }

            // Profil dan statistik diambil bersamaan agar lebih cepat.
            val (profileResult, statsResult) = coroutineScope {
                val profileDeferred = async { repository.getProfile(userId) }
                val statsDeferred = async { repository.getStats(userId) }
                Pair(profileDeferred.await(), statsDeferred.await())
            }

            when (profileResult) {
                is ApiResult.Success -> {
                    val rawProfile = profileResult.data
                    val effectiveName = if ((rawProfile.name.isBlank() || rawProfile.name == "Pengguna ShareBite") && !localName.isNullOrBlank()) {
                        localName
                    } else {
                        rawProfile.name
                    }
                    val effectiveEmail = if ((rawProfile.email.isBlank() || rawProfile.email == "user@sharebite.id") && !localEmail.isNullOrBlank()) {
                        localEmail
                    } else {
                        rawProfile.email
                    }
                    val finalProfile = rawProfile.copy(name = effectiveName, email = effectiveEmail)

                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            profile = finalProfile,
                            stats = (statsResult as? ApiResult.Success)?.data ?: state.stats,
                            statsFailed = statsResult is ApiResult.Error,
                            error = null
                        )
                    }
                }

                is ApiResult.Error -> {
                    val hadProfile = _uiState.value.profile != null
                    val keepScreen = hadProfile && profileResult.type != ApiErrorType.UNAUTHORIZED

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = if (keepScreen) null
                            else ProfileErrorState(profileResult.type, profileResult.message)
                        )
                    }
                    if (keepScreen) {
                        _events.send(ProfileEvent.ShowMessage(profileResult.message))
                    }
                }
            }
        }
    }

    fun onLogoutClicked() {
        _uiState.update { it.copy(showLogoutDialog = true) }
    }

    fun onLogoutDismissed() {
        _uiState.update { it.copy(showLogoutDialog = false) }
    }

    /** Keluar akun: hapus sesi Supabase & lokal lalu minta UI kembali ke halaman Welcome. */
    fun confirmLogout() {
        viewModelScope.launch {
            sessionManager.signOutSupabaseAndClear()
            _uiState.update { it.copy(showLogoutDialog = false) }
            _events.send(ProfileEvent.LoggedOut)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                ProfileViewModel(
                    repository = ProfileRepository(),
                    sessionManager = SessionManager(app)
                )
            }
        }
    }
}
