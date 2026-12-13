package com.selectivetext

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.selectivetext.engine.Methods
import com.selectivetext.engine.RangeEditor
import java.text.Normalizer

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { ProcessorScreen() } } }
    }
}

private val methods: List<Pair<String, (String) -> String>> = listOf(
    "UPPERCASE" to { s -> s.uppercase() },
    "lowercase" to { s -> s.lowercase() },
    "Collapse spaces" to { s -> Methods.collapseSpaces(s) },
    "NFC" to { s -> Methods.normalize(s, Normalizer.Form.NFC) },
    "NFD" to { s -> Methods.normalize(s, Normalizer.Form.NFD) },
    "NFKC" to { s -> Methods.normalize(s, Normalizer.Form.NFKC) },
    "NFKD" to { s -> Methods.normalize(s, Normalizer.Form.NFKD) },
    "Base64 encode" to { s -> Methods.base64Encode(s) },
    "Base64 decode" to { s -> Methods.base64Decode(s) },
    "Hex encode" to { s -> Methods.hexEncode(s) },
    "Hex decode" to { s -> Methods.hexDecode(s) },
    "URL encode" to { s -> Methods.urlEncode(s) },
    "URL decode" to { s -> Methods.urlDecode(s) },
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProcessorScreen() {
    val ctx = LocalContext.current
    var field by remember { mutableStateOf(TextFieldValue("")) }
    var undo by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("Type or paste text, highlight part of it, then pick a method.") }
    var inspection by remember { mutableStateOf("") }

    val sel = field.selection
    val start = minOf(sel.start, sel.end)
    val end = maxOf(sel.start, sel.end)
    val hasSelection = end > start

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
            .padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Text Processor", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = field, onValueChange = { field = it },
            label = { Text("Your text") }, modifier = Modifier.fillMaxWidth(), minLines = 4,
        )
        Text(
            if (hasSelection) "Selected: \"${field.text.substring(start, end)}\"" else "Nothing selected (nothing will change)",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text("Methods (apply only to the selection):")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            methods.forEach { (name, fn) ->
                OutlinedButton(enabled = hasSelection, onClick = {
                    try {
                        when (val r = RangeEditor.replaceRange(field.text, start, end, fn)) {
                            is RangeEditor.Result.Ok -> {
                                undo = r.original
                                field = TextFieldValue(r.text, TextRange(start, start))
                                message = "Applied: $name"
                            }
                            is RangeEditor.Result.Error -> message = r.reason
                        }
                    } catch (e: Exception) {
                        message = "$name failed: ${e.message}"
                    }
                }) { Text(name) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = undo != null, onClick = {
                undo?.let { field = TextFieldValue(it); undo = null; message = "Restored original" }
            }) { Text("Undo") }
            Button(enabled = field.text.isNotEmpty(), onClick = {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("text", field.text))
                message = "Copied to clipboard"
            }) { Text("Copy all") }
            Button(enabled = hasSelection, onClick = {
                inspection = Methods.inspect(field.text.substring(start, end))
                    .joinToString("\n") { "${it.hex}  ${it.name}  [${it.category}]${if (it.invisible) "  (invisible)" else ""}" }
            }) { Text("Inspect") }
        }
        Text(message, style = MaterialTheme.typography.bodySmall)
        if (inspection.isNotEmpty()) Text(inspection, style = MaterialTheme.typography.bodySmall)
    }
}
