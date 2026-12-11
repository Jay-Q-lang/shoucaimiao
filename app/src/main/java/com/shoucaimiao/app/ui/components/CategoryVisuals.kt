package com.shoucaimiao.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shoucaimiao.app.R
import com.shoucaimiao.app.domain.model.Subscription

object CategoryVisuals {

    @DrawableRes
    fun iconResFor(rawCategory: String): Int {
        return when (Subscription.normalizeCategory(rawCategory)) {
            "影视娱乐" -> R.drawable.ic_cat_entertainment
            "手机号/通信" -> R.drawable.ic_cat_sim
            "AI服务" -> R.drawable.ic_cat_ai
            "效率工具" -> R.drawable.ic_cat_productivity
            "云存储" -> R.drawable.ic_cat_cloud
            "游戏会员" -> R.drawable.ic_cat_gaming
            "网络/服务器" -> R.drawable.ic_cat_network
            "生活购物" -> R.drawable.ic_cat_shopping
            "阅读学习" -> R.drawable.ic_cat_reading
            else -> R.drawable.ic_cat_other
        }
    }
}

@Composable
fun CategoryIconBadge(
    category: String,
    modifier: Modifier = Modifier,
    containerSize: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
) {
    Box(
        modifier = modifier
            .size(containerSize)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = CategoryVisuals.iconResFor(category)),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}
