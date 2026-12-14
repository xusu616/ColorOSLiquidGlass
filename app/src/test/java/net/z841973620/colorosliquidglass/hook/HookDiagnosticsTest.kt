package net.z841973620.colorosliquidglass.hook

import net.z841973620.colorosliquidglass.diagnostics.HookLedger
import org.junit.Assert.*
import org.junit.Test

class HookDiagnosticsTest {
    private class Target {
        fun draw(value: Int): String = value.toString()
        fun draw(values: Array<IntArray>): Boolean = values.isNotEmpty()
    }

    @Test fun failedRegistrationDoesNotOccupyTheSlot() {
        val registry = HookRegistrations()
        val method = Target::class.java.getDeclaredMethod("draw", Int::class.javaPrimitiveType)
        var attempts = 0
        assertThrows(IllegalStateException::class.java) {
            registry.install(method) { attempts++; error("framework rejected registration") }
        }
        assertFalse(registry.contains(method))
        registry.install(method) { attempts++ }
        registry.install(method) { attempts++ }
        assertTrue(registry.contains(method))
        assertEquals(2, attempts)
    }

    @Test fun descriptorsDistinguishOverloadsArraysAndConstructors() {
        val type = Target::class.java
        val owner = "Lnet/z841973620/colorosliquidglass/hook/HookDiagnosticsTest\$Target;"
        assertEquals("$owner->draw(I)Ljava/lang/String;", HookLedger.descriptor(type.getDeclaredMethod("draw", Int::class.javaPrimitiveType)))
        assertEquals("$owner->draw([[I)Z", HookLedger.descriptor(type.getDeclaredMethod("draw", Array<IntArray>::class.java)))
        assertEquals("$owner-><init>()V", HookLedger.descriptor(type.getDeclaredConstructor()))
    }

    @Test fun methodStatesDoNotConfuseRegistrationAndInvocation() {
        val ledger = HookLedger()
        ledger.record(HookLedger.Entry("one", "draw(int)", "(I)V", "test", "failed", "rejected"))
        ledger.record(HookLedger.Entry("one", "draw(int)", "(I)V", "test", "installed"))
        assertFalse(ledger.snapshot().single().invoked)
        ledger.invoked("one")
        assertTrue(ledger.snapshot().single().invoked)
        assertEquals("installed", ledger.snapshot().single().state)
        assertEquals("", ledger.snapshot().single().detail)
        ledger.record(HookLedger.Entry("two", "draw(String)", "(Ljava/lang/String;)V", "test", "installed"))
        assertFalse(ledger.snapshot().last().invoked)
        ledger.remove("two")
        assertEquals(1, ledger.snapshot().size)
    }
}
