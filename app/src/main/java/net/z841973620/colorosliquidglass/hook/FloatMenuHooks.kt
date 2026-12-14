package net.z841973620.colorosliquidglass.hook

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.view.View
import android.view.View.OnLayoutChangeListener
import android.view.ViewGroup
import io.github.libxposed.api.XposedInterface
import net.z841973620.colorosliquidglass.glass.BehindDisplayCapture
import net.z841973620.colorosliquidglass.glass.GlassDrawable
import net.z841973620.colorosliquidglass.glass.GlassInstaller
import net.z841973620.colorosliquidglass.hook.HookContext.HookAction
import net.z841973620.colorosliquidglass.ipc.DesktopBackdropClient
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import androidx.core.view.isNotEmpty

/** SystemUI 悬浮应用菜单：安装玻璃、选择采样来源和释放任务。  */
internal class FloatMenuHooks(private val hooks: HookContext) {
    /** Delayed float-menu glass applies — cancelled on dismiss so they cannot reopen ashmem.  */
    private val pendingFloatMenuGlass = ArrayList<Runnable>()

    /**
     * Live float app-options menus run in SystemUI (WM Shell), not Launcher:
     * `FlexibleMenuManager` → `COUIIsolatedPopupListWindow`
     * (`RoundFrameLayout mMainMenuWrapper`).
     * Split-screen menus are intentionally skipped for now.
     */
    fun hookSystemUiFloatMenus(cl: ClassLoader) {
        hooks.after(
            "com.oplus.flexibletask.menu.FlexibleMenuManager", cl, "showPopupWindowMenu"
        ) { manager: Any? -> this.scheduleFlexibleMenuGlass(manager) }
        // Real addView happens in lambda$showPopupWindowMenu$3 — glass after that.
        try {
            val mgr = Class.forName(
                "com.oplus.flexibletask.menu.FlexibleMenuManager", false, cl
            )
            for (m in hooks.methods(mgr, "lambda\$showPopupWindowMenu*")) {
                val name = m.getName()
                if (m.isBridge() || m.isSynthetic()) continue
                if (!(name.contains("showPopupWindowMenu") || name.contains("lambda\$showPopupWindowMenu"))
                    || name == "showPopupWindowMenu"
                ) {
                    continue
                }
                hooks.hookOnce(m) { chain: XposedInterface.Chain? ->
                    val result = chain!!.proceed()
                    try {
                        if (hooks.menuStyleEnabled()) applyFlexibleMenuGlass(chain.getThisObject())
                    } catch (e: Throwable) {
                        hooks.log(
                            5,
                            HookContext.TAG,
                            "FlexibleMenuManager.$name glass failed",
                            e
                        )
                    }
                    result
                }
            }
        } catch (e: Throwable) {
            hooks.log(5, HookContext.TAG, "FlexibleMenuManager lambda glass hooks unavailable", e)
        }
        // Backup: prepareShowMainMenu runs right before WM.addView for float menus.
        hooks.after(
            "com.coui.appcompat.poplist.COUIIsolatedPopupListWindow", cl, "prepareShowMainMenu"
        ) { popup: Any? -> this.scheduleCOUIPopupListGlass(popup) }
        // Re-bind DESKTOP/APP when the float bounds update while the menu is open.
        hooks.after(
            "com.oplus.flexibletask.menu.FlexibleMenuManager",
            cl,
            "updateInfo",
            HookAction { manager: Any? ->
                try {
                    if (!hooks.menuStyleEnabled() || !DesktopBackdropClient.isReady()) return@HookAction
                    val popup = HookReflection.field(manager, "mPopupWindow")
                    val wrapper =
                        HookReflection.asView(HookReflection.field(popup, "mMainMenuWrapper"))
                    if (wrapper == null || !wrapper.isAttachedToWindow()) return@HookAction
                    if (!BehindDisplayCapture.isSysUiMenuGlass(wrapper)) return@HookAction
                    bindFloatMenuCapture(wrapper, manager)
                    GlassInstaller.forceCapture(wrapper)
                } catch (ignored: Throwable) {
                }
            })
        // ColorOS 16 dismiss API is dismissPopupWindowMenu (not dismiss/hide).
        hooks.after(
            "com.oplus.flexibletask.menu.FlexibleMenuManager", cl, "dismissPopupWindowMenu"
        ) { ignored: Any? -> this.stopFloatMenuAshmem(ignored) }
        hooks.after(
            "com.oplus.flexibletask.menu.FlexibleMenuManager", cl, "dismiss"
        ) { ignored: Any? -> this.stopFloatMenuAshmem(ignored) }
        hooks.after(
            "com.oplus.flexibletask.menu.FlexibleMenuManager", cl, "hidePopupWindow"
        ) { ignored: Any? -> this.stopFloatMenuAshmem(ignored) }
        hooks.after(
            "com.oplus.flexibletask.menu.FlexibleMenuManager", cl, "hide"
        ) { ignored: Any? -> this.stopFloatMenuAshmem(ignored) }
        hooks.after(
            "com.coui.appcompat.poplist.COUIIsolatedPopupListWindow", cl, "dismiss"
        ) { ignored: Any? -> this.stopFloatMenuAshmem(ignored) }
        hooks.after(
            "com.coui.appcompat.poplist.COUIIsolatedPopupListWindow",
            cl,
            "dismissAllowingStateLoss"
        ) { ignored: Any? -> this.stopFloatMenuAshmem(ignored) }
        hooks.after("android.widget.PopupWindow", cl, "dismiss") { popup: Any? ->
            try {
                if (popup != null && popup.javaClass.getName()
                        .contains("COUIIsolatedPopupListWindow")
                ) {
                    stopFloatMenuAshmem(popup)
                }
            } catch (ignored: Throwable) {
            }
        }
    }

