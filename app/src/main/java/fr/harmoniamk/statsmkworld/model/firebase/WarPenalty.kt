package fr.harmoniamk.statsmkworld.model.firebase

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class WarPenalty(var teamId: String = "", var amount: Int = 0): Parcelable
