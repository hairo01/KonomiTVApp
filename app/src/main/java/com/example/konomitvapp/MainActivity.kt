package com.example.konomitvapp

import android.content.Intent
import android.content.SharedPreferences
import android.net.http.SslError
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.widget.FrameLayout
import android.widget.ImageView
import android.webkit.SslErrorHandler
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.preference.PreferenceManager
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import android.widget.PopupMenu
import android.view.MenuInflater

class MainActivity : AppCompatActivity() {

    // Webページ表示用の WebView
    private lateinit var webView: WebView

    // 設定やURL保存用の SharedPreferences
    private lateinit var prefs: SharedPreferences

    // デフォルトの接続先URL（設定未保存時に使用）
    private val defaultUrl = "https://192-168-0-20.local.konomi.tv:7000"

    // 仮想カーソル表示用の ImageView
    private lateinit var cursorView: ImageView

    // カーソルの現在座標（初期値は画面中央付近）
    private var cursorX = 500f
    private var cursorY = 500f

    // カーソルの移動速度（1回のキー押下で動く距離）
    private var cursorSpeed = 20f

    // hover処理用のハンドラーと実行タスク
    private val hoverHandler = Handler(Looper.getMainLooper())
    private var hoverRunnable: Runnable? = null

    // カーソル非表示用のハンドラーと実行タスク
    private val cursorVisibilityHandler = Handler(Looper.getMainLooper())
    private var hideCursorRunnable: Runnable? = null

    // 入力モードの状態（true = カーソル操作モード, false = WebView直接操作モード）
    private var isCursorMode = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 設定保存領域の初期化
        prefs = PreferenceManager.getDefaultSharedPreferences(this)