    private fun cancelPendingFloatMenuGlass() {
        synchronized(pendingFloatMenuGlass) {
            for (r in pendingFloatMenuGlass) {
                hooks.mainHandler.removeCallbacks(r)
            }
            pendingFloatMenuGlass.clear()
        }
    }

    private fun trackFloatMenuGlass(r: Runnable?) {
        synchronized(pendingFloatMenuGlass) {
            pendingFloatMenuGlass.add(r!!)
        }
    }

    private fun stopFloatMenuAshmem(ignored: Any?) {
        try {
            cancelPendingFloatMenuGlass()
            BehindDisplayCapture.stopAllSessions()
        } catch (t: Throwable) {
            hooks.log(5, HookContext.TAG, "stopFloatMenuAshmem failed", t)
        }
    }

    private fun scheduleFlexibleMenuGlass(manager: Any?) {
        if (!hooks.menuStyleEnabled() || manager == null) return
        cancelPendingFloatMenuGlass()
        val epoch = DesktopBackdropClient.sessionEpoch()
        val apply = Runnable {
            try {
                if (DesktopBackdropClient.sessionEpoch() != epoch) return@Runnable
                applyFlexibleMenuGlass(manager)
            } catch (e: Throwable) {
                hooks.log(5, HookContext.TAG, "applyFlexibleMenuGlass failed", e)
            }
        }
        trackFloatMenuGlass(apply)
        hooks.mainHandler.post(apply)
        hooks.mainHandler.postDelayed(apply, 80L)
        hooks.mainHandler.postDelayed(apply, 220L)
        hooks.mainHandler.postDelayed(apply, 480L)
    }

    private fun applyFlexibleMenuGlass(manager: Any?) {
        if (!hooks.menuStyleEnabled() || manager == null) return
        var popup = HookReflection.field(manager, "mPopupWindow")
        if (popup == null) popup = HookReflection.invokeNoArgs(manager, "getPopupWindow")
        applyCouiPopupListGlass(popup, manager)
    }

