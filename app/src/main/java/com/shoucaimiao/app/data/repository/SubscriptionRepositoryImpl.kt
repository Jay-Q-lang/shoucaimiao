package com.shoucaimiao.app.data.repository

import com.shoucaimiao.app.data.local.SubscriptionDao
import com.shoucaimiao.app.data.local.toDomain
import com.shoucaimiao.app.data.local.toEntity
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.repository.SubscriptionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SubscriptionRepositoryImpl(
    private val dao: SubscriptionDao
) : SubscriptionRepository {

    override fun observeAll(): Flow<List<Subscription>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllOnce(): List<Subscription> =
        dao.getAllOnce().map { it.toDomain() }

    override suspend fun getById(id: Long): Subscription? =
        dao.getById(id)?.toDomain()

    override suspend fun upsert(subscription: Subscription): Long =
        dao.upsert(subscription.toEntity())

    override suspend fun updateAll(subscriptions: List<Subscription>) {
        if (subscriptions.isNotEmpty()) {
            dao.updateAll(subscriptions.map { it.toEntity() })
        }
    }

    override suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    override suspend fun replaceAll(subscriptions: List<Subscription>) {
        dao.replaceAll(subscriptions.map { it.toEntity() })
    }

    override suspend fun replaceAllAndReturnIds(subscriptions: List<Subscription>): List<Long> {
        return dao.replaceAllAndReturnIds(subscriptions.map { it.toEntity() })
    }
}
