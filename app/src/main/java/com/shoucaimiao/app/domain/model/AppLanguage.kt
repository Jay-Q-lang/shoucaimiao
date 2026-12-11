package com.shoucaimiao.app.domain.model

import java.util.Locale

enum class ResolvedLanguage {
    ZH,
    EN
}

enum class AppLanguage {
    SYSTEM,
    ZH,
    EN;

    fun resolveEffective(
        systemLanguageTag: String = Locale.getDefault().toLanguageTag()
    ): ResolvedLanguage = when (this) {
        ZH -> ResolvedLanguage.ZH
        EN -> ResolvedLanguage.EN
        SYSTEM -> {
            val normalized = systemLanguageTag.trim().lowercase(Locale.ROOT)
            if (normalized.startsWith("zh")) ResolvedLanguage.ZH else ResolvedLanguage.EN
        }
    }

    fun toJavaLocale(
        systemLanguageTag: String = Locale.getDefault().toLanguageTag()
    ): Locale = when (resolveEffective(systemLanguageTag)) {
        ResolvedLanguage.ZH -> Locale.SIMPLIFIED_CHINESE
        ResolvedLanguage.EN -> Locale.US
    }
}
