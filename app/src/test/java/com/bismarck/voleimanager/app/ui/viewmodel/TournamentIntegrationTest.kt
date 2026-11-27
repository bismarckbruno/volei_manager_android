package com.bismarck.voleimanager.app.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bismarck.voleimanager.app.data.VoleiRepository
import com.bismarck.voleimanager.app.data.model.GroupConfig
import com.bismarck.voleimanager.app.data.model.GroupType
import com.bismarck.voleimanager.app.data.model.MatchFormat
import com.bismarck.voleimanager.app.data.model.ONBOARDING_STEP_COMPLETE
import com.bismarck.voleimanager.app.data.model.Player
import com.bismarck.voleimanager.app.data.model.TournamentFormat
import com.bismarck.voleimanager.app.data.model.TournamentMatchStatus
import com.bismarck.voleimanager.app.data.model.TournamentPhase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val TOURNAMENT_GROUP = "Copa"

/** Campeonato de ponta a ponta no ViewModel real (DAO falso em memória). */
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class TournamentIntegrationTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun waitUntil(message: String, condition: () -> Boolean) {
        try {
            withTimeout(5_000) { while (!condition()) delay(20) }
        } catch (e: Exception) {
            throw AssertionError("Timeout esperando: $message", e)
        }
    }

    private fun setup(format: TournamentFormat, matchFormat: MatchFormat, playerCount: Int, teamSize: Int): TestEnv = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("volei", Context.MODE_PRIVATE).edit().clear().apply()
        val repo = VoleiRepository(FakeVoleiDao())
        val vm = createVoleiViewModel(app, repo, KeyStringProvider)
        repo.saveGroupConfig(
            GroupConfig(
                groupName = TOURNAMENT_GROUP,
                teamSize = teamSize,
                groupType = GroupType.TOURNAMENT_RECREATIONAL.name,
                onboardingStep = ONBOARDING_STEP_COMPLETE,
                tournamentFormat = format.name,
                matchFormat = matchFormat.name,
                thirdPlaceMatch = true,
                tournamentGroupCount = 2,
                qualifiersPerGroup = 2
            )
        )
        repo.insertPlayers((1..playerCount).map { Player(id = it, name = "P$it", elo = 1100.0 + it * 10, groupName = TOURNAMENT_GROUP) })
        vm.loadGroupConfig(TOURNAMENT_GROUP)
        waitUntil("grupo carregado") { vm.currentGroupConfig.value.groupName == TOURNAMENT_GROUP }
        withTimeout(5_000) { vm.currentGroupPlayers.first { it.size == playerCount } }
        vm.tournament.setParticipants((1..playerCount).toList(), true)
        TestEnv(vm, repo)
    }

    /** Joga a partida ao vivo até o fim, com o time da casa vencendo todos os sets. */
    private suspend fun playLiveMatchHomeWins(vm: VoleiViewModel, sets: Int) {
        val live = vm.tournament.view.value.liveMatch ?: error("sem partida ao vivo")
        repeat(sets) { setIndex ->
            vm.tournament.adjustPoints(TournamentSide.HOME, 25)
            vm.tournament.adjustPoints(TournamentSide.AWAY, 20)
            waitUntil("placar do set") { vm.tournament.view.value.liveMatch?.homeScore == 25 && vm.tournament.view.value.liveMatch?.awayScore == 20 }
            vm.tournament.closeSet(TournamentSide.HOME)
            if (setIndex < sets - 1) {
                waitUntil("set fechado") { vm.tournament.view.value.liveMatch?.homeSetsWon == setIndex + 1 }
            }
        }
        waitUntil("partida encerrada") {
            vm.tournament.view.value.matches.first { it.id == live.id }.status == TournamentMatchStatus.FINISHED.name
        }
    }

    private suspend fun playAllRemaining(vm: VoleiViewModel, setsPerMatch: Int) {
        var guard = 0
        while (true) {
            val next = vm.tournament.view.value.nextMatch ?: break
            vm.tournament.startMatch(next.id)
            waitUntil("partida iniciada") { vm.tournament.view.value.liveMatch?.id == next.id }
            playLiveMatchHomeWins(vm, setsPerMatch)
            delay(50)
            check(++guard < 50) { "loop de partidas" }
        }
    }

    @Test
    fun knockoutBestOfThree_playsToChampionWithThirdPlaceHistoryAndElo() = runBlocking {
        val env = setup(TournamentFormat.KNOCKOUT, MatchFormat.BO3, playerCount = 8, teamSize = 2)
        val vm = env.vm
        vm.tournament.drawTeams()
        waitUntil("4 times sorteados") { vm.tournament.view.value.teams.size == 4 && vm.tournament.view.value.teams.all { it.members.size == 2 } }

        vm.tournament.startTournament()
        waitUntil("torneio iniciado") { vm.currentGroupConfig.value.tournamentStarted && vm.tournament.view.value.matches.size == 4 }
        val matches = vm.tournament.view.value.matches
        assertEquals(1, matches.count { it.phase == TournamentPhase.THIRD_PLACE.name })

        playAllRemaining(vm, setsPerMatch = 2)

        val view = vm.tournament.view.value
        assertTrue("campeonato deveria ter terminado", view.isComplete)
        assertEquals(3, view.podium.size)
        val history = env.repo.getHistoryByGroupSync(TOURNAMENT_GROUP)
        assertEquals(4, history.size)
        assertTrue(history.all { it.teamALabel != null && it.matchFormat == MatchFormat.BO3.name && it.teamAScore == 2 })
        // 4 partidas × 4 jogadores = 16 registros de Elo.
        assertEquals(16, env.repo.getEloLogsByGroupSync(TOURNAMENT_GROUP).size)
        val champion = view.team(view.podium.first())!!
        val final = view.matches.first { it.phase == TournamentPhase.KNOCKOUT.name && it.roundIndex == 1 }
        assertEquals(final.winnerTeamId, champion.id)
    }

    @Test
    fun groupsThenKnockout_generatesBracketWhenGroupStageEnds() = runBlocking {
        val env = setup(TournamentFormat.GROUPS_KNOCKOUT, MatchFormat.BO1, playerCount = 16, teamSize = 2)
        val vm = env.vm
        vm.tournament.drawTeams()
        waitUntil("8 times") { vm.tournament.view.value.teams.size == 8 && vm.tournament.view.value.teams.all { it.members.isNotEmpty() } }
        vm.tournament.startTournament()
        // 2 grupos de 4 → 6 jogos cada.
        waitUntil("fase de grupos criada") { vm.tournament.view.value.matches.size == 12 }
        assertTrue(vm.tournament.view.value.teams.all { it.poolIndex != null })

        playAllRemaining(vm, setsPerMatch = 1)

        val view = vm.tournament.view.value
        val knockout = view.matches.filter { it.phase == TournamentPhase.KNOCKOUT.name }
        // Semifinais + final + 3º lugar.
        assertEquals(3, knockout.size)
        assertEquals(1, view.matches.count { it.phase == TournamentPhase.THIRD_PLACE.name })
        assertTrue(view.isComplete)
        assertEquals(12 + 4, env.repo.getHistoryByGroupSync(TOURNAMENT_GROUP).size)
        // Pontos de classificação gravados nos times (3 por vitória em set único).
        val teams = env.repo.getTournamentTeamsByGroupSync(TOURNAMENT_GROUP)
        assertEquals(teams.sumOf { it.wins } * 3, teams.sumOf { it.tournamentPoints })
    }

    @Test
    fun closeSet_rejectsTeamThatIsBehind() = runBlocking {
        val env = setup(TournamentFormat.ROUND_ROBIN, MatchFormat.BO3, playerCount = 6, teamSize = 2)
        val vm = env.vm
        vm.tournament.drawTeams()
        waitUntil("3 times") { vm.tournament.view.value.teams.size == 3 }
        vm.tournament.startTournament()
        waitUntil("jogos criados") { vm.tournament.view.value.matches.size == 3 }
        val next = vm.tournament.view.value.nextMatch!!
        vm.tournament.startMatch(next.id)
        waitUntil("ao vivo") { vm.tournament.view.value.liveMatch != null }
        vm.tournament.adjustPoints(TournamentSide.AWAY, 25)
        waitUntil("placar") { vm.tournament.view.value.liveMatch?.awayScore == 25 }
        vm.tournament.closeSet(TournamentSide.HOME)
        delay(200)
        val live = vm.tournament.view.value.liveMatch!!
        assertEquals(0, live.homeSetsWon ?: 0)
        assertEquals(25, live.awayScore)
    }
}
