package com.app.sharebite.ui.screens.profile

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.app.sharebite.data.common.ApiErrorType
import com.app.sharebite.data.common.ApiResult
import com.app.sharebite.data.repository.ProfileRepository
import com.app.sharebite.data.session.SessionManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class EditProfileUiState(
    val isLoading: Boolean = true,
    val isLoaded: Boolean = false,
    val isSaving: Boolean = false,
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val originalName: String = "",
    val originalPhone: String = "",
    val nameError: String? = null,
    val phoneError: String? = null,
    val loadError: ProfileErrorState? = null
) {
    val hasChanges: Boolean
        get() = name.trim() != originalName || phone.trim() != originalPhone
}

sealed interface EditProfileEvent {
    data class ShowMessage(val message: String) : EditProfileEvent
    data object Saved : EditProfileEvent
}

class EditProfileViewModel(
    private val repository: ProfileRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    private val _events = Channel<EditProfileEvent>(Channel.BUFFERED)
    val events: Flow<EditProfileEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null

    init {
        loadProfile()
    }

    private fun isValidUuid(value: String): Boolean =
        runCatching { UUID.fromString(value) }.isSuccess

    /** Mengambil profil dari Supabase untuk mengisi form dengan data terbaru. */
    fun loadProfile() {
        if (loadJob?.isActive == true) return

        val userId = sessionManager.getActiveUserId()
        if (userId == null) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    loadError = ProfileErrorState(
                        ApiErrorType.UNAUTHORIZED,
                        "Sesi login tidak ditemukan. Silakan masuk kembali."
                    )
                )
            }
            return
        }

        if (!isValidUuid(userId)) {
            val name = sessionManager.getActiveUserName() ?: ""
            val email = sessionManager.getActiveUserEmail() ?: ""
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isLoaded = true,
                    name = name,
                    email = email,
                    originalName = name,
                    originalPhone = "+62 812-3456-7890"
                )
            }
            return
        }

        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null) }

            when (val result = repository.getProfile(userId)) {
                is ApiResult.Success -> {
                    val profile = result.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoaded = true,
                            name = profile.name,
                            phone = profile.phone,
                            email = profile.email,
                            photoUrl = profile.photoUrl,
                            originalName = profile.name,
                            originalPhone = profile.phone
                        )
                    }
                }

                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadError = ProfileErrorState(result.type, result.message)
                        )
                    }
                }
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameError = null) }
    }

    fun onPhoneChange(value: String) {
        _uiState.update { it.copy(phone = value, phoneError = null) }
    }

    /** Validasi lalu update profil di Supabase (`public.profiles`). */
    fun saveProfile() {
        val state = _uiState.value
        if (state.isSaving || !state.isLoaded) return

        val nameError = ProfileValidator.validateName(state.name)
        val phoneError = ProfileValidator.validatePhone(state.phone)
        if (nameError != null || phoneError != null) {
            _uiState.update { it.copy(nameError = nameError, phoneError = phoneError) }
            return
        }

        val userId = sessionManager.getActiveUserId()
        if (userId == null) {
            viewModelScope.launch {
                _events.send(EditProfileEvent.ShowMessage("Sesi login tidak ditemukan. Silakan masuk kembali."))
            }
            return
        }

        if (!state.hasChanges) {
            viewModelScope.launch {
                _events.send(EditProfileEvent.ShowMessage("Belum ada perubahan untuk disimpan."))
            }
            return
        }

        if (!isValidUuid(userId)) {
            sessionManager.updateActiveUserName(state.name.trim())
            _uiState.update {
                it.copy(
                    isSaving = false,
                    originalName = state.name.trim(),
                    originalPhone = state.phone.trim()
                )
            }
            viewModelScope.launch {
                _events.send(EditProfileEvent.Saved)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }

            when (val result = repository.updateProfile(userId, state.name.trim(), state.phone.trim())) {
                is ApiResult.Success -> {
                    val updated = result.data
                    sessionManager.updateActiveUserName(updated.name)
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            name = updated.name,
                            phone = updated.phone,
                            originalName = updated.name,
                            originalPhone = updated.phone
                        )
                    }
                    _events.send(EditProfileEvent.Saved)
                }

                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSaving = false) }
                    _events.send(EditProfileEvent.ShowMessage(result.message))
                }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                EditProfileViewModel(
                    repository = ProfileRepository(),
                    sessionManager = SessionManager(app)
                )
            }
        }
    }
}
