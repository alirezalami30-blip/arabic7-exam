package com.ipguard.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private val bg = Color.rgb(11, 15, 25)
    private val card = Color.rgb(17, 24, 39)
    private val border = Color.rgb(31, 41, 55)
    private val purple = Color.rgb(124, 58, 237)
    private val blue = Color.rgb(37, 99, 235)
    private val cyan = Color.rgb(34, 211, 238)
    private val white = Color.rgb(249, 250, 251)
    private val grey = Color.rgb(156, 163, 175)
    private lateinit var ipText: TextView
    private lateinit var vpnText: TextView
    private lateinit var connectButton: Button
    private lateinit var refreshButton: Button
    private lateinit var root: LinearLayout
    private var vpnActive = false
    private var lastIp: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        buildScreen()
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        if (::vpnText.isInitialized) refreshStatus()
    }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply { setBackgroundColor(bg); isFillViewport = true }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(28))
            setBackgroundColor(bg)
        }
        scroll.addView(root)
        setContentView(scroll)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = TextView(this).apply {
            text = "◈"; textSize = 25f; gravity = Gravity.CENTER
            setTextColor(white); background = gradient( purple, blue, 16)
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(46), dp(46)))
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(11), 0, 0, 0) }
        brand.addView(text("A-VPN", 19, white, true))
        brand.addView(text("CLOUDFLARE WARP • SMART PROTECTION", 9, grey, true))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val chip = text("FREE", 11, cyan, true).apply {
            gravity = Gravity.CENTER; setPadding(dp(12), dp(8), dp(12), dp(8))
            background = rounded(Color.rgb(13, 47, 59), 40, cyan)
        }
        header.addView(chip)
        root.addView(header)
        addSpace(25)

        root.addView(text("اتصال امن، بدون پیچیدگی", 23, white, true))
        root.addView(text("با یک لمس، برنامه رسمی Cloudflare WARP را باز کن.", 13, grey, false))
        addSpace(20)

        val serverCard = panel()
        val serverRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; orientation = LinearLayout.HORIZONTAL }
        serverRow.addView(text("🌐", 26, white, true))
        val serverLabels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        serverLabels.addView(text("مسیریابی خودکار", 15, white, true))
        serverLabels.addView(text("Cloudflare بهترین مسیر در دسترس را انتخاب می‌کند", 10, grey, false))
        serverRow.addView(serverLabels, LinearLayout.LayoutParams(0, -2, 1f))
        serverRow.addView(text("AUTO  ›", 11, cyan, true))
        serverCard.addView(serverRow)
        root.addView(serverCard)
        addSpace(22)

        val hero = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val ring = FrameLayout(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(purple, blue, cyan)).apply { shape = GradientDrawable.OVAL }
            setPadding(dp(7), dp(7), dp(7), dp(7))
        }
        connectButton = Button(this).apply {
            text = "اتصال به WARP"
            textSize = 15f; isAllCaps = false; setTextColor(white)
            background = rounded(card, 100, border)
            stateListAnimator = null
            setOnClickListener { openWarp() }
        }
        ring.addView(connectButton, FrameLayout.LayoutParams(dp(174), dp(174), Gravity.CENTER))
        hero.addView(ring, LinearLayout.LayoutParams(dp(190), dp(190)))
        addSpace(15)
        vpnText = text("در انتظار بررسی وضعیت", 14, grey, true)
        hero.addView(vpnText)
        root.addView(hero)
        addSpace(23)

        val ipPanel = panel()
        ipPanel.addView(text("IP عمومی فعلی", 12, grey, true))
        ipText = text("در حال بررسی…", 25, white, true)
        ipPanel.addView(ipText)
        val ipHint = text("بعد از فعال‌کردن WARP دوباره بررسی کن تا تغییر IP را ببینی.", 10, grey, false)
        ipPanel.addView(ipHint)
        root.addView(ipPanel)
        addSpace(12)

        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        stats.addView(statCard("هزینه", "رایگان", cyan), LinearLayout.LayoutParams(0, dp(82), 1f))
        stats.addView(spaceView(10), LinearLayout.LayoutParams(dp(10), 1))
        stats.addView(statCard("سرور", "خودکار", Color.rgb(167,139,250)), LinearLayout.LayoutParams(0, dp(82), 1f))
        stats.addView(spaceView(10), LinearLayout.LayoutParams(dp(10), 1))
        stats.addView(statCard("حالت", "WARP", cyan), LinearLayout.LayoutParams(0, dp(82), 1f))
        root.addView(stats)
        addSpace(18)

        refreshButton = actionButton("بررسی دوباره IP و وضعیت")
        refreshButton.setOnClickListener { refreshStatus() }
        root.addView(refreshButton, matchWrap())
        addSpace(10)

        val open = actionButton("باز کردن برنامه Cloudflare WARP")
        open.setOnClickListener { openWarp() }
        root.addView(open, matchWrap())
        addSpace(20)

        root.addView(text("نکته‌های مهم", 16, white, true))
        root.addView(text(
            "• اتصال واقعی توسط برنامه رسمی Cloudflare WARP انجام می‌شود.\n" +
            "• این برنامه خودش تونل VPN یا سرور اختصاصی ایجاد نمی‌کند و وضعیت اتصال را از اندروید می‌خواند.\n" +
            "• WARP کشور یا شهر دلخواه برای انتخاب دستی ارائه نمی‌کند؛ مسیر را خودکار تعیین می‌کند.\n" +
            "• برای استفاده، WARP را نصب و داخل آن کلید اتصال را روشن کن؛ سپس به A‑VPN برگرد و وضعیت و IP را بررسی کن.\n" +
            "• هیچ سرعت، پینگ یا تغییر IP ساختگی نمایش داده نمی‌شود.",
            12, grey, false
        ))
        addSpace(18)
        root.addView(text("A‑VPN  •  نسخه 1.0", 10, grey, false).apply { gravity = Gravity.CENTER })
    }

    private fun openWarp() {
        val launch = packageManager.getLaunchIntentForPackage("com.cloudflare.onedotonedotonedotone")
        if (launch != null) {
            startActivity(launch)
        } else {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.cloudflare.onedotonedotonedotone")))
            } catch (_: Exception) {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://1.1.1.1/")))
            }
        }
    }

    private fun refreshStatus() {
        if (!::vpnText.isInitialized) return
        refreshButton.isEnabled = false
        vpnText.text = "در حال بررسی وضعیت شبکه…"
        worker.execute {
            val currentIp = try {
                val conn = URL("https://api64.ipify.org").openConnection() as HttpURLConnection
                conn.connectTimeout = 7000
                conn.readTimeout = 7000
                try { conn.inputStream.bufferedReader().use { it.readText().trim().take(64) } }
                finally { conn.disconnect() }
            } catch (_: Exception) { null }
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val activeVpn = cm.allNetworks.any { network ->
                cm.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
            }
            runOnUiThread {
                vpnActive = activeVpn
                lastIp = currentIp
                ipText.text = currentIp ?: "دریافت IP ناموفق بود"
                vpnText.text = if (activeVpn) "یک اتصال VPN در اندروید فعال است" else "اتصال VPN شناسایی نشد"
                vpnText.setTextColor(if (activeVpn) cyan else grey)
                connectButton.text = if (activeVpn) "باز کردن تنظیمات WARP" else "اتصال به WARP"
                refreshButton.isEnabled = true
            }
        }
    }

    private fun panel() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(15), dp(16), dp(15))
        background = rounded(card, 22, border)
    }

    private fun statCard(title: String, value: String, tint: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        background = rounded(card, 18, border)
        addView(text(title, 11, grey, false))
        addView(text(value, 16, tint, true))
    }

    private fun actionButton(title: String) = Button(this).apply {
        text = title; textSize = 13f; isAllCaps = false; setTextColor(white)
        background = rounded(Color.rgb(30, 41, 59), 16, border)
        stateListAnimator = null; minHeight = dp(50)
    }

    private fun text(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size.toFloat(); setTextColor(color)
        typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun rounded(color: Int, radius: Int, stroke: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), stroke)
    }

    private fun gradient(a: Int, b: Int, radius: Int) = GradientDrawable(
        GradientDrawable.Orientation.TL_BR, intArrayOf(a, b)
    ).apply { cornerRadius = dp(radius).toFloat() }

    private fun addSpace(height: Int) { root.addView(View(this), LinearLayout.LayoutParams(1, dp(height))) }
    private fun spaceView(height: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(dp(height), 1) }
    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(3) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}