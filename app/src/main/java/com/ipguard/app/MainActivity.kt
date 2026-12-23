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
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var ipText: TextView
    private lateinit var statusText: TextView
    private lateinit var detailText: TextView
    private lateinit var checkButton: Button
    private val bg = Color.rgb(9, 13, 27)
    private val panel = Color.rgb(20, 28, 49)
    private val purple = Color.rgb(139, 92, 246)
    private val muted = Color.rgb(166, 177, 201)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(20))
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this).apply { addView(root) }
        root.addView(label("IP GUARD", 13, purple, true).apply { letterSpacing = .18f })
        root.addView(label("حفاظت و بررسی IP", 27, Color.WHITE, true).apply { setPadding(0, dp(8), 0, dp(5)) })
        root.addView(label("وضعیت اتصال اینترنت و IP عمومی خودت را بررسی کن", 14, muted, false))

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(24), dp(18), dp(24))
            background = rounded(panel, 26)
        }
        val orb = TextView(this).apply {
            text = "◎"; textSize = 58f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = rounded(purple, 100)
            layoutParams = LinearLayout.LayoutParams(dp(112), dp(112)).apply { gravity = Gravity.CENTER; bottomMargin = dp(15) }
        }
        card.addView(orb)
        card.addView(label("IP عمومی فعلی", 14, muted, true))
        ipText = label("برای بررسی آماده‌ام", 24, Color.WHITE, true).apply { setPadding(0, dp(8), 0, dp(10)) }
        card.addView(ipText)
        statusText = label("وضعیت: هنوز بررسی نشده", 15, muted, true)
        card.addView(statusText)
        detailText = label("این برنامه VPN نیست و به‌تنهایی IP را تغییر نمی‌دهد.", 12, muted, false).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(12), 0, 0)
        }
        card.addView(detailText)
        root.addView(card, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(24); bottomMargin = dp(18) })

        checkButton = button("بررسی اتصال")
        checkButton.setOnClickListener { checkConnection() }
        root.addView(checkButton, matchWrap())
        root.addView(label("سرویس‌های رایگان VPN", 18, Color.WHITE, true).apply { setPadding(0, dp(24), 0, dp(10)) })
        root.addView(label("یکی از این سرویس‌ها را نصب و از داخل همان برنامه وصل شو. اندروید فقط یک VPN را هم‌زمان فعال می‌کند.", 13, muted, false))
        val proton = button("دریافت Proton VPN")
        proton.setOnClickListener { open("https://play.google.com/store/apps/details?id=ch.protonvpn.android") }
        root.addView(proton, matchWrap())
        val warp = button("دریافت Cloudflare WARP")
        warp.setOnClickListener { open("https://play.google.com/store/apps/details?id=com.cloudflare.onedotonedotonedotone") }
        root.addView(warp, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(10) })
        root.addView(label("نحوه استفاده", 17, Color.WHITE, true).apply { setPadding(0, dp(22), 0, dp(8)) })
        root.addView(label("۱. یکی از VPNهای بالا را نصب کن.\n۲. از داخل همان برنامه اتصال را روشن کن.\n۳. به IP Guard برگرد و «بررسی اتصال» را بزن.\n۴. اگر IP نمایش‌داده‌شده تغییر کرد، آدرس خروجی اینترنتت عوض شده است.", 13, muted, false))
        root.addView(label("توجه: تشخیص VPN در اندروید به معنی تضمین نبود نشت DNS یا محافظت کامل نیست. برای اطلاعات حساس، تنظیمات و سیاست حریم خصوصی سرویس VPN را هم بررسی کن.", 12, muted, false).apply { setPadding(0, dp(18), 0, 0) })
        setContentView(scroll)
        checkConnection()
    }

    private fun checkConnection() {
        checkButton.isEnabled = false
        checkButton.text = "در حال بررسی…"
        statusText.text = "وضعیت: در حال بررسی"
        worker.execute {
            val vpn = isVpnActive()
            val ip = fetchIp()
            runOnUiThread {
                ipText.text = ip ?: "دریافت نشد"
                statusText.text = if (vpn) "وضعیت: VPN فعال شناسایی شد" else "وضعیت: VPN شناسایی نشد"
                statusText.setTextColor(if (vpn) Color.rgb(74, 222, 128) else Color.rgb(251, 191, 36))
                detailText.text = if (vpn) "اتصال VPN در اندروید شناسایی شد. IP بالا، IP خروجی قابل مشاهده از اینترنت است." else "VPN فعالی شناسایی نشد. سایت‌ها معمولاً IP عمومی شبکه‌ات را می‌بینند."
                checkButton.isEnabled = true
                checkButton.text = "بررسی دوباره"
            }
        }
    }

    private fun isVpnActive(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return cm.allNetworks.any { network -> cm.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true }
    }

    private fun fetchIp(): String? {
        return try {
            val connection = (URL("https://api64.ipify.org").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 8000; requestMethod = "GET"
                setRequestProperty("Accept", "text/plain")
            }
            try { connection.inputStream.bufferedReader().use { it.readText().trim().take(64) } }
            finally { connection.disconnect() }
        } catch (_: Exception) { null }
    }

    private fun open(url: String) { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    private fun label(text: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        this.text = text; textSize = size.toFloat(); setTextColor(color)
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        setLineSpacing(dp(4).toFloat(), 1f)
    }
    private fun button(text: String) = Button(this).apply {
        this.text = text; textSize = 15f; isAllCaps = false; setTextColor(Color.WHITE)
        background = rounded(purple, 16); minHeight = dp(52); stateListAnimator = null
    }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
