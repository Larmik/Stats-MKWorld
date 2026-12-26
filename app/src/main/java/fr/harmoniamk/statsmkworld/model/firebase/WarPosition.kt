package fr.harmoniamk.statsmkworld.model.firebase

import android.os.Parcelable
import fr.harmoniamk.statsmkworld.model.local.DatastoreWarPosition
import kotlinx.parcelize.Parcelize

@Parcelize
data class WarPosition(
    var id: Long = 0L,
    var playerId: String = "",
    var position: Int = 0
): Parcelable {
    constructor(position: DatastoreWarPosition) : this(
        id = position.id,
        playerId = position.playerId,
        position = position.position
    )
}