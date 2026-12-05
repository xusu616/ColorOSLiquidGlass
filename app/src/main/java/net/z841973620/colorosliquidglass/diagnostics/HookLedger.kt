package net.z841973620.colorosliquidglass.diagnostics

import java.lang.reflect.Executable
import java.lang.reflect.Method

/** 不依赖 Android 的方法记录；注册成功只能在框架 intercept 返回后写入。 */
class HookLedger {
    data class Entry(
        val key: String,
        val target: String,
        val descriptor: String,
        val source: String,
        val state: String,
        val detail: String = "",
        val invoked: Boolean = false
    )

    private val entries = linkedMapOf<String, Entry>()

    @Synchronized fun record(entry: Entry) {
        entries[entry.key] = entry
    }

    @Synchronized fun invoked(key: String) {
        val entry = entries[key] ?: return
        entries[key] = entry.copy(invoked = true)
    }

    @Synchronized fun snapshot(): List<Entry> = entries.values.toList()

    @Synchronized fun remove(key: String) { entries.remove(key) }

    companion object {
        fun descriptor(executable: Executable): String {
            val name = if (executable is Method) executable.name else "<init>"
            val result = if (executable is Method) typeDescriptor(executable.returnType) else "V"
            return typeDescriptor(executable.declaringClass) + "->" + name +
                executable.parameterTypes.joinToString("", "(", ")", transform = ::typeDescriptor) + result
        }

        private fun typeDescriptor(type: Class<*>): String = when (type) {
            java.lang.Void.TYPE -> "V"
            java.lang.Boolean.TYPE -> "Z"
            java.lang.Byte.TYPE -> "B"
            java.lang.Character.TYPE -> "C"
            java.lang.Short.TYPE -> "S"
            java.lang.Integer.TYPE -> "I"
            java.lang.Long.TYPE -> "J"
            java.lang.Float.TYPE -> "F"
            java.lang.Double.TYPE -> "D"
            else -> if (type.isArray) type.name.replace('.', '/') else "L${type.name.replace('.', '/')};"
        }
    }
}
