package com.shoucaimiao.app.notification

import com.shoucaimiao.app.data.preferences.AppSettings
import com.shoucaimiao.app.domain.logic.SubscriptionSpendSummary
import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.domain.model.PaymentRecordSource
import com.shoucaimiao.app.domain.model.ResolvedLanguage
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import com.shoucaimiao.app.domain.repository.PaymentRecordRepository
import com.shoucaimiao.app.domain.repository.SubscriptionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.atomic.AtomicLong

class ReminderCoordinatorPaymentTest {

    private val zone = ZoneId.of("Asia/Shanghai")
    private val fixedZdt = ZonedDateTime.of(2026, 5, 10, 10, 0, 0, 0, zone)
    private val fixedToday: LocalDate = fixedZdt.toLocalDate()
    private val fixedClock: Clock = Clock.fixed(fixedZdt.toInstant(), zone)

    private class FakeSubscriptionRepository(
        initial: List<Subscription> = emptyList(),
        private val readDelayMs: Long = 0L
    ) : SubscriptionRepository {
        private val state = MutableStateFlow(initial)
        private val nextId = AtomicLong((initial.maxOfOrNull { it.id } ?: 0L) + 1L)

        override fun observeAll(): Flow<List<Subscription>> = state

        override suspend fun getAllOnce(): List<Subscription> {
            if (readDelayMs > 0L) delay(readDelayMs)
            return state.value
        }

        override suspend fun getById(id: Long): Subscription? {
            if (readDelayMs > 0L) delay(readDelayMs)
            return state.value.firstOrNull { it.id == id }
        }

        override suspend fun upsert(subscription: Subscription): Long = synchronized(this) {
            val id = if (subscription.id > 0L) subscription.id else nextId.getAndIncrement()
            val saved = subscription.copy(id = id)
            state.value = state.value.filterNot { it.id == id } + saved
            id
        }

        override suspend fun updateAll(subscriptions: List<Subscription>) = synchronized(this) {
            val byId = subscriptions.associateBy { it.id }
            state.value = state.value.map { byId[it.id] ?: it }
        }

        override suspend fun deleteById(id: Long) = synchronized(this) {
            state.value = state.value.filterNot { it.id == id }
        }

        override suspend fun replaceAll(subscriptions: List<Subscription>) = synchronized(this) {
            state.value = subscriptions
        }
    }

    private class FakePaymentRecordRepository(
        initial: List<PaymentRecord> = emptyList(),
        private val writeDelayMs: Long = 0L
    ) : PaymentRecordRepository {
        private val state = MutableStateFlow(initial)
        private val nextId = AtomicLong((initial.maxOfOrNull { it.id } ?: 0L) + 1L)

        override fun observeAll(): Flow<List<PaymentRecord>> = state

        override fun observeBySubscriptionId(subscriptionId: Long): Flow<List<PaymentRecord>> =
            state.map { list -> list.filter { it.subscriptionId == subscriptionId } }

        override suspend fun getAllOnce(): List<PaymentRecord> = state.value

        override suspend fun existsAutoRecord(subscriptionId: Long, billingDueDate: LocalDate): Boolean {
            return state.value.any { record ->
                record.subscriptionId == subscriptionId &&
                    record.billingDueDate == billingDueDate &&
                    (record.source == PaymentRecordSource.MANUAL_RENEW ||
                        record.source == PaymentRecordSource.AUTO_CONFIRM)
            }
        }

        override suspend fun upsert(record: PaymentRecord): Long {
            if (writeDelayMs > 0L) delay(writeDelayMs)
            return synchronized(this) {
                val id = if (record.id > 0L) record.id else nextId.getAndIncrement()
                val saved = record.copy(id = id)
                state.value = state.value.filterNot { it.id == id } + saved
                id
            }
        }

        override suspend fun insertAll(records: List<PaymentRecord>) = synchronized(this) {
            records.forEach { record ->
                val id = if (record.id > 0L) record.id else nextId.getAndIncrement()
                state.value = state.value + record.copy(id = id)
            }
        }

        override suspend fun deleteById(id: Long) = synchronized(this) {
            state.value = state.value.filterNot { it.id == id }
        }

        override suspend fun replaceAll(records: List<PaymentRecord>) = synchronized(this) {
            state.value = records
        }
    }

