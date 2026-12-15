package com.app.sharebite.data.repository

import com.app.sharebite.data.remote.SupabaseProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email

class AuthRepository {
    private val auth get() = SupabaseProvider.client.auth

    suspend fun signUp(email: String, password: String): Result<Unit> = runCatching {
        auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    suspend fun signOut(): Result<Unit> = runCatching {
        auth.signOut()
    }

    suspend fun getCurrentUserIdOrNull(): String? {
        auth.awaitInitialization()
        return auth.currentSessionOrNull()?.user?.id
            ?: auth.currentUserOrNull()?.id
    }
}