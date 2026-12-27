package fr.harmoniamk.statsmkworld.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.R

object Colors{
    val white = Color(0xFFFFFFFF)
    val whiteAlphaed = Color(0x55FFFFFF)
    // Rouge/vert défaite/victoire assombris : servent aussi de TEXTE sur le fond clair du
    // dégradé, où des teintes pastel manqueraient de contraste.
    val red = Color(0xFFE05D51)
    val blue = Color(0xFFAECBFA)
    val yellow = Color(0xFFFFF176)
    val green = Color(0xFF4FA96C)
    val purple = Color(0xFFD7AEFB)
    val gold = Color(0xFFD4AF37) // pastille de rôle Leader
    val grey = Color(0xFFF8F9FA)
    val black = Color(0xFF3C4043)
    val blackAlphaed = Color(0x773C4043)
    val transparent = Color(0x00FFFFFF)
    // Bande d'appbar.
    val appbar = Color(0x80303336)
    // Blancs translucides (bordures / libellés secondaires des cartes sombres du dashboard).
    val whiteBorder = Color(0xEBFFFFFF) // rgba(255,255,255,.92) — bordure de carte
    val whiteBorderSoft = Color(0x73FFFFFF) // rgba(255,255,255,.45) — bordure douce (segmented)
    val black24 = Color(0x3D000000) // piste de progression
    val white30 = Color(0x4DFFFFFF) // rgba(255,255,255,.30) — fond translucide (tuiles/segmented)
    val white85 = Color(0xD9FFFFFF) // rgba(255,255,255,.85) — bordure de pastille
    val white70 = Color(0xB3FFFFFF)
    val white66 = Color(0xA8FFFFFF)
    val white55 = Color(0x8CFFFFFF)
    val grey10 = Color(0xFFF5F5F5)
    val grey30 = Color(0xFFE0E0E0)
    val grey50 = Color(0xFF9E9E9E)
    val grey70 = Color(0xFF616161)
    val grey90 = Color(0xFF212121)
}

object Fonts {
    val Bungee
        get() = Font(
            resId = R.font.bungee,
            weight = FontWeight.W900,
            style = FontStyle.Normal
        )
    val NunitoRG
        get() = Font(
            resId = R.font.nunito_rg,
            weight = FontWeight.W900,
            style = FontStyle.Normal
        )
    val NunitoBD
        get() = Font(
            resId = R.font.nunito_bd,
            weight = FontWeight.W900,
            style = FontStyle.Normal
        )
    val NunitoIT
        get() = Font(
            resId = R.font.nunito_it,
            weight = FontWeight.W900,
            style = FontStyle.Normal
        )
    val NunitoBdIt
        get() = Font(
            resId = R.font.nunito_bd_it,
            weight = FontWeight.W900,
            style = FontStyle.Normal
        )

    val Urbanist
        get() = Font(
            resId = R.font.urbanist,
            weight = FontWeight.Bold,
            style = FontStyle.Normal,

        )

    val MKPosition
        get() = Font(
            resId = R.font.mkworld,
            weight = FontWeight.Bold,
            style = FontStyle.Normal,

        )

}

/** Formes partagées. */
object MKShapes {
    val card = RoundedCornerShape(6.dp)
    val cell = RoundedCornerShape(5.dp)
    val button = RoundedCornerShape(10.dp)
    val pill = RoundedCornerShape(20.dp)
    val chip = RoundedCornerShape(8.dp)
    val tag = RoundedCornerShape(4.dp)
    val bar = RoundedCornerShape(3.dp)
    val tile = RoundedCornerShape(9.dp)
    val panel = RoundedCornerShape(15.dp)
}

/** Réglages MKText partagés. */
class MKTextStyle(val fontSize: Int, val textColor: Color, val font: Font = Fonts.NunitoRG)

