package com.note20.diagnostics

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // إنشاء WebView لملء الشاشة
        webView = WebView(this)
        setContentView(webView)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
        }

        // ربط الجسر البرمجي باسم "AndroidBridge" لاستدعائه من ملف HTML
        webView.addJavascriptInterface(AndroidBridge(this), "AndroidBridge")
        webView.webViewClient = WebViewClient()

        // تحميل واجهة التطبيق من مجلد assets
                try {
            val htmlContent = assets.open("index.html").bufferedReader().use { it.readText() }
            webView.loadDataWithBaseURL(
                "https://appassets.androidplatform.net/",
                htmlContent,
                "text/html",
                "UTF-8",
                null
            )
        } catch (e: Exception) {
            webView.loadUrl("file:///android_asset/index.html")
        }


    // الكلاس المسؤول عن التواصل بين الواجهة ونظام أندرويد الحقيقي
    class AndroidBridge(private val context: Context) {

        // 1. قراءة البيانات الحقيقية للبطارية والحرارة والجهد (بدون روت أو خيارات مطور)
        @JavascriptInterface
        fun getRealBatteryInfo(): String {
            val intentFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val batteryStatus: Intent? = context.registerReceiver(null, intentFilter)

            val temp = (batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
            val voltage = (batteryStatus?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0) / 1000.0
            val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale) else 0

            val json = JSONObject()
            json.put("temperature", temp)
            json.put("voltage", voltage)
            json.put("level", batteryPct)
            return json.toString()
        }

        // 2. عد وفحص المستشعرات الحقيقية في الهاتف
        @JavascriptInterface
        fun getSensorsCount(): Int {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val deviceSensors: List<Sensor> = sensorManager.getSensorList(Sensor.TYPE_ALL)
            return deviceSensors.size
        }

        // 3. فتح إعدادات البطارية مباشرة بضغطة زر
        @JavascriptInterface
        fun openBatterySettings() {
            val intent = Intent(Intent.ACTION_POWER_USAGE_SUMMARY).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }

        // 4. فتح إعدادات الشاشة (لضبط التردد 120Hz والسطوع)
        @JavascriptInterface
        fun openDisplaySettings() {
            val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }

        // 5. فتح إعدادات الشبكة (للتحويل من 5G إلى 4G)
        @JavascriptInterface
        fun openNetworkSettings() {
            val intent = Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }

        // 6. فتح إدارة التطبيقات (لإيقاف التطبيقات التي تعمل في الخلفية)
        @JavascriptInterface
        fun openAppsSettings() {
            val intent = Intent(Settings.ACTION_APPLICATION_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }
}
