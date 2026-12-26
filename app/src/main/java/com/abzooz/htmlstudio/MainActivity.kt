package com.abzooz.htmlstudio

import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import java.io.BufferedReader
import java.io.InputStreamReader
import org.json.JSONObject
import org.json.JSONTokener

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { HtmlStudioHome() } } }
    }
}

private data class SelectedElement(
    val tag: String, val text: String, val color: String, val backgroundColor: String,
    val fontSize: String, val borderRadius: String, val padding: String, val imageSource: String
)

private class HtmlStudioBridge(private val onSelected: (SelectedElement) -> Unit) {
    @JavascriptInterface
    fun onElementSelected(json: String) {
        try {
            val item = JSONObject(json)
            onSelected(SelectedElement(
                item.optString("tag"), item.optString("text"), item.optString("color"),
                item.optString("backgroundColor"), item.optString("fontSize"),
                item.optString("borderRadius"), item.optString("padding"), item.optString("src")
            ))
        } catch (_: Exception) { }
    }
}

@Composable
private fun HtmlStudioHome() {
    val context = LocalContext.current
    var pageName by remember { mutableStateOf<String?>(null) }
    var pageHtml by remember { mutableStateOf<String?>(null) }
    var showSource by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedElement by remember { mutableStateOf<SelectedElement?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editorTab by remember { mutableStateOf("ألوان") }
    var colorTarget by remember { mutableStateOf("النص") }
    var colorValue by remember { mutableStateOf("#222222") }
    var backgroundValue by remember { mutableStateOf("#FFFFFF") }
    var hue by remember { mutableFloatStateOf(265f) }
    var fontSizeValue by remember { mutableFloatStateOf(23f) }
    var radiusValue by remember { mutableFloatStateOf(12f) }
    var paddingValue by remember { mutableFloatStateOf(10f) }
    var imageSourceValue by remember { mutableStateOf("") }
    var activeWebView by remember { mutableStateOf<WebView?>(null) }
    var exportToSave by remember { mutableStateOf("") }

    val saveHtml = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/html")) { uri: Uri? ->
        if (uri != null) try {
            context.contentResolver.openOutputStream(uri)?.use { it.write(exportToSave.toByteArray(Charsets.UTF_8)) }
                ?: error("تعذّر إنشاء الملف")
            errorMessage = "تم حفظ نسخة HTML"
        } catch (exception: Exception) { errorMessage = exception.localizedMessage ?: "فشل حفظ الملف" }
    }

    fun refreshHtml(onReady: (String) -> Unit) {
        val webView = activeWebView
        if (webView == null || showSource) { onReady(pageHtml.orEmpty()); return }
        webView.evaluateJavascript("window.HtmlStudioEditor ? window.HtmlStudioEditor.exportHtml() : document.documentElement.outerHTML") { encoded ->
            try { onReady(JSONTokener(encoded).nextValue() as? String ?: pageHtml.orEmpty()) }
            catch (_: Exception) { onReady(pageHtml.orEmpty()) }
        }
    }

    val openHtml = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) try {
            val html = context.contentResolver.openInputStream(uri)?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            } ?: error("تعذرت قراءة الملف")
            pageHtml = html
            pageName = uri.lastPathSegment?.substringAfterLast('/') ?: "HTML file"
            showSource = false
            showEditor = false
            selectedElement = null
            errorMessage = null
        } catch (exception: Exception) { errorMessage = exception.localizedMessage ?: "حدث خطأ أثناء فتح الملف" }
    }

    fun applyStyle(values: JSONObject) {
        activeWebView?.evaluateJavascript("window.HtmlStudioEditor && window.HtmlStudioEditor.apply($values);", null)
    }
    fun chooseColor(value: String) {
        if (colorTarget == "النص") {
            colorValue = value
            applyStyle(JSONObject().put("color", value))
        } else {
            backgroundValue = value
            applyStyle(JSONObject().put("backgroundColor", value))
        }
    }

    BackHandler(enabled = showEditor || showSource) {
        if (showEditor) showEditor = false else showSource = false
    }

    Scaffold { scaffoldPadding ->
        Box(Modifier.fillMaxSize().padding(scaffoldPadding)) {
            if (pageHtml == null) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("HTML Studio", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text("افتح صفحة HTML محلية وابدأ تعديلها بصريًا.", Modifier.padding(top = 10.dp))
                    Button(onClick = { openHtml.launch(arrayOf("text/html", "application/xhtml+xml", "text/plain")) }, Modifier.padding(top = 22.dp)) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null)
                        Text("  فتح ملف HTML")
                    }
                }
            } else {
                if (showSource) {
                    androidx.compose.foundation.text.selection.SelectionContainer {
                        Text(pageHtml.orEmpty(), Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).padding(14.dp), fontSize = 12.sp)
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
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                addJavascriptInterface(HtmlStudioBridge { item ->
                                    post {
                                        selectedElement = item
                                        colorValue = item.color
                                        backgroundValue = item.backgroundColor
                                        fontSizeValue = item.fontSize.removeSuffix("px").toFloatOrNull() ?: 16f
                                        radiusValue = item.borderRadius.substringBefore("px").toFloatOrNull() ?: 0f
                                        paddingValue = item.padding.substringBefore("px").toFloatOrNull() ?: 0f
                                        imageSourceValue = item.imageSource
                                        showEditor = true
                                    }
                                }, "AndroidHtmlStudio")
                            }
                        },
                        update = { webView ->
                            val html = pageHtml.orEmpty()
                            if (webView.tag != html) {
                                webView.tag = html
                                webView.loadDataWithBaseURL("https://html-studio.local/", html, "text/html", "UTF-8", null)
                            }
                        }
                    )
                }

                Row(
                    Modifier.align(Alignment.TopCenter).fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(pageName ?: "HTML", Modifier.weight(1f), maxLines = 1, fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = {
                        if (showSource) showSource = false
                        else refreshHtml { html -> pageHtml = html; showSource = true }
                    }) { Icon(if (showSource) Icons.Default.Visibility else Icons.Default.Code, contentDescription = "الكود والمعاينة") }
                }

                Row(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(onClick = { openHtml.launch(arrayOf("text/html", "application/xhtml+xml", "text/plain")) }, Modifier.weight(1f)) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null); Text(" فتح")
                    }
                    FilledTonalButton(onClick = {
                        refreshHtml { html ->
                            exportToSave = html
                            saveHtml.launch((pageName ?: "page.html").substringBeforeLast('.') + "-edited.html")
                        }
                    }, Modifier.weight(1f)) {
                        Icon(Icons.Default.Save, contentDescription = null); Text(" حفظ نسخة")
                    }
                }
            }
            errorMessage?.let { message ->
                Card(Modifier.align(Alignment.Center).padding(18.dp)) {
                    Text(message, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showEditor && selectedElement != null) {
        Dialog(onDismissRequest = { showEditor = false }) {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 8.dp) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("تعديل العنصر", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text(selectedElement?.let { "<" + it.tag + ">  " + it.text.take(34) } ?: "", fontSize = 12.sp, maxLines = 1)
                        }
                        IconButton(onClick = { showEditor = false }) {
                            Icon(Icons.Default.Check, contentDescription = "اعتماد التعديلات", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ألوان", "أشكال", "تأثيرات", "الحجم").forEach { tab ->
                            if (editorTab == tab) Button(onClick = { editorTab = tab }) { Text(tab) }
                            else OutlinedButton(onClick = { editorTab = tab }) { Text(tab) }
                        }
                    }
                    when (editorTab) {
                        "ألوان" -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (colorTarget == "النص") Button(onClick = { colorTarget = "النص" }, Modifier.weight(1f)) { Text("لون النص") }
                                else OutlinedButton(onClick = { colorTarget = "النص" }, Modifier.weight(1f)) { Text("لون النص") }
                                if (colorTarget == "الخلفية") Button(onClick = { colorTarget = "الخلفية" }, Modifier.weight(1f)) { Text("الخلفية") }
                                else OutlinedButton(onClick = { colorTarget = "الخلفية" }, Modifier.weight(1f)) { Text("الخلفية") }
                            }
                            val presets = listOf("#FFFFFF", "#000000", "#F44336", "#FF9800", "#FFEB3B", "#4CAF50", "#00BCD4", "#2196F3", "#3F51B5", "#9C27B0", "#E91E63", "#9E9E9E")
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                presets.chunked(6).forEach { colors ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        colors.forEach { value ->
                                            val swatch = runCatching { Color(AndroidColor.parseColor(value)) }.getOrDefault(Color.Gray)
                                            IconButton(onClick = { chooseColor(value) }, Modifier.size(40.dp)) {
                                                Surface(Modifier.size(30.dp), shape = CircleShape, color = swatch, border = BorderStroke(1.dp, Color.Gray)) {}
                                            }
                                        }
                                    }
                                }
                            }
                            Text("اختيار درجة اللون")
                            Slider(value = hue, onValueChange = { h ->
                                hue = h
                                val hex = String.format("#%06X", 0xFFFFFF and AndroidColor.HSVToColor(floatArrayOf(h, 0.88f, 0.95f)))
                                chooseColor(hex)
                            }, valueRange = 0f..360f)
                            TextField(
                                value = if (colorTarget == "النص") colorValue else backgroundValue,
                                onValueChange = { value ->
                                    if (value.matches(Regex("#[0-9a-fA-F]{6}"))) chooseColor(value)
                                    else if (colorTarget == "النص") colorValue = value else backgroundValue = value
                                },
                                label = { Text("رمز اللون HEX") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                            )
                        }
                        "أشكال" -> {
                            Text("اختر شكل العنصر وسيظهر مباشرة في المعاينة")
                            listOf("rounded" to "مستدير", "pill" to "كبسولة", "soft" to "ناعم", "square" to "مربع", "circle" to "دائري").forEach { (key, label) ->
                                OutlinedButton(onClick = { activeWebView?.evaluateJavascript("window.HtmlStudioEditor && window.HtmlStudioEditor.applyShape('$key');", null) }, Modifier.fillMaxWidth()) { Text(label) }
                            }
                        }
                        "تأثيرات" -> {
                            Text("أنماط بصرية مباشرة")
                            listOf("none" to "بدون تأثير", "glow" to "متوهج", "neon" to "نيون مضيء", "shadow" to "ظل", "gradient" to "تدرج لوني", "glass" to "زجاجي", "outline" to "إطار خارجي").forEach { (key, label) ->
                                OutlinedButton(onClick = { activeWebView?.evaluateJavascript("window.HtmlStudioEditor && window.HtmlStudioEditor.applyEffect('$key');", null) }, Modifier.fillMaxWidth()) { Text(label) }
                            }
                        }
                        else -> {
                            Text("حجم النص: ${fontSizeValue.toInt()} px")
                            Slider(value = fontSizeValue, onValueChange = {
                                fontSizeValue = it; applyStyle(JSONObject().put("fontSize", "${it.toInt()}px"))
                            }, valueRange = 8f..64f)
                            Text("استدارة الزوايا: ${radiusValue.toInt()} px")
                            Slider(value = radiusValue, onValueChange = {
                                radiusValue = it; applyStyle(JSONObject().put("borderRadius", "${it.toInt()}px"))
                            }, valueRange = 0f..50f)
                            Text("المسافة الداخلية: ${paddingValue.toInt()} px")
                            Slider(value = paddingValue, onValueChange = {
                                paddingValue = it; applyStyle(JSONObject().put("padding", "${it.toInt()}px"))
                            }, valueRange = 0f..40f)
                            if (selectedElement?.tag == "img") {
                                TextField(value = imageSourceValue, onValueChange = { imageSourceValue = it }, label = { Text("مصدر الصورة") }, modifier = Modifier.fillMaxWidth())
                                OutlinedButton(onClick = {
                                    activeWebView?.evaluateJavascript("window.HtmlStudioEditor && window.HtmlStudioEditor.setImageSource(${JSONObject.quote(imageSourceValue)});", null)
                                }, Modifier.fillMaxWidth()) { Text("تحديث الصورة") }
                            }
                        }
                    }
                    Text("التغييرات تظهر فورًا على الصفحة. اضغط ✓ لاعتمادها.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
