package com.ipguard.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.VpnService
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
 private val io=Executors.newSingleThreadExecutor()
 private lateinit var backend:GoBackend
 private lateinit var ip:TextView
 private lateinit var status:TextView
 private lateinit var info:TextView
 private lateinit var fileInfo:TextView
 private lateinit var toggle:Button
 private var config:Config?=null
 private var up=false
 private val bg=Color.rgb(9,13,27)
 private val purple=Color.rgb(139,92,246)
 private val muted=Color.rgb(166,177,201)
 private val tunnel=object:Tunnel {
  override fun getName()="IPGuard"
  override fun onStateChange(newState:Tunnel.State){runOnUiThread{up=newState==Tunnel.State.UP;render()}}
 }
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  backend=GoBackend(applicationContext)
  window.statusBarColor=bg;window.navigationBarColor=bg
  val root=LinearLayout(this).apply{orientation=1;setPadding(dp(22),dp(28),dp(22),dp(24));setBackgroundColor(bg)}
  val scroll=ScrollView(this).apply{addView(root)}
  root.addView(label("IP GUARD • WIREGUARD",13,purple,true))
  root.addView(label("محافظ واقعی IP",27,Color.WHITE,true))
  root.addView(label("تونل رمزنگاری‌شده WireGuard",14,muted,false))
  val card=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;setPadding(dp(18),dp(24),dp(18),dp(24));background=round(Color.rgb(20,28,49),24)}
  card.addView(label("IP خروجی اینترنت",14,muted,true))
  ip=label("در حال بررسی…",24,Color.WHITE,true);card.addView(ip)
  status=label("وضعیت: قطع",15,Color.YELLOW,true);card.addView(status)
  info=label("برای اتصال، فایل تنظیمات WireGuard لازم است.",12,muted,false);card.addView(info)
  root.addView(card,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(22);bottomMargin=dp(16)})
  val pick=button("وارد کردن فایل تنظیمات WireGuard")
  pick.setOnClickListener{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="*/*"},701)}
  root.addView(pick,params())
  fileInfo=label("هنوز فایلی انتخاب نشده",12,muted,false);root.addView(fileInfo)
  toggle=button("اتصال و پنهان‌کردن IP");toggle.isEnabled=false;toggle.setOnClickListener{toggleTunnel()}
  root.addView(toggle,params())
  val check=button("بررسی IP فعلی");check.setOnClickListener{refreshIp()};root.addView(check,params())
  root.addView(label("روش استفاده",18,Color.WHITE,true))
  root.addView(label("۱. فایل معتبر WireGuard با پسوند .conf را وارد کن.\n۲. اتصال را بزن و اجازه VPN اندروید را تأیید کن.\n۳. IP خروجی را دوباره بررسی کن.\n\nاین برنامه موتور واقعی WireGuard دارد، اما خودش سرور VPN ارائه نمی‌کند؛ فایل باید از سرویس‌دهنده یا سرور مورداعتماد خودت باشد. اندروید معمولاً فقط یک VPN را هم‌زمان فعال می‌کند.",13,muted,false))
  setContentView(scroll);refreshIp()
 }
 @Deprecated("Compatibility")
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
  super.onActivityResult(requestCode,resultCode,data)
  if(requestCode==701&&resultCode==RESULT_OK)data?.data?.let{loadConfig(it)}
  if(requestCode==702&&resultCode==RESULT_OK)connect()
 }
 private fun loadConfig(uri:Uri){
  fileInfo.text="در حال اعتبارسنجی…"
  io.execute{try{
   val parsed=contentResolver.openInputStream(uri)?.use{Config.parse(it)}?:error("فایل قابل خواندن نیست")
   runOnUiThread{config=parsed;fileInfo.text="فایل معتبر است • ${parsed.getPeers().size} سرور";toggle.isEnabled=true;info.text="تنظیمات آماده است."}
  }catch(e:Exception){runOnUiThread{config=null;fileInfo.text="فایل نامعتبر است";toggle.isEnabled=false;info.text=e.message?:"خطا در خواندن فایل"}}
  }
 }
 private fun toggleTunnel(){
  if(up){toggle.isEnabled=false;io.execute{try{backend.setState(tunnel,Tunnel.State.DOWN,null)}catch(e:Exception){errorUi(e)}};return}
  if(config==null)return
  val p=VpnService.prepare(this)
  if(p!=null)startActivityForResult(p,702) else connect()
 }
 private fun connect(){
  val c=config?:return
  toggle.isEnabled=false;status.text="وضعیت: در حال اتصال…"
  io.execute{try{backend.setState(tunnel,Tunnel.State.UP,c);runOnUiThread{up=true;render();refreshIp()}}catch(e:Exception){errorUi(e)}}
 }
 private fun errorUi(e:Exception){runOnUiThread{up=false;status.text="وضعیت: اتصال ناموفق";status.setTextColor(Color.RED);info.text=e.message?:"اتصال برقرار نشد";toggle.text="تلاش دوباره";toggle.isEnabled=config!=null}}
 private fun render(){
  status.text=if(up)"وضعیت: تونل WireGuard فعال" else "وضعیت: قطع"
  status.setTextColor(if(up)Color.rgb(74,222,128) else Color.YELLOW)
  info.text=if(up)"تونل فعال است؛ IP خروجی را بررسی کن." else "برای اتصال فایل تنظیمات WireGuard را وارد کن."
  toggle.text=if(up)"قطع اتصال" else "اتصال و پنهان‌کردن IP";toggle.isEnabled=config!=null
 }
 private fun refreshIp(){
  ip.text="در حال بررسی…"
  io.execute{val result=try{val c=URL("https://api64.ipify.org").openConnection() as HttpURLConnection;c.connectTimeout=8000;c.readTimeout=8000;try{c.inputStream.bufferedReader().use{it.readText().trim().take(64)}}finally{c.disconnect()}}catch(e:Exception){null}
   val vpn=(getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).allNetworks.any{getSystemService(Context.CONNECTIVITY_SERVICE).let{cm->(cm as ConnectivityManager).getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN)==true}}
   runOnUiThread{ip.text=result?:"IP دریافت نشد";if(up&&vpn)info.text="VPN شناسایی شد؛ IP بالا باید IP خروجی تونل باشد. آن را با IP قبلی مقایسه کن."}
  }
 }
 private fun label(s:String,size:Int,color:Int,bold:Boolean)=TextView(this).apply{text=s;textSize=size.toFloat();setTextColor(color);typeface=if(bold)Typeface.DEFAULT_BOLD else Typeface.DEFAULT;setPadding(0,dp(7),0,dp(7))}
 private fun button(s:String)=Button(this).apply{text=s;textSize=14f;isAllCaps=false;setTextColor(Color.WHITE);background=round(purple,15);minHeight=dp(52);stateListAnimator=null}
 private fun round(c:Int,r:Int)=GradientDrawable().apply{setColor(c);cornerRadius=dp(r).toFloat()}
 private fun params()=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(8)}
 private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}