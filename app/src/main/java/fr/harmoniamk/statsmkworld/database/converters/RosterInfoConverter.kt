package fr.harmoniamk.statsmkworld.database.converters

import androidx.room.TypeConverter
import fr.harmoniamk.statsmkworld.model.local.RosterInfo

class RosterInfoConverter : MoshiListConverter<RosterInfo>(RosterInfo::class.java) {

    @TypeConverter
    fun fromRosterInfoList(value: List<RosterInfo>?): String = encode(value)

    @TypeConverter
    fun toRosterInfoList(value: String?): List<RosterInfo>? = decode(value)
}
