package fr.harmoniamk.statsmkworld.model.network.discord

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// Seul l'id est lu : les autres champs (avatar nullable, etc.) sont ignorés au parsing
@JsonClass(generateAdapter = true)
data class DiscordUser (
    @field:Json(name = "id") val id: String
)
