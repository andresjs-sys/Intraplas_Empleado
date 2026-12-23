package com.example.personalintraplassas.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Call
import retrofit2.http.GET

data class ModuleCatalogItem(
    @SerializedName("key")
    val key: String,
    @SerializedName("title")
    val title: String,
    @SerializedName("description")
    val description: String = "",
    @SerializedName("category")
    val category: String,
    @SerializedName("handler")
    val handler: String,
    @SerializedName("icon")
    val icon: String = "",
    @SerializedName("color")
    val color: String = "#FFFFFF",
    @SerializedName("image_url")
    val imageUrl: String? = null,
    @SerializedName("sort_order")
    val sortOrder: Int = 0,
)

interface ModuleCatalogApiService {
    @GET("api/modules/")
    fun getModules(): Call<List<ModuleCatalogItem>>
}