    private fun scheduleCOUIPopupListGlass(popup: Any?) {
        if (!hooks.menuStyleEnabled() || popup == null) return
        cancelPendingFloatMenuGlass()
        val epoch = DesktopBackdropClient.sessionEpoch()
        val apply = Runnable {
            try {
                if (DesktopBackdropClient.sessionEpoch() != epoch) return@Runnable
                applyCouiPopupListGlass(popup, null)
            } catch (e: Throwable) {
                hooks.log(5, HookContext.TAG, "applyCouiPopupListGlass failed", e)
            }
        }
        trackFloatMenuGlass(apply)
        hooks.mainHandler.post(apply)
        hooks.mainHandler.postDelayed(apply, 80L)
        hooks.mainHandler.postDelayed(apply, 220L)
    }

    private fun applyCouiPopupListGlass(popup: Any?, flexibleManager: Any?) {
        if (!hooks.menuStyleEnabled() || popup == null) return
        try {
            HookReflection.invoke(
                popup,
                "setUseBackgroundBlur",
                arrayOf<Class<*>>(Boolean::class.javaPrimitiveType!!),
                false
            )
        } catch (ignored: Throwable) {
        }
        var resolvedWrapper = HookReflection.asView(HookReflection.field(popup, "mMainMenuWrapper"))
        var resolvedList = HookReflection.asView(HookReflection.field(popup, "mMainListView"))
        if (resolvedList == null) resolvedList =
            HookReflection.asView(HookReflection.invokeNoArgs(popup, "getMainMenuListView"))
        if (resolvedWrapper == null && resolvedList != null) {
            val parent: Any? = resolvedList.getParent()
            if (parent is View) resolvedWrapper = parent
        }
        if (resolvedWrapper == null) {
            val content =
                HookReflection.asView(HookReflection.invokeNoArgs(popup, "getContentView"))
            if (content is ViewGroup && content.isNotEmpty()) {
                val child = content.getChildAt(0)
                if (child != null && child.javaClass.getName().contains("RoundFrameLayout")) {
                    resolvedWrapper = child
                }
            }
        }
        val wrapper = resolvedWrapper
        val listView = resolvedList
        clearCOUIPopupOpaqueChrome(wrapper, listView)
        val glassHost = wrapper ?: listView
        if (glassHost == null) return
        if (!glassHost.isAttachedToWindow()) return
        BehindDisplayCapture.tagHost(glassHost)
        if (listView != null && listView !== glassHost && listView.getBackground() is GlassDrawable) {
            GlassInstaller.uninstall(listView)
            listView.setBackground(null)
        }
        bindFloatMenuCapture(glassHost, flexibleManager)
        try {
            glassHost.setLayerType(View.LAYER_TYPE_NONE, null)
        } catch (ignored: Throwable) {
        }
        GlassInstaller.installBackground(glassHost, hooks.currentConfig())
        val epoch = DesktopBackdropClient.sessionEpoch()
        val refresh = Runnable {
            if (DesktopBackdropClient.sessionEpoch() != epoch) return@Runnable
            if (!glassHost.isAttachedToWindow()) return@Runnable
            try {
                HookReflection.invoke(
                    popup,
                    "setUseBackgroundBlur",
                    arrayOf<Class<*>>(Boolean::class.javaPrimitiveType!!),
                    false
                )
            } catch (ignored: Throwable) {
            }
            clearCOUIPopupOpaqueChrome(wrapper, listView)
            if (glassHost.getBackground() !is GlassDrawable) {
                GlassInstaller.installBackground(glassHost, hooks.currentConfig())
            }
            val live = GlassInstaller.get(glassHost) ?: return@Runnable
            val radius: Float = readCOUIPopupRadius(glassHost)
            if (radius > 0f) live.setCornerRadii(radius, radius, radius, radius)
            bindFloatMenuCapture(glassHost, flexibleManager)
            if (glassHost.getWidth() <= 0 || glassHost.getHeight() <= 0) return@Runnable
            GlassInstaller.forceCapture(glassHost)
            glassHost.invalidate()
            hooks.log(
                4, HookContext.TAG, ("Flexible/COUI popup glass ready size="
                        + glassHost.getWidth() + "x" + glassHost.getHeight()
                        + " radius=" + radius
                        + " host=" + glassHost.javaClass.getSimpleName())
            )
        }
        trackFloatMenuGlass(refresh)
        scheduleGlassRefresh(glassHost, refresh)
    }

