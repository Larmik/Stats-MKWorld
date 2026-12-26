package fr.harmoniamk.statsmkworld.database.converters

import androidx.room.TypeConverter

class StringConverter : MoshiListConverter<String>(String::class.java) {

    @TypeConverter
    fun fromStringList(value: List<String>?): String = encode(value)

    @TypeConverter
    fun toStringList(value: String?): List<String>? = decode(value)
}