    private class FakeBadgePort(
        private val onSync: () -> Unit = {}
    ) : NotificationBadgePort {
        val cancelledIds = mutableListOf<Long>()
        var lastSpendBySubId: Map<Long, SubscriptionSpendSummary> = emptyMap()
        var syncCallCount = 0

        override fun syncPendingNotifications(
            subscriptions: List<Subscription>,
            today: LocalDate,
            now: Instant,
            showDailySummary: Boolean,
            forceAlert: Boolean,
            rateTable: ExchangeRateTable,
            language: ResolvedLanguage,
            spendBySubId: Map<Long, SubscriptionSpendSummary>
        ) {
            syncCallCount++
            lastSpendBySubId = spendBySubId
            onSync()
        }

        override fun cancelSubscriptionNotification(subscriptionId: Long) {
            cancelledIds.add(subscriptionId)
        }
    }

    private class MutableClock(
        private var currentInstant: Instant,
        private val zoneId: ZoneId
    ) : Clock() {
        override fun getZone(): ZoneId = zoneId
        override fun withZone(zone: ZoneId): Clock = MutableClock(currentInstant, zone)
        override fun instant(): Instant = currentInstant
        fun advanceSeconds(seconds: Long) {
            currentInstant = currentInstant.plusSeconds(seconds)
        }
    }

    private class FakeSchedulePort : ReminderSchedulePort {
        val scheduledInstants = mutableListOf<Instant>()
        override fun scheduleNextAlarm(triggerAt: Instant) {
            scheduledInstants.add(triggerAt)
        }
    }

    private class FakeSettingsProvider(
        private val settings: AppSettings = AppSettings()
    ) : ReminderSettingsProvider {
        override suspend fun getSettingsOnce(): AppSettings = settings
    }

    private fun buildCoordinator(
        subRepo: FakeSubscriptionRepository,
        payRepo: FakePaymentRecordRepository,
        badgePort: FakeBadgePort = FakeBadgePort(),
        schedulePort: FakeSchedulePort = FakeSchedulePort(),
        settings: AppSettings = AppSettings(),
        clock: Clock = fixedClock,
        monotonicNanos: () -> Long = System::nanoTime
    ) = ReminderCoordinator(
        repository = subRepo,
        paymentRepository = payRepo,
        settingsProvider = FakeSettingsProvider(settings),
        badgePort = badgePort,
        schedulePort = schedulePort,
        clock = clock,
        monotonicNanos = monotonicNanos
    )

    @Test
    fun `markRenewed records one MANUAL_RENEW payment, advances due date, clears pendingConfirm, and returns true`() =
        runBlocking {
            val sub = Subscription(
                id = 1L,
                name = "iCloud",
                category = "云服务",
                priceCents = 2100L,
                cycleType = CycleType.MONTHLY,
                nextDueDate = fixedToday.plusDays(2),
                anchorDay = 12,
                pendingConfirm = true,
                pendingConfirmDueDate = fixedToday.minusDays(28)
            )
            val subRepo = FakeSubscriptionRepository(listOf(sub))
            val payRepo = FakePaymentRecordRepository()
            val badgePort = FakeBadgePort()
            val coordinator = buildCoordinator(subRepo, payRepo, badgePort)

            val recorded = coordinator.markRenewed(1L)

            assertTrue(recorded)
            val payments = payRepo.getAllOnce()
            assertEquals(1, payments.size)
            assertEquals(PaymentRecordSource.MANUAL_RENEW, payments[0].source)
            assertEquals(1L, payments[0].subscriptionId)
            assertEquals(2100L, payments[0].paidCnyCents)
            assertEquals(fixedToday.plusDays(2), payments[0].billingDueDate)
            assertEquals(fixedToday, payments[0].paidDate)

            val updated = subRepo.getById(1L)!!
            assertEquals(LocalDate.of(2026, 6, 12), updated.nextDueDate)
            assertFalse(updated.pendingConfirm)
            assertNull(updated.pendingConfirmDueDate)
            assertTrue(badgePort.cancelledIds.contains(1L))
            assertEquals(1, badgePort.lastSpendBySubId[1L]?.count)
            assertEquals(2100L, badgePort.lastSpendBySubId[1L]?.totalCnyCents)
        }

