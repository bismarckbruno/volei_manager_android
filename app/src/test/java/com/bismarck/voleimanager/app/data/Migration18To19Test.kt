package com.bismarck.voleimanager.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val TEST_DB_18_19 = "migration_18_19_test_db"

/**
 * Chega até a versão 18 pelo caminho real de atualização, aplica [AppDatabase.MIGRATION_18_19] e
 * abre com Room na versão 19. Cobre as colunas dos campeonatos: calendário/regras/assistente em
 * `group_configs`, `poolIndex` em `tournament_teams` e `scheduledDate` em `tournament_matches`.
 */
@RunWith(RobolectricTestRunner::class)
class Migration18To19Test {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(TEST_DB_18_19)
    }

    @Test
    fun migrate18To19_addsTournamentColumnsWithDefaults() {
        val legacyDb = createVersion6Database(context, TEST_DB_18_19)
        legacyDb.execSQL(
            "INSERT INTO group_configs (groupName, teamSize, victoryLimit, priorityEnabled, scoreEnabled, balancingMode, onboardingStep) " +
                "VALUES ('Grupo', 6, 3, 1, 1, 'REBALANCE', 5)"
        )
        val path = listOf(
            AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9,
            AppDatabase.MIGRATION_9_10, AppDatabase.MIGRATION_10_11, AppDatabase.MIGRATION_11_12,
            AppDatabase.MIGRATION_12_13, AppDatabase.MIGRATION_13_14, AppDatabase.MIGRATION_14_15,
            AppDatabase.MIGRATION_15_16, AppDatabase.MIGRATION_16_17, AppDatabase.MIGRATION_17_18
        )
        path.forEach { it.migrate(legacyDb.asConnection()) }
        legacyDb.execSQL(
            "INSERT INTO tournament_teams (groupName, teamKey, isActive, createdAt) VALUES ('Grupo', 'A', 1, 0)"
        )
        legacyDb.execSQL(
            "INSERT INTO tournament_matches (groupName, phase, roundIndex, orderInRound, status) " +
                "VALUES ('Grupo', 'KNOCKOUT', 0, 0, 'PENDING')"
        )

        AppDatabase.MIGRATION_18_19.migrate(legacyDb.asConnection())
        legacyDb.version = 19
        legacyDb.close()

        val room = Room.databaseBuilder(context, AppDatabase::class.java, TEST_DB_18_19)
            .addMigrations(*(path + AppDatabase.MIGRATION_18_19 + AppDatabase.MIGRATION_19_20 + AppDatabase.MIGRATION_20_21 + AppDatabase.MIGRATION_21_22 + AppDatabase.MIGRATION_22_23 + AppDatabase.MIGRATION_23_24).toTypedArray())
            .build()

        try {
            assertEquals(24, room.openHelper.writableDatabase.version)
            val config = runBlocking { room.voleiDao().getGroupConfig("Grupo") }!!
            assertEquals("SINGLE_DAY", config.tournamentCalendar)
            assertTrue(config.thirdPlaceMatch)
            assertEquals(2, config.tournamentGroupCount)
            assertEquals(2, config.qualifiersPerGroup)
            assertEquals(false, config.doubleRoundRobin)
            assertEquals(0, config.tournamentSetupStep)
            assertEquals("", config.tournamentParticipantIds)

            val team = runBlocking { room.voleiDao().getTournamentTeamsByGroupSync("Grupo") }.single()
            assertNull(team.poolIndex)
            val match = runBlocking { room.voleiDao().getTournamentMatchesByGroupSync("Grupo") }.single()
            assertNull(match.scheduledDate)
        } finally {
            room.close()
            context.deleteDatabase(TEST_DB_18_19)
        }
    }
}
