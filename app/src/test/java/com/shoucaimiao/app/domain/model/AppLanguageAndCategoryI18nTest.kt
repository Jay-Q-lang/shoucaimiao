package com.shoucaimiao.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AppLanguageAndCategoryI18nTest {

    private val cjkRegex = Regex("[\\u4e00-\\u9fff]")

    @Test
    fun `AppLanguage SYSTEM resolves Chinese locale tags to ZH and others to EN`() {
        assertEquals(ResolvedLanguage.ZH, AppLanguage.SYSTEM.resolveEffective("zh"))
        assertEquals(ResolvedLanguage.ZH, AppLanguage.SYSTEM.resolveEffective("zh-CN"))
        assertEquals(ResolvedLanguage.ZH, AppLanguage.SYSTEM.resolveEffective("zh-Hans-CN"))
        assertEquals(ResolvedLanguage.ZH, AppLanguage.SYSTEM.resolveEffective("ZH-TW"))

        assertEquals(ResolvedLanguage.EN, AppLanguage.SYSTEM.resolveEffective("en"))
        assertEquals(ResolvedLanguage.EN, AppLanguage.SYSTEM.resolveEffective("en-US"))
        assertEquals(ResolvedLanguage.EN, AppLanguage.SYSTEM.resolveEffective("ja-JP"))
        assertEquals(ResolvedLanguage.EN, AppLanguage.SYSTEM.resolveEffective(""))
    }

    @Test
    fun `explicit AppLanguage ZH and EN ignore system locale tag`() {
        assertEquals(ResolvedLanguage.ZH, AppLanguage.ZH.resolveEffective("en-US"))
        assertEquals(ResolvedLanguage.EN, AppLanguage.EN.resolveEffective("zh-CN"))
    }

    @Test
    fun `normalizeCategory maps all 10 English preset names case-insensitively back to canonical Chinese keys`() {
        assertEquals("影视娱乐", Subscription.normalizeCategory("Entertainment"))
        assertEquals("手机号/通信", Subscription.normalizeCategory("  mobile & sim "))
        assertEquals("AI服务", Subscription.normalizeCategory("AI Services"))
        assertEquals("效率工具", Subscription.normalizeCategory("Productivity"))
        assertEquals("云存储", Subscription.normalizeCategory("Cloud Storage"))
        assertEquals("游戏会员", Subscription.normalizeCategory("Gaming"))
        assertEquals("网络/服务器", Subscription.normalizeCategory("Network & VPS"))
        assertEquals("生活购物", Subscription.normalizeCategory("Shopping & Life"))
        assertEquals("阅读学习", Subscription.normalizeCategory("Reading & Study"))
        assertEquals("其他", Subscription.normalizeCategory("Other"))
        assertEquals("其他", Subscription.normalizeCategory("   "))
        assertEquals("影视娱乐", Subscription.normalizeCategory("影音娱乐"))
    }

    @Test
    fun `normalizeCategory preserves user custom categories in both languages`() {
        assertEquals("Gym Membership", Subscription.normalizeCategory("  Gym Membership  "))
        assertEquals("宠物口粮", Subscription.normalizeCategory("宠物口粮"))
    }

    @Test
    fun `all 11 supported currencies expose non-CJK English display names`() {
        for (option in CurrencyCatalog.SUPPORTED_CURRENCIES) {
            val enName = option.displayName(ResolvedLanguage.EN)
            val zhName = option.displayName(ResolvedLanguage.ZH)
            assertFalse("Currency ${option.code} English name leaked CJK: $enName", cjkRegex.containsMatchIn(enName))
            assertEquals(option.chineseName, zhName)
        }
    }
}
