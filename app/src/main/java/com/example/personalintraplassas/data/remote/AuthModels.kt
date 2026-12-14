package com.example.personalintraplassas.data.remote

import com.google.gson.annotations.SerializedName

enum class PortalType(val apiValue: String) {
    COLABORADOR("colaborador"),
    JEFE("jefe"),
}

data class LoginRequest(
    @SerializedName("usuario")
    val usuario: String,
    @SerializedName("password")
    val password: String,
    @SerializedName("portal")
    val portal: String = PortalType.COLABORADOR.apiValue,
)

data class LoginResponse(
    @SerializedName("token")
    val token: String? = null,
    @SerializedName("user")
    val user: UserDto? = null,
    @SerializedName("message")
    val message: String? = null,
)

data class UserDto(
    @SerializedName("id")
    val id: String? = null,
    @SerializedName("nombre")
    val nombre: String = "",
    @SerializedName("email")
    val email: String? = null,
    @SerializedName("cargo")
    val cargo: String? = null,
    @SerializedName("area")
    val area: String? = null,
    @SerializedName("portal")
    val portal: String? = null,
) {
    fun formattedRole(): String {
        return area?.takeIf { it.isNotBlank() }.orEmpty()
    }
}


