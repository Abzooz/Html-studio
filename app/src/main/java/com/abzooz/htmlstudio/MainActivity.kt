package com.abzooz.htmlstudio

import android.net.Uri
import android.os.Bundle
import android.webkit.JavascriptInterface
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
import androidx.compose.material3.TextField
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
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) { HtmlStudioHome() }
            }
        }
    }
}

private data class SelectedElement(
    val tag: String,
    val text: String,
    val color: String,
    val backgroundColor: String,
    val fontSize: String
)

private class HtmlStudioBridge(private val onSelected: (SelectedElement) -> Unit) {
    @JavascriptInterface
    fun onElementSelected(json: String) {
        try {
            val item = JSONObject(json)
            onSelected(SelectedElement(
                item.optString("tag"),
                item.optString("text"),
                item.optString("color"),
                item.optString("backgroundColor"),
                item.optString("fontSize")
            ))
        } catch (_: Exception) { }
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
    var selectedElement by remember { mutableStateOf<SelectedElement?>(null) }
    var colorValue by remember { mutableStateOf("#7c3aed") }
    var fontSizeValue by remember { mutableStateOf("16") }
    var activeWebView by remember { mutableStateOf<WebView?>(null) }

    val openHtml = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val html = context.contentResolver.openInputStream(uri)?.use { input ->
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
                } ?: error("تعذرت قراءة الملف")
                pageHtml = html
                pageName = uri.lastPathSegment?.substringAfterLast('/') ?: "HTML file"
                showSource = false
                selectedElement = null
                errorMessage = null
            } catch (exception: Exception) {
                errorMessage = exception.localizedMessage ?: "حدث خطأ أثناء فتح الملف"
            }
        }
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("HTML Studio") }, actions = {
            if (pageHtml != null) {
                androidx.compose.material3.IconButton(onClick = { showSource = !showSource }) {
                    androidx.compose.material3.Icon(
                        imageVector = if (showSource) Icons.Default.Visibility else Icons.Default.Code,
                        contentDescription = if (showSource) "Preview" else "Source"
                    )
                }
            }
        })
    }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (pageHtml == null) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("محرر HTML بصري", style = MaterialTheme.typography.headlineSmall)
                        Text("افتح صفحة HTML محلية لبدء العمل عليها.", modifier = Modifier.padding(top = 8.dp))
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
                if (!showSource) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                selectedElement?.let { "العنصر المحدد: <${it.tag}>" }
                                    ?: "اضغط على أي عنصر داخل الصفحة لتحديده",
                                style = MaterialTheme.typography.titleSmall
                            )
                            selectedElement?.let { item ->
                                if (item.text.isNotBlank()) Text(item.text, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextField(colorValue, { colorValue = it }, label = { Text("لون النص") }, modifier = Modifier.weight(1f), singleLine = true)
                                    TextField(fontSizeValue, { fontSizeValue = it }, label = { Text("الحجم px") }, modifier = Modifier.weight(1f), singleLine = true)
                                }
                                Button(onClick = {
                                    val safeColor = JSONObject.quote(colorValue)
                                    val safeSize = fontSizeValue.filter { it.isDigit() || it == '.' }
                                    activeWebView?.evaluateJavascript(
                                        "if(window.__htmlStudioSelected){window.__htmlStudioSelected.style.color=$safeColor;window.__htmlStudioSelected.style.fontSize=${JSONObject.quote(safeSize + "px")};}",
                                        null
                                    )
                                }) { Text("تطبيق التعديلات") }
                            }
                        }
                    }
                }
                Card(Modifier.weight(1f).fillMaxWidth()) {
                    if (showSource) {
                        androidx.compose.foundation.text.selection.SelectionContainer {
                            Text(pageHtml.orEmpty(), Modifier.fillMaxSize().padding(12.dp), style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { viewContext ->
                                WebView(viewContext).apply {
                                    activeWebView = this
                                    webViewClient = object : WebViewClient() {
                                        override fun onPageFinished(view: WebView, url: String) {
                                            super.onPageFinished(view, url)
                                            val script = viewContext.assets.open("editor.js").bufferedReader().use { it.readText() }
                                            view.evaluateJavascript(script, null)
                                        }
                                    }
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.allowFileAccess = false
                                    settings.allowContentAccess = true
                                    addJavascriptInterface(HtmlStudioBridge { item ->
                                        post {
                                            selectedElement = item
                                            colorValue = item.color
                                            fontSizeValue = item.fontSize.removeSuffix("px")
                                        }
                                    }, "AndroidHtmlStudio")
                                }
                            },
                            update = { webView ->
                                val html = pageHtml.orEmpty()
                                if (webView.tag != html) {
                                    webView.tag = html
                                    selectedElement = null
                                    webView.loadDataWithBaseURL("https://html-studio.local/", html, "text/html", "UTF-8", null)
                                }
                            }
                        )
                    }
                }
            }
            errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}
