package com.shoucaimiao.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class CycleType(val label: String) {
    MONTHLY("每月"),
    QUARTERLY("每季"),
    YEARLY("每年"),
    CUSTOM_DAYS("自定义天数")
}

@Serializable
enum class SubscriptionStatus(val label: String) {
    ACTIVE("生效中"),
    CANCELLED("已取消"),
    PAUSED("已暂停")
}

@Serializable
enum class SubscriptionSource(val label: String) {
    MANUAL("手动录入"),
    AI("AI智能识别")
}
