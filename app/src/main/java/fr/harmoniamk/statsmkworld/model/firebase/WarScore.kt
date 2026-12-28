package fr.harmoniamk.statsmkworld.model.firebase

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class WarScore(var teamId: String = "", var score: Int = 0): Parcelable