/** Presets MKText : `muted*` = libellés atténués sur fond sombre ; autres = police (reg/bold/urbanist/bungee) + taille + couleur. */
object TextStyles {
    val mutedLabel = MKTextStyle(fontSize = 13, textColor = Colors.white66)
    val mutedCaption = MKTextStyle(fontSize = 12, textColor = Colors.white66)
    val mutedBody = MKTextStyle(fontSize = 14, textColor = Colors.white66)
    val bold10White66 = MKTextStyle(fontSize = 10, textColor = Colors.white66, font = Fonts.NunitoBD)
    val bold12Black = MKTextStyle(fontSize = 12, textColor = Colors.black, font = Fonts.NunitoBD)
    val bold12White = MKTextStyle(fontSize = 12, textColor = Colors.white, font = Fonts.NunitoBD)
    val bold12WhiteAlphaed = MKTextStyle(fontSize = 12, textColor = Colors.whiteAlphaed, font = Fonts.NunitoBD)
    val bold11Black = MKTextStyle(fontSize = 11, textColor = Colors.black, font = Fonts.NunitoBD)
    val bold11White55 = MKTextStyle(fontSize = 11, textColor = Colors.white55, font = Fonts.NunitoBD)
    val bold14White66 = MKTextStyle(fontSize = 14, textColor = Colors.white66, font = Fonts.NunitoBD)
    val bold12Yellow = MKTextStyle(fontSize = 12, textColor = Colors.yellow, font = Fonts.NunitoBD)
    val bold13Black = MKTextStyle(fontSize = 13, textColor = Colors.black, font = Fonts.NunitoBD)
    val bold13White = MKTextStyle(fontSize = 13, textColor = Colors.white, font = Fonts.NunitoBD)
    val bold14Black = MKTextStyle(fontSize = 14, textColor = Colors.black, font = Fonts.NunitoBD)
    val bold14White = MKTextStyle(fontSize = 14, textColor = Colors.white, font = Fonts.NunitoBD)
    val bold15White = MKTextStyle(fontSize = 15, textColor = Colors.white, font = Fonts.NunitoBD)
    val bold22White = MKTextStyle(fontSize = 22, textColor = Colors.white, font = Fonts.NunitoBD)
    val bold24Black = MKTextStyle(fontSize = 24, textColor = Colors.black, font = Fonts.NunitoBD)
    val bungee22White = MKTextStyle(fontSize = 22, textColor = Colors.white, font = Fonts.Bungee)
    val bungee17White = MKTextStyle(fontSize = 17, textColor = Colors.white, font = Fonts.Bungee)
    val reg10White66 = MKTextStyle(fontSize = 10, textColor = Colors.white66)
    val reg10White70 = MKTextStyle(fontSize = 10, textColor = Colors.white70)
    val reg11BlackAlphaed = MKTextStyle(fontSize = 11, textColor = Colors.blackAlphaed)
    val reg11White55 = MKTextStyle(fontSize = 11, textColor = Colors.white55)
    val reg11White66 = MKTextStyle(fontSize = 11, textColor = Colors.white66)
    val reg11White70 = MKTextStyle(fontSize = 11, textColor = Colors.white70)
    val reg12Black = MKTextStyle(fontSize = 12, textColor = Colors.black)
    val reg12White55 = MKTextStyle(fontSize = 12, textColor = Colors.white55)
    val reg13Black = MKTextStyle(fontSize = 13, textColor = Colors.black)
    val reg13White = MKTextStyle(fontSize = 13, textColor = Colors.white)
    val reg13WhiteA72 = MKTextStyle(fontSize = 13, textColor = Colors.white.copy(alpha = 0.72f))
    val reg14White = MKTextStyle(fontSize = 14, textColor = Colors.white)
    val reg16Black = MKTextStyle(fontSize = 16, textColor = Colors.black)
    val urbanist13Black = MKTextStyle(fontSize = 13, textColor = Colors.black, font = Fonts.Urbanist)
    val urbanist14Black = MKTextStyle(fontSize = 14, textColor = Colors.black, font = Fonts.Urbanist)
    val urbanist14White = MKTextStyle(fontSize = 14, textColor = Colors.white, font = Fonts.Urbanist)
    val urbanist15White = MKTextStyle(fontSize = 15, textColor = Colors.white, font = Fonts.Urbanist)
    val urbanist18White = MKTextStyle(fontSize = 18, textColor = Colors.white, font = Fonts.Urbanist)
}

/** Espacements partagés (dp), nommés d'après leur valeur. */
object Spacing {
    val s0 = 0.dp
    val s1 = 1.dp
    val s2 = 2.dp
    val s3 = 3.dp
    val s4 = 4.dp
    val s5 = 5.dp
    val s6 = 6.dp
    val s7 = 7.dp
    val s8 = 8.dp
    val s9 = 9.dp
    val s10 = 10.dp
    val s11 = 11.dp
    val s12 = 12.dp
    val s13 = 13.dp
    val s15 = 15.dp
    val s16 = 16.dp
    val s20 = 20.dp
    val s24 = 24.dp
    val s50 = 50.dp
}

/**
 * Marge basse des contenus scrollables de pôle : hauteur de la bottombar de `HomeScreen`, dont
 * l'`innerPadding` n'est pas propagé au contenu.
 */
val BottomBarInset = 90.dp
