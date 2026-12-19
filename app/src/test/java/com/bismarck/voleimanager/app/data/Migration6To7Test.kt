package com.bismarck.voleimanager.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val TEST_DB = "migration_test_db"

/**
 * Cria o banco no esquema da versão 6, aplica [AppDatabase.MIGRATION_6_7] e abre com Room na
 * versão 7 — a abertura falha se o esquema migrado divergir do esperado pelas entidades.
 */
@RunWith(RobolectricTestRunner::class)
class Migration6To7Test {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(TEST_DB)
    }

    @Test
    fun migrate6To7_preservesDataAndMatchesRoomSchema() {
        val legacyDb = createVersion6Database(context, TEST_DB)
        legacyDb.execSQL(
            "INSERT INTO players (id, name, elo, matchesPlayed, victories, isPriority, groupName, dailyToll, tollDate) " +
                "VALUES (1, 'Ana', 1300.0, 4, 2, 1, 'Grupo', 0, '')"
        )
        legacyDb.execSQL(
            "INSERT INTO group_configs (groupName, teamSize, victoryLimit, priorityEnabled, scoreEnabled, balancingMode, onboardingStep) " +
                "VALUES ('Grupo', 6, 3, 1, 1, 'REBALANCE', 3)"
        )
        legacyDb.execSQL(
            "INSERT INTO group_configs (groupName, teamSize, victoryLimit, priorityEnabled, scoreEnabled, balancingMode, onboardingStep) " +
                "VALUES ('Novo', 6, 3, 1, 1, 'REBALANCE', 0)"
        )
        AppDatabase.MIGRATION_6_7.migrate(legacyDb.asConnection())
        // As migrações seguintes são aplicadas para que o Room possa abrir o banco na versão atual.
        AppDatabase.MIGRATION_7_8.migrate(legacyDb.asConnection())
        AppDatabase.MIGRATION_8_9.migrate(legacyDb.asConnection())
        AppDatabase.MIGRATION_9_10.migrate(legacyDb.asConnection())
        AppDatabase.MIGRATION_10_11.migrate(legacyDb.asConnection())
        AppDatabase.MIGRATION_11_12.migrate(legacyDb.asConnection())
        AppDatabase.MIGRATION_12_13.migrate(legacyDb.asConnection())
        AppDatabase.MIGRATION_13_14.migrate(legacyDb.asConnection())
        AppDatabase.MIGRATION_14_15.migrate(legacyDb.asConnection())
        legacyDb.version = 15
        legacyDb.close()

        val room = Room.databaseBuilder(context, AppDatabase::class.java, TEST_DB)
            .addMigrations(AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9, AppDatabase.MIGRATION_9_10, AppDatabase.MIGRATION_10_11, AppDatabase.MIGRATION_11_12, AppDatabase.MIGRATION_12_13, AppDatabase.MIGRATION_13_14, AppDatabase.MIGRATION_14_15, AppDatabase.MIGRATION_15_16, AppDatabase.MIGRATION_16_17, AppDatabase.MIGRATION_17_18, AppDatabase.MIGRATION_18_19, AppDatabase.MIGRATION_19_20, AppDatabase.MIGRATION_20_21, AppDatabase.MIGRATION_21_22, AppDatabase.MIGRATION_22_23, AppDatabase.MIGRATION_23_24)
            .build()

        try {
            // Abre o banco: o Room valida aqui o esquema resultante da migração.
            val dao = room.voleiDao()
            val migratedDb = room.openHelper.writableDatabase
            assertEquals(24, migratedDb.version)

            migratedDb.query(
                "SELECT groupType, tournamentFormat, tournamentStarted, onboardingStep FROM group_configs WHERE groupName = 'Grupo'"
            ).use {
                assertTrue(it.moveToFirst())
                assertEquals("RECREATIONAL", it.getString(0))
                assertTrue(it.isNull(1))
                assertEquals(0, it.getInt(2))
                // Passo 3 (TEAM_SIZE antigo) vira 4 com o novo passo de tipo de grupo.
                assertEquals(4, it.getInt(3))
            }

            // Quem estava no passo do nome do grupo (0) não é deslocado.
            migratedDb.query("SELECT onboardingStep FROM group_configs WHERE groupName = 'Novo'").use {
                assertTrue(it.moveToFirst())
                assertEquals(0, it.getInt(0))
            }

            migratedDb.query("SELECT name, preferredPosition, secondaryPosition FROM players WHERE id = 1").use {
                assertTrue(it.moveToFirst())
                assertEquals("Ana", it.getString(0))
                assertTrue(it.isNull(1))
                assertTrue(it.isNull(2))
            }

            // As novas tabelas existem e são consultáveis pelo DAO gerado.
            runBlocking {
                assertEquals(emptyList<Any>(), dao.getTournamentTeamsByGroupSync("Grupo"))
                assertEquals(emptyList<Any>(), dao.getTournamentTeamMembersByGroupSync("Grupo"))
                assertEquals(emptyList<Any>(), dao.getTournamentMatchesByGroupSync("Grupo"))
                assertEquals(emptyList<Any>(), dao.getGroupLogsByGroupSync("Grupo"))
            }
        } finally {
            room.close()
            context.deleteDatabase(TEST_DB)
        }
    }

}
