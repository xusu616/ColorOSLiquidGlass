package net.z841973620.colorosliquidglass.settings

import org.junit.Assert.*
import org.junit.Test

class SettingsCatalogTest {
    @Test fun searchFindsExactControlsAcrossCategories() {
        assertEquals(listOf(SettingsEntry.BLUR), settingsGroups("模糊").values.flatten())
        assertEquals(listOf(SettingsEntry.DIAGNOSTICS), settingsGroups("  dEx  ").values.flatten())
        assertEquals(listOf(SettingsEntry.TRANSFER), settingsGroups("导入").values.flatten())
        assertEquals(listOf(SettingsEntry.NOTIFICATION_RATE), settingsGroups("通知 0 Hz").values.flatten())
    }

    @Test fun searchUsesAllWordsAndDoesNotReturnUnrelatedControls() {
        assertTrue(settingsGroups("通知 玻璃 频率不存在").isEmpty())
        assertEquals(listOf(SettingsEntry.MENU_RATE), settingsGroups("菜单 帧率").values.flatten())
        assertEquals(listOf(SettingsEntry.UPDATE), settingsGroups("gItHuB").values.flatten())
    }

    @Test fun emptySearchExposesEveryEntryInCategoryOrder() {
        val groups = settingsGroups(" \t ")
        assertEquals(SettingsCategory.entries, groups.keys.toList())
        assertEquals(SettingsEntry.entries, groups.values.flatten())
    }

    @Test fun presetsComeFirstInConfigurationAndAreSearchable() {
        assertEquals(SettingsEntry.UI_PRESET, settingsGroups("").getValue(SettingsCategory.CONFIGURATION).first())
        assertEquals(listOf(SettingsEntry.UI_PRESET), settingsGroups("classic").values.flatten())
    }

    @Test fun renamedMenuSettingKeepsItsPreviousSearchTerms() {
        assertEquals("刷新率与性能", SettingsCategory.PERFORMANCE.title)
        assertEquals("桌面长按菜单采样速度", SettingsEntry.MENU_RATE.title)
        assertEquals(listOf(SettingsEntry.MENU_RATE), settingsGroups("菜单静止采样").values.flatten())
    }
}
