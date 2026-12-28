package fr.harmoniamk.statsmkworld.model.firebase

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Shock(var playerId: String = "", var count: Int = 0): Parcelable
