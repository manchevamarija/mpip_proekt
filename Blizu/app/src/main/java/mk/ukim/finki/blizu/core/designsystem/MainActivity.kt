package mk.ukim.finki.blizu.core.designsystem

import android.Manifest
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.auth.FirebaseAuth
import mk.ukim.finki.blizu.feature.voiceassistant.VoiceAssistantRoute
import mk.ukim.finki.blizu.feature.voiceassistant.VoiceAssistantViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT))
        val vm = ViewModelProvider(this)[VoiceAssistantViewModel::class.java]
        val auth = FirebaseAuth.getInstance()
        setContent {
            var user by remember { mutableStateOf(auth.currentUser) }
            var pendingMic by remember { mutableStateOf(false) }
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                if (granted && pendingMic) vm.onMicClick() else if (!granted) vm.onPermissionDenied()
                pendingMic = false
            }
            FinkiTheme {
                if (user == null) {
                    AuthContent(auth, onSuccess = { user = auth.currentUser })
                } else {
                    VoiceAssistantRoute(
                        viewModel = vm,
                        onSos = { vm.onSuggestionClick("Побарај помош") },
                        onFallbackCommand = vm::onSuggestionClick,
                        onMicRequest = {
                            if (androidx.core.content.ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                                android.content.pm.PackageManager.PERMISSION_GRANTED) vm.onMicClick()
                            else { pendingMic = true; permission.launch(Manifest.permission.RECORD_AUDIO) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthContent(auth: FirebaseAuth, onSuccess: () -> Unit) {
    var register by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text(if (register) "Регистрација во Близу" else "Најава во Близу", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(email, { email = it }, label = { Text("Е-пошта") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(password, { password = it }, label = { Text("Лозинка") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        Button(onClick = {
            if (email.isBlank() || password.length < 6) { error = "Внеси е-пошта и лозинка од најмалку 6 знаци."; return@Button }
            busy = true; error = ""
            val task = if (register) auth.createUserWithEmailAndPassword(email.trim(), password)
                       else auth.signInWithEmailAndPassword(email.trim(), password)
            task.addOnCompleteListener { result ->
                busy = false
                if (result.isSuccessful) onSuccess()
                else error = result.exception?.localizedMessage ?: "Неуспешна автентикација."
            }
        }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(if (register) "Регистрирај се" else "Најави се") }
        TextButton(onClick = { register = !register; error = "" }) {
            Text(if (register) "Имаш сметка? Најави се" else "Немаш сметка? Регистрирај се")
        }
    }
}
