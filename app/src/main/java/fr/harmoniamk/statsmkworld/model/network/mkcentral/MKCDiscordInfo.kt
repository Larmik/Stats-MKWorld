package fr.harmoniamk.statsmkworld.model.network.mkcentral

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import fr.harmoniamk.statsmkworld.proto.MKCDiscordInfoProto

@JsonClass(generateAdapter = true)
data class MKCDiscordInfo (
    @field:Json(name = "discord_id") val discordID: String,
    @field:Json(name = "username") val username: String,
    @field:Json(name = "global_name") val globalName: String?,
    @field:Json(name = "avatar") val avatar: String?
) {
    constructor(proto: MKCDiscordInfoProto) : this(
        discordID = proto.discordId,
        username = proto.username,
        globalName = proto.globalName.takeIf { it.isNotEmpty() },
        avatar = proto.avatar.takeIf { it.isNotEmpty() }
    )

    val proto: MKCDiscordInfoProto
        get() {
            val builder = MKCDiscordInfoProto.newBuilder()
                .setDiscordId(discordID)
                .setUsername(username)
            globalName?.let(builder::setGlobalName)
            avatar?.let(builder::setAvatar)
            return builder.build()
        }
}