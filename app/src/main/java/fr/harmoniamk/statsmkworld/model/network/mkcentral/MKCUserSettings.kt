package fr.harmoniamk.statsmkworld.model.network.mkcentral

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import fr.harmoniamk.statsmkworld.proto.MKCUserSettingsProto


@JsonClass(generateAdapter = true)
data class MKCUserSettings (
    @field:Json(name = "avatar") val avatar: String?,
    @field:Json(name = "about_me") val aboutMe: String?
) {
    constructor(proto: MKCUserSettingsProto) : this(
        avatar = proto.avatar.takeIf { it.isNotEmpty() },
        aboutMe = proto.aboutMe.takeIf { it.isNotEmpty() }
    )

    val proto: MKCUserSettingsProto
        get() {
            val builder = MKCUserSettingsProto.newBuilder()

            avatar?.let(builder::setAvatar)
            aboutMe?.let {
                builder.setAboutMe(it)
            }
            return builder.build()
        }
}
