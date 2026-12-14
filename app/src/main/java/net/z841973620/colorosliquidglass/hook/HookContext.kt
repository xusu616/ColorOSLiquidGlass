package net.z841973620.colorosliquidglass.hook

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import net.z841973620.colorosliquidglass.GlassConfig
import java.lang.reflect.Executable
import java.lang.reflect.Method
import java.util.function.Supplier
import java.util.concurrent.atomic.AtomicBoolean

/** 每个模块入口共享一份 Hook 注册表、配置来源和主线程调度器。 */
class HookContext(
    private val module: XposedModule,
    private val preferences: Supplier<SharedPreferences?>
) {
    private val registrations = HookRegistrations()
    @JvmField val mainHandler = Handler(Looper.getMainLooper())

    fun currentConfig(): GlassConfig {
        return try {
            val stored = preferences.get()
            if (stored == null) GlassConfig() else GlassConfig.read(stored)
        } catch (error: Throwable) {
            log(5, TAG, "Remote preferences refresh failed", error)
            GlassConfig()
        }
    }

    fun enabled(): Boolean = currentConfig().enabled

    fun menuStyleEnabled(): Boolean {
        val config = currentConfig()
        return config.enabled && config.modifyMenuStyle
    }

    fun hookOnce(executable: Executable, callback: XposedInterface.Hooker) {
        registrations.install(executable) {
            val source = HookDiagnostics.source()
            val firstInvocation = AtomicBoolean(false)
            val key = HookDiagnostics.key(executable)
            try {
                executable.isAccessible = true
                module.hook(executable).intercept { chain ->
                    if (!firstInvocation.get() && firstInvocation.compareAndSet(false, true)) {
                        HookDiagnostics.invoked(key)
                    }
                    callback.intercept(chain)
                }
                HookDiagnostics.registered(executable, source)
                if (firstInvocation.get()) HookDiagnostics.invoked(key)
                log(4, TAG, "Hooked: ${executable.declaringClass.name}#${executable.name}")
            } catch (error: Throwable) {
                HookDiagnostics.failed(executable, source, error)
                throw error
            }
        }
    }

    /** 保留业务原有的参数过滤；遍历结束后诊断没有匹配到可挂钩签名的候选。 */
    fun methods(type: Class<*>, vararg names: String): Iterable<Method> {
        val methods = type.declaredMethods
        val source = HookDiagnostics.source()
        return Iterable {
            object : Iterator<Method> {
                private var index = 0
                override fun next(): Method = methods[index++]
                override fun hasNext(): Boolean {
                    if (index < methods.size) return true
                    for (name in names) {
                        val target = "${type.name}#$name(*)"
                        val candidates = methods.filter {
                            if (name.endsWith('*')) it.name.startsWith(name.dropLast(1)) else it.name == name
                        }
                        if (candidates.any(registrations::contains)) HookDiagnostics.resolved(target, source)
                        else HookDiagnostics.missing(target, source, NoSuchMethodException(
                            if (candidates.isEmpty()) "当前类没有此方法"
                            else "没有已注册且通过当前方案参数/类型筛选的重载。当前 DEX 候选：\n" +
                                candidates.joinToString("\n") { net.z841973620.colorosliquidglass.diagnostics.HookLedger.descriptor(it) }
                        ))
                    }
                    return false
                }
            }
        }
    }

    fun after(className: String, loader: ClassLoader, methodName: String, action: HookAction) {
        val source = HookDiagnostics.source()
        val type = try {
            Class.forName(className, false, loader)
        } catch (error: Throwable) {
            HookDiagnostics.missing("$className#$methodName(*)", source, error)
            module.log(5, TAG, "Class unavailable: $className", error)
            return
        }
        try {
            var found = false
            for (method in type.declaredMethods) {
                if (method.name != methodName || method.isBridge || method.isSynthetic) continue
                found = true
                HookDiagnostics.resolved("$className#$methodName(*)", source)
                hookOnce(method) { chain ->
                    val result = chain.proceed()
                    try {
                        action.run(chain.thisObject)
                    } catch (error: Throwable) {
                        log(5, TAG, "$className.$methodName apply failed", error)
                    }
                    result
                }
            }
            if (!found) {
                HookDiagnostics.missing("$className#$methodName(*)", source)
                module.log(5, TAG, "Method not found: $className.$methodName")
            }
        } catch (error: Throwable) {
            module.log(5, TAG, "Hook installation failed: $className.$methodName", error)
        }
    }

    fun log(level: Int, tag: String, message: String) {
        if (level >= 5) HookDiagnostics.warning(message)
        module.log(level, tag, message)
    }

    fun log(level: Int, tag: String, message: String, error: Throwable) {
        if (level >= 5) HookDiagnostics.warning(message, error)
        module.log(level, tag, message, error)
    }

    // 旧版接入保持原来的参数顺序，业务 Hook 无需为了共用注册器而重写。
    fun after(loader: ClassLoader, className: String, methodName: String, action: HookAction) {
        after(className, loader, methodName, action)
    }

    fun log(level: Int, message: String) = log(level, TAG, message)

    fun log(level: Int, message: String, error: Throwable) = log(level, TAG, message, error)

    fun interface HookAction {
        @Throws(Throwable::class)
        fun run(instance: Any?)
    }

    companion object {
        const val TAG = "ColorOSLiquidGlass"
    }
}
