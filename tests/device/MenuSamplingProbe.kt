package net.z841973620.colorosliquidglass.glass

import android.content.Context
import android.os.Looper
import android.os.SystemClock
import android.view.Choreographer
import android.view.View
import android.widget.FrameLayout
import net.z841973620.colorosliquidglass.GlassConfig
import net.z841973620.colorosliquidglass.hook.PopupViewWork

private class QueuedMenuView(context: Context) : View(context) {
    val callbacks = mutableListOf<Runnable>()
    override fun post(action: Runnable): Boolean = callbacks.add(action)
    override fun removeCallbacks(action: Runnable): Boolean = callbacks.remove(action)
}

/** No real Launcher windows are opened; inspect the production pump and lifecycle queue. */
fun main() {
    if (Looper.myLooper() == null) Looper.prepareMainLooper()
    val threadClass = Class.forName("android.app.ActivityThread")
    val thread = threadClass.getMethod("systemMain").invoke(null)
    val context = threadClass.getMethod("getSystemContext").invoke(thread) as Context
    val root = FrameLayout(context)
    val host = object : View(context) {
        override fun isAttachedToWindow() = true
    }
    root.addView(host)
    host.layout(0, 0, 128, 64)
    host.tag = "colg_desktop_popup"
    val type = BackdropCapture::class.java
    val schedulerField = type.getDeclaredField("popupFrameScheduler").apply { isAccessible = true }
    val defaultScheduler = schedulerField.get(null)
    val scheduled = mutableMapOf<Choreographer.FrameCallback, Long>()
    schedulerField.set(null, object : BackdropCapture.FrameScheduler {
        override fun postFrameCallbackDelayed(callback: Choreographer.FrameCallback, delayMillis: Long) {
            scheduled[callback] = delayMillis
        }

        override fun removeFrameCallback(callback: Choreographer.FrameCallback) {
            scheduled.remove(callback)
        }
    })
    try {
        host.background = GlassDrawable(host, GlassConfig().apply { menuBackdropFps = 0 })
        val captures = type.getDeclaredField("CAPTURES").apply { isAccessible = true }.get(null) as Map<*, *>
        val capture = captures[host]!!
        val cadence = type.getDeclaredField("desktopPopupCadence").apply { isAccessible = true }
            .get(capture) as PopupCaptureCadence
        val posted = type.getDeclaredField("desktopPopupPumpPosted").apply { isAccessible = true }
        val schedule = type.getDeclaredMethod("scheduleDesktopPopupPump").apply { isAccessible = true }
        cadence.started(SystemClock.elapsedRealtimeNanos(), 0, false, false)
        repeat(100) { schedule.invoke(capture) }
        check(!posted.getBoolean(capture) && scheduled.isEmpty()) {
            "Zero Hz queued an idle Choreographer callback"
        }
        type.getDeclaredMethod("prioritizeDesktopPopupOpenSampling").apply { isAccessible = true }.invoke(null)
        check(type.getDeclaredField("backBitmap").apply { isAccessible = true }.get(capture) == null) {
            "Drag release performed a synchronous popup capture before PreDraw"
        }
        check(posted.getBoolean(capture) && scheduled.values.single() == 0L) {
            "Explicit request did not restart traversal"
        }
        BackdropCapture.unregister(host)
        check(!posted.getBoolean(capture) && scheduled.isEmpty()) {
            "Unregister retained the popup pump"
        }
    } finally {
        schedulerField.set(null, defaultScheduler)
    }
    println("PASS: zero Hz has no idle callback, drag release coalesces, explicit request and cleanup")

    val work = PopupViewWork()
    val panel = QueuedMenuView(context)
    root.addView(panel)
    var calls = 0
    repeat(10) { work.post(panel, Runnable { calls++ }) }
    check(panel.callbacks.size == 1) { "Repeated install entry points did not coalesce" }
    work.cancelTree(root)
    check(panel.callbacks.isEmpty() && calls == 0) { "Closing retained pending child installs" }
    work.post(panel, Runnable { calls++ })
    panel.callbacks.removeAt(0).run()
    check(calls == 1)
    work.cancelTree(root)
    check(panel.callbacks.isEmpty())
    println("PASS: one pending task per panel, close cancels descendants, reopen runs once")
}
