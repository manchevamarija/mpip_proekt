package mk.ukim.finki.blizu.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    // Ova se vrednosti sto se koristat za golemina i radiusot na prstenite okolu logoto
    val x =
        FinkiTheme.extra //Ova e za koja boja da se koristi -> vidi vo Theme.kt za kako e povrzano
    val markSize = 120.dp
    val markRadius = markSize / 2

    val rings = listOf(1.55f to 0.35f, 2.2f to 0.25f, 2.85f to 0.17f, 3.5f to 0.10f, 4.15f to 0.06f)
    FinkiTheme(darkTheme = false) {
        Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
//        Splash ekranot go pravam kako kolona, kade prvo e logoto, so prstenite, pa tagline, pa finki logoto
            Column(
                modifier = Modifier.fillMaxSize().systemBarsPadding()
                    .padding(horizontal = FinkiDimens.Space5, vertical = FinkiDimens.Space6),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
//            Tuka e kutija kade se pravat tie prsteni okolu logoto
                Box(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        rings.forEach { (factor, alpha) ->
                            drawCircle(
                                color = FinkiPalette.Blue.copy(alpha = alpha),
                                radius = (markRadius * factor).toPx(),
                                style = Stroke(width = 5.dp.toPx()),
                            )
                        }

                    }
                    BlizuMark(Modifier.size(markSize))
                }

                Text(
                    "Близу",
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(FinkiDimens.Space2))
                Text(
                    "Тука сме за Вас,",
                    style = MaterialTheme.typography.bodyLarge,
                    color = x.inkMuted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(FinkiDimens.Space7))
                Image(
                    painter = painterResource(R.drawable.finki_logo),
                    contentDescription = FINKI_LOGO_DESCRIPTION,
                    modifier = Modifier.fillMaxWidth(0.8f).aspectRatio(3534f / 600f)
                )
            }
        }
    }
}
// Ova e sa preview da raboti, go koristev vo mrdanje na vlues dur ne licese kakosto treba
@Preview(widthDp = 360, heightDp = 740)
@Composable
private fun BlizuSplashPreview() = FinkiTheme{SplashScreen()}