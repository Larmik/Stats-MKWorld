package fr.harmoniamk.statsmkworld.extension

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Formate cette date selon un patron `SimpleDateFormat` et la locale courante.
 * @param pattern Patron de formatage (ex. `"dd/MM/yyyy"`).
 */
fun Date.displayedString(pattern: String): String = SimpleDateFormat(pattern, Locale.getDefault()).format(this)
