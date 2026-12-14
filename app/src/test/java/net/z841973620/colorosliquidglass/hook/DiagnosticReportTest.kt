package net.z841973620.colorosliquidglass.hook

import net.z841973620.colorosliquidglass.diagnostics.DiagnosticReport
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertThrows
import org.junit.Test

class DiagnosticReportTest {
    @Test fun onlyTheReportedHostAndBinderPidMayWrite() {
        DiagnosticReport.validateCaller("com.android.launcher", 123, listOf("com.android.launcher"), 123)
        assertThrows(IllegalArgumentException::class.java) {
            DiagnosticReport.validateCaller("com.android.launcher", 123, listOf("unrelated.app"), 123)
        }
        assertThrows(IllegalArgumentException::class.java) {
            DiagnosticReport.validateCaller("com.android.systemui", 124, listOf("com.android.systemui"), 123)
        }
        assertThrows(IllegalArgumentException::class.java) {
            DiagnosticReport.validateCaller("unrelated.app", 123, listOf("unrelated.app"), 123)
        }
    }

    @Test fun incompleteOrWrongVersionReportsNeverReachStorage() {
        val report = JSONObject().put("schemaVersion", 1)
        for (key in listOf("package", "process")) report.put(key, "com.android.systemui")
        for (key in listOf("requestId", "moduleVersion", "buildId", "hostVersion", "android", "systemBuild", "flavor", "route")) report.put(key, "test")
        for (key in listOf("pid", "startedAt", "moduleCode", "colorOsMajor")) report.put(key, 123)
        report.put("configError", "remote preferences unavailable").put("entries", JSONArray())
        DiagnosticReport.validate(report)
        report.put("schemaVersion", 2)
        assertThrows(IllegalArgumentException::class.java) { DiagnosticReport.validate(report) }
        report.put("schemaVersion", 1).put("process", "another.process")
        assertThrows(IllegalArgumentException::class.java) { DiagnosticReport.validate(report) }
        report.put("process", "com.android.systemui").remove("entries")
        assertThrows(Exception::class.java) { DiagnosticReport.validate(report) }
    }
}
