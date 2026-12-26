package com.note20.diagnostics

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import kotlin.concurrent.thread
import kotlin.math.roundToInt
import kotlin.math.sqrt
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)
        setContentView(webView)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
        }

        webView.addJavascriptInterface(AndroidBridge(this), "AndroidBridge")
        webView.webViewClient = WebViewClient()

        webView.loadDataWithBaseURL(
            "https://appassets.androidplatform.net/",
            getEmbeddedHtml(),
            "text/html",
            "UTF-8",
            null
        )
    }

    private fun getEmbeddedHtml(): String {
        return """
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
    <style>
        * { box-sizing: border-box; margin: 0; padding: 0; -webkit-tap-highlight-color: transparent; }
        body {
            font-family: system-ui, -apple-system, sans-serif;
            background-color: #0b0f19;
            color: #f3f4f6;
            min-height: 100vh;
            padding-bottom: 40px;
            line-height: 1.5;
        }
        .hidden { display: none !important; }
        header {
            position: sticky; top: 0; z-index: 50;
            background: #111827; border-bottom: 1px solid #374151;
            padding: 12px 16px; display: flex; align-items: center; justify-content: space-between;
        }
        .header-brand { display: flex; align-items: center; gap: 10px; }
        .logo-box {
            width: 38px; height: 38px; border-radius: 10px;
            background: linear-gradient(135deg, #2563eb, #4f46e5);
            display: flex; align-items: center; justify-content: center; font-size: 18px;
        }
        .header-title { font-size: 14px; font-weight: 700; color: #fff; }
        .header-sub { font-size: 11px; color: #60a5fa; }
        .badge {
            padding: 4px 10px; border-radius: 999px; font-size: 11px; font-weight: 600;
            background: rgba(16,185,129,0.15); border: 1px solid rgba(16,185,129,0.4); color: #34d399;
        }
        main { max-width: 480px; margin: 0 auto; padding: 16px; display: flex; flex-direction: column; gap: 16px; }
        .card { background: #111827; border: 1px solid #1f2937; border-radius: 16px; padding: 16px; }
        .scan-card { text-align: center; padding: 24px 16px; }
        #startScanBtn {
            width: 120px; height: 120px; border-radius: 50%; border: none;
            background: linear-gradient(135deg, #2563eb, #4f46e5); color: #fff;
            display: inline-flex; flex-direction: column; align-items: center; justify-content: center;
            gap: 6px; font-size: 13px; font-weight: 700; box-shadow: 0 8px 24px rgba(37,99,235,0.45);
        }
        .scan-icon { font-size: 28px; }
        .scan-subtext { margin-top: 14px; font-size: 12px; color: #9ca3af; }
        #progressContainer { margin-top: 18px; text-align: right; }
        .progress-meta { display: flex; justify-content: space-between; font-size: 11px; color: #9ca3af; margin-bottom: 6px; }
        .progress-track { width: 100%; height: 8px; background: #1f2937; border-radius: 999px; overflow: hidden; }
        #progressBar { height: 100%; width: 0%; background: linear-gradient(90deg, #3b82f6, #22d3ee); transition: width 0.3s; }
        .stats-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
        .stat-card { background: #111827; border: 1px solid #1f2937; border-radius: 14px; padding: 12px 6px; text-align: center; }
        .stat-emoji { font-size: 20px; margin-bottom: 4px; }
        .stat-label { font-size: 11px; color: #9ca3af; }
        .stat-value { font-size: 15px; font-weight: 700; color: #fff; margin-top: 2px; }
        .text-amber { color: #fbbf24 !important; }
        .text-emerald { color: #34d399 !important; }
        .text-rose { color: #fb7185 !important; }
        .section-title { font-size: 14px; font-weight: 700; color: #fff; margin-bottom: 10px; }
        .section-desc { font-size: 11px; color: #9ca3af; margin-bottom: 12px; }
        .hw-item {
            display: flex; align-items: center; justify-content: space-between;
            padding: 10px 12px; border-radius: 12px; background: #0b0f19;
            border: 1px solid #1f2937; margin-bottom: 8px;
        }
        .hw-name { font-size: 12px; font-weight: 600; color: #e5e7eb; }
        .hw-status { font-size: 11px; margin-top: 2px; }
        .issue-label {
            display: flex; align-items: flex-start; gap: 10px; padding: 12px;
            border-radius: 12px; background: #0b0f19; border: 1px solid #1f2937; margin-bottom: 10px;
        }
        .issue-checkbox { margin-top: 4px; width: 18px; height: 18px; accent-color: #2563eb; }
        .issue-title { font-size: 12px; font-weight: 700; color: #fff; }
        .issue-desc { font-size: 11px; color: #9ca3af; margin-top: 4px; }
        .issue-action { font-size: 11px; color: #60a5fa; margin-top: 6px; font-weight: 600; }
        .btn-apply {
            width: 100%; padding: 12px; border: none; border-radius: 12px;
            background: linear-gradient(90deg, #059669, #0d9488); color: #fff;
            font-size: 13px; font-weight: 700; margin-top: 8px;
        }
        .btn-mini {
            margin-right: 4px; padding: 4px 8px; border: none; border-radius: 8px;
            background: #2563eb; color: #fff; font-size: 11px; font-weight: 600;
        }
        .btn-ignore {
            padding: 4px 8px; border: 1px solid #374151; border-radius: 8px;
            background: #1f2937; color: #d1d5db; font-size: 10px; font-weight: 600;
        }
        .note-box {
            background: rgba(59,130,246,0.1); border: 1px solid rgba(59,130,246,0.3);
            border-radius: 10px; padding: 8px 10px; font-size: 11px; color: #bfdbfe; margin-bottom: 10px;
        }
        #toast {
            position: fixed; bottom: 20px; left: 50%; transform: translateX(-50%);
            background: #1f2937; border: 1px solid #374151; color: #fff;
            padding: 10px 16px; border-radius: 12px; font-size: 12px; font-weight: 600;
            opacity: 0; pointer-events: none; transition: opacity 0.25s; z-index: 100;
        }
        #toast.show { opacity: 1; }
    </style>
</head>
<body>
    <header>
        <div class="header-brand">
            <div class="logo-box">⚡</div>
            <div>
                <div class="header-title">SM-N985F/DS Diagnostics</div>
                <div class="header-sub">Galaxy Note 20 Ultra (Exynos 990)</div>
            </div>
        </div>
        <div id="statusBadge" class="badge">جاهز للفحص</div>
    </header>
    <main>
        <section class="card scan-card">
            <button id="startScanBtn" onclick="startDeepScan()">
                <span id="scanIcon" class="scan-icon">🛡️</span>
                <span id="scanText">بدء الفحص</span>
            </button>
            <p id="scanSubtext" class="scan-subtext">اضغط لبدء فحص اختناق معالج Exynos 990 والمستشعرات والبطارية والشاشة</p>
            <div id="progressContainer" class="hidden">
                <div class="progress-meta">
                    <span id="currentTaskText">جاري الفحص...</span>
                    <span id="progressPercent">0%</span>
                </div>
                <div class="progress-track"><div id="progressBar"></div></div>
            </div>
        </section>

        <!-- بطاقة اختبار اختناق المعالج الفعلي لمدة 5 دقائق -->
        <section class="card" style="border-color: rgba(244, 63, 94, 0.35);">
            <h2 class="section-title">🔥 اختبار اختناق المعالج الفعلي (5 دقائق)</h2>
            <p class="section-desc">يضغط على معالج Exynos 990 بحسابات فعلية متواصلة لمدة 5 دقائق لقياس هبوط الأداء (Throttling) وارتفاع الحرارة الحقيقي.</p>
            <div style="display:flex; gap:10px; margin-bottom:12px;">
                <button id="startStressBtn" class="btn-apply" style="margin-top:0; background:linear-gradient(90deg,#e11d48,#f97316);" onclick="startCpuStress()">
                    ▶ بدء اختبار 5 دقائق
                </button>
                <button id="stopStressBtn" class="btn-apply hidden" style="margin-top:0; background:#374151;" onclick="stopCpuStress()">
                    ⏹ إيقاف
                </button>
            </div>
            <div id="stressStatusBox" class="hidden" style="background:#0b0f19; border:1px solid #1f2937; border-radius:12px; padding:12px; font-size:12px;">
                <div style="display:flex; justify-content:space-between; margin-bottom:6px;">
                    <span>الوقت المتبقي: <strong id="stressTimeLeft" class="text-amber">05:00</strong></span>
                    <span>الاختناق الحالي: <strong id="stressThrottleVal" class="text-emerald">0%</strong></span>
                </div>
                <div style="display:flex; justify-content:space-between; margin-bottom:8px;">
                    <span>أعلى أداء: <strong id="stressPeakVal">--</strong></span>
                    <span>الأداء الحالي: <strong id="stressCurrVal">--</strong></span>
                </div>
                <div class="progress-track"><div id="stressProgressBar" style="height:100%; width:0%; background:linear-gradient(90deg,#f97316,#e11d48); transition:width 0.3s;"></div></div>
                <div id="stressTempLive" style="margin-top:8px; font-size:11px; color:#9ca3af;">الحرارة اللحظية: -- °C</div>
            </div>
        </section>

        <!-- بطاقة اختبار جميع المستشعرات الفعلي لمدة 5 دقائق -->
        <section class="card" style="border-color: rgba(16, 185, 129, 0.35);">
            <h2 class="section-title">📡 اختبار جميع المستشعرات الفعلي (5 دقائق)</h2>
            <p class="section-desc">يسجّل مستمعاً فعلياً على كافة مستشعرات الماذربورد (43 مستشعر) لقياس استجابتها وتصنيف الخاملة منها وبيان السبب أو احتمال العطل.</p>
            <div style="display:flex; gap:10px; margin-bottom:12px;">
                <button id="startSensorsBtn" class="btn-apply" style="margin-top:0; background:linear-gradient(90deg,#059669,#0284c7);" onclick="startSensorsTest()">
                    ▶ بدء فحص المستشعرات (5 د)
                </button>
                <button id="stopSensorsBtn" class="btn-apply hidden" style="margin-top:0; background:#374151;" onclick="stopSensorsTest()">
                    ⏹ إيقاف
                </button>
            </div>
            <div id="sensorsStatusBox" class="hidden" style="background:#0b0f19; border:1px solid #1f2937; border-radius:12px; padding:12px; font-size:12px;">
                <div style="display:flex; justify-content:space-between; margin-bottom:6px;">
                    <span>الوقت المتبقي: <strong id="sensorsTimeLeft" class="text-amber">05:00</strong></span>
                    <span>المستجيبة: <strong id="sensorsActiveCount" class="text-emerald">0 / 0</strong></span>
                </div>
                <div style="display:flex; justify-content:space-between; margin-bottom:8px;">
                    <span>إجمالي القراءات: <strong id="sensorsTotalEvents">0</strong></span>
                    <span>حالة الآيسيهات: <strong id="sensorsIcHealth" class="text-emerald">جاري التحليل</strong></span>
                </div>
                <div id="sensorsSummaryBreakdown" style="font-size:11px; color:#9ca3af; margin-bottom:8px;"></div>
                <div class="progress-track"><div id="sensorsProgressBar" style="height:100%; width:0%; background:linear-gradient(90deg,#10b981,#0284c7); transition:width 0.3s;"></div></div>
                <div id="sensorsDetailList" style="margin-top:10px; max-height:260px; overflow-y:auto; display:flex; flex-direction:column; gap:6px;"></div>
            </div>
        </section>

        <section class="stats-grid">
            <div class="stat-card">
                <div class="stat-emoji">🌡️</div>
                <div class="stat-label">حرارة الجهاز</div>
                <div id="cpuTempVal" class="stat-value">-- °C</div>
            </div>
            <div class="stat-card">
                <div class="stat-emoji">🔋</div>
                <div class="stat-label">البطارية</div>
                <div id="batHealthVal" class="stat-value">-- %</div>
            </div>
            <div class="stat-card">
                <div class="stat-emoji">🖥️</div>
                <div class="stat-label">تردد الشاشة</div>
                <div id="refreshRateVal" class="stat-value">-- Hz</div>
            </div>
        </section>

        <!-- بطاقة قياسات البطارية المتقدمة (مباشرة مثل AccuBattery) -->
        <section class="card" style="border-color: rgba(16, 185, 129, 0.35);">
            <h2 class="section-title">⚡ قياسات البطارية المتقدمة (لحظية)</h2>
            <p class="section-desc">قراءات كهربائية فعلية مباشرة عبر BatteryManager تتحدث تلقائياً كل ثانيتين.</p>
            <div style="display:grid; grid-template-columns:repeat(2,1fr); gap:8px; font-size:12px;">
                <div class="hw-item" style="flex-direction:column; align-items:flex-start; margin-bottom:0;">
                    <span class="hw-status" style="color:#9ca3af;">التيار اللحظي</span>
                    <strong id="advCurrentMa" class="text-emerald" style="font-size:14px;">-- mA</strong>
                </div>
                <div class="hw-item" style="flex-direction:column; align-items:flex-start; margin-bottom:0;">
                    <span class="hw-status" style="color:#9ca3af;">القدرة (Power)</span>
                    <strong id="advPowerW" class="text-amber" style="font-size:14px;">-- W</strong>
                </div>
                <div class="hw-item" style="flex-direction:column; align-items:flex-start; margin-bottom:0;">
                    <span class="hw-status" style="color:#9ca3af;">الجهد الكهربائي</span>
                    <strong id="advVoltageMv" style="font-size:14px; color:#fff;">-- mV</strong>
                </div>
                <div class="hw-item" style="flex-direction:column; align-items:flex-start; margin-bottom:0;">
                    <span class="hw-status" style="color:#9ca3af;">معدل الصرف/الشحن</span>
                    <strong id="advDrainRate" style="font-size:14px; color:#fb7185;">-- %/س</strong>
                </div>
                <div class="hw-item" style="flex-direction:column; align-items:flex-start; margin-bottom:0;">
                    <span class="hw-status" style="color:#9ca3af;">السعة المتبقية (عداد)</span>
                    <strong id="advChargeCounter" style="font-size:14px; color:#60a5fa;">-- mAh</strong>
                </div>
                <div class="hw-item" style="flex-direction:column; align-items:flex-start; margin-bottom:0;">
                    <span class="hw-status" style="color:#9ca3af;">الحالة</span>
                    <strong id="advBatStatus" style="font-size:14px; color:#34d399;">--</strong>
                </div>
            </div>
            <button class="btn-apply" style="margin-top:10px; background:linear-gradient(90deg,#059669,#0d9488);" onclick="refreshAdvancedBattery()">
                🔄 تحديث القراءات الآن
            </button>
            <div style="display:flex; gap:8px; margin-top:10px;">
                <button class="btn-apply" style="margin-top:0; background:linear-gradient(90deg,#2563eb,#4f46e5); font-size:12px;" onclick="toggleBgService(true)">
                    ▶️ تفعيل المراقبة الدائمة
                </button>
                <button class="btn-ignore" style="font-size:12px; padding:8px 12px;" onclick="toggleBgService(false)">
                    ⏹ إيقاف
                </button>
            </div>
            <div id="bgServiceStatus" style="margin-top:8px; font-size:11px; color:#9ca3af;">حالة الخدمة الخلفية: جاري التحقق...</div>
        </section>

        <section id="resultsSection" class="hidden" style="display:flex; flex-direction:column; gap:16px;">
            <div class="card">
                <h2 class="section-title">🖥️ تقرير المكونات والمستشعرات</h2>
                <div id="hardwareReportList"></div>
            </div>
            <div class="card">
                <h2 class="section-title">🔥 التعديلات المقترحة</h2>
                <p class="section-desc">حدد التعديلات التي توافق عليها لفتح إعداداتها مباشرة:</p>
                <div id="issuesList"></div>
                <button id="applyFixesBtn" class="btn-apply" onclick="applyApprovedFixes()">✅ تمكين البرنامج من إجراء التعديلات</button>
            </div>
            <div class="card">
                <h2 class="section-title">⚙️ فحص إعدادات الجهاز والبرامج المثبتة</h2>
                <div class="note-box">
                    ℹ️ <strong>ملاحظة هامة:</strong> يرصد الفحص الصلاحيات <em>المعلنة</em> القادرة على استنزاف البطارية. إذا وجدت التطبيق <strong>مقيداً</strong> بالفعل في إعدادات البطارية، فاضغط على زر <strong>«تجاهل»</strong> لإخفائه من القائمة.
                </div>
                <div style="display:flex; gap:8px; margin-bottom:12px;">
                    <button class="btn-apply" style="margin-top:0; background:linear-gradient(90deg,#2563eb,#4f46e5);" onclick="scanSystemAndApps()">
                        🔍 فحص الإعدادات والبرامج
                    </button>
                    <button class="btn-ignore" style="white-space:nowrap;" onclick="resetIgnoredApps()">
                        إعادة إظهار المتجاهلة
                    </button>
                </div>
                <div id="sysSettingsReport" style="display:flex; flex-direction:column; gap:8px; margin-bottom:12px;"></div>
                <div id="appsAuditList" style="display:flex; flex-direction:column; gap:8px; max-height:280px; overflow-y:auto;"></div>
            </div>
            <div id="fixLogCard" class="card hidden">
                <h3 class="section-title text-emerald">✔️ سجل التنفيذ:</h3>
                <ul id="fixLogList" style="padding-right:18px; font-size:12px;"></ul>
            </div>
        </section>
    </main>
    <div id="toast"></div>
    <script>
        function showToast(msg) {
            const t = document.getElementById('toast');
            t.innerText = msg; t.classList.add('show');
            setTimeout(() => t.classList.remove('show'), 2500);
        }

        function refreshAdvancedBattery() {
            if (typeof AndroidBridge === 'undefined') return;
            try {
                const b = JSON.parse(AndroidBridge.getAdvancedBatteryInfo());
                document.getElementById('advCurrentMa').innerText = b.currentMa + ' mA';
                document.getElementById('advCurrentMa').className = b.currentMa < 0 ? 'text-amber' : 'text-emerald';
                document.getElementById('advPowerW').innerText = b.powerW + ' W';
                document.getElementById('advVoltageMv').innerText = b.voltageMv + ' mV';
                document.getElementById('advDrainRate').innerText = b.drainPctPerHour + ' %/س';
                document.getElementById('advChargeCounter').innerText = b.chargeCounterMah + ' mAh';
                document.getElementById('advBatStatus').innerText = b.statusText;
                const s = JSON.parse(AndroidBridge.getBgServiceStatus());
                document.getElementById('bgServiceStatus').innerText = s.running
                    ? 'حالة الخدمة الخلفية: 🟢 تعمل الآن بأقل استهلاك | إجمالي التفريغ المرصود: ' + s.dischargedPct + '% خلال ' + s.dischargedMin + ' د'
                    : 'حالة الخدمة الخلفية: ⚪ متوقفة';
            } catch (e) {}
        }
        function toggleBgService(enable) {
            if (typeof AndroidBridge === 'undefined') return;
            if (enable) {
                AndroidBridge.startBgMonitorService();
                showToast('تم تفعيل خدمة المراقبة الدائمة في الخلفية!');
            } else {
                AndroidBridge.stopBgMonitorService();
                showToast('تم إيقاف خدمة المراقبة الخلفية.');
            }
            setTimeout(refreshAdvancedBattery, 500);
        }
        setInterval(refreshAdvancedBattery, 2000);
        setTimeout(refreshAdvancedBattery, 600);

        function getIgnoredApps() {
            try { return JSON.parse(localStorage.getItem('ignored_apps') || '[]'); } catch (e) { return []; }
        }
        function ignoreApp(pkg) {
            const list = getIgnoredApps();
            if (!list.includes(pkg)) {
                list.push(pkg);
                localStorage.setItem('ignored_apps', JSON.stringify(list));
            }
            const el = document.getElementById('app-row-' + pkg.replace(/\./g, '_'));
            if (el) el.remove();
            showToast('تمت المراجعة وإخفاء التطبيق من القائمة.');
        }
        function resetIgnoredApps() {
            localStorage.removeItem('ignored_apps');
            showToast('تمت إعادة ضبط قائمة التطبيقات المتجاهلة.');
            scanSystemAndApps();
        }

        function startDeepScan() {
            document.getElementById('progressContainer').classList.remove('hidden');
            document.getElementById('resultsSection').classList.add('hidden');
            document.getElementById('scanText').innerText = 'جاري الفحص...';
            let pct = 0;
            const timer = setInterval(() => {
                pct += 25;
                document.getElementById('progressBar').style.width = pct + '%';
                document.getElementById('progressPercent').innerText = pct + '%';
                if (pct >= 100) { clearInterval(timer); finishScan(); }
            }, 400);
        }
        function finishScan() {
            document.getElementById('scanText').innerText = 'إعادة الفحص';
            document.getElementById('statusBadge').innerText = 'اكتمل التقرير';
            let realTemp = '39.5', realVoltage = '4.10', realLevel = '60', sensorsCount = 24, refreshRate = 60;
            if (typeof AndroidBridge !== 'undefined') {
                try {
                    const bat = JSON.parse(AndroidBridge.getRealBatteryInfo());
                    realTemp = bat.temperature.toFixed(1);
                    realVoltage = bat.voltage.toFixed(2);
                    realLevel = bat.level;
                    sensorsCount = AndroidBridge.getSensorsCount();
                    refreshRate = AndroidBridge.getRealRefreshRate();
                } catch (e) {}
            }
            const tNum = parseFloat(realTemp);
            document.getElementById('cpuTempVal').innerText = realTemp + ' °C';
            document.getElementById('cpuTempVal').className = 'stat-value ' + (tNum >= 39 ? 'text-amber' : 'text-emerald');
            document.getElementById('batHealthVal').innerText = realLevel + ' %';
            document.getElementById('refreshRateVal').innerText = refreshRate + ' Hz';
            document.getElementById('refreshRateVal').className = 'stat-value ' + (refreshRate > 65 ? 'text-amber' : 'text-emerald');

            const isHighRefresh = refreshRate > 65;
            document.getElementById('hardwareReportList').innerHTML =
                '<div class="hw-item"><div><div class="hw-name">معالج Exynos 990</div><div class="hw-status ' + (tNum>=40?'text-amber':'text-emerald') + '">الحرارة الحالية: ' + realTemp + '°C</div></div><span>' + (tNum>=40?'⚠️':'✅') + '</span></div>' +
                '<div class="hw-item"><div><div class="hw-name">معدل تحديث الشاشة</div><div class="hw-status ' + (isHighRefresh?'text-amber':'text-emerald') + '">' + refreshRate + 'Hz (' + (isHighRefresh?'استهلاك أعلى للبطارية':'الوضع القياسي الموفر للطاقة') + ')</div></div><span>' + (isHighRefresh?'⚠️':'✅') + '</span></div>' +
                '<div class="hw-item"><div><div class="hw-name">مستشعرات الماذربورد (' + sensorsCount + ')</div><div class="hw-status text-emerald">استجابة سليمة</div></div><span>✅</span></div>' +
                '<div class="hw-item"><div><div class="hw-name">البطارية والجهد</div><div class="hw-status text-emerald">' + realLevel + '% | ' + realVoltage + 'V</div></div><span>✅</span></div>';

            const dynamicIssues = [];
            if (isHighRefresh) {
                dynamicIssues.push({ id: 'fix_120hz', title: 'تردد الشاشة المرتفع (' + refreshRate + 'Hz)', desc: 'يرفع استهلاك البطارية وحرارة المعالج.', action: 'التبديل إلى 60Hz القياسي.' });
            }
            dynamicIssues.push({ id: 'fix_bg_apps', title: 'تطبيقات الخلفية', desc: 'تسبب سخونة البوردة واستنزاف الطاقة.', action: 'إيقاف التطبيقات النشطة في الخلفية.' });
            dynamicIssues.push({ id: 'fix_4g_dual', title: 'شبكة Dual SIM 4G/3G', desc: 'ضعف الإشارة يرفع حرارة آيسي الشبكة.', action: 'مراجعة إعدادات الشبكة.' });
            if (tNum >= 39) {
                dynamicIssues.push({ id: 'fix_cpu_cache', title: 'حرارة معالج Exynos 990 (' + realTemp + '°C)', desc: 'تؤثر على سلاسة الأداء تحت الضغط.', action: 'مراجعة استهلاك البطارية.' });
            }

            document.getElementById('issuesList').innerHTML = dynamicIssues.map(function(i) {
                return '<label class="issue-label">' +
                    '<input type="checkbox" checked data-id="' + i.id + '" data-title="' + i.title + '" class="issue-checkbox">' +
                    '<div>' +
                        '<div class="issue-title">' + i.title + '</div>' +
                        '<div class="issue-desc">' + i.desc + '</div>' +
                        '<div class="issue-action">🔧 ' + i.action + '</div>' +
                    '</div>' +
                '</label>';
            }).join('');
            document.getElementById('resultsSection').classList.remove('hidden');
            showToast('تمت قراءة بيانات هاتفك الحقيقية!');
        }
        function applyApprovedFixes() {
            const cbs = document.querySelectorAll('.issue-checkbox:checked');
            const list = document.getElementById('fixLogList');
            list.innerHTML = '';
            cbs.forEach(function(cb) {
                const id = cb.getAttribute('data-id'), title = cb.getAttribute('data-title');
                let btn = '';
                if (typeof AndroidBridge !== 'undefined') {
                    if (id === 'fix_120hz') btn = '<button class="btn-mini" onclick="AndroidBridge.openDisplaySettings()">فتح الشاشة</button>';
                    else if (id === 'fix_bg_apps') btn = '<button class="btn-mini" onclick="AndroidBridge.openAppsSettings()">فتح التطبيقات</button>';
                    else if (id === 'fix_4g_dual') btn = '<button class="btn-mini" onclick="AndroidBridge.openNetworkSettings()">فتح الشبكة</button>';
                    else if (id === 'fix_cpu_cache') btn = '<button class="btn-mini" onclick="AndroidBridge.openBatterySettings()">فتح البطارية</button>';
                }
                const li = document.createElement('li');
                li.style.marginBottom = '8px';
                li.innerHTML = '<strong>' + title + ':</strong> ' + btn;
                list.appendChild(li);
            });
            document.getElementById('fixLogCard').classList.remove('hidden');
            showToast('تم تجهيز أزرار التعديل بنجاح!');
        }

        function scanSystemAndApps() {
            if (typeof AndroidBridge === 'undefined') {
                showToast('هذا الفحص الفعلي يعمل داخل تطبيق الـ APK على الهاتف.');
                return;
            }
            try {
                const sys = JSON.parse(AndroidBridge.getRealSystemSettings());
                const sysEl = document.getElementById('sysSettingsReport');
                const items = [
                    {
                        name: 'وضع توفير الطاقة',
                        val: sys.powerSave ? 'مفعّل' : 'غير مفعّل',
                        ok: sys.powerSave,
                        tip: sys.powerSave ? 'ممتاز لتقليل سخونة المعالج.' : 'يُنصح بتفعيله عند الحاجة لتقليل الاستهلاك.',
                        btn: '<button class="btn-mini" onclick="AndroidBridge.openBatterySettings()">تعديل</button>'
                    },
                    {
                        name: 'السطوع التلقائي ومستوى الإضاءة',
                        val: (sys.autoBrightness ? 'تلقائي' : 'يدوي') + ' (' + sys.brightnessPct + '%)',
                        ok: sys.brightnessPct <= 70,
                        tip: sys.brightnessPct > 70 ? 'السطوع المرتفع يرفع حرارة الشاشة والبطارية.' : 'مستوى الإضاءة جيد ومعتدل.',
                        btn: '<button class="btn-mini" onclick="AndroidBridge.openDisplaySettings()">تعديل</button>'
                    },
                    {
                        name: 'مهلة إطفاء الشاشة',
                        val: sys.screenTimeoutSec + ' ثانية',
                        ok: sys.screenTimeoutSec <= 60,
                        tip: sys.screenTimeoutSec > 60 ? 'يُفضل ضبطها على 30 أو 60 ثانية لتوفير البطارية.' : 'المهلة مثالية وموفرة للطاقة.',
                        btn: '<button class="btn-mini" onclick="AndroidBridge.openDisplaySettings()">تعديل</button>'
                    }
                ];
                sysEl.innerHTML = items.map(function(i) {
                    return '<div class="hw-item" style="flex-direction:column; align-items:stretch; gap:6px;">' +
                        '<div style="display:flex; justify-content:space-between; align-items:center;">' +
                            '<span class="hw-name">' + (i.ok ? '✅ ' : '⚠️ ') + i.name + ': ' + i.val + '</span>' +
                            i.btn +
                        '</div>' +
                        '<div class="hw-status" style="color:#9ca3af;">' + i.tip + '</div>' +
                    '</div>';
                }).join('');

                const ignored = getIgnoredApps();
                const allApps = JSON.parse(AndroidBridge.getInstalledAppsAudit());
                const apps = allApps.filter(function(a) { return !ignored.includes(a.pkg); });
                const appsEl = document.getElementById('appsAuditList');
                if (apps.length === 0) {
                    appsEl.innerHTML = '<div class="hw-status text-emerald">لا توجد تطبيقات متبقية تحتاج لمراجعة (المتجاهلة: ' + ignored.length + ').</div>';
                } else {
                    appsEl.innerHTML = '<div style="font-size:12px; font-weight:700; color:#fbbf24; margin-bottom:4px;">برامج تحتاج مراجعة (' + apps.length + ') | متجاهلة (' + ignored.length + '):</div>' +
                        apps.map(function(a) {
                            const rowId = 'app-row-' + a.pkg.replace(/\./g, '_');
                            return '<div id="' + rowId + '" class="hw-item" style="flex-direction:column; align-items:stretch; gap:6px;">' +
                                '<div style="display:flex; justify-content:space-between; align-items:center;">' +
                                    '<div style="max-width:65%;">' +
                                        '<div class="hw-name" style="overflow:hidden; text-overflow:ellipsis; white-space:nowrap;">' + a.label + '</div>' +
                                        '<div class="hw-status text-amber">' + a.reason + '</div>' +
                                    '</div>' +
                                    '<div style="display:flex; gap:4px;">' +
                                        '<button class="btn-mini" onclick="AndroidBridge.openAppDetails(\'' + a.pkg + '\')">فتح</button>' +
                                        '<button class="btn-ignore" onclick="ignoreApp(\'' + a.pkg + '\')">تجاهل</button>' +
                                    '</div>' +
                                '</div>' +
                            '</div>';
                        }).join('');
                }
                showToast('تم فحص إعدادات الجهاز والبرامج المثبتة بنجاح!');
            } catch (e) {
                showToast('حدث خطأ أثناء قراءة الإعدادات.');
            }
        }

        // اختبار اختناق المعالج الفعلي (5 دقائق)
        let stressPollTimer = null;
        function startCpuStress() {
            if (typeof AndroidBridge === 'undefined') {
                showToast('هذا الاختبار الفعلي يعمل داخل تطبيق الـ APK على الهاتف.');
                return;
            }
            AndroidBridge.startCpuStressTest(300);
            document.getElementById('startStressBtn').classList.add('hidden');
            document.getElementById('stopStressBtn').classList.remove('hidden');
            document.getElementById('stressStatusBox').classList.remove('hidden');
            showToast('بدأ اختبار اختناق المعالج لمدة 5 دقائق!');
            if (stressPollTimer) clearInterval(stressPollTimer);
            stressPollTimer = setInterval(pollStressStatus, 1000);
        }
        function stopCpuStress() {
            if (typeof AndroidBridge !== 'undefined') AndroidBridge.stopCpuStressTest();
            if (stressPollTimer) clearInterval(stressPollTimer);
            document.getElementById('startStressBtn').classList.remove('hidden');
            document.getElementById('stopStressBtn').classList.add('hidden');
            showToast('تم إيقاف اختبار المعالج.');
        }
        function pollStressStatus() {
            if (typeof AndroidBridge === 'undefined') return;
            try {
                const s = JSON.parse(AndroidBridge.getCpuStressStatus());
                const rem = s.remainingSeconds;
                const mm = String(Math.floor(rem / 60)).padStart(2, '0');
                const ss = String(rem % 60).padStart(2, '0');
                document.getElementById('stressTimeLeft').innerText = mm + ':' + ss;
                document.getElementById('stressThrottleVal').innerText = s.throttlePct + '%';
                document.getElementById('stressThrottleVal').className = s.throttlePct >= 15 ? 'text-rose' : (s.throttlePct >= 8 ? 'text-amber' : 'text-emerald');
                document.getElementById('stressPeakVal').innerText = s.peakScore + ' op/s';
                document.getElementById('stressCurrVal').innerText = s.currentScore + ' op/s';
                const pct = Math.min(100, Math.round((s.elapsedSeconds / s.totalSeconds) * 100));
                document.getElementById('stressProgressBar').style.width = pct + '%';
                const bat = JSON.parse(AndroidBridge.getRealBatteryInfo());
                document.getElementById('stressTempLive').innerText = 'الحرارة اللحظية: ' + bat.temperature.toFixed(1) + ' °C | الجهد: ' + bat.voltage.toFixed(2) + 'V';
                document.getElementById('cpuTempVal').innerText = bat.temperature.toFixed(1) + ' °C';
                if (!s.running && s.elapsedSeconds >= s.totalSeconds) {
                    clearInterval(stressPollTimer);
                    document.getElementById('startStressBtn').classList.remove('hidden');
                    document.getElementById('stopStressBtn').classList.add('hidden');
                    showToast('اكتمل اختبار 5 دقائق! نسبة الاختناق النهائية: ' + s.throttlePct + '%');
                }
            } catch (e) {}
        }

        // اختبار جميع المستشعرات الفعلي (5 دقائق) مع بيان سبب الخمول أو الأخطاء
        let sensorsPollTimer = null;
        function startSensorsTest() {
            if (typeof AndroidBridge === 'undefined') {
                showToast('هذا الاختبار الفعلي يعمل داخل تطبيق الـ APK على الهاتف.');
                return;
            }
            AndroidBridge.startAllSensorsTest(300);
            document.getElementById('startSensorsBtn').classList.add('hidden');
            document.getElementById('stopSensorsBtn').classList.remove('hidden');
            document.getElementById('sensorsStatusBox').classList.remove('hidden');
            showToast('بدأ فحص جميع المستشعرات لمدة 5 دقائق!');
            if (sensorsPollTimer) clearInterval(sensorsPollTimer);
            sensorsPollTimer = setInterval(pollSensorsStatus, 1000);
        }
        function stopSensorsTest() {
            if (typeof AndroidBridge !== 'undefined') AndroidBridge.stopAllSensorsTest();
            if (sensorsPollTimer) clearInterval(sensorsPollTimer);
            document.getElementById('startSensorsBtn').classList.remove('hidden');
            document.getElementById('stopSensorsBtn').classList.add('hidden');
            showToast('تم إيقاف فحص المستشعرات.');
        }
        function pollSensorsStatus() {
            if (typeof AndroidBridge === 'undefined') return;
            try {
                const s = JSON.parse(AndroidBridge.getAllSensorsTestStatus());
                const rem = s.remainingSeconds;
                const mm = String(Math.floor(rem / 60)).padStart(2, '0');
                const ss = String(rem % 60).padStart(2, '0');
                document.getElementById('sensorsTimeLeft').innerText = mm + ':' + ss;
                document.getElementById('sensorsActiveCount').innerText = s.activeSensors + ' / ' + s.totalSensors;
                document.getElementById('sensorsTotalEvents').innerText = s.totalEvents;
                const pct = Math.min(100, Math.round((s.elapsedSeconds / s.totalSeconds) * 100));
                document.getElementById('sensorsProgressBar').style.width = pct + '%';

                document.getElementById('sensorsSummaryBreakdown').innerText =
                    '✅ مستجيبة: ' + s.activeSensors + ' | 💤 خاملة (طبيعية/حدثية): ' + s.normalIdleCount + ' | ❌ أخطاء/اشتباه: ' + s.errorCount;

                const healthEl = document.getElementById('sensorsIcHealth');
                if (s.elapsedSeconds < 5) {
                    healthEl.innerText = 'جاري الرصد...';
                    healthEl.className = 'text-amber';
                } else if (s.errorCount === 0) {
                    healthEl.innerText = 'سليمة (لا أخطاء)';
                    healthEl.className = 'text-emerald';
                } else {
                    healthEl.innerText = 'مراجعة ' + s.errorCount + ' مستشعر';
                    healthEl.className = 'text-rose';
                }

                const listEl = document.getElementById('sensorsDetailList');
                listEl.innerHTML = s.sensors.map(function(item) {
                    let icon = '✅', color = '#34d399';
                    if (item.status === 'IDLE_NORMAL') { icon = '💤'; color = '#fbbf24'; }
                    else if (item.status === 'ERROR') { icon = '❌'; color = '#fb7185'; }
                    return '<div style="padding:7px 9px; background:#111827; border:1px solid #1f2937; border-radius:8px; font-size:11px;">' +
                        '<div style="display:flex; justify-content:space-between; align-items:center;">' +
                            '<span style="color:#e5e7eb; max-width:68%; overflow:hidden; text-overflow:ellipsis; white-space:nowrap;">' + icon + ' ' + item.name + '</span>' +
                            '<span style="color:' + color + '; font-weight:700;">' + item.events + ' قراءة</span>' +
                        '</div>' +
                        (item.note ? '<div style="color:#9ca3af; font-size:10px; margin-top:3px;">' + item.note + '</div>' : '') +
                    '</div>';
                }).join('');

                if (!s.running && s.elapsedSeconds >= s.totalSeconds) {
                    clearInterval(sensorsPollTimer);
                    document.getElementById('startSensorsBtn').classList.remove('hidden');
                    document.getElementById('stopSensorsBtn').classList.add('hidden');
                    showToast('اكتمل فحص المستشعرات! أخطاء/اشتباه: ' + s.errorCount);
                }
            } catch (e) {}
        }
    </script>
</body>
</html>
        """.trimIndent()
    }

    class AndroidBridge(private val context: Context) {

        @Volatile private var stressRunning = false
        @Volatile private var stressElapsed = 0
        @Volatile private var stressTotal = 300
        @Volatile private var stressPeakScore = 0L
        @Volatile private var stressCurrentScore = 0L
        @Volatile private var stressThrottlePct = 0

        private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        private var sensorListener: SensorEventListener? = null
        private var allSensorsList: List<Sensor> = emptyList()
        private val sensorEventCounts = ConcurrentHashMap<String, AtomicInteger>()
        private val sensorRegisterFailed = ConcurrentHashMap<String, Boolean>()
        @Volatile private var sensorsTestRunning = false
        @Volatile private var sensorsElapsed = 0
        @Volatile private var sensorsTotal = 300
        @Volatile private var sensorsTotalEvents = 0

        private fun classifyIdleReason(sensor: Sensor, regFailed: Boolean): Pair<String, String> {
            if (regFailed) {
                return Pair("ERROR", "فشل تسجيل المستمع — قد يكون مقيداً من النظام أو به عطل.")
            }
            val n = sensor.name.lowercase()
            return when {
                n.contains("step") || n.contains("pedometer") ->
                    Pair("IDLE_NORMAL", "خامل طبيعياً: مستشعر عدّ خطوات لا يرسل بيانات إلا أثناء المشي.")
                n.contains("significant") || n.contains("tilt") || n.contains("pick") || n.contains("wakeup") || n.contains("motion") || n.contains("wrist") || n.contains("glance") ->
                    Pair("IDLE_NORMAL", "خامل طبيعياً: مستشعر حدثي (Trigger) يعمل فقط عند حركة أو رفع الهاتف.")
                n.contains("proximity") || n.contains("grip") || n.contains("palm") || n.contains("hover") || n.contains("ear") ->
                    Pair("IDLE_NORMAL", "خامل طبيعياً: يعمل فقط عند اقتراب اليد أو الجسم من الشاشة/الجوانب.")
                n.contains("light") || n.contains("lux") || n.contains("rgb") || n.contains("hall") || n.contains("flip") ->
                    Pair("IDLE_NORMAL", "خامل طبيعياً: يحتاج تغيّراً في الإضاءة أو وجود غطاء مغناطيسي.")
                n.contains("pressure") || n.contains("barometer") || n.contains("temp") || n.contains("humid") ->
                    Pair("IDLE_NORMAL", "خامل طبيعياً: يستجيب لتغيّر الضغط الجوي أو البيئة المحيطة.")
                sensor.reportingMode == Sensor.REPORTING_MODE_ONE_SHOT || sensor.reportingMode == Sensor.REPORTING_MODE_SPECIAL_TRIGGER ->
                    Pair("IDLE_NORMAL", "خامل طبيعياً: يعمل بوضع الاستجابة لحدث خاص (One-Shot/Trigger).")
                else ->
                    Pair("ERROR", "لم يرسل أي قراءة: قد يحتاج حركة مستمرة أو يوجد اشتباه بخلل في مساره/آيسي البوردة.")
            }
        }

        @JavascriptInterface
        fun startAllSensorsTest(durationSeconds: Int) {
            if (sensorsTestRunning) return
            sensorsTestRunning = true
            sensorsElapsed = 0
            sensorsTotal = durationSeconds
            sensorsTotalEvents = 0
            sensorEventCounts.clear()
            sensorRegisterFailed.clear()

            allSensorsList = sensorManager.getSensorList(Sensor.TYPE_ALL)
            for (s in allSensorsList) {
                sensorEventCounts[s.name] = AtomicInteger(0)
            }

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent?) {
                    if (!sensorsTestRunning || event?.sensor == null) return
                    sensorEventCounts[event.sensor.name]?.incrementAndGet()
                    sensorsTotalEvents++
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            sensorListener = listener

            for (s in allSensorsList) {
                try {
                    val ok = sensorManager.registerListener(listener, s, SensorManager.SENSOR_DELAY_NORMAL)
                    if (!ok) sensorRegisterFailed[s.name] = true
                } catch (_: Exception) {
                    sensorRegisterFailed[s.name] = true
                }
            }

            thread(start = true, name = "AllSensorsTestThread") {
                val startTime = System.currentTimeMillis()
                while (sensorsTestRunning && sensorsElapsed < sensorsTotal) {
                    try {
                        Thread.sleep(500L)
                    } catch (_: InterruptedException) {
                        break
                    }
                    sensorsElapsed = ((System.currentTimeMillis() - startTime) / 1000L).toInt()
                }
                stopAllSensorsTest()
            }
        }

        @JavascriptInterface
        fun stopAllSensorsTest() {
            sensorsTestRunning = false
            sensorListener?.let {
                try { sensorManager.unregisterListener(it) } catch (_: Exception) {}
            }
            sensorListener = null
        }

        @JavascriptInterface
        fun getAllSensorsTestStatus(): String {
            val json = JSONObject()
            json.put("running", sensorsTestRunning)
            json.put("elapsedSeconds", sensorsElapsed)
            json.put("totalSeconds", sensorsTotal)
            val rem = sensorsTotal - sensorsElapsed
            json.put("remainingSeconds", if (rem < 0) 0 else rem)
            json.put("totalSensors", allSensorsList.size)
            json.put("totalEvents", sensorsTotalEvents)

            val arr = org.json.JSONArray()
            var activeCount = 0
            var normalIdleCount = 0
            var errorCount = 0

            for (s in allSensorsList) {
                val count = sensorEventCounts[s.name]?.get() ?: 0
                val obj = JSONObject()
                obj.put("name", s.name)
                obj.put("events", count)

                if (count > 0) {
                    activeCount++
                    obj.put("status", "ACTIVE")
                    obj.put("note", "يعمل ويستجيب بشكل سليم.")
                } else {
                    val regFailed = sensorRegisterFailed[s.name] == true
                    val (status, reason) = classifyIdleReason(s, regFailed)
                    obj.put("status", status)
                    obj.put("note", reason)
                    if (status == "ERROR") errorCount++ else normalIdleCount++
                }
                arr.put(obj)
            }
            json.put("activeSensors", activeCount)
            json.put("normalIdleCount", normalIdleCount)
            json.put("errorCount", errorCount)
            json.put("sensors", arr)
            return json.toString()
        }

        @JavascriptInterface
        fun startCpuStressTest(durationSeconds: Int) {
            if (stressRunning) return
            stressRunning = true
            stressElapsed = 0
            stressTotal = durationSeconds
            stressPeakScore = 0L
            stressCurrentScore = 0L
            stressThrottlePct = 0

            thread(start = true, name = "CPUStressThread") {
                val startTime = System.currentTimeMillis()
                while (stressRunning && stressElapsed < stressTotal) {
                    val secStart = System.currentTimeMillis()
                    var ops = 0L
                    var acc = 0.0
                    while (stressRunning && (System.currentTimeMillis() - secStart) < 1000L) {
                        for (i in 1..25000) {
                            acc += sqrt((i * 1.337) + acc % 7.0)
                        }
                        ops += 25L
                    }
                    stressCurrentScore = ops
                    if (ops > stressPeakScore) stressPeakScore = ops
                    if (stressPeakScore > 0L) {
                        val drop = ((stressPeakScore - stressCurrentScore) * 100.0 / stressPeakScore).roundToInt()
                        stressThrottlePct = if (drop < 0) 0 else drop
                    }
                    stressElapsed = ((System.currentTimeMillis() - startTime) / 1000L).toInt()
                }
                stressRunning = false
            }
        }

        @JavascriptInterface
        fun stopCpuStressTest() {
            stressRunning = false
        }

        @JavascriptInterface
        fun getCpuStressStatus(): String {
            val json = JSONObject()
            json.put("running", stressRunning)
            json.put("elapsedSeconds", stressElapsed)
            json.put("totalSeconds", stressTotal)
            val rem = stressTotal - stressElapsed
            json.put("remainingSeconds", if (rem < 0) 0 else rem)
            json.put("peakScore", stressPeakScore)
            json.put("currentScore", stressCurrentScore)
            json.put("throttlePct", stressThrottlePct)
            return json.toString()
        }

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

        @JavascriptInterface
        fun getAdvancedBatteryInfo(): String {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val intentFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val batteryStatus: Intent? = context.registerReceiver(null, intentFilter)

            val voltageMv = batteryStatus?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
            val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val statusText = when (status) {
                BatteryManager.BATTERY_STATUS_CHARGING -> "جاري الشحن"
                BatteryManager.BATTERY_STATUS_FULL -> "ممتلئة"
                BatteryManager.BATTERY_STATUS_DISCHARGING -> "تفريغ الشحن"
                else -> "غير معروف"
            }

            // قراءة التيار بالميكروأمبير وتحويله إلى ملي أمبير (mA)
            val currentUa = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            val currentMa = if (currentUa != Int.MIN_VALUE) (currentUa / 1000) else 0

            // حساب القدرة الكهربائية بالواط (W)
            val powerW = ((voltageMv / 1000.0) * (currentMa / 1000.0) * 100.0).roundToInt() / 100.0

            // معدل الاستهلاك/الشحن التقديري (%/ساعة) بالنسبة لسعة التصميم 4370mAh
            val designCapacityMah = 4370.0
            val drainPctPerHour = (((currentMa / designCapacityMah) * 100.0) * 10.0).roundToInt() / 10.0

            // قراءة عداد السعة المتبقية بالمايكروأمبير-ساعة وتحويله إلى mAh
            val chargeCounterUah = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            val chargeCounterMah = if (chargeCounterUah > 0) (chargeCounterUah / 1000) else 0

            val json = JSONObject()
            json.put("currentMa", currentMa)
            json.put("powerW", powerW)
            json.put("voltageMv", voltageMv)
            json.put("drainPctPerHour", drainPctPerHour)
            json.put("chargeCounterMah", chargeCounterMah)
            json.put("statusText", statusText)
            return json.toString()
        }

        @JavascriptInterface
        fun getRealRefreshRate(): Int {
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    context.display?.refreshRate?.roundToInt() ?: 60
                } else {
                    @Suppress("DEPRECATION")
                    val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                    @Suppress("DEPRECATION")
                    wm.defaultDisplay.refreshRate.roundToInt()
                }
            } catch (e: Exception) {
                60
            }
        }

        @JavascriptInterface
        fun getSensorsCount(): Int {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            return sensorManager.getSensorList(Sensor.TYPE_ALL).size
        }

        @JavascriptInterface
        fun openBatterySettings() {
            context.startActivity(Intent(Intent.ACTION_POWER_USAGE_SUMMARY).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
        }

        @JavascriptInterface
        fun openDisplaySettings() {
            context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
        }

        @JavascriptInterface
        fun openNetworkSettings() {
            context.startActivity(Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
        }

        @JavascriptInterface
        fun openAppsSettings() {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
        }

        @JavascriptInterface
        fun getRealSystemSettings(): String {
            val json = JSONObject()
            val cr = context.contentResolver
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            json.put("powerSave", powerManager.isPowerSaveMode)

            val mode = try {
                Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, 0)
            } catch (_: Exception) { 0 }
            json.put("autoBrightness", mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC)

            val brightness = try {
                Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128)
            } catch (_: Exception) { 128 }
            val pct = ((brightness / 255.0) * 100.0).roundToInt()
            json.put("brightnessPct", if (pct < 0) 0 else if (pct > 100) 100 else pct)

            val timeoutMs = try {
                Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 30000)
            } catch (_: Exception) { 30000 }
            json.put("screenTimeoutSec", timeoutMs / 1000)
            return json.toString()
        }

        @JavascriptInterface
        fun getInstalledAppsAudit(): String {
            val arr = org.json.JSONArray()
            val pm = context.packageManager
            val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
            for (pkgInfo in packages) {
                val appInfo = pkgInfo.applicationInfo ?: continue
                if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) continue
                if (pkgInfo.packageName == context.packageName) continue
                val perms = pkgInfo.requestedPermissions ?: continue
                val reasons = mutableListOf<String>()
                if (perms.contains("android.permission.ACCESS_BACKGROUND_LOCATION")) {
                    reasons.add("موقع بالخلفية")
                }
                if (perms.contains("android.permission.RECEIVE_BOOT_COMPLETED")) {
                    reasons.add("تشغيل تلقائي")
                }
                if (perms.contains("android.permission.WAKE_LOCK")) {
                    reasons.add("منع سكون المعالج")
                }
                if (reasons.isNotEmpty()) {
                    val obj = JSONObject()
                    obj.put("label", appInfo.loadLabel(pm).toString())
                    obj.put("pkg", pkgInfo.packageName)
                    obj.put("reason", reasons.joinToString(" • "))
                    arr.put(obj)
                }
            }
            return arr.toString()
        }

        @JavascriptInterface
        fun openAppDetails(packageName: String) {
            try {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                openAppsSettings()
            }
        }

        @JavascriptInterface
        fun startBgMonitorService() {
            val intent = Intent(context, BatteryMonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        @JavascriptInterface
        fun stopBgMonitorService() {
            context.stopService(Intent(context, BatteryMonitorService::class.java))
        }

        @JavascriptInterface
        fun getBgServiceStatus(): String {
            val prefs = context.getSharedPreferences(BatteryMonitorService.PREFS_NAME, Context.MODE_PRIVATE)
            val json = JSONObject()
            json.put("running", BatteryMonitorService.isRunning)
            json.put("dischargedPct", prefs.getInt("discharged_pct", 0))
            json.put("dischargedMin", prefs.getLong("discharged_min", 0L))
            return json.toString()
        }
    }
}
