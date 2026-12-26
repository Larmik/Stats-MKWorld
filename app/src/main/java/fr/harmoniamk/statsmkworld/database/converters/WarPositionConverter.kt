package fr.harmoniamk.statsmkworld.database.converters

import androidx.room.TypeConverter
import fr.harmoniamk.statsmkworld.model.firebase.WarPosition

class WarPositionConverter : MoshiListConverter<WarPosition>(WarPosition::class.java) {

    @TypeConverter
    fun fromWarPositionList(value: List<WarPosition>?): String = encode(value)

    @TypeConverter
    fun toWarPositionList(value: String?): List<WarPosition>? = decode(value)
}
