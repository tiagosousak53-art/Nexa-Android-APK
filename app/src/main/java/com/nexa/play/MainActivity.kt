package com.nexa.play

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import org.json.JSONArray

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var playerContainer: FrameLayout
    private lateinit var playerView: PlayerView
    private lateinit var btnCanais: Button
    private lateinit var painelCanais: LinearLayout
    private lateinit var listaCanaisView: ListView

    private var exoPlayer: ExoPlayer? = null
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var modoHorizontal = false

    private val nomesCanais = mutableListOf<String>()
    private val urlsCanais = mutableListOf<String>()
    private lateinit var canaisAdapter: ArrayAdapter<String>

    private val siteUrl = listOf("https://", "tiagosousak53-art.", "github.io", "/Nexa-player/").joinToString("")

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val root = FrameLayout(this)

        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            settings.mediaPlaybackRequiresUserGesture = false

            addJavascriptInterface(NexaBridge(), "NexaAndroid")

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    evaluateJavascript(
                        "if(typeof play==='function'&&!play._nexaHook){const p=play;play=function(u,t,l){if(window.NexaAndroid){return window.NexaAndroid.abrirExoPlayer(String(u),String(t||'NEXA'),String(l||''))}return p.apply(this,arguments)};play._nexaHook=true;}",
                        null
                    )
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
                    val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                    }
                    startActivityForResult(Intent.createChooser(intent, "Selecionar Lista M3U"), 1001)
                    return true
                }
            }
        }
        playerContainer = FrameLayout(this).apply {
            visibility = View.GONE
            setBackgroundColor(Color.BLACK)
        }

        playerView = PlayerView(this).apply {
            setBackgroundColor(Color.BLACK)
            setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS)
        }
        playerContainer.addView(playerView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))

        val barraTopo = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            setPadding(24, 36, 24, 16)
        }

        fun criarBotao(texto: String): Button {
            return Button(this).apply {
                text = texto
                setTextColor(Color.WHITE)
                textSize = 13f
                isAllCaps = false
                setPadding(28, 12, 28, 12)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#80141414"))
                    cornerRadius = 40f
                    setStroke(2, Color.parseColor("#44FFFFFF"))
                }
            }
        }

        btnCanais = criarBotao("☰ Canais").apply {
            visibility = View.GONE
            setOnClickListener {
                painelCanais.visibility = if (painelCanais.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }
        }

        val btnGirar = criarBotao("↻ Girar").apply {
            setOnClickListener { alternarOrientacao() }
        }

        val btnFechar = criarBotao("✕").apply {
            setOnClickListener { fecharPlayer() }
        }

        val espaco = ViewGroup.MarginLayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = 16 }

        barraTopo.addView(btnCanais, espaco)
        barraTopo.addView(btnGirar, espaco)
        barraTopo.addView(btnFechar)

        playerContainer.addView(barraTopo, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP
        ))

        painelCanais = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setBackgroundColor(Color.parseColor("#8C141414"))
            setPadding(24, 48, 24, 24)
        }

        val topoPainel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 0, 12, 20)
        }

        val tituloPainel = TextView(this).apply {
            text = "Canais ao Vivo"
            setTextColor(Color.WHITE)
            textSize = 18f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val btnFecharPainel = criarBotao("✕").apply {
            setOnClickListener { painelCanais.visibility = View.GONE }
        }

        topoPainel.addView(tituloPainel)
        topoPainel.addView(btnFecharPainel)
        painelCanais.addView(topoPainel)

        canaisAdapter = object : ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, nomesCanais) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getView(position, convertView, parent) as TextView
                view.setTextColor(Color.WHITE)
                view.textSize = 15f
                view.setPadding(16, 24, 16, 24)
                return view
            }
        }

        listaCanaisView = ListView(this).apply {
            adapter = canaisAdapter
            setOnItemClickListener { _, _, position, _ ->
                val novaUrl = urlsCanais.getOrNull(position) ?: return@setOnItemClickListener
                painelCanais.visibility = View.GONE
                iniciarVideoNativo(novaUrl)
            }
        }
        painelCanais.addView(listaCanaisView)

        val larguraPainel = (resources.displayMetrics.widthPixels * 0.72).toInt().coerceAtMost(720)
        playerContainer.addView(painelCanais, FrameLayout.LayoutParams(
            larguraPainel,
            ViewGroup.LayoutParams.MATCH_PARENT,
            Gravity.START
        ))

        playerView.setControllerVisibilityListener(PlayerView.ControllerVisibilityListener { vis ->
            barraTopo.visibility = vis
            if (vis != View.VISIBLE) painelCanais.visibility = View.GONE
        })

        root.addView(webView)
        root.addView(playerContainer)
        setContentView(root)

        webView.loadUrl(siteUrl)
    }
    private fun alternarOrientacao() {
        modoHorizontal = !modoHorizontal
        requestedOrientation = if (modoHorizontal) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    private fun controlarTelaCheiaSistema(ativar: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (ativar) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    inner class NexaBridge {
        @JavascriptInterface
        fun abrirExoPlayer(url: String, titulo: String, poster: String) {
            runOnUiThread {
                btnCanais.visibility = if (nomesCanais.isNotEmpty()) View.VISIBLE else View.GONE
                iniciarVideoNativo(url)
            }
        }

        @JavascriptInterface
        fun definirCanaisAoVivo(jsonCanais: String) {
            runOnUiThread {
                try {
                    val arr = JSONArray(jsonCanais)
                    nomesCanais.clear()
                    urlsCanais.clear()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        nomesCanais.add(obj.optString("n", "Canal " + (i + 1)))
                        urlsCanais.add(obj.optString("u", ""))
                    }
                    canaisAdapter.notifyDataSetChanged()
                    btnCanais.visibility = if (nomesCanais.isNotEmpty()) View.VISIBLE else View.GONE
                } catch (_: Exception) {}
            }
        }
    }

    private fun iniciarVideoNativo(url: String) {
        exoPlayer?.release()
        playerContainer.visibility = View.VISIBLE
        controlarTelaCheiaSistema(true)
        exoPlayer = ExoPlayer.Builder(this).build().also { player ->
            playerView.player = player
            val mediaItem = MediaItem.fromUri(url)
            player.setMediaItem(mediaItem)
            player.prepare()
            player.playWhenReady = true
        }
    }

    private fun fecharPlayer() {
        exoPlayer?.release()
        exoPlayer = null
        playerView.player = null
        painelCanais.visibility = View.GONE
        playerContainer.visibility = View.GONE
        controlarTelaCheiaSistema(false)
        if (modoHorizontal) {
            modoHorizontal = false
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001) {
            val results = if (resultCode == Activity.RESULT_OK && data?.data != null) {
                arrayOf(data.data!!)
            } else null
            filePathCallback?.onReceiveValue(results)
            filePathCallback = null
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (painelCanais.visibility == View.VISIBLE) {
            painelCanais.visibility = View.GONE
        } else if (playerContainer.visibility == View.VISIBLE) {
            fecharPlayer()
        } else if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onPause() {
        super.onPause()
        exoPlayer?.pause()
    }

    override fun onDestroy() {
        fecharPlayer()
        super.onDestroy()
    }
}