    @Test
    fun `markRenewed on zero-price subscription advances due date, writes zero payments, and returns false`() =
        runBlocking {
            val sub = Subscription(
                id = 2L,
                name = "Free Plan",
                category = "其他",
                priceCents = 0L,
                cycleType = CycleType.MONTHLY,
                nextDueDate = fixedToday.plusDays(1),
                anchorDay = 11
            )
            val subRepo = FakeSubscriptionRepository(listOf(sub))
            val payRepo = FakePaymentRecordRepository()
            val coordinator = buildCoordinator(subRepo, payRepo)

            val recorded = coordinator.markRenewed(2L)

            assertFalse(recorded)
            assertTrue(payRepo.getAllOnce().isEmpty())
            assertEquals(LocalDate.of(2026, 6, 11), subRepo.getById(2L)!!.nextDueDate)
        }

    @Test
    fun `markRenewed skips duplicate record when existsAutoRecord is already true`() = runBlocking {
        val dueDate = fixedToday.plusDays(2)
        val sub = Subscription(
            id = 3L,
            name = "Music",
            category = "影音娱乐",
            priceCents = 1500L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = dueDate,
            anchorDay = dueDate.dayOfMonth
        )
        val existingRecord = PaymentRecord(
            id = 10L,
            subscriptionId = 3L,
            subscriptionName = "Music",
            category = "影音娱乐",
            currency = "CNY",
            paidAmountCents = 1500L,
            exchangeRateToCny = BigDecimal("1.000000"),
            paidCnyCents = 1500L,
            billingDueDate = dueDate,
            paidDate = fixedToday,
            source = PaymentRecordSource.MANUAL_RENEW
        )
        val subRepo = FakeSubscriptionRepository(listOf(sub))
        val payRepo = FakePaymentRecordRepository(listOf(existingRecord))
        val coordinator = buildCoordinator(subRepo, payRepo)

        val recorded = coordinator.markRenewed(3L)

        assertFalse(recorded)
        assertEquals(1, payRepo.getAllOnce().size)
        assertEquals(LocalDate.of(2026, 6, 12), subRepo.getById(3L)!!.nextDueDate)
    }

    @Test
    fun `concurrent markRenewed calls are serialized and produce strictly one PaymentRecord`() =
        runBlocking {
            val sub = Subscription(
                id = 4L,
                name = "Netflix",
                category = "影音娱乐",
                priceCents = 6800L,
                cycleType = CycleType.MONTHLY,
                nextDueDate = fixedToday.plusDays(1),
                anchorDay = 11
            )
            val subRepo = FakeSubscriptionRepository(listOf(sub), readDelayMs = 40L)
            val payRepo = FakePaymentRecordRepository(writeDelayMs = 40L)
            val coordinator = buildCoordinator(subRepo, payRepo)

            val results = withContext(Dispatchers.Default) {
                listOf(
                    async { coordinator.markRenewed(4L) },
                    async { coordinator.markRenewed(4L) }
                ).awaitAll()
            }

            assertEquals(1, results.count { it })
            assertEquals(1, payRepo.getAllOnce().size)
            assertEquals(LocalDate.of(2026, 6, 11), subRepo.getById(4L)!!.nextDueDate)
        }

