package com.example.personalintraplassas.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.personalintraplassas.data.remote.PortalType

class SessionManager(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveSession(
        token: String,
        userId: String?,
        userName: String,
        userRole: String,
        portal: PortalType,
    ) {
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_USER_ID, userId)
            .putString(KEY_USER_NAME, userName)
            .putString(KEY_USER_ROLE, userRole)
            .putString(KEY_PORTAL, portal.apiValue)
            .apply()
    }

    fun isLoggedIn(): Boolean = !getToken().isNullOrBlank()

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun getUserId(): String? = prefs.getString(KEY_USER_ID, null)

    fun getUserName(): String? = prefs.getString(KEY_USER_NAME, null)

    fun getUserRole(): String? = prefs.getString(KEY_USER_ROLE, null)

    fun getPortal(): PortalType {
        val saved = prefs.getString(KEY_PORTAL, PortalType.COLABORADOR.apiValue)
        return if (saved == PortalType.JEFE.apiValue) PortalType.JEFE else PortalType.COLABORADOR
    }

    fun isJefePortal(): Boolean = getPortal() == PortalType.JEFE

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "intraplas_session"
        private const val KEY_TOKEN = "auth_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_PORTAL = "user_portal"
    }
}
