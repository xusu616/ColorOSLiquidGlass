package net.z841973620.colorosliquidglass.settings

internal enum class SettingsCategory(val tab: String, val title: String, val description: String) {
    APPEARANCE("外观", "玻璃外观", "调整材质，实时查看预览"),
    DESKTOP("桌面", "桌面与菜单", "桌面入口与长按菜单"),
    NOTIFICATIONS("通知", "通知效果", "下拉通知、锁屏与顶部悬浮通知"),
    PERFORMANCE("性能", "采样与性能", "按使用场景平衡流畅度和资源消耗"),
    CONFIGURATION("配置", "配置管理", "界面外观与模块参数备份"),
    TOOLS("工具", "诊断与关于", "检查挂钩状态与模块更新")
}

/** 搜索与分类共用一份目录，避免搜索结果和真实设置项脱节。 */
internal enum class SettingsEntry(
    val category: SettingsCategory,
    val title: String,
    val description: String,
    private val keywords: String = ""
) {
    ENABLED(SettingsCategory.APPEARANCE, "启用玻璃效果", "模块总开关，保存并重启后应用"),
    INTENSITY(SettingsCategory.APPEARANCE, "玻璃强度", "控制整体液态效果", "液态 强弱"),
    BLUR(SettingsCategory.APPEARANCE, "模糊半径", "背景模糊范围", "blur 清晰"),
    REFRACTION_HEIGHT(SettingsCategory.APPEARANCE, "折射高度", "调整边缘折射区域"),
    REFRACTION_AMOUNT(SettingsCategory.APPEARANCE, "扭曲强度", "调整折射造成的形变"),
    REFLECTION(SettingsCategory.APPEARANCE, "反射", "调整表面反射强度"),
    HIGHLIGHT(SettingsCategory.APPEARANCE, "高光", "调整边缘高光强度"),
    CHROMATIC(SettingsCategory.APPEARANCE, "色差", "调整彩色边缘效果"),
    HIDE_ICON(SettingsCategory.DESKTOP, "隐藏模块桌面图标", "隐藏后仍可从 LSPosed 打开设置"),
    MENU_STYLE(SettingsCategory.DESKTOP, "修改菜单样式", "桌面长按、最近任务与浮窗菜单"),
    MENU_BACKDROP(SettingsCategory.DESKTOP, "菜单采样背景", "关闭后保留简单玻璃外观；频率在「性能」中调整"),
    NOTIFICATION_GLASS(SettingsCategory.NOTIFICATIONS, "通知卡片与锁屏通知", "为下拉通知卡片和分组标题启用玻璃"),
    HEADS_UP(SettingsCategory.NOTIFICATIONS, "顶部悬浮通知玻璃", "关闭后使用系统原有样式", "横幅 heads up"),
    NOTIFICATION_BACKDROP(SettingsCategory.NOTIFICATIONS, "通知采样应用背景", "关闭时使用壁纸；频率在「性能」中调整"),
    VOLUME_RATE(SettingsCategory.PERFORMANCE, "音量条 / 悬浮通知", "背景更新频率；低频更省资源，快速画面可能稍有滞后", "fps Hz 采样 帧率"),
    MENU_RATE(SettingsCategory.PERFORMANCE, "菜单静止采样", "0 Hz 不定时采样；打开、关闭和位置变化仍会更新背景", "fps Hz 频率 帧率"),
    NOTIFICATION_RATE(SettingsCategory.PERFORMANCE, "通知背景更新", "0 Hz 每次打开采样一次，保持到关闭", "fps Hz 采样 频率 帧率"),
    UI_PRESET(SettingsCategory.CONFIGURATION, "界面预设", "切换设置页的布局和控件样式", "UI Default Classic Nuke"),
    UI_THEME(SettingsCategory.CONFIGURATION, "深色模式", "跟随系统，或固定使用浅色或深色", "夜间 黑暗"),
    UI_BACKGROUND(SettingsCategory.CONFIGURATION, "背景图片", "为当前预设更换背景图片", "壁纸"),
    CARD_OPACITY(SettingsCategory.CONFIGURATION, "卡片不透明度", "数值越低，透出的背景越多", "透明度 白色 磨砂"),
    SPRING_STIFFNESS(SettingsCategory.CONFIGURATION, "弹簧刚度", "越高越快到达目标位置。影响顶部标签和 Nuke 的按压动画", "Spring 弹性 动画"),
    SPRING_DAMPING(SettingsCategory.CONFIGURATION, "弹簧阻尼比", "越低回弹越明显；调到 1 时平稳停住", "Spring 弹性 动画 弹簧阻值"),
    TRANSFER(SettingsCategory.CONFIGURATION, "导入与导出", "JSON 文件包含模块效果参数，导入后需保存", "备份 恢复 迁移 配置"),
    DIAGNOSTICS(SettingsCategory.TOOLS, "Hook / DEX 方法诊断", "查看当前版本、实际方案、成功或失败的方法与触发记录", "挂钩 hook dex 错误 排查"),
    UPDATE(SettingsCategory.TOOLS, "检查更新", "手动检查 GitHub 发布版本", "版本 关于 升级")
    ;

    fun matches(query: String): Boolean {
        val haystack = "${category.title} $title $description $keywords"
        return query.trim().split(Regex("\\s+")).all { haystack.contains(it, ignoreCase = true) }
    }
}

internal fun settingsGroups(query: String): Map<SettingsCategory, List<SettingsEntry>> =
    SettingsEntry.entries.filter { it.matches(query) }.groupBy { it.category }
