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

private const val TEST_DB_22_23 = "migration_22_23_test_db"

/**
 * Chega até a versão 22 pelo caminho real de atualização, aplica [AppDatabase.MIGRATION_22_23] e
 * abre com Room na versão 23. Cobre a coluna `colorName` em `tournament_teams`, nula nos times
 * existentes (continuam com as cores padrão).
 */
@RunWith(RobolectricTestRunner::class)
class Migration22To23Test {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(TEST_DB_22_23)
    }

    @Test
    fun migrate22To23_addsTeamColorEmpty() {
        val legacyDb = createVersion6Database(context, TEST_DB_22_23)
        val path = listOf(
            AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9,
            AppDatabase.MIGRATION_9_10, AppDatabase.MIGRATION_10_11, AppDatabase.MIGRATION_11_12,
            AppDatabase.MIGRATION_12_13, AppDatabase.MIGRATION_13_14, AppDatabase.MIGRATION_14_15,
            AppDatabase.MIGRATION_15_16, AppDatabase.MIGRATION_16_17, AppDatabase.MIGRATION_17_18,
            AppDatabase.MIGRATION_18_19, AppDatabase.MIGRATION_19_20, AppDatabase.MIGRATION_20_21,
            AppDatabase.MIGRATION_21_22
        )
        path.forEach { it.migrate(legacyDb.asConnection()) }
        legacyDb.execSQL("INSERT INTO tournament_teams (groupName, teamKey, isActive, createdAt) VALUES ('Copa', 'A', 1, 0)")

        AppDatabase.MIGRATION_22_23.migrate(legacyDb.asConnection())
        legacyDb.version = 23
        legacyDb.close()

        val room = Room.databaseBuilder(context, AppDatabase::class.java, TEST_DB_22_23)
            .addMigrations(*(path + AppDatabase.MIGRATION_22_23 + AppDatabase.MIGRATION_23_24).toTypedArray())
            .build()

        try {
            assertEquals(24, room.openHelper.writableDatabase.version)
            val team = runBlocking { room.voleiDao().getTournamentTeamsByGroupSync("Copa") }.single()
            assertEquals("A", team.teamKey)
            assertNull(team.colorName)
        } finally {
            room.close()
            context.deleteDatabase(TEST_DB_22_23)
        }
    }
}
