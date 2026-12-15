package com.shoucaimiao.app.domain.repository

import com.shoucaimiao.app.domain.model.Subscription
import kotlinx.coroutines.flow.Flow

interface SubscriptionRepository {
    fun observeAll(): Flow<List<Subscription>>
    suspend fun getAllOnce(): List<Subscription>
    suspend fun getById(id: Long): Subscription?
    suspend fun upsert(subscription: Subscription): Long
    suspend fun updateAll(subscriptions: List<Subscription>)
    suspend fun deleteById(id: Long)
    suspend fun replaceAll(subscriptions: List<Subscription>)
    suspend fun replaceAllAndReturnIds(subscriptions: List<Subscription>): List<Long> {
        replaceAll(subscriptions)
        return getAllOnce().map { it.id }
    }
}
