package mk.ukim.finki.blizu.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.style.TextAlign

@Composable
fun FallbackContent(
    onVoiceMode: () -> Unit,
    onCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var message by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(FinkiDimens.Space5),
        verticalArrangement = Arrangement.spacedBy(FinkiDimens.Space3)
    ) {
        Text(
            text = "Без микрофон",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = "Избери што ти треба.",
            style = MaterialTheme.typography.bodyMedium,
            color = FinkiTheme.extra.inkMuted
        )

        FinkiSosButton(
            text = "Побарај помош",
            onClick = { onCommand("Побарај помош") },
            modifier = Modifier.fillMaxWidth(),
            icon = null
        )
        FinkiSecondaryButton(
            text = "Јави се на негувател",
            onClick = { onCommand("Јави се на негувател") },
            modifier = Modifier.fillMaxWidth()
        )
        FinkiOutlinedButton(
            text = "Потсетници",
            onClick = { onCommand("Потсетници") },
            modifier = Modifier.fillMaxWidth()
        )
        FinkiOutlinedButton(
            text = "Добро сум",
            onClick = { onCommand("Добро сум") },
            modifier = Modifier.fillMaxWidth()
        )
        FinkiOutlinedButton(
            text = "Не се чувствувам добро",
            onClick = { onCommand("Не се чувствувам добро") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            placeholder = {
                Text(
                    text = "Напиши порака",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
             },
            textStyle = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.fillMaxWidth().heightIn(min = FinkiDimens.TargetMin),
            shape = MaterialTheme.shapes.medium,
            maxLines = 3
        )
        FinkiPrimaryButton(
            text = "Испрати",
            onClick = {
                onCommand(message.trim())
                message = ""
            },
            enabled = message.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        )
        FinkiOutlinedButton(
            text = "Користи микрофон",
            onClick = onVoiceMode,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(name = "Без микрофон", widthDp = 390, heightDp = 844)
@Composable
private fun FallbackPreview() {
    FinkiTheme(darkTheme = false) {
        Surface(Modifier.fillMaxSize()) {
            FallbackContent(onVoiceMode = {}, onCommand = {})
        }
    }
}

@Preview(name = "Без микрофон – темна", widthDp = 390, heightDp = 844)
@Composable
private fun FallbackDarkPreview() {
    FinkiTheme(darkTheme = true) {
        Surface(Modifier.fillMaxSize()) {
            FallbackContent(onVoiceMode = {}, onCommand = {})
        }
    }
}
