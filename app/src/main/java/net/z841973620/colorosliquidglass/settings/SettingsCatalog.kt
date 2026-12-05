package net.z841973620.colorosliquidglass.settings

internal enum class SettingsCategory(val tab: String, val title: String, val description: String) {
    APPEARANCE("外观", "玻璃外观", "调整玻璃材质，实时查看效果"),
    DESKTOP("桌面", "桌面与菜单", "设置模块图标和菜单的玻璃效果"),
    NOTIFICATIONS("通知", "通知效果", "设置下拉通知、锁屏和顶部横幅的玻璃效果"),
    PERFORMANCE("性能", "刷新率与性能", "调节玻璃背后的画面每秒更新多少次。频率越低，越省资源"),
    CONFIGURATION("配置", "配置管理", "界面外观与模块参数备份"),
    TOOLS("工具", "诊断与关于", "查看模块运行状态和更新")
}

/** 搜索与分类共用一份目录，避免搜索结果和真实设置项脱节。 */
internal enum class SettingsEntry(
    val category: SettingsCategory,
    val title: String,
    val description: String,
    private val keywords: String = ""
) {
    ENABLED(SettingsCategory.APPEARANCE, "启用玻璃效果", "模块总开关，保存并重启后应用"),
    INTENSITY(SettingsCategory.APPEARANCE, "玻璃效果强度", "数值越高，折射和边缘光效越明显", "液态 强弱"),
    BLUR(SettingsCategory.APPEARANCE, "背景模糊半径", "数值越高，透过玻璃看到的画面越模糊", "blur 清晰"),
    REFRACTION_HEIGHT(SettingsCategory.APPEARANCE, "边缘折射范围", "数值越高，玻璃边缘参与折射的区域越宽", "折射高度"),
    REFRACTION_AMOUNT(SettingsCategory.APPEARANCE, "背景扭曲程度", "数值越高，透过玻璃看到的画面弯曲越明显", "扭曲强度"),
    REFLECTION(SettingsCategory.APPEARANCE, "表面反光", "调节玻璃表面的反光亮度", "反射"),
    HIGHLIGHT(SettingsCategory.APPEARANCE, "边缘亮度", "调节玻璃边缘的高光", "亮边"),
    CHROMATIC(SettingsCategory.APPEARANCE, "边缘彩色分离", "数值越高，玻璃边缘的彩边越明显", "色差"),
    HIDE_ICON(SettingsCategory.DESKTOP, "隐藏模块的桌面图标", "隐藏后仍可从 LSPosed 打开设置"),
    MENU_STYLE(SettingsCategory.DESKTOP, "菜单玻璃效果", "适用于桌面长按菜单、最近任务菜单和浮窗菜单", "修改菜单样式"),
    MENU_BACKDROP(SettingsCategory.DESKTOP, "菜单显示背后的画面", "关闭后使用基础玻璃。更新速度在「刷新率与性能」里调节", "菜单采样背景"),
    NOTIFICATION_GLASS(SettingsCategory.NOTIFICATIONS, "通知卡片玻璃效果", "适用于下拉通知、分组标题和锁屏通知"),
    HEADS_UP(SettingsCategory.NOTIFICATIONS, "顶部横幅通知玻璃效果", "消息到来时，屏幕顶部短暂弹出的通知", "悬浮通知 heads up"),
    NOTIFICATION_BACKDROP(SettingsCategory.NOTIFICATIONS, "下拉通知显示当前应用背景", "关闭后使用壁纸。更新速度在「刷新率与性能」里调节", "通知采样应用背景"),
    VOLUME_RATE(SettingsCategory.PERFORMANCE, "音量条与横幅通知背景刷新率", "频率越高，背景越能跟上画面变化", "fps Hz 采样 帧率 悬浮通知"),
    MENU_RATE(SettingsCategory.PERFORMANCE, "桌面长按菜单采样速度", "控制菜单停稳后的背景更新频率。0 Hz 仅在开合或位置变化时更新", "fps Hz 频率 帧率 菜单静止采样"),
    NOTIFICATION_RATE(SettingsCategory.PERFORMANCE, "下拉通知面板背景刷新率", "0 Hz 每次打开时更新一次，并保持到关闭", "fps Hz 采样 频率 帧率"),
    UI_PRESET(SettingsCategory.CONFIGURATION, "界面预设", "切换设置页的布局和控件样式", "UI Default Classic Nuke"),
    UI_THEME(SettingsCategory.CONFIGURATION, "深色模式", "跟随系统，或固定使用浅色或深色", "夜间 黑暗"),
    UI_BACKGROUND(SettingsCategory.CONFIGURATION, "背景图片", "为当前预设更换背景图片", "壁纸"),
    WALLPAPER_COLORS(SettingsCategory.CONFIGURATION, "壁纸取色", "用当前设置页背景的颜色给界面配色", "背景图片 主题色 ColorBag"),
    THEME_COLOR(SettingsCategory.CONFIGURATION, "自定义主题色", "从色环或预设色中选择界面颜色", "色环 配色 M3 Nuke 粉色"),
    CARD_OPACITY(SettingsCategory.CONFIGURATION, "卡片不透明度", "数值越低，透出的背景越多", "透明度 白色 磨砂"),
    SPRING_STIFFNESS(SettingsCategory.CONFIGURATION, "弹簧刚度", "数值越高，到位越快。影响顶部标签和 Nuke 的按压动画，默认 150", "Spring 弹性 动画"),
    SPRING_DAMPING(SettingsCategory.CONFIGURATION, "弹簧阻尼比", "数值越低，回弹越明显。调到 1 时平稳停住，默认 0.6", "Spring 弹性 动画 弹簧阻值"),
    SAVE_BAR_FOLLOWS_KEYBOARD(SettingsCategory.CONFIGURATION, "保存栏跟随键盘", "开启后，键盘弹出时保存栏移到键盘上方", "保存 底栏 输入法 上弹"),
    TRANSFER(SettingsCategory.CONFIGURATION, "导入与导出", "JSON 文件包含模块效果参数，导入后需保存", "备份 恢复 迁移 配置"),
    DIAGNOSTICS(SettingsCategory.TOOLS, "Hook 运行诊断", "查看模块加载了哪些功能，以及哪些方法已触发或加载失败", "挂钩 hook dex 错误 排查"),
    UPDATE(SettingsCategory.TOOLS, "检查更新", "手动检查 GitHub 发布版本", "版本 关于 升级")
    ;

    fun matches(query: String): Boolean {
        val haystack = "${category.title} $title $description $keywords"
        return query.trim().split(Regex("\\s+")).all { haystack.contains(it, ignoreCase = true) }
    }
}

internal fun settingsGroups(query: String): Map<SettingsCategory, List<SettingsEntry>> =
    SettingsEntry.entries.filter { it.matches(query) }.groupBy { it.category }
