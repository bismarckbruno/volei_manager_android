package com.bismarck.voleimanager.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val TEST_DB_23_24 = "migration_23_24_test_db"

/**
 * Chega até a versão 23 pelo caminho real de atualização, aplica [AppDatabase.MIGRATION_23_24] e
 * abre com Room na versão 24. Cobre a coluna `accountUid` em `group_configs`, nula nos grupos
 * existentes (a conta logada assume esses grupos ao abrir o app).
 */
@RunWith(RobolectricTestRunner::class)
class Migration23To24Test {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(TEST_DB_23_24)
    }

    @Test
    fun migrate23To24_addsAccountUidEmpty() {
        val legacyDb = createVersion6Database(context, TEST_DB_23_24)
        val path = listOf(
            AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9,
            AppDatabase.MIGRATION_9_10, AppDatabase.MIGRATION_10_11, AppDatabase.MIGRATION_11_12,
            AppDatabase.MIGRATION_12_13, AppDatabase.MIGRATION_13_14, AppDatabase.MIGRATION_14_15,
            AppDatabase.MIGRATION_15_16, AppDatabase.MIGRATION_16_17, AppDatabase.MIGRATION_17_18,
            AppDatabase.MIGRATION_18_19, AppDatabase.MIGRATION_19_20, AppDatabase.MIGRATION_20_21,
            AppDatabase.MIGRATION_21_22, AppDatabase.MIGRATION_22_23
        )
        path.forEach { it.migrate(legacyDb.asConnection()) }
        legacyDb.execSQL("INSERT INTO group_configs (groupName, teamSize, victoryLimit, priorityEnabled, scoreEnabled, balancingMode, onboardingStep, publicId) VALUES ('Vôlei', 4, 2, 0, 0, 'REBALANCE', 99, 'pid-1')")

        AppDatabase.MIGRATION_23_24.migrate(legacyDb.asConnection())
        legacyDb.version = 24
        legacyDb.close()

        val room = Room.databaseBuilder(context, AppDatabase::class.java, TEST_DB_23_24)
            .addMigrations(*(path + AppDatabase.MIGRATION_23_24).toTypedArray())
            .build()

        try {
            assertEquals(24, room.openHelper.writableDatabase.version)
            val config = runBlocking { room.voleiDao().getGroupConfig("Vôlei") }!!
            assertEquals("pid-1", config.publicId)
            assertNull(config.accountUid)
        } finally {
            room.close()
            context.deleteDatabase(TEST_DB_23_24)
        }
    }
}
