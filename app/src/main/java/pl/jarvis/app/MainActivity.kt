package pl.jarvis.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private val baseUrl = "http://100.72.131.88:8766/jarvis_baza.html"
    private val liveUrl = "http://100.72.131.88:8766"

    private val speechLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == RESULT_OK) {
            val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val text = matches?.firstOrNull() ?: return@registerForActivityResult
            val escaped = text.replace("\\", "\\\\").replace("'", "\\'")
            val js = """
                (function(){
                  var el = document.querySelector('textarea, input[type="text"]');
                  if (el) { el.value = '$escaped'; el.dispatchEvent(new Event('input', {bubbles:true})); }
                })();
            """.trimIndent()
            webView.evaluateJavascript(js, null)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 101)
        }

        webView = findViewById(R.id.jarvisWebView)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        }
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread { request.grant(request.resources) }
            }
        }
        webView.loadUrl(baseUrl)

        findViewById<Button>(R.id.btnListen).setOnClickListener {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("pl", "PL"))
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Mow do Jarvisa...")
            }
            speechLauncher.launch(intent)
        }

        findViewById<Button>(R.id.btnLive).setOnClickListener {
            val next = if (webView.url?.startsWith(liveUrl) == true && webView.url != baseUrl) baseUrl else liveUrl
            webView.loadUrl(next)
        }

        findViewById<Button>(R.id.btnReload).setOnClickListener {
            webView.reload()
        }
    }
}