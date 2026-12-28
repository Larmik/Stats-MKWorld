package fr.harmoniamk.statsmkworld.model.network.discord

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TokenResponse(
    @field:Json(name = "access_token") val accessToken: String?,
)