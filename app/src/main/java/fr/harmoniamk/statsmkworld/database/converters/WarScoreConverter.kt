package fr.harmoniamk.statsmkworld.database.converters

import androidx.room.TypeConverter
import fr.harmoniamk.statsmkworld.model.firebase.WarScore

class WarScoreConverter : MoshiListConverter<WarScore>(WarScore::class.java) {

    @TypeConverter
    fun fromWarScoreList(value: List<WarScore>?): String = encode(value)

    @TypeConverter
    fun toWarScoreList(value: String?): List<WarScore>? = decode(value)
}
