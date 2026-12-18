package fr.harmoniamk.statsmkworld.model.firebase

import androidx.annotation.StringRes
import fr.harmoniamk.statsmkworld.R

/** Rôle d'un membre ; [firebaseValue] est la valeur persistée (nœud `users`, Room), jamais l'ordinal. */
enum class Role(val firebaseValue: Int, @StringRes val labelRes: Int) {
    MEMBER(0, R.string.membre),
    ADMIN(1, R.string.admin),
    LEADER(2, R.string.leader);

    companion object {
        fun fromFirebase(value: Int): Role = entries.firstOrNull { it.firebaseValue == value } ?: MEMBER
    }
}
