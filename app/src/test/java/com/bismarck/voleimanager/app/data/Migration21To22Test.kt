package com.bismarck.voleimanager.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val TEST_DB_21_22 = "migration_21_22_test_db"

/**
 * Chega até a versão 21 pelo caminho real de atualização, aplica [AppDatabase.MIGRATION_21_22] e
 * abre com Room na versão 22. Cobre as colunas `premiumOnly` e `lockedByPlan` em `group_configs`,
 * desligadas nos grupos existentes (quem já usa o app não perde nada).
 */
@RunWith(RobolectricTestRunner::class)
class Migration21To22Test {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(TEST_DB_21_22)
    }

    @Test
    fun migrate21To22_addsPlanFlagsOff() {
        val legacyDb = createVersion6Database(context, TEST_DB_21_22)
        legacyDb.execSQL(
            "INSERT INTO group_configs (groupName, teamSize, victoryLimit, priorityEnabled, scoreEnabled, balancingMode, onboardingStep) " +
                "VALUES ('Grupo', 6, 3, 1, 1, 'REBALANCE', 5)"
        )
        val path = listOf(
            AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9,
            AppDatabase.MIGRATION_9_10, AppDatabase.MIGRATION_10_11, AppDatabase.MIGRATION_11_12,
            AppDatabase.MIGRATION_12_13, AppDatabase.MIGRATION_13_14, AppDatabase.MIGRATION_14_15,
            AppDatabase.MIGRATION_15_16, AppDatabase.MIGRATION_16_17, AppDatabase.MIGRATION_17_18,
            AppDatabase.MIGRATION_18_19, AppDatabase.MIGRATION_19_20, AppDatabase.MIGRATION_20_21
        )
        path.forEach { it.migrate(legacyDb.asConnection()) }

        AppDatabase.MIGRATION_21_22.migrate(legacyDb.asConnection())
        legacyDb.version = 22
        legacyDb.close()

        val room = Room.databaseBuilder(context, AppDatabase::class.java, TEST_DB_21_22)
            .addMigrations(*(path + AppDatabase.MIGRATION_21_22 + AppDatabase.MIGRATION_22_23 + AppDatabase.MIGRATION_23_24).toTypedArray())
            .build()

        try {
            assertEquals(24, room.openHelper.writableDatabase.version)
            val config = runBlocking { room.voleiDao().getGroupConfig("Grupo") }!!
            assertFalse(config.premiumOnly)
            assertFalse(config.lockedByPlan)
        } finally {
            room.close()
            context.deleteDatabase(TEST_DB_21_22)
        }
    }
}
