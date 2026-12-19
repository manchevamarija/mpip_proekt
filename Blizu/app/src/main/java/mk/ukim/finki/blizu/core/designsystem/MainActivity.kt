package mk.ukim.finki.blizu.core.designsystem

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import mk.ukim.finki.blizu.core.designsystem.FinkiTheme
import androidx.activity.SystemBarStyle
import android.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.delay
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // ovde dodadov overwrite , za koga splash screen imame ukluceno, iconite za saat i baterija da se crni, a ne beli.
        enableEdgeToEdge(    statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),)
        setContent {
            // Ova e var sto e nameneta da pamti status na splash screen, rememberSaveable e fix za appot da ne
            // pravi replay na splashscreen animacija koga ke go svrtime telefonot (ili barem treba ne mie testirano)
            var showSplash by rememberSaveable() { mutableStateOf(true) }
            // Ova e za Splash ekranot da ne trae vecno, i eventualno da se izgasi,
            // vo idnina , (spored calude) , samo mozeme da go premestime so flag varijabla za loading status
            // Also, LaunchedEffect e coroutine, pa ne poprekuva loading na ekranot
            LaunchedEffect(Unit) {
                delay(2500)
                showSplash = false
            }
            @Composable
            fun MainScreen(){
                // OVDE EKRANOT SO FUNKCIONALNOST
                //Scaffoldov e samo placeholder za primerok sto se slucuva ako stavis nesto vo FinkiTheme
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Text(
                        text = "Blizu",
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
            FinkiTheme{
                // Ako splash screen ne e played, play it, else loadni glaven ekran, i smeni iconite na telefonot
                // da se beli, a ne crni
                if(showSplash) {SplashScreen() }
                else {
                    MainScreen()
                    enableEdgeToEdge()
                }
            }
            }
        }
    }


