package mk.ukim.finki.blizu.core.designsystem

import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.delay
import mk.ukim.finki.blizu.feature.voiceassistant.VoiceAssistantRoute
import mk.ukim.finki.blizu.feature.voiceassistant.VoiceAssistantViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val assistantViewModel = ViewModelProvider(this)[VoiceAssistantViewModel::class.java]

        setContent {
            var showSplash by rememberSaveable { mutableStateOf(true) }
            LaunchedEffect(showSplash) {
                if (showSplash) {
                    delay(2500)
                    showSplash = false
                } else {
                    enableEdgeToEdge()
                }
            }

            FinkiTheme {
                if (showSplash) {
                    SplashScreen()
                } else {
                    VoiceAssistantRoute(
                        viewModel = assistantViewModel,
                        onSos = { showDemo("Побарај помош") },
                        onFallbackCommand = { command -> showDemo(command) },
                    )
                }
            }
        }
    }

    private fun showDemo(command: String) {
        Toast.makeText(this, "Демо: $command (не е испратено)", Toast.LENGTH_SHORT).show()
    }
}
