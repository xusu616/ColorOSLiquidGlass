package net.z841973620.colorosliquidglass.config

import net.z841973620.colorosliquidglass.GlassConfig
import org.json.JSONObject
import org.json.JSONTokener
import java.io.InputStream

/** 文件是外部输入：整份校验通过才交给界面，不接受类型转换或静默修正。 */
object ConfigTransfer {
    private const val FORMAT = "coloros-liquid-glass"
    private const val MAX_BYTES = 64 * 1024

    fun encode(config: GlassConfig): String = JSONObject()
        .put("format", FORMAT).put("version", 1)
        .put("settings", values(config)).toString(2)

    /** JSON 对象的字段顺序没有语义，宿主与本地配置比较必须比较值。 */
    fun sameSettings(first: JSONObject, second: JSONObject): Boolean {
        val keys = first.keys().asSequence().toSet()
        return keys == second.keys().asSequence().toSet() && keys.all { key ->
            val left = first.get(key)
            val right = second.get(key)
            if (left is Number && right is Number) left.toDouble() == right.toDouble() else left == right
        }
    }

    fun values(c: GlassConfig): JSONObject = JSONObject()
        .put("enabled", c.enabled)
        .put("hide_desktop_icons", c.hideDesktopIcons)
        .put("modify_menu_style", c.modifyMenuStyle)
        .put("notification_glass_enabled", c.notificationGlassEnabled)
        .put("heads_up_glass_enabled", c.headsUpGlassEnabled)
        .put("menu_backdrop_enabled", c.menuBackdropEnabled)
        .put("notification_app_backdrop", c.notificationAppBackdrop)
        .put("volume_backdrop_fps", c.volumeBackdropFps)
        .put("menu_backdrop_fps", c.menuBackdropFps)
        .put("notification_backdrop_fps", c.notificationBackdropFps)
        .put("glass_intensity", c.glassIntensity)
        .put("blur_radius", c.blurRadius)
        .put("refraction_height", c.refractionHeight)
        .put("refraction_amount", c.refractionAmount)
        .put("chromatic_aberration", c.chromaticAberration)
        .put("reflection_intensity", c.reflectionIntensity)
        .put("highlight_intensity", c.highlightIntensity)

    fun read(input: InputStream): GlassConfig {
        val bytes = input.readNBytes(MAX_BYTES + 1)
        require(bytes.size <= MAX_BYTES) { "配置文件超过 64 KiB" }
        return decode(bytes.toString(Charsets.UTF_8))
    }

    fun decode(text: String): GlassConfig {
        require(text.toByteArray(Charsets.UTF_8).size <= MAX_BYTES) { "配置文件超过 64 KiB" }
        val parser = JSONTokener(text)
        val root = parser.nextValue()
        require(root is JSONObject && parser.nextClean() == '\u0000') { "配置文件必须是单个 JSON 对象" }
        require(root.get("format") == FORMAT) { "不是 ColorOS 玻璃配置文件" }
        require(root.get("version") == 1) { "不支持的配置格式版本" }
        val data = root.getJSONObject("settings")
        val expected = values(GlassConfig()).keys().asSequence().toSet()
        require(data.keys().asSequence().toSet() == expected) { "配置字段缺失或包含未知字段" }
        fun boolean(key: String): Boolean {
            val value = data.get(key)
            require(value is Boolean) { "$key 必须是布尔值" }
            return value
        }
        fun rate(key: String, options: List<Int>): Int {
            val value = data.get(key)
            require(value is Int && value in options) { "$key 必须是支持的采样档位：$options" }
            return value
        }
        fun number(key: String, max: Float = 1f): Float {
            val value = data.get(key)
            require(value is Number) { "$key 必须是数字" }
            val number = value.toDouble()
            require(number.isFinite() && number >= 0 && number <= max.toDouble()) {
                "$key 必须在 0 到 $max 之间"
            }
            return number.toFloat()
        }
        return GlassConfig().apply {
            enabled = boolean("enabled")
            hideDesktopIcons = boolean("hide_desktop_icons")
            modifyMenuStyle = boolean("modify_menu_style")
            notificationGlassEnabled = boolean("notification_glass_enabled")
            headsUpGlassEnabled = boolean("heads_up_glass_enabled")
            menuBackdropEnabled = boolean("menu_backdrop_enabled")
            notificationAppBackdrop = boolean("notification_app_backdrop")
            volumeBackdropFps = rate("volume_backdrop_fps", CaptureRates.VOLUME)
            menuBackdropFps = rate("menu_backdrop_fps", CaptureRates.MENU)
            notificationBackdropFps = rate("notification_backdrop_fps", CaptureRates.NOTIFICATION)
            glassIntensity = number("glass_intensity")
            blurRadius = number("blur_radius", 32f)
            refractionHeight = number("refraction_height")
            refractionAmount = number("refraction_amount")
            chromaticAberration = number("chromatic_aberration")
            reflectionIntensity = number("reflection_intensity")
            highlightIntensity = number("highlight_intensity")
        }
    }
}
