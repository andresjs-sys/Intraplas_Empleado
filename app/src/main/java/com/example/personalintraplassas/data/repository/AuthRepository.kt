package com.example.personalintraplassas.data.repository

import com.example.personalintraplassas.data.local.SessionManager
import com.example.personalintraplassas.data.remote.AuthApiService
import com.example.personalintraplassas.data.remote.LoginRequest
import com.example.personalintraplassas.data.remote.LoginResponse
import com.example.personalintraplassas.data.remote.PortalType
import com.example.personalintraplassas.data.remote.UserDto
import com.google.gson.Gson
import java.io.IOException

sealed class AuthResult {
    data class Success(val user: UserDto, val token: String) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class AuthRepository(
    private val apiService: AuthApiService,
    private val sessionManager: SessionManager,
) {

    suspend fun login(
        usuario: String,
        password: String,
        portal: PortalType = PortalType.COLABORADOR,
    ): AuthResult {
        return try {
            val response = apiService.login(
                LoginRequest(
                    usuario = usuario,
                    password = password,
                    portal = portal.apiValue,
                ),
            )
            if (response.isSuccessful) {
                val body = response.body()
                val token = body?.token
                val user = body?.user
                if (!token.isNullOrBlank() && user != null) {
                    val resolvedPortal = if (user.portal == PortalType.JEFE.apiValue) {
                        PortalType.JEFE
                    } else {
                        portal
                    }
                    sessionManager.saveSession(
                        token = token,
                        userId = user.id,
                        userName = user.nombre,
                        userRole = user.formattedRole(),
                        portal = resolvedPortal,
                    )
                    AuthResult.Success(user = user, token = token)
                } else {
                    AuthResult.Error(
                        body?.message ?: "Respuesta inválida del servidor.",
                    )
                }
            } else {
                val errorMessage = parseErrorMessage(response.errorBody()?.string())
                    ?: when (response.code()) {
                        401, 403 -> "Usuario o contraseña incorrectos."
                        404 -> "Servicio de autenticación no encontrado."
                        in 500..599 -> "Error en el servidor. Intenta más tarde."
                        else -> "No se pudo iniciar sesión (código ${response.code()})."
                    }
                AuthResult.Error(errorMessage)
            }
        } catch (_: IOException) {
            AuthResult.Error("No hay conexión con el servidor. Verifica tu red.")
        } catch (e: Exception) {
            AuthResult.Error("Error inesperado: ${e.localizedMessage ?: "intenta nuevamente"}")
        }
    }

    private fun parseErrorMessage(errorBody: String?): String? {
        if (errorBody.isNullOrBlank()) return null
        return try {
            Gson().fromJson(errorBody, LoginResponse::class.java)?.message
                ?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }
}
