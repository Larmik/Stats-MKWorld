package fr.harmoniamk.statsmkworld.screen.signup

import fr.harmoniamk.statsmkworld.ui.TextStyles
import fr.harmoniamk.statsmkworld.ui.MKShapes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.harmoniamk.statsmkworld.ui.Colors
import fr.harmoniamk.statsmkworld.ui.Fonts
import fr.harmoniamk.statsmkworld.ui.LottieAnimComposable
import fr.harmoniamk.statsmkworld.ui.MKButton
import fr.harmoniamk.statsmkworld.ui.MKText
import fr.harmoniamk.statsmkworld.ui.Spacing

@Composable
fun TutorialPage(item: TutorialItem, onClick: (TutorialItem) -> Unit) {

    Column(
        Modifier
            .fillMaxWidth()
            .background(color = Colors.black, shape = MKShapes.panel)
            .border(
                width = 2.dp,
                color = Colors.white,
                shape = MKShapes.panel
            )
            .verticalScroll(rememberScrollState())
            .padding(Spacing.s20),
        verticalArrangement = Arrangement.spacedBy(Spacing.s10),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s10)) {
                MKText(text = item.title, textColor = Colors.white, font = Fonts.NunitoBD, fontSize = 18)
                    MKText(text = item.text, style = TextStyles.reg14White)

                    Box(contentAlignment = Alignment.Center) {
                        item.image?.let {
                            Image(modifier = Modifier.size(200.dp).padding(vertical = Spacing.s50), painter = painterResource(it), contentDescription = null)
                        }
                        item.lottie?.let {
                            LottieAnimComposable(modifier = Modifier.heightIn(max = 200.dp), lottieFile = it)
                        }
                    }
                    item.secondText?.let {
                        MKText(text = it, style = TextStyles.reg14White)
                    }

                item.buttonText?.let {
                    MKButton(
                        text = stringResource(it),
                        onClick = {
                            onClick(item)
                        }
                    )
                }
            }

    }
}