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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.selectivetext.engine.MatchMode
import com.selectivetext.engine.Methods
import com.selectivetext.engine.Phrase
import com.selectivetext.engine.PhraseMatcher
import com.selectivetext.engine.RangeEditor
import java.text.Normalizer

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { MainScreen() } } }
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

@Composable
fun MainScreen() {
    val ctx = LocalContext.current
    val store = remember { PhraseStore(ctx) }
    var phrases by remember { mutableStateOf(store.load()) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Text("✎") }, label = { Text("Processor") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Text("☰") }, label = { Text("Phrases") })
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            if (tab == 0) {
                ProcessorScreen(field, { field = it }, phrases)
            } else {
                PhrasesScreen(phrases) { new -> phrases = new; store.save(new) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MethodButtons(enabled: Boolean, onPick: (String, (String) -> String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        methods.forEach { (name, fn) ->
            OutlinedButton(enabled = enabled, onClick = { onPick(name, fn) }) { Text(name) }
        }
    }
}

@Composable
fun ProcessorScreen(field: TextFieldValue, onField: (TextFieldValue) -> Unit, phrases: List<Phrase>) {
    val ctx = LocalContext.current
    var undo by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("Type or paste text, highlight part of it, then pick a method.") }
    var inspection by remember { mutableStateOf("") }

    val sel = field.selection
    val start = minOf(sel.start, sel.end)
    val end = maxOf(sel.start, sel.end)
    val hasSelection = end > start
    val matches = remember(field.text, phrases) { PhraseMatcher.findMatches(field.text, phrases) }

    fun run(name: String, ranges: List<Pair<Int, Int>>, fn: (String) -> String) {
        try {
            when (val r = RangeEditor.replaceRanges(field.text, ranges, fn)) {
                is RangeEditor.Result.Ok -> {
                    undo = r.original
                    onField(TextFieldValue(r.text, TextRange(0, 0)))
                    message = "Applied: $name"
                }
                is RangeEditor.Result.Error -> message = r.reason
            }
        } catch (e: Exception) {
            message = "$name failed: ${e.message}"
        }
    }

    Column(
        Modifier.fillMaxSize().imePadding().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Text Processor", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = field, onValueChange = onField,
            label = { Text("Your text") }, modifier = Modifier.fillMaxWidth(), minLines = 4,
        )

        Text("A. Selected text", style = MaterialTheme.typography.titleSmall)
        Text(
            if (hasSelection) "Selected: \"${field.text.substring(start, end)}\"" else "Nothing selected",
            style = MaterialTheme.typography.bodyMedium,
        )
        MethodButtons(hasSelection) { name, fn -> run(name, listOf(start to end), fn) }

        Text("B. Registered phrases", style = MaterialTheme.typography.titleSmall)
        Text(
            when {
                hasSelection -> "Manual selection takes priority. Clear your selection to use registered phrases."
                matches.isEmpty() -> "No registered phrases found in this text."
                else -> "Found ${matches.size} match(es): " + matches.take(5).joinToString(", ") { "\"${field.text.substring(it.start, it.end)}\"" }
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        MethodButtons(!hasSelection && matches.isNotEmpty()) { name, fn ->
            run(name, matches.map { it.start to it.end }, fn)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = undo != null, onClick = {
                undo?.let { onField(TextFieldValue(it)); undo = null; message = "Restored original" }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhrasesScreen(phrases: List<Phrase>, onChange: (List<Phrase>) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf(MatchMode.IGNORE_CASE) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var query by rememberSaveable { mutableStateOf("") }

    fun reset() { text = ""; category = ""; mode = MatchMode.IGNORE_CASE; editingId = null }

    fun save() {
        if (text.isBlank()) return
        val id = editingId
        if (id == null) {
            onChange(phrases + Phrase(System.currentTimeMillis(), text, category.trim(), true, mode))
        } else {
            onChange(phrases.map { if (it.id == id) it.copy(text = text, category = category.trim(), mode = mode) else it })
        }
        reset()
    }

    val shown = phrases.filter {
        query.isBlank() || it.text.contains(query, ignoreCase = true) || it.category.contains(query, ignoreCase = true)
    }

    Column(
        Modifier.fillMaxSize().imePadding().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Phrase Manager", style = MaterialTheme.typography.headlineSmall)
        Text(if (editingId == null) "Add a phrase" else "Editing a phrase", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Word, phrase or sentence") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (optional)") }, modifier = Modifier.fillMaxWidth())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MatchMode.values().forEach { m ->
                FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = text.isNotBlank(), onClick = { save() }) { Text(if (editingId == null) "Add" else "Save changes") }
            if (editingId != null) OutlinedButton(onClick = { reset() }) { Text("Cancel") }
        }

        HorizontalDivider()
        Text("${phrases.size} registered phrase(s)", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search phrases") }, modifier = Modifier.fillMaxWidth())

        shown.groupBy { it.category.ifBlank { "Uncategorized" } }.forEach { (cat, items) ->
            Text(cat, style = MaterialTheme.typography.labelLarge)
            items.forEach { p ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.text, style = MaterialTheme.typography.bodyLarge)
                                Text(p.mode.label, style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(checked = p.enabled, onCheckedChange = { on ->
                                onChange(phrases.map { if (it.id == p.id) it.copy(enabled = on) else it })
                            })
                        }
                        Row {
                            TextButton(onClick = {
                                text = p.text; category = p.category; mode = p.mode; editingId = p.id
                            }) { Text("Edit") }
                            TextButton(onClick = {
                                onChange(phrases.filter { it.id != p.id })
                                if (editingId == p.id) reset()
                            }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }
}