    @Test
    fun `concurrent confirmAutoRenewalChecked calls are serialized and produce strictly one PaymentRecord`() =
        runBlocking {
            val coveredDue = LocalDate.of(2026, 5, 8)
            val sub = Subscription(
                id = 5L,
                name = "Spotify",
                category = "影音娱乐",
                priceCents = 1500L,
                cycleType = CycleType.MONTHLY,
                nextDueDate = LocalDate.of(2026, 6, 8),
                anchorDay = 8,
                autoRenew = true,
                pendingConfirm = true,
                pendingConfirmDueDate = coveredDue
            )
            val subRepo = FakeSubscriptionRepository(listOf(sub), readDelayMs = 40L)
            val payRepo = FakePaymentRecordRepository(writeDelayMs = 40L)
            val coordinator = buildCoordinator(subRepo, payRepo)

            val results = withContext(Dispatchers.Default) {
                listOf(
                    async { coordinator.confirmAutoRenewalChecked(5L) },
                    async { coordinator.confirmAutoRenewalChecked(5L) }
                ).awaitAll()
            }

            assertEquals(1, results.count { it })
            val payments = payRepo.getAllOnce()
            assertEquals(1, payments.size)
            assertEquals(PaymentRecordSource.AUTO_CONFIRM, payments[0].source)
            assertEquals(coveredDue, payments[0].billingDueDate)
            val updated = subRepo.getById(5L)!!
            assertFalse(updated.pendingConfirm)
            assertNull(updated.pendingConfirmDueDate)
            assertEquals(LocalDate.of(2026, 6, 8), updated.nextDueDate)
        }

    @Test
    fun `confirmAutoRenewalChecked falls back to previousDueDate when pendingConfirmDueDate is null`() =
        runBlocking {
            val marchToday = LocalDate.of(2027, 3, 2)
            val marchClock = Clock.fixed(ZonedDateTime.of(2027, 3, 2, 10, 0, 0, 0, zone).toInstant(), zone)
            val sub = Subscription(
                id = 6L,
                name = "iCloud+",
                category = "云服务",
                priceCents = 2100L,
                cycleType = CycleType.MONTHLY,
                nextDueDate = LocalDate.of(2027, 3, 31),
                anchorDay = 31,
                autoRenew = true,
                pendingConfirm = true,
                pendingConfirmDueDate = null
            )
            val subRepo = FakeSubscriptionRepository(listOf(sub))
            val payRepo = FakePaymentRecordRepository()
            val badgePort = FakeBadgePort()
            val coordinator = buildCoordinator(subRepo, payRepo, badgePort, clock = marchClock)

            val recorded = coordinator.confirmAutoRenewalChecked(6L)

            assertTrue(recorded)
            val payments = payRepo.getAllOnce()
            assertEquals(1, payments.size)
            assertEquals(LocalDate.of(2027, 2, 28), payments[0].billingDueDate)
            assertEquals(LocalDate.of(2027, 2, 28), payments[0].paidDate)
            val updated = subRepo.getById(6L)!!
            assertFalse(updated.pendingConfirm)
            assertNull(updated.pendingConfirmDueDate)
            assertTrue(badgePort.cancelledIds.contains(6L))
            assertEquals(marchToday.year, 2027)
        }

    @Test
    fun `markCancelled on pendingConfirm clears flags and writes zero payment records`() = runBlocking {
        val sub = Subscription(
            id = 7L,
            name = "Gym App",
            category = "健康",
            priceCents = 3000L,
            cycleType = CycleType.MONTHLY,
            nextDueDate = fixedToday.plusDays(20),
            autoRenew = true,
            pendingConfirm = true,
            pendingConfirmDueDate = fixedToday.minusDays(10),
            snoozedUntil = fixedZdt.plusHours(4).toInstant()
        )
        val subRepo = FakeSubscriptionRepository(listOf(sub))
        val payRepo = FakePaymentRecordRepository()
        val badgePort = FakeBadgePort()
        val coordinator = buildCoordinator(subRepo, payRepo, badgePort)

        coordinator.markCancelled(7L)

        assertTrue(payRepo.getAllOnce().isEmpty())
        val updated = subRepo.getById(7L)!!
        assertEquals(SubscriptionStatus.CANCELLED, updated.status)
        assertFalse(updated.pendingConfirm)
        assertNull(updated.pendingConfirmDueDate)
        assertNull(updated.snoozedUntil)
        assertTrue(badgePort.cancelledIds.contains(7L))
    }

