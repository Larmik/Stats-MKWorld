package fr.harmoniamk.statsmkworld.model.firebase

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class WarPosition(
    var id: Long = 0L,
    var playerId: String = "",
    var position: Int = 0
): Parcelable