        // WebView初期化
        webView = WebView(this).apply {
            settings.javaScriptEnabled = true  // JavaScript有効化
            settings.domStorageEnabled = true  // DOMストレージ有効化

            // ユーザーエージェントをPCブラウザ風に変更
            settings.userAgentString =
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/115 Safari/537.36"
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true

            settings.setSupportZoom(true)
            settings.builtInZoomControls = true
            isHapticFeedbackEnabled = false
            isFocusable = true
            isFocusableInTouchMode = true

            // SSLエラー時は接続拒否（セキュリティ保護）
            webViewClient = object : WebViewClient() {
                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?
                ) {
                    handler?.cancel()
                }
            }
        }

        // 設定からURL読み込み（未保存ならデフォルトURL）
        val savedUrl = prefs.getString("webview_url", defaultUrl)
        webView.loadUrl(savedUrl!!)

        // 仮想カーソルの生成（48x48のVectorDrawable）
        cursorView = ImageView(this).apply {
            setImageResource(R.drawable.cursor_circle)
            layoutParams = FrameLayout.LayoutParams(64, 64)
            x = cursorX
            y = cursorY
        }

        // WebViewとカーソルを重ねて配置
        val rootLayout = FrameLayout(this).apply {
            addView(webView)
            addView(cursorView)
        }

        // 画面に表示
        setContentView(rootLayout)
    }

    // メニュー作成時の処理（res/menu/main_menu.xmlを読み込み）
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    // メニューアイテムが選択されたときの処理
    override fun onOptionsItemSelected(item: MenuItem): Boolean {

        return when (item.itemId) {
            // URL設定画面
            R.id.menu_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            // カーソル速度設定画面
            R.id.menu_cursor_speed -> {
                startActivity(Intent(this, CursorSpeedActivity::class.java))
                true
            }
            // 更新
            R.id.menu_refresh -> {
                // 更新メニューを押したときだけ反映
                applySettings()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    // 更新メニュー
    private fun applySettings() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)

        cursorSpeed = prefs.getFloat("cursor_speed", 20f)

        val urlKeys = listOf(
            "webview_url_1",
            "webview_url_2",
            "webview_url_3",
            "webview_url_4",
            "webview_url_5"
        )
        val selectedIndex = prefs.getInt("selected_url_index", 0).coerceIn(0, urlKeys.size - 1)
        val selectedKey = urlKeys[selectedIndex]
        val savedUrl = prefs.getString(selectedKey, defaultUrl)

        if (!savedUrl.isNullOrEmpty()) {
            webView.loadUrl(savedUrl)
        } else {
            webView.loadUrl(defaultUrl)
        }
    }


    // アクティビティ再表示時の処理
    override fun onResume() {
        super.onResume()
        cursorSpeed = prefs.getFloat("cursor_speed", 20f)
    }

    // リモコンやキーボード入力の処理（カーソル移動・スクロール・クリックなど）
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {

        // 切り替えキーはモードに関係なく処理
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    toggleInputMode()
                    return true
                }
                KeyEvent.KEYCODE_R -> {
                    Toast.makeText(this, "Rキーが押されました", Toast.LENGTH_SHORT).show()
                    toggleInputMode()
                    return true
                }
            }
        }

        // WebView直接操作モードならそのまま渡す
        if (!isCursorMode) {
            return super.dispatchKeyEvent(event)
        }

        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                // カーソル移動
                KeyEvent.KEYCODE_DPAD_LEFT -> cursorX = (cursorX - cursorSpeed).coerceAtLeast(0f)
                KeyEvent.KEYCODE_DPAD_RIGHT -> cursorX = (cursorX + cursorSpeed).coerceAtMost(webView.width.toFloat())
                KeyEvent.KEYCODE_DPAD_UP -> cursorY = (cursorY - cursorSpeed).coerceAtLeast(0f)
                KeyEvent.KEYCODE_DPAD_DOWN -> cursorY = (cursorY + cursorSpeed).coerceAtMost(webView.height.toFloat())

                // 決定ボタンでクリック
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    performClickOnWebView()
                    return true
                }

                // スクロール操作（メディアボタン）
                KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                    webView.scrollBy(0, 100)
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_REWIND -> {
                    webView.scrollBy(0, -100)
                    return true
                }

                // Mキー押下でポップアップメニュー
                KeyEvent.KEYCODE_M -> {
                    Toast.makeText(this, "Mキーが押されました", Toast.LENGTH_SHORT).show()
                    val popup = PopupMenu(this, cursorView)
                    val inflater: MenuInflater = popup.menuInflater
                    inflater.inflate(R.menu.main_menu, popup.menu)
                    popup.setOnMenuItemClickListener { item ->
                        when (item.itemId) {
                            R.id.menu_settings -> {
                                startActivity(Intent(this, SettingsActivity::class.java))
                                true
                            }
                            R.id.menu_cursor_speed -> {
                                startActivity(Intent(this, CursorSpeedActivity::class.java))
                                true
                            }
                            // 更新
                            R.id.menu_refresh -> {
                                // 更新メニューを押したときだけ反映
                                applySettings()
                                true
                            }
                            else -> false
                        }
                    }
                    popup.show()
                    return true
                }


                else -> return super.dispatchKeyEvent(event)
            }

            // カーソル位置を画面に反映
            cursorView.x = cursorX
            cursorView.y = cursorY

            // カーソル非表示タイマーをリセット
            resetCursorVisibilityTimer()

            return true
        }
        return super.dispatchKeyEvent(event)
    }

    // 仮想カーソル位置でタップイベントをWebViewに送信
    private fun performClickOnWebView() {
        val downTime = SystemClock.uptimeMillis()
        val eventTime = downTime + 100

        val motionEventDown = MotionEvent.obtain(
            downTime, eventTime,
            MotionEvent.ACTION_DOWN,
            cursorX, cursorY, 0
        )
        val motionEventUp = MotionEvent.obtain(
            eventTime, eventTime + 100,
            MotionEvent.ACTION_UP,
            cursorX, cursorY, 0
        )

        webView.dispatchTouchEvent(motionEventDown)
        webView.dispatchTouchEvent(motionEventUp)

        motionEventDown.recycle()
        motionEventUp.recycle()
    }

    // メモリ不足時のキャッシュ解放
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_MODERATE) {
            webView.clearCache(true)
        }
    }

    // アクティビティ破棄時のリソース解放
    override fun onDestroy() {
        super.onDestroy()
        hoverRunnable?.let { hoverHandler.removeCallbacks(it) }
        webView.apply {
            clearHistory()
            loadUrl("about:blank")
            removeAllViews()
            destroy()
        }
    }

    // カーソル非表示タイマーのリセット
    private fun resetCursorVisibilityTimer() {
        cursorView.alpha = 1f
        hideCursorRunnable?.let { cursorVisibilityHandler.removeCallbacks(it) }
        hideCursorRunnable = Runnable {
            cursorView.alpha = 0f
        }
        cursorVisibilityHandler.postDelayed(hideCursorRunnable!!, 5000)
    }

    // 入力モード切り替え（カーソルモード ↔ WebView直接操作）
    private fun toggleInputMode() {
        isCursorMode = !isCursorMode
        if (isCursorMode) {
            cursorView.visibility = View.VISIBLE
            webView.isFocusable = false
            webView.isFocusableInTouchMode = false
        } else {
            cursorView.visibility = View.GONE
            webView.isFocusable = true
            webView.isFocusableInTouchMode = true
            webView.requestFocus()
        }
    }
}
