package com.maya.ai.presentation.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.maya.ai.data.datastore.PreferencesManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun ApiKeyCard() {
    val context = LocalContext.current
    val prefs = remember { PreferencesManager(context) }
    val scope = rememberCoroutineScope()
    var key by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }
    val currentKey by prefs.openAIApiKey.collectAsState(initial = null)

    LaunchedEffect(Unit) {
        baseUrl = prefs.openAIBaseUrl.first()
        model = prefs.openAIModel.first()
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("AI API Settings", style = MaterialTheme.typography.titleMedium)
            Text(
                if (currentKey.isNullOrBlank()) "Abhi key set nahi hai" else "Key set hai",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai"
                    model = "gemini-flash-latest"
                    saved = false
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Gemini preset") }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it; saved = false },
                label = { Text("Base URL") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = model,
                onValueChange = { model = it; saved = false },
                label = { Text("Model") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = key,
                onValueChange = { key = it; saved = false },
                label = { Text("API key (khaali = purani rahegi)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    scope.launch {
                        if (key.isNotBlank()) prefs.setOpenAIApiKey(key.trim())
                        prefs.setOpenAIBaseUrl(baseUrl.trim().trimEnd('/'))
                        prefs.setOpenAIModel(model.trim())
                        saved = true
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (saved) "Saved ✓" else "Save") }
        }
    }
}
