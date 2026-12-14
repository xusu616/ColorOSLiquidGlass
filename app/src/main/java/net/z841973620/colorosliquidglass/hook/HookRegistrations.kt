package net.z841973620.colorosliquidglass.hook

import java.lang.reflect.Executable

/** 失败不占用注册槽位，后续有效的 ClassLoader 回调仍可尝试挂钩。 */
internal class HookRegistrations {
    private val installed = HashSet<Executable>()

    @Synchronized fun contains(executable: Executable): Boolean = executable in installed

    @Synchronized fun install(executable: Executable, register: () -> Unit) {
        if (executable in installed) return
        register()
        installed.add(executable)
    }
}
