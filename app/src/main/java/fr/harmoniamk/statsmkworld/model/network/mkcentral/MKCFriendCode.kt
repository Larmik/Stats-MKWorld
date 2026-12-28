package fr.harmoniamk.statsmkworld.model.network.mkcentral

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import fr.harmoniamk.statsmkworld.proto.MKCFriendCodeProto

@JsonClass(generateAdapter = true)
data class MKCFriendCode (
    @field:Json(name = "fc") val fc: String,
    @field:Json(name = "type") val type: String,
    @field:Json(name = "description") val description: String?
) {
    constructor(proto: MKCFriendCodeProto) : this(
        fc = proto.fc,
        type = proto.type,
        description = proto.description.takeIf { it.isNotEmpty() }
    )

    val proto: MKCFriendCodeProto
        get() = MKCFriendCodeProto.newBuilder()
            .setFc(fc)
            .setType(type)
            .setDescription(description.orEmpty())
            .build()
}