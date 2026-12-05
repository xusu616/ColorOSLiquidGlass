package net.z841973620.colorosliquidglass.diagnostics

import org.json.JSONObject

/** IPC 边界校验：拒绝伪造身份和不完整报告，避免坏数据进入页面的持久存储。 */
object DiagnosticReport {
    val PACKAGES = listOf("com.android.launcher", "com.android.systemui")

    fun validateCaller(packageName: String?, reportedPid: Int, callerPackages: List<String>, callerPid: Int) {
        require(packageName in PACKAGES && packageName in callerPackages) { "Caller is not the reported host" }
        require(reportedPid == callerPid) { "Reported PID does not match Binder caller" }
    }

    fun validate(report: JSONObject) {
        require(report.get("schemaVersion") == 1) { "Unsupported diagnostics schema" }
        for (key in listOf("package", "process", "requestId", "moduleVersion", "buildId", "hostVersion",
            "android", "systemBuild", "flavor", "route")) {
            require(report.get(key) is String) { "$key must be a string" }
        }
        for (key in listOf("pid", "startedAt", "moduleCode", "colorOsMajor")) {
            require(report.get(key) is Number) { "$key must be a number" }
        }
        val pkg = report.getString("package")
        val process = report.getString("process")
        require(pkg in PACKAGES && (process == pkg || process.startsWith("$pkg:"))) { "Unexpected host process" }
        if (report.has("configError")) require(report.get("configError") is String)
        else {
            require(report.getJSONObject("config").get("enabled") is Boolean)
            require(report.get("configUpdatedAt") is Number)
        }
        val entries = report.getJSONArray("entries")
        for (index in 0 until entries.length()) {
            val entry = entries.getJSONObject(index)
            for (key in listOf("key", "target", "descriptor", "source", "state", "detail")) {
                require(entry.get(key) is String) { "Entry $key must be a string" }
            }
            require(entry.getString("state") in listOf("installed", "failed", "missing", "warning"))
            require(entry.get("invoked") is Boolean)
        }
    }
}
