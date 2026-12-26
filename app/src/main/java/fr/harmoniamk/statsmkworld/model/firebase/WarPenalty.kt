package fr.harmoniamk.statsmkworld.model.firebase

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.io.Serializable

@Parcelize
data class WarPenalty(var teamId: String = "", var amount: Int = 0): Serializable, Parcelable
