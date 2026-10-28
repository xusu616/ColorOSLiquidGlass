package net.z841973620.colorosliquidglass.hook

import android.view.View
import android.view.ViewGroup
import java.util.IdentityHashMap

/** 主线程上的菜单安装/重申任务；菜单关闭时连同子面板一起取消。 */
internal class PopupViewWork {
    private val pending = IdentityHashMap<View, Runnable>()

    fun post(view: View, work: Runnable) {
        cancel(view)
        val callback = Runnable {
            pending.remove(view)
            work.run()
        }
        pending[view] = callback
        // View 的消息队列退出后不会执行任务，此时也不再保留宿主。
        if (!view.post(callback)) pending.remove(view)
    }

    fun cancelTree(root: View) {
        cancel(root)
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) cancelTree(root.getChildAt(index))
        }
    }

    private fun cancel(view: View) {
        val callback = pending.remove(view) ?: return
        view.removeCallbacks(callback)
    }
}
