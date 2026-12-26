package fr.harmoniamk.statsmkworld.database.converters

import androidx.room.TypeConverter
import fr.harmoniamk.statsmkworld.model.firebase.WarPenalty

class WarPenaltyConverter : MoshiListConverter<WarPenalty>(WarPenalty::class.java) {

    @TypeConverter
    fun fromWarPenaltyList(value: List<WarPenalty>?): String = encode(value)

    @TypeConverter
    fun toWarPenaltyList(value: String?): List<WarPenalty>? = decode(value)
}