    /**
     * Ashmem only when the menu opens above the float **and** the launcher is visible
     * under/around the float. Otherwise `captureDisplay` (same as downward menu).
     */
    private fun bindFloatMenuCapture(glassHost: View?, flexibleManager: Any?) {
        if (glassHost == null || !glassHost.isAttachedToWindow()) return
        try {
            if (flexibleManager == null) {
                BehindDisplayCapture.bindApp(glassHost, null)
                return
            }
            val boundsObj = HookReflection.field(flexibleManager, "mCurrentBounds")
            var floatBounds = if (boundsObj is Rect)
                Rect(boundsObj)
            else
                null
            if (floatBounds != null && floatBounds.isEmpty()) floatBounds = null

            val above = floatBounds != null
                    && isFloatMenuAbove(glassHost, floatBounds, flexibleManager)
            val launcherUnder: Boolean = isLauncherUnderFloat(glassHost, flexibleManager)
            // Prefer Launcher ashmem while home or Overview is showing. PAGE_PREVIEW /
            // TOGGLE_BAR clear desktopHomeValid so we fall back to captureDisplay.
            val homeDesktop = launcherUnder && DesktopBackdropClient.isDesktopHomeValid()

            if (above && homeDesktop) {
                val maxMenu: Rect? = computeMaxMenuRegion(
                    glassHost, flexibleManager, floatBounds, true
                )
                if (maxMenu == null || maxMenu.isEmpty()) {
                    BehindDisplayCapture.bindApp(glassHost, floatBounds)
                    hooks.log(4, HookContext.TAG, "float menu capture APP (no max menu region)")
                    return
                }
                BehindDisplayCapture.bindDesktop(glassHost, floatBounds, maxMenu, true)
                hooks.log(
                    4,
                    HookContext.TAG,
                    "float menu capture DESKTOP region=" + maxMenu.toShortString()
                )
            } else {
                BehindDisplayCapture.bindApp(glassHost, floatBounds)
                hooks.log(
                    4, HookContext.TAG, ("float menu capture APP above=" + above
                            + " launcherUnder=" + launcherUnder
                            + " homeDesktop=" + homeDesktop)
                )
            }
        } catch (t: Throwable) {
            hooks.log(5, HookContext.TAG, "bindFloatMenuCapture failed", t)
        }
    }

    private fun clearCOUIPopupOpaqueChrome(wrapper: View?, listView: View?) {
        if (listView != null && listView.getBackground() !is GlassDrawable) {
            listView.setBackground(null)
        }
        if (wrapper != null) {
            // ColorOS 16 RoundFrameLayout applies COUI background blur in onAttachedToWindow —
            // that OEM plate covers LiquidGlass unless disabled first.
            disableCOUIBackgroundBlur(wrapper)
            try {
                HookReflection.invoke(
                    wrapper,
                    "setClipMode",
                    arrayOf<Class<*>>(Int::class.javaPrimitiveType!!),
                    0
                )
            } catch (ignored: Throwable) {
            }
            if (wrapper.getBackground() !is GlassDrawable) {
                wrapper.setBackground(null)
            }
        }
    }

