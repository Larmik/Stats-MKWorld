package fr.harmoniamk.statsmkworld.database.converters

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

private val DefaultMoshi: Moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

/**
 * Base des convertisseurs Room d'une liste stockée en JSON. Les sous-classes déclarent
 * les `@TypeConverter` (Room exige des types concrets) et délèguent à [encode] / [decode].
 */
abstract class MoshiListConverter<T>(private val itemType: Class<T>, moshi: Moshi = DefaultMoshi) {

    private val adapter = moshi.adapter<List<T>>(Types.newParameterizedType(List::class.java, itemType))

    protected fun encode(value: List<T>?): String = adapter.toJson(value)

    /** `null` si [value] est `null` ; liste vide (tracée dans Crashlytics) si le JSON est invalide. */
    protected fun decode(value: String?): List<T>? =
        try {
            value?.let { adapter.fromJson(it) }
        } catch (e: Exception) {
            FirebaseCrashlytics.getInstance().log("Erreur parsing ${itemType.simpleName} Room: ${e.message}")
            emptyList()
        }
}