    @Test
    fun `concurrent markRenewed stays debounced when call 1 holds mutex past 2s inside reconcile`() =
        runBlocking {
            val mutableClock = MutableClock(fixedZdt.toInstant(), zone)
            val monoNanos = AtomicLong(0L)
            val sub = Subscription(
                id = 8L,
                name = "Cloud Storage",
                category = "云服务",
                priceCents = 2000L,
                cycleType = CycleType.MONTHLY,
                nextDueDate = fixedToday.plusDays(1),
                anchorDay = 11
            )
            val subRepo = FakeSubscriptionRepository(listOf(sub), readDelayMs = 40L)
            val payRepo = FakePaymentRecordRepository(writeDelayMs = 40L)
            val badgePort = FakeBadgePort(
                onSync = {
                    if (mutableClock.instant() == fixedZdt.toInstant()) {
                        mutableClock.advanceSeconds(3L)
                        monoNanos.addAndGet(3_000_000_000L)
                    }
                }
            )
            val coordinator = buildCoordinator(
                subRepo = subRepo,
                payRepo = payRepo,
                badgePort = badgePort,
                clock = mutableClock,
                monotonicNanos = { monoNanos.get() }
            )

            val results = withContext(Dispatchers.Default) {
                listOf(
                    async { coordinator.markRenewed(8L) },
                    async { coordinator.markRenewed(8L) }
                ).awaitAll()
            }

            assertEquals(1, results.count { it })
            assertEquals(1, payRepo.getAllOnce().size)
            assertEquals(LocalDate.of(2026, 6, 11), subRepo.getById(8L)!!.nextDueDate)
        }

    @Test
    fun `markRenewed remains debounced on backward wall-clock jump until monotonic window expires`() =
        runBlocking {
            val mutableClock = MutableClock(fixedZdt.toInstant(), zone)
            val monoNanos = AtomicLong(10_000_000_000L)
            val sub = Subscription(
                id = 9L,
                name = "VPN",
                category = "工具",
                priceCents = 3000L,
                cycleType = CycleType.MONTHLY,
                nextDueDate = fixedToday.plusDays(1),
                anchorDay = 11
            )
            val subRepo = FakeSubscriptionRepository(listOf(sub))
            val payRepo = FakePaymentRecordRepository()
            val coordinator = buildCoordinator(
                subRepo = subRepo,
                payRepo = payRepo,
                clock = mutableClock,
                monotonicNanos = { monoNanos.get() }
            )

            assertTrue(coordinator.markRenewed(9L))

            // Backward wall-clock jump while monotonic clock advanced only 0.5s
            mutableClock.advanceSeconds(-60L)
            monoNanos.addAndGet(500_000_000L)
            assertFalse(coordinator.markRenewed(9L))
            assertEquals(1, payRepo.getAllOnce().size)
            assertEquals(LocalDate.of(2026, 6, 11), subRepo.getById(9L)!!.nextDueDate)

            // Monotonic window (2s) elapsed -> next deliberate renewal succeeds
            monoNanos.addAndGet(1_500_000_000L)
            assertTrue(coordinator.markRenewed(9L))
            assertEquals(2, payRepo.getAllOnce().size)
            assertEquals(LocalDate.of(2026, 7, 11), subRepo.getById(9L)!!.nextDueDate)
        }
}