    private fun scheduleGlassRefresh(glassHost: View?, refresh: Runnable?) {
        if (glassHost == null || refresh == null) return
        if (glassHost.getWidth() > 0 && glassHost.getHeight() > 0) {
            refresh.run()
            glassHost.post(refresh)
            glassHost.postDelayed(refresh, 120L)
            glassHost.postDelayed(refresh, 400L)
        } else {
            glassHost.post(refresh)
            glassHost.addOnLayoutChangeListener(object : OnLayoutChangeListener {
                override fun onLayoutChange(
                    v: View, left: Int, top: Int, right: Int, bottom: Int,
                    oldLeft: Int, oldTop: Int, oldRight: Int, oldBottom: Int
                ) {
                    if (v.getWidth() > 0 && v.getHeight() > 0) {
                        v.removeOnLayoutChangeListener(this)
                        refresh.run()
                        v.postDelayed(refresh, 120L)
                        v.postDelayed(refresh, 400L)
                    }
                }
            })
        }
    }

    companion object {
        /** True when home/launcher is visible behind the float (ashmem path is meaningful).  */
        private fun isLauncherUnderFloat(host: View?, flexibleManager: Any?): Boolean {
            if (isFloatTaskLauncher(flexibleManager)) return true
            if (host == null) return false
            try {
                val am =
                    host.getContext().getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager?
                        ?: return false
                @Suppress("deprecation") val tasks = am.getRunningTasks(12) ?: return false
                for (task in tasks) {
                    if (task == null) continue
                    var top = task.topActivity
                    if (top == null) top = task.baseActivity
                    if (top != null && isLauncherPackage(top.getPackageName())) {
                        try {
                            if (task.isVisible()) return true
                        } catch (ignored: Throwable) {
                            return true
                        }
                    }
                }
            } catch (ignored: Throwable) {
            }
            return false
        }

        private fun isFloatTaskLauncher(flexibleManager: Any?): Boolean {
            if (flexibleManager == null) return false
            try {
                val info = HookReflection.field(flexibleManager, "mTaskInfo") ?: return false
                var top = HookReflection.field(info, "topActivity")
                if (top !is ComponentName) {
                    top = HookReflection.field(info, "realActivity")
                }
                if (top !is ComponentName) {
                    top = HookReflection.field(info, "baseActivity")
                }
                if (top is ComponentName) {
                    return isLauncherPackage(top.getPackageName())
                }
                val intent = HookReflection.field(info, "baseIntent")
                if (intent is Intent) {
                    val cn = intent.getComponent()
                    if (cn != null) return isLauncherPackage(cn.getPackageName())
                }
            } catch (ignored: Throwable) {
            }
            return false
        }

        private fun isLauncherPackage(pkg: String?): Boolean {
            if (pkg == null) return false
            return pkg == "com.android.launcher"
                    || pkg == "com.android.launcher3"
                    || pkg == "com.oppo.launcher"
                    || pkg == "com.oplus.launcher"
                    || pkg == "com.coloros.launcher"
        }

        /**
         * Fixed max menu screen rect for one OPEN signal.
         * Prefer OEM mMenuWidth/Height + float anchor (stable) over animated host bounds so the
         * ashmem region matches 1:1 screen pixels and does not skew aspect.
         */
        private fun computeMaxMenuRegion(
            glassHost: View, flexibleManager: Any?,
            floatBounds: Rect?, above: Boolean
        ): Rect? {
            var mw = 0
            var mh = 0
            val wObj = HookReflection.field(flexibleManager, "mMenuWidth")
            val hObj = HookReflection.field(flexibleManager, "mMenuHeight")
            if (wObj is Int) mw = wObj
            if (hObj is Int) mh = hObj
            if (mw <= 0 && glassHost.getWidth() > 0) mw = glassHost.getWidth()
            if (mh <= 0 && glassHost.getHeight() > 0) mh = glassHost.getHeight()
            if (mw <= 0 || mh <= 0) return null

            val density = glassHost.getResources().getDisplayMetrics().density
            val screenW = glassHost.getResources().getDisplayMetrics().widthPixels
            val screenH = glassHost.getResources().getDisplayMetrics().heightPixels

            // Prefer laid-out host origin when size already matches OEM max (post-animation).
            if (glassHost.isAttachedToWindow() && glassHost.getWidth() > 0 && glassHost.getHeight() > 0 && abs(
                    glassHost.getWidth() - mw
                ) <= 2 && abs(glassHost.getHeight() - mh) <= 2
            ) {
                val loc = IntArray(2)
                glassHost.getLocationOnScreen(loc)
                return Rect(loc[0], loc[1], loc[0] + mw, loc[1] + mh)
            }

            if (floatBounds == null || floatBounds.isEmpty()) {
                if (glassHost.isAttachedToWindow() && glassHost.getWidth() > 0) {
                    val loc = IntArray(2)
                    glassHost.getLocationOnScreen(loc)
                    return Rect(loc[0], loc[1], loc[0] + mw, loc[1] + mh)
                }
                return null
            }

            val left = max(0, min(screenW - mw, floatBounds.centerX() - mw / 2))
            var top: Int
            if (above) {
                val gap = Math.round(8f * density)
                top = max(0, floatBounds.top - gap - mh)
            } else {
                top = floatBounds.top + Math.round(8f * density)
            }
            if (top + mh > screenH) top = max(0, screenH - mh)
            return Rect(left, top, left + mw, top + mh)
        }

        /**
         * Default: menu anchors at `float.top + 8dp` and opens downward over the float.
         * It flips above when there is not enough room below that anchor. Never treat an
         * unlaid-out host at (0,0) as "above" — that sticky-locked DESKTOP and blanked glass.
         */
        private fun isFloatMenuAbove(
            glassHost: View?, floatBounds: Rect?,
            flexibleManager: Any?
        ): Boolean {
            if (glassHost == null || floatBounds == null || floatBounds.isEmpty()) return false
            val density = glassHost.getResources().getDisplayMetrics().density
            val screenH = glassHost.getResources().getDisplayMetrics().heightPixels
            val menuHObj = HookReflection.field(flexibleManager, "mMenuHeight")
            val menuH = (menuHObj as? Number)?.toInt() ?: 0
            val anchorY = floatBounds.top + Math.round(8f * density)
            val bottomMargin = Math.round(16f * density)

            if (menuH > 0 && anchorY + menuH > screenH - bottomMargin) return true
            val w = glassHost.getWidth()
            val h = glassHost.getHeight()
            if (w <= 0 || h <= 0 || !glassHost.isAttachedToWindow()) return false
            val loc = IntArray(2)
            glassHost.getLocationOnScreen(loc)
            if (loc[1] == 0 && loc[0] == 0 && floatBounds.top > h) return false
            return loc[1] < floatBounds.top
        }

        private fun disableCOUIBackgroundBlur(wrapper: View?) {
            if (wrapper == null) return
            try {
                val builder = HookReflection.field(wrapper, "mBackgroundBlurBuilder")
                if (builder != null) {
                    HookReflection.setField(builder, "mUseBackgroundBlur", false)
                    try {
                        HookReflection.invokeNoArgs(builder, "release")
                    } catch (ignored: Throwable) {
                    }
                }
            } catch (ignored: Throwable) {
            }
        }

        private fun readCOUIPopupRadius(view: View): Float {
            try {
                var id = view.getResources().getIdentifier(
                    "coui_round_corner_m", "dimen", "com.support.appcompat"
                )
                if (id == 0) {
                    id = view.getResources().getIdentifier(
                        "coui_round_corner_m", "dimen", view.getContext().getPackageName()
                    )
                }
                if (id != 0) return view.getResources().getDimension(id)
            } catch (ignored: Throwable) {
            }
            return 16f * view.getResources().getDisplayMetrics().density
        }
    }
}
