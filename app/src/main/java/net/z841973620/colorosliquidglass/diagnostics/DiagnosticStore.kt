package net.z841973620.colorosliquidglass.diagnostics

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import org.json.JSONObject

object DiagnosticStore {
    const val AUTHORITY = "net.z841973620.colorosliquidglass.diagnostics"
    const val ACTION = "$AUTHORITY.REFRESH"
    const val PERMISSION = "$AUTHORITY.REQUEST"
    const val PREFS = "hook_diagnostics"
    val PACKAGES = DiagnosticReport.PACKAGES
    val URI: Uri = Uri.parse("content://$AUTHORITY")

    fun request(context: Context, requestId: String) {
        for (pkg in PACKAGES) {
            context.sendBroadcast(Intent(ACTION).setPackage(pkg).putExtra("requestId", requestId))
        }
    }

    fun reports(context: Context): List<JSONObject> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).all.values
            .map { JSONObject(it as String) }.sortedBy { it.getString("process") }
}

/** 只接收目标包所属 UID 的上报；没有对外读取或修改设置的接口。 */
class DiagnosticProvider : ContentProvider() {
    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        require(method == "report") { "Unsupported diagnostics operation" }
        val context = requireNotNull(context)
        val packages = context.packageManager.getPackagesForUid(Binder.getCallingUid()).orEmpty()
        require(arg in DiagnosticStore.PACKAGES && arg in packages) { "Caller is not the reported host" }
        val text = requireNotNull(extras?.getString("report"))
        require(text.toByteArray(Charsets.UTF_8).size <= 512 * 1024) { "Report exceeds Binder budget" }
        val report = JSONObject(text)
        DiagnosticReport.validate(report)
        require(report.getString("package") == arg)
        DiagnosticReport.validateCaller(arg, report.getInt("pid"), packages.toList(), Binder.getCallingPid())
        val process = report.getString("process")
        report.put("receivedAt", System.currentTimeMillis())
        check(context.getSharedPreferences(DiagnosticStore.PREFS, Context.MODE_PRIVATE)
            .edit().putString(process, report.toString()).commit()) { "Cannot persist diagnostics" }
        return Bundle().apply { putBoolean("saved", true) }
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?,
                       selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
}
