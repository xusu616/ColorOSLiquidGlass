package net.z841973620.colorosliquidglass.hook

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import io.github.libxposed.api.XposedModule
import net.z841973620.colorosliquidglass.BuildConfig
import net.z841973620.colorosliquidglass.GlassConfig
import net.z841973620.colorosliquidglass.config.ConfigTransfer
import net.z841973620.colorosliquidglass.diagnostics.DiagnosticStore
import net.z841973620.colorosliquidglass.diagnostics.HookLedger
import org.json.JSONArray
import org.json.JSONObject
import java.lang.reflect.Executable
import java.util.function.Supplier

/** 每个宿主进程一份记录；仅在页面请求时序列化并通过 Binder 上报。 */
object HookDiagnostics {
    private val ledger = HookLedger()
    private val startedAt = System.currentTimeMillis()
    private var packageName = ""
    private var route = "尚未选择"
    private var context: Context? = null
    private var preferences: Supplier<SharedPreferences?>? = null
    private lateinit var worker: Handler

    @JvmStatic @Synchronized
    fun begin(pkg: String, module: XposedModule, source: Supplier<SharedPreferences?>) {
        preferences = source
        if (packageName.isNotEmpty()) return
        packageName = pkg
        worker = Handler(HandlerThread("ColgDiagnostics").apply { start() }.looper)
        // PackageLoaded 可能发生在 Application.attach 前，后续 ClassLoader 回调也可能发生在它之后。
        try {
            module.hook(Application::class.java.getDeclaredMethod("attach", Context::class.java))
                .intercept { chain ->
                    val result = chain.proceed()
                    connect(chain.thisObject as Application, module)
                    result
                }
            val current = Class.forName("android.app.ActivityThread")
                .getDeclaredMethod("currentApplication").invoke(null) as Application?
            if (current != null) connect(current, module)
        } catch (error: Throwable) {
            // 诊断设施是可选边界；它失败不能中止 Launcher/SystemUI 的功能 Hook。
            warning("诊断通信初始化失败", error)
            module.log(5, HookContext.TAG, "Diagnostics connection unavailable", error)
        }
    }

    @Synchronized
    private fun connect(app: Application, module: XposedModule) {
        if (context != null || app.packageName != packageName) return
        try {
            app.registerReceiver(object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    val id = intent.getStringExtra("requestId") ?: return
                    if (id.length > 64) return
                    try {
                        val report = snapshot(app, id)
                        val result = app.contentResolver.call(DiagnosticStore.URI, "report", packageName,
                            Bundle().apply { putString("report", report.toString()) })
                        check(result?.getBoolean("saved") == true) { "Diagnostics provider did not acknowledge" }
                    } catch (error: Exception) {
                        module.log(5, HookContext.TAG, "Diagnostics report failed", error)
                    }
                }
            }, IntentFilter(DiagnosticStore.ACTION), DiagnosticStore.PERMISSION, worker, Context.RECEIVER_EXPORTED)
            context = app
        } catch (error: RuntimeException) {
            warning("诊断请求接收器注册失败", error)
            module.log(5, HookContext.TAG, "Diagnostics receiver unavailable", error)
        }
    }

    @JvmStatic @Synchronized fun route(value: String) { route = value }

    fun key(executable: Executable): String =
        "${System.identityHashCode(executable.declaringClass.classLoader)}:${HookLedger.descriptor(executable)}"

    fun registered(executable: Executable, source: String) {
        ledger.record(HookLedger.Entry(key(executable), executable.toString(), HookLedger.descriptor(executable),
            source, "installed"))
    }

    fun failed(executable: Executable, source: String, error: Throwable) {
        ledger.record(HookLedger.Entry(key(executable), executable.toString(), HookLedger.descriptor(executable),
            source, "failed", errorDescription(error)))
    }

    fun missing(target: String, source: String, error: Throwable? = null) {
        ledger.record(HookLedger.Entry("missing:$source:$target", target, "", source, "missing",
            error?.let(::errorDescription) ?: "没有匹配的非桥接、非 synthetic 方法"))
    }

    fun invoked(key: String) = ledger.invoked(key)

    fun resolved(target: String, source: String) = ledger.remove("missing:$source:$target")

    fun warning(message: String, error: Throwable? = null) {
        // 同一警告保留最新原因，避免绘制回调反复失败导致记录无限增长。
        val lookupFailure = error is ClassNotFoundException || error is NoSuchMethodException
        ledger.record(HookLedger.Entry("warning:$message", message, "", "运行/兼容性日志",
            if (lookupFailure) "missing" else "warning",
            error?.let(::errorDescription).orEmpty()))
    }

    fun source(): String = Throwable().stackTrace.firstOrNull {
        it.className.startsWith("net.z841973620.colorosliquidglass.hook.") &&
            !it.className.startsWith(HookContext::class.java.name) &&
            !it.className.startsWith(HookRegistrations::class.java.name) && it.className != javaClass.name
    }?.let { "${it.className.substringAfterLast('.')}.${it.methodName}:${it.lineNumber}" } ?: "HookContext"

    private fun errorDescription(error: Throwable): String =
        generateSequence(error) { it.cause?.takeIf { cause -> cause !== it } }.take(4)
            .joinToString("\n") { "${it.javaClass.name}: ${it.message.orEmpty()}" }.take(2000)

    @Synchronized
    private fun snapshot(app: Application, requestId: String): JSONObject {
        val host = app.packageManager.getPackageInfo(packageName, 0)
        val report = JSONObject().put("schemaVersion", 1).put("package", packageName).put("process", Application.getProcessName())
            .put("pid", Process.myPid()).put("startedAt", startedAt).put("requestId", requestId)
            .put("moduleVersion", BuildConfig.VERSION_NAME).put("moduleCode", BuildConfig.VERSION_CODE)
            .put("buildId", BuildConfig.DIAGNOSTICS_BUILD_ID)
            .put("hostVersion", "${host.versionName} (${host.longVersionCode})")
            .put("android", "${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT}")
            .put("systemBuild", Build.DISPLAY).put("colorOsMajor", ColorOsVersion.majorVersion())
            .put("flavor", ColorOsVersion.detect().name).put("route", route)
        try {
            val prefs = preferences?.get()
            if (prefs == null) report.put("configError", "远程配置不可用，功能 Hook 正在使用默认参数")
            else report.put("config", ConfigTransfer.values(GlassConfig.read(prefs)))
                .put("configUpdatedAt", prefs.getLong("updated_at", 0L))
        } catch (error: RuntimeException) {
            report.put("configError", errorDescription(error))
        }
        val entries = JSONArray()
        for (entry in ledger.snapshot()) {
            entries.put(JSONObject().put("key", entry.key).put("target", entry.target)
                .put("descriptor", entry.descriptor).put("source", entry.source)
                .put("state", entry.state).put("detail", entry.detail).put("invoked", entry.invoked))
        }
        return report.put("entries", entries)
    }
}
