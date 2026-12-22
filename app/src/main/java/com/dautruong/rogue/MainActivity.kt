package com.dautruong.rogue

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.dautruong.rogue.ui.theme.PocketRogueTheme

class AndroidFileBridge(
    private val onSaveRequested: (fileName: String, mimeType: String, bytes: ByteArray) -> Unit
) {
    @JavascriptInterface
    fun saveBase64File(fileName: String, mimeType: String, base64Data: String) {
        val safeName = fileName.trim().ifEmpty { "pocketrogue-backup.json" }
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val safeMime = mimeType.trim().ifEmpty { "application/octet-stream" }
        val payload = base64Data.substringAfter(',', base64Data)
        runCatching { Base64.decode(payload, Base64.DEFAULT) }
            .onSuccess { bytes -> onSaveRequested(safeName, safeMime, bytes) }
    }
}

class MainActivity : ComponentActivity() {

    private var webView: WebView? = null
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var pendingSaveBytes: ByteArray? = null
    private var isPageLoaded by mutableStateOf(false)

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = filePathCallback ?: return@registerForActivityResult
        filePathCallback = null
        val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        callback.onReceiveValue(uris)
    }

    private val saveDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val bytes = pendingSaveBytes
        pendingSaveBytes = null
        if (uri == null || bytes == null) return@registerForActivityResult
        val saved = runCatching {
            contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(bytes)
                stream.flush()
            } ?: error("Output stream unavailable")
        }.isSuccess
        val messageRes = if (saved) R.string.export_saved else R.string.export_failed
        Toast.makeText(this, getString(messageRes), Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()

        val instance = createConfiguredWebView()
        webView = instance

        setContent {
            PocketRogueTheme {
                BackHandler {
                    // Preserve original game behavior: move task to background to prevent accidental loss
                    moveTaskToBack(true)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .testTag("game_root_container")
                ) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("game_webview"),
                        factory = {
                            (instance.parent as? ViewGroup)?.removeView(instance)
                            instance
                        }
                    )

                    AnimatedVisibility(
                        visible = !isPageLoaded,
                        exit = fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .testTag("loading_overlay"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_pocket_rogue_fg_1797898819569),
                                contentDescription = stringResource(R.string.app_logo_description),
                                modifier = Modifier
                                    .size(112.dp)
                                    .clip(RoundedCornerShape(24.dp))
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.loading_game),
                                color = MaterialTheme.colorScheme.onBackground,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(): WebView {
        return WebView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.parseColor("#0F172A"))
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowFileAccess = true
                allowContentAccess = true
                mediaPlaybackRequiresUserGesture = false
                loadWithOverviewMode = true
                useWideViewPort = true
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            }

            addJavascriptInterface(
                AndroidFileBridge { fileName, mimeType, bytes ->
                    runOnUiThread {
                        pendingSaveBytes = bytes
                        runCatching {
                            saveDocumentLauncher.launch(fileName)
                        }.onFailure {
                            pendingSaveBytes = null
                            Toast.makeText(
                                this@MainActivity,
                                getString(R.string.export_failed),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                "AndroidBridge"
            )

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    injectBlobDownloadBridge(view)
                    isPageLoaded = true
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    this@MainActivity.filePathCallback?.onReceiveValue(null)
                    this@MainActivity.filePathCallback = filePathCallback
                    val intent: Intent = fileChooserParams?.createIntent() ?: run {
                        this@MainActivity.filePathCallback = null
                        return false
                    }
                    return runCatching {
                        fileChooserLauncher.launch(intent)
                        true
                    }.getOrElse {
                        this@MainActivity.filePathCallback = null
                        false
                    }
                }

                override fun onJsAlert(
                    view: WebView?,
                    url: String?,
                    message: String?,
                    result: JsResult?
                ): Boolean {
                    AlertDialog.Builder(this@MainActivity)
                        .setMessage(message.orEmpty())
                        .setPositiveButton(R.string.dialog_ok) { _, _ -> result?.confirm() }
                        .setOnCancelListener { result?.cancel() }
                        .show()
                    return true
                }

                override fun onJsConfirm(
                    view: WebView?,
                    url: String?,
                    message: String?,
                    result: JsResult?
                ): Boolean {
                    AlertDialog.Builder(this@MainActivity)
                        .setMessage(message.orEmpty())
                        .setPositiveButton(R.string.dialog_ok) { _, _ -> result?.confirm() }
                        .setNegativeButton(R.string.dialog_cancel) { _, _ -> result?.cancel() }
                        .setOnCancelListener { result?.cancel() }
                        .show()
                    return true
                }

                override fun onJsPrompt(
                    view: WebView?,
                    url: String?,
                    message: String?,
                    defaultValue: String?,
                    result: JsPromptResult?
                ): Boolean {
                    val input = EditText(this@MainActivity).apply {
                        setText(defaultValue.orEmpty())
                    }
                    AlertDialog.Builder(this@MainActivity)
                        .setMessage(message.orEmpty())
                        .setView(input)
                        .setPositiveButton(R.string.dialog_ok) { _, _ ->
                            result?.confirm(input.text?.toString().orEmpty())
                        }
                        .setNegativeButton(R.string.dialog_cancel) { _, _ -> result?.cancel() }
                        .setOnCancelListener { result?.cancel() }
                        .show()
                    return true
                }
            }

            loadUrl("file:///android_asset/index.html")
        }
    }

    private fun injectBlobDownloadBridge(view: WebView?) {
        val script = """
            (function() {
              if (window.__androidBlobBridgeInstalled || !window.AndroidBridge) return;
              window.__androidBlobBridgeInstalled = true;
              const blobMap = new Map();
              const origCreate = URL.createObjectURL.bind(URL);
              URL.createObjectURL = function(obj) {
                const url = origCreate(obj);
                if (obj instanceof Blob) blobMap.set(url, obj);
                return url;
              };
              const origClick = HTMLAnchorElement.prototype.click;
              HTMLAnchorElement.prototype.click = function() {
                if (this.hasAttribute('download') && this.href && blobMap.has(this.href)) {
                  const blob = blobMap.get(this.href);
                  const fileName = this.getAttribute('download') || 'pocketrogue-backup.json';
                  const reader = new FileReader();
                  reader.onloadend = function() {
                    if (typeof reader.result === 'string') {
                      window.AndroidBridge.saveBase64File(fileName, blob.type || 'application/octet-stream', reader.result);
                    }
                  };
                  reader.readAsDataURL(blob);
                  return;
                }
                return origClick.apply(this, arguments);
              };
            })();
        """.trimIndent()
        view?.evaluateJavascript(script, null)
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onPause() {
        super.onPause()
        webView?.onPause()
    }

    override fun onResume() {
        super.onResume()
        webView?.onResume()
        hideSystemBars()
    }

    override fun onDestroy() {
        webView?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.destroy()
        }
        webView = null
        super.onDestroy()
    }
}
