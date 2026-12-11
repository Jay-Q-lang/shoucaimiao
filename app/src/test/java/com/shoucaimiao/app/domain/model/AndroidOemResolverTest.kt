package com.shoucaimiao.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidOemResolverTest {

    @Test
    fun `resolves Xiaomi Redmi and POCO devices to XIAOMI family`() {
        val redmi = AndroidOemResolver.resolve(
            manufacturer = "Xiaomi",
            brand = "Redmi",
            model = "24117RK2CC",
            androidRelease = "15"
        )
        assertEquals(AndroidOemFamily.XIAOMI, redmi.family)
        assertTrue(redmi.deviceSummary.contains("Redmi"))
        assertTrue(redmi.deviceSummary.contains("Android 15"))
        assertTrue(redmi.autostartTitle.contains("自启动"))

        val poco = AndroidOemResolver.resolve("Xiaomi", "POCO", "POCO F6", "15")
        assertEquals(AndroidOemFamily.XIAOMI, poco.family)
        // Avoid duplicating "POCO POCO F6"
        assertFalse(poco.deviceSummary.contains("POCO POCO"))
    }

    @Test
    fun `resolves Huawei and Honor to distinct OEM families with startup management guidance`() {
        val huawei = AndroidOemResolver.resolve("HUAWEI", "HUAWEI", "ALN-AL00", "12")
        assertEquals(AndroidOemFamily.HUAWEI, huawei.family)
        assertTrue(huawei.autostartTitle.contains("启动管理"))

        val honor = AndroidOemResolver.resolve("HONOR", "HONOR", "PGT-AN10", "14")
        assertEquals(AndroidOemFamily.HONOR, honor.family)
        assertTrue(honor.brandDisplayName.contains("荣耀"))
    }

    @Test
    fun `resolves OPPO OnePlus Realme to OPPO ColorOS family and vivo iQOO to VIVO family`() {
        val oneplus = AndroidOemResolver.resolve("OnePlus", "OnePlus", "PJZ110", "15")
        assertEquals(AndroidOemFamily.OPPO, oneplus.family)

        val realme = AndroidOemResolver.resolve("realme", "realme", "RMX3888", "14")
        assertEquals(AndroidOemFamily.OPPO, realme.family)

        val iqoo = AndroidOemResolver.resolve("vivo", "iQOO", "V2307A", "14")
        assertEquals(AndroidOemFamily.VIVO, iqoo.family)
        assertTrue(iqoo.autostartDescription.contains("高耗电") || iqoo.autostartTitle.contains("后台"))
    }

    @Test
    fun `resolves Samsung Meizu and Google Pixel cleanly without Redmi K80 hardcoding`() {
        val samsung = AndroidOemResolver.resolve("samsung", "samsung", "SM-S9280", "14")
        assertEquals(AndroidOemFamily.SAMSUNG, samsung.family)
        assertFalse(samsung.healthCheckSummaryHint.contains("红米"))

        val meizu = AndroidOemResolver.resolve("Meizu", "meizu", "MEIZU 21", "14")
        assertEquals(AndroidOemFamily.MEIZU, meizu.family)

        val pixel = AndroidOemResolver.resolve("Google", "google", "Pixel 9", "15")
        assertEquals(AndroidOemFamily.GENERIC, pixel.family)
        assertFalse(pixel.recentTaskLockGuide.contains("红米 K80"))
    }

    @Test
    fun `resolves all 8 OEM families in English mode without any Chinese characters`() {
        val cjkRegex = Regex("[\\u4e00-\\u9fff]")
        val samples = listOf(
            listOf("Xiaomi", "Redmi", "", "15"),
            listOf("HUAWEI", "HUAWEI", "ALN-AL00", "12"),
            listOf("HONOR", "HONOR", "PGT-AN10", "14"),
            listOf("OnePlus", "OnePlus", "PJZ110", "15"),
            listOf("vivo", "iQOO", "V2307A", "14"),
            listOf("samsung", "samsung", "SM-S9280", "14"),
            listOf("Meizu", "meizu", "MEIZU 21", "14"),
            listOf("Google", "google", "Pixel 9", "15")
        )
        for ((mfg, brand, model, rel) in samples) {
            val profile = AndroidOemResolver.resolve(
                manufacturer = mfg,
                brand = brand,
                model = model,
                androidRelease = rel,
                language = ResolvedLanguage.EN
            )
            val allFields = listOf(
                profile.brandDisplayName,
                profile.deviceSummary,
                profile.healthCheckSummaryHint,
                profile.batteryDescription,
                profile.batterySecondaryButtonLabel,
                profile.autostartTitle,
                profile.autostartDescription,
                profile.autostartButtonLabel,
                profile.autostartConfirmLabel,
                profile.badgeGuideDescription,
                profile.recentTaskLockTitle,
                profile.recentTaskLockGuide
            )
            for (field in allFields) {
                assertFalse(
                    "OEM ${profile.family} leaked CJK in English mode: $field",
                    cjkRegex.containsMatchIn(field)
                )
            }
        }
    }
}
