package com.abzooz.htmlstudio

import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.io.BufferedReader
import java.io.InputStreamReader

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    HtmlStudioHome()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HtmlStudioHome() {
    val context = LocalContext.current
    var pageName by remember { mutableStateOf<String?>(null) }
    var pageHtml by remember { mutableStateOf<String?>(null) }
    var showSource by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val openHtml = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val html = context.contentResolver.openInputStream(uri)?.use { input ->
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
                } ?: error("تعذرت قراءة الملف")
                pageHtml = html
                pageName = uri.lastPathSegment?.substringAfterLast('/') ?: "HTML file"
                showSource = false
                errorMessage = null
            } catch (exception: Exception) {
                errorMessage = exception.localizedMessage ?: "حدث خطأ أثناء فتح الملف"
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("HTML Studio") },
                actions = {
                    if (pageHtml != null) {
                        androidx.compose.material3.IconButton(
                            onClick = { showSource = !showSource }
                        ) {
                            androidx.compose.material3.Icon(
                                imageVector = if (showSource) Icons.Default.Visibility else Icons.Default.Code,
                                contentDescription = if (showSource) "Preview" else "Source"
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (pageHtml == null) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("محرر HTML بصري", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "افتح صفحة HTML محلية لبدء العمل عليها.",
                            modifier = Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = { openHtml.launch(arrayOf("text/html", "application/xhtml+xml", "text/plain")) },
                            modifier = Modifier.padding(top = 20.dp)
                        ) {
                            androidx.compose.material3.Icon(Icons.Default.FolderOpen, contentDescription = null)
                            Text("  فتح ملف HTML")
                        }
                    }
                }
            } else {
                Text(pageName ?: "HTML file", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showSource = false }) { Text("المعاينة") }
                    Button(onClick = { showSource = true }) { Text("الكود") }
                    Button(onClick = { openHtml.launch(arrayOf("text/html", "application/xhtml+xml", "text/plain")) }) {
                        Text("فتح ملف آخر")
                    }
                }
                Card(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (showSource) {
                        androidx.compose.foundation.text.selection.SelectionContainer {
                            Text(
                                text = pageHtml.orEmpty(),
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    } else {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { viewContext ->
                                WebView(viewContext).apply {
                                    webViewClient = WebViewClient()
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.allowFileAccess = false
                                    settings.allowContentAccess = true
                                }
                            },
                            update = { webView ->
                                val html = pageHtml.orEmpty()
                                if (webView.tag != html) {
                                    webView.tag = html
                                    webView.loadDataWithBaseURL(
                                        "https://html-studio.local/",
                                        html,
                                        "text/html",
                                        "UTF-8",
                                        null
                                    )
                                }
                            }
                        )
                    }
                }
            }

            errorMessage?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
