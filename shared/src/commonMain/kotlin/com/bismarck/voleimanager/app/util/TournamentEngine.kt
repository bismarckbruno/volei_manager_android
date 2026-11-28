package com.bismarck.voleimanager.app.util

import com.bismarck.voleimanager.app.data.model.MatchFormat
import com.bismarck.voleimanager.app.data.model.Player
import com.bismarck.voleimanager.app.data.model.PlayerPosition
import com.bismarck.voleimanager.app.data.model.TournamentMatch
import com.bismarck.voleimanager.app.data.model.TournamentMatchStatus
import com.bismarck.voleimanager.app.data.model.TournamentPhase

/**
 * Regras puras dos campeonatos (sem Room, sem UI): sorteio equilibrado de times, montagem da
 * chave (mata-mata com cabeças de chave e byes), pontos corridos (método do círculo), fase de
 * grupos, tabela de classificação no sistema FIVB e fechamento de sets.
 *
 * As partidas planejadas ([PlannedMatch]) referenciam umas às outras por índice local
 * ([PlannedMatch.homeSourceIndex]); o ViewModel insere na ordem da lista e troca esses índices
 * pelos ids reais de [TournamentMatch.homeSourceMatchId]/[TournamentMatch.awaySourceMatchId].
 */
object TournamentEngine {

    /** Partida planejada antes de existir no banco. */
    data class PlannedMatch(
        val phase: TournamentPhase,
        /** Grupo da fase de grupos (índice, "0" = Grupo A); nulo nas demais fases. */
        val poolIndex: Int? = null,
        val roundIndex: Int,
        val orderInRound: Int,
        val homeTeamId: Int? = null,
        val awayTeamId: Int? = null,
        /** Índice (nesta mesma lista) da partida cujo vencedor — ou perdedor, no 3º lugar — entra aqui. */
        val homeSourceIndex: Int? = null,
        val awaySourceIndex: Int? = null,
        val isBye: Boolean = false
    )

    /** Linha da tabela de classificação. */
    data class StandingRow(
        val teamId: Int,
        val played: Int = 0,
        val wins: Int = 0,
        val losses: Int = 0,
        val setsWon: Int = 0,
        val setsLost: Int = 0,
        val pointsWon: Int = 0,
        val pointsLost: Int = 0,
        val points: Int = 0
    ) {
        val setRatio: Double
            get() = if (setsLost == 0) (if (setsWon == 0) 0.0 else Double.MAX_VALUE) else setsWon.toDouble() / setsLost
        val pointRatio: Double
            get() = if (pointsLost == 0) (if (pointsWon == 0) 0.0 else Double.MAX_VALUE) else pointsWon.toDouble() / pointsLost
    }

    // ------------------------------------------------------------------------------------------
    // Sorteio de times
    // ------------------------------------------------------------------------------------------

    /** Quantos times cabem com [participants] jogadores e [teamSize] por time (mínimo 2 times). */
    fun teamCountFor(participants: Int, teamSize: Int): Int =
        if (teamSize <= 0) 0 else participants / teamSize

    /**
     * Distribui [players] em [teamCount] times equilibrados pelo Elo. Todos os participantes
     * entram (quando a divisão não é exata, alguns times ficam com um jogador a mais, como
     * reserva). Jogadores "âncora" são espalhados primeiro, um por time: levantadores nos tipos
     * com posições ([usesPositions]), ou os marcados com prioridade ([usePriority]).
     *
     * Cada jogador vai para o time com menos jogadores e, no empate, o de menor Elo somado —
     * percorrendo do mais forte para o mais fraco, isso aproxima as médias de Elo dos times.
     *
     * Antes de tudo entram os "cabeças de time" ([captainIds]): no máximo um por time (os de
     * maior Elo, se houver mais cabeças que times; os que sobram entram como os demais).
     */
    fun drawBalancedTeams(
        players: List<Player>,
        teamCount: Int,
        usesPositions: Boolean,
        usePriority: Boolean,
        captainIds: Set<Int> = emptySet(),
        random: kotlin.random.Random = kotlin.random.Random.Default
    ): List<List<Player>> {
        if (teamCount <= 0) return emptyList()
        val shuffled = players.shuffled(random)
        val isAnchor: (Player) -> Boolean = when {
            usesPositions -> { p -> PlayerPosition.fromStoredValue(p.preferredPosition) == PlayerPosition.SETTER }
            usePriority -> { p -> p.isPriority }
            else -> { _ -> false }
        }
        val captains = shuffled.filter { it.id in captainIds }.sortedByDescending { it.elo }.take(teamCount)
        val captainSet = captains.map { it.id }.toSet()
        val rest = shuffled.filterNot { it.id in captainSet }
        val anchors = rest.filter(isAnchor).sortedByDescending { it.elo }
        val others = rest.filterNot(isAnchor).sortedByDescending { it.elo }
        val teams = List(teamCount) { mutableListOf<Player>() }
        fun place(p: Player, avoidTeamsWithAnchor: Boolean = false) {
            val target = teams.withIndex().minWith(
                compareBy<IndexedValue<MutableList<Player>>> { team ->
                    if (avoidTeamsWithAnchor && team.value.any(isAnchor)) 1 else 0
                }
                    .thenBy { it.value.size }
                    .thenBy { team -> team.value.sumOf { it.elo } }
                    .thenBy { it.index }
            )
            target.value.add(p)
        }
        captains.forEach { place(it) }
        // Âncoras: no máximo uma por time na primeira passada (de preferência em times cujo cabeça
        // não é âncora), o restante entra como os demais.
        val anchorSlots = (teamCount - teams.count { team -> team.any(isAnchor) }).coerceAtLeast(0)
        val firstAnchors = anchors.take(anchorSlots)
        firstAnchors.forEach { place(it, avoidTeamsWithAnchor = true) }
        (anchors.drop(anchorSlots) + others).sortedByDescending { it.elo }.forEach { place(it) }
        return teams
    }

    // ------------------------------------------------------------------------------------------
    // Mata-mata
    // ------------------------------------------------------------------------------------------

    fun nextPowerOfTwo(n: Int): Int {
        var p = 1
        while (p < n) p *= 2
        return p
    }

    /**
     * Ordem padrão das posições da chave por cabeça de chave (1 enfrenta o último, 2 o
     * penúltimo...), de modo que os melhores só se cruzem nas fases finais.
     * Ex.: tamanho 8 → [1, 8, 4, 5, 2, 7, 3, 6].
     */
    fun bracketSeedOrder(size: Int): List<Int> {
        if (size <= 1) return listOf(1)
        var order = listOf(1, 2)
        while (order.size < size) {
            val n = order.size * 2
            order = order.flatMap { listOf(it, n + 1 - it) }
        }
        return order
    }

    /**
     * Monta a chave eliminatória para [seededTeamIds] (do 1º cabeça de chave ao último).
     * Completa até a próxima potência de 2 com byes — os melhores cabeças de chave avançam
     * direto. Com [thirdPlace] e pelo menos 4 vagas, inclui a disputa de 3º lugar.
     *
     * [roundOffset] desloca os índices de rodada (usado quando o mata-mata vem depois da fase
     * de grupos, para a numeração dos jogos continuar em ordem).
     */
    fun planKnockout(seededTeamIds: List<Int?>, thirdPlace: Boolean, roundOffset: Int = 0): List<PlannedMatch> {
        val n = seededTeamIds.size
        if (n < 2) return emptyList()
        val size = nextPowerOfTwo(n)
        val order = bracketSeedOrder(size)
        val slots = order.map { seed -> seededTeamIds.getOrNull(seed - 1) }
        val result = mutableListOf<PlannedMatch>()
        var previousRound = mutableListOf<Int>()
        for (k in 0 until size / 2) {
            val home = slots[2 * k]
            val away = slots[2 * k + 1]
            result.add(
                PlannedMatch(
                    phase = TournamentPhase.KNOCKOUT,
                    roundIndex = roundOffset,
                    orderInRound = k,
                    homeTeamId = home,
                    awayTeamId = away,
                    isBye = (home == null) != (away == null)
                )
            )
            previousRound.add(result.lastIndex)
        }
        var round = 1
        var semifinalIndices: List<Int> = if (size == 4) previousRound.toList() else emptyList()
        while (previousRound.size > 1) {
            val current = mutableListOf<Int>()
            for (k in 0 until previousRound.size / 2) {
                result.add(
                    PlannedMatch(
                        phase = TournamentPhase.KNOCKOUT,
                        roundIndex = roundOffset + round,
                        orderInRound = k,
                        homeSourceIndex = previousRound[2 * k],
                        awaySourceIndex = previousRound[2 * k + 1]
                    )
                )
                current.add(result.lastIndex)
            }
            if (current.size == 2) semifinalIndices = current.toList()
            previousRound = current
            round++
        }
        if (thirdPlace && size >= 4 && semifinalIndices.size == 2) {
            val finalRound = result.last().roundIndex
            result.add(
                PlannedMatch(
                    phase = TournamentPhase.THIRD_PLACE,
                    roundIndex = finalRound,
                    orderInRound = -1,
                    homeSourceIndex = semifinalIndices[0],
                    awaySourceIndex = semifinalIndices[1]
                )
            )
        }
        return result
    }

    /** Rodadas restantes até a final (0 = final, 1 = semifinal, 2 = quartas, 3 = oitavas...). */
    fun roundsFromFinal(match: TournamentMatch, knockoutMatches: List<TournamentMatch>): Int {
        val maxRound = knockoutMatches.filter { it.phase == TournamentPhase.KNOCKOUT.name }.maxOfOrNull { it.roundIndex }
            ?: return 0
        return maxRound - match.roundIndex
    }

    // ------------------------------------------------------------------------------------------
    // Pontos corridos e fase de grupos
    // ------------------------------------------------------------------------------------------

    /**
     * Todos contra todos pelo método do círculo (com folga para número ímpar de times). Com
     * [doubleRound], repete os confrontos com mando invertido.
     */
    fun planRoundRobin(
        teamIds: List<Int>,
        doubleRound: Boolean,
        phase: TournamentPhase = TournamentPhase.ROUND_ROBIN,
        poolIndex: Int? = null,
        roundOffset: Int = 0
    ): List<PlannedMatch> {
        if (teamIds.size < 2) return emptyList()
        val list: MutableList<Int?> = teamIds.toMutableList()
        if (list.size % 2 == 1) list.add(null)
        val n = list.size
        val rounds = n - 1
        val result = mutableListOf<PlannedMatch>()
        val rotating = list.toMutableList()
        for (r in 0 until rounds) {
            var order = 0
            for (i in 0 until n / 2) {
                val a = rotating[i]
                val b = rotating[n - 1 - i]
                if (a != null && b != null) {
                    // Alterna o mando para ninguém jogar sempre "em casa".
                    val (home, away) = if ((r + i) % 2 == 0) a to b else b to a
                    result.add(PlannedMatch(phase, poolIndex, roundOffset + r, order++, home, away))
                }
            }
            // Gira todos menos o primeiro.
            val last = rotating.removeAt(n - 1)
            rotating.add(1, last)
        }
        if (doubleRound) {
            val firstLeg = result.toList()
            firstLeg.forEach { m ->
                result.add(m.copy(roundIndex = m.roundIndex + rounds, homeTeamId = m.awayTeamId, awayTeamId = m.homeTeamId))
            }
        }
        return result
    }

    /** Número de rodadas de um todos-contra-todos com [teamCount] times. */
    fun roundRobinRounds(teamCount: Int, doubleRound: Boolean): Int {
        if (teamCount < 2) return 0
        val even = if (teamCount % 2 == 0) teamCount else teamCount + 1
        return (even - 1) * (if (doubleRound) 2 else 1)
    }

    /**
     * Distribui os times nos grupos em "serpentina" pela ordem de cabeças de chave (1º no A, 2º
     * no B... e volta), equilibrando a força dos grupos. Devolve teamId → índice do grupo.
     */
    fun assignPools(seededTeamIds: List<Int>, groupCount: Int): Map<Int, Int> {
        val g = groupCount.coerceAtLeast(1)
        return seededTeamIds.mapIndexed { i, id ->
            val lap = i / g
            val pos = i % g
            id to (if (lap % 2 == 0) pos else g - 1 - pos)
        }.toMap()
    }

    /** Fase de grupos: um todos-contra-todos por grupo, intercalando as rodadas dos grupos. */
    fun planGroupStage(pools: Map<Int, Int>, groupCount: Int, doubleRound: Boolean): List<PlannedMatch> {
        val result = mutableListOf<PlannedMatch>()
        for (pool in 0 until groupCount) {
            val ids = pools.filterValues { it == pool }.keys.toList()
            result += planRoundRobin(ids, doubleRound, TournamentPhase.GROUP_STAGE, pool)
        }
        return result.sortedWith(compareBy({ it.roundIndex }, { it.poolIndex ?: 0 }, { it.orderInRound }))
    }

    /** Limita o número de grupos ao que faz sentido (pelo menos 2 times por grupo). */
    fun coerceGroupCount(teamCount: Int, requested: Int): Int =
        requested.coerceIn(1, (teamCount / 2).coerceAtLeast(1))

    /** Limita os classificados por grupo (pelo menos 1, e menos que o menor grupo). */
    fun coerceQualifiers(teamCount: Int, groupCount: Int, requested: Int): Int {
        val smallest = if (groupCount <= 0) teamCount else teamCount / groupCount
        return requested.coerceIn(1, (smallest - 1).coerceAtLeast(1))
    }

    /**
     * Ordem de cabeças de chave do mata-mata a partir da classificação final dos grupos: todos
     * os 1ºs colocados (grupo A, B...), depois os 2ºs, etc. Com a ordem padrão da chave isso
     * gera os cruzamentos clássicos (1º A × 2º B, 1º B × 2º A).
     */
    fun knockoutSeedsFromPools(standingsByPool: List<List<StandingRow>>, qualifiersPerGroup: Int): List<Int> {
        val seeds = mutableListOf<Int>()
        for (place in 0 until qualifiersPerGroup) {
            standingsByPool.forEach { rows -> rows.getOrNull(place)?.let { seeds.add(it.teamId) } }
        }
        return seeds
    }

    // ------------------------------------------------------------------------------------------
    // Sets e placar
    // ------------------------------------------------------------------------------------------

    fun parseSetScores(raw: String?): List<Pair<Int, Int>> =
        raw.orEmpty().split(";").mapNotNull { part ->
            val pieces = part.trim().split("-")
            if (pieces.size != 2) return@mapNotNull null
            val a = pieces[0].trim().toIntOrNull() ?: return@mapNotNull null
            val b = pieces[1].trim().toIntOrNull() ?: return@mapNotNull null
            a to b
        }

    fun formatSetScores(sets: List<Pair<Int, Int>>): String? =
        sets.takeIf { it.isNotEmpty() }?.joinToString(";") { "${it.first}-${it.second}" }

    /** Pontos necessários para fechar o set de índice [setIndex] (0-based). */
    fun setTarget(setIndex: Int, format: MatchFormat, regularPoints: Int, tiebreakPoints: Int): Int {
        val decisiveIndex = format.setsToWin * 2 - 2
        return if (format != MatchFormat.BO1 && setIndex == decisiveIndex) tiebreakPoints else regularPoints
    }

    /** O set está decidido com este placar? */
    fun isSetComplete(home: Int, away: Int, target: Int, winByTwo: Boolean): Boolean {
        val top = maxOf(home, away)
        if (top < target) return false
        return !winByTwo || kotlin.math.abs(home - away) >= 2
    }

    fun setsWon(sets: List<Pair<Int, Int>>): Pair<Int, Int> =
        sets.count { it.first > it.second } to sets.count { it.second > it.first }

    /**
     * Pontos de classificação (sistema FIVB): vitória por 2+ sets de diferença = 3 × 0, por
     * 1 set (3×2 / 2×1) = 2 × 1. Em set único, vitória = 3, derrota = 0.
     */
    fun classificationPoints(winnerSets: Int, loserSets: Int, format: MatchFormat): Pair<Int, Int> =
        if (format == MatchFormat.BO1 || winnerSets - loserSets >= 2) 3 to 0 else 2 to 1

    // ------------------------------------------------------------------------------------------
    // Classificação
    // ------------------------------------------------------------------------------------------

    private fun TournamentMatch.isDone(): Boolean =
        status == TournamentMatchStatus.FINISHED.name && homeTeamId != null && awayTeamId != null && winnerTeamId != null

    /**
     * Tabela de [teamIds] considerando só as partidas encerradas de [matches] em que os dois
     * times pertencem ao conjunto (assim a mesma função serve para pontos corridos e para cada
     * grupo). Ordenação: pontos, vitórias, sets vencidos ÷ perdidos, pontos feitos ÷ sofridos.
     */
    fun standings(teamIds: List<Int>, matches: List<TournamentMatch>, defaultFormat: MatchFormat): List<StandingRow> {
        val rows = teamIds.associateWith { StandingRow(teamId = it) }.toMutableMap()
        matches.filter { it.isDone() && rows.containsKey(it.homeTeamId) && rows.containsKey(it.awayTeamId) }
            .filter { it.phase == TournamentPhase.ROUND_ROBIN.name || it.phase == TournamentPhase.GROUP_STAGE.name }
            .forEach { m ->
                val format = MatchFormat.fromStoredValue(m.matchFormat ?: defaultFormat.name)
                val sets = parseSetScores(m.setScores).ifEmpty {
                    if (m.homeScore != null && m.awayScore != null) listOf(m.homeScore to m.awayScore) else emptyList()
                }
                val homeSets = m.homeSetsWon ?: sets.count { it.first > it.second }
                val awaySets = m.awaySetsWon ?: sets.count { it.second > it.first }
                val homePoints = sets.sumOf { it.first }
                val awayPoints = sets.sumOf { it.second }
                val homeWon = m.winnerTeamId == m.homeTeamId
                val (winPts, losePts) = classificationPoints(
                    if (homeWon) homeSets else awaySets,
                    if (homeWon) awaySets else homeSets,
                    format
                )
                fun update(id: Int, won: Boolean, sw: Int, sl: Int, pw: Int, pl: Int) {
                    val r = rows.getValue(id)
                    rows[id] = r.copy(
                        played = r.played + 1,
                        wins = r.wins + if (won) 1 else 0,
                        losses = r.losses + if (won) 0 else 1,
                        setsWon = r.setsWon + sw,
                        setsLost = r.setsLost + sl,
                        pointsWon = r.pointsWon + pw,
                        pointsLost = r.pointsLost + pl,
                        points = r.points + if (won) winPts else losePts
                    )
                }
                update(m.homeTeamId!!, homeWon, homeSets, awaySets, homePoints, awayPoints)
                update(m.awayTeamId!!, !homeWon, awaySets, homeSets, awayPoints, homePoints)
            }
        return rows.values.sortedWith(
            compareByDescending<StandingRow> { it.points }
                .thenByDescending { it.wins }
                .thenByDescending { it.setRatio }
                .thenByDescending { it.pointRatio }
                .thenBy { teamIds.indexOf(it.teamId) }
        )
    }

    // ------------------------------------------------------------------------------------------
    // Ordem dos jogos, avanço na chave e fim do campeonato
    // ------------------------------------------------------------------------------------------

    /** Ordem cronológica dos jogos (base da numeração "Jogo 1, 2, 3..."). */
    val matchOrder: Comparator<TournamentMatch> = compareBy<TournamentMatch>(
        { it.roundIndex },
        { if (it.phase == TournamentPhase.THIRD_PLACE.name) 0 else 1 },
        { it.phaseLabel?.toIntOrNull() ?: 0 },
        { it.orderInRound },
        { it.id }
    )

    /** Número de exibição de cada jogo jogável (BYE não conta), em [matchOrder]. */
    fun matchNumbers(matches: List<TournamentMatch>): Map<Int, Int> {
        var n = 0
        return matches.sortedWith(matchOrder)
            .filter { it.status != TournamentMatchStatus.BYE.name }
            .associate { it.id to ++n }
    }

    /** Vencedor e perdedor de uma partida encerrada (ou o que avançou num BYE). */
    fun winnerAndLoser(match: TournamentMatch): Pair<Int?, Int?> {
        val winner = match.winnerTeamId ?: return null to null
        val loser = when (winner) {
            match.homeTeamId -> match.awayTeamId
            match.awayTeamId -> match.homeTeamId
            else -> null
        }
        return winner to loser
    }

    /**
     * Propaga o resultado de [decided] para as partidas que dependem dela (vencedor nas fases
     * seguintes, perdedor da semifinal no 3º lugar). Devolve só as partidas alteradas.
     */
    fun propagate(decided: TournamentMatch, matches: List<TournamentMatch>): List<TournamentMatch> {
        val (winner, loser) = winnerAndLoser(decided)
        return matches.mapNotNull { m ->
            val teamForThis = if (m.phase == TournamentPhase.THIRD_PLACE.name) loser else winner
            var updated = m
            if (m.homeSourceMatchId == decided.id) updated = updated.copy(homeTeamId = teamForThis)
            if (m.awaySourceMatchId == decided.id) updated = updated.copy(awayTeamId = teamForThis)
            updated.takeIf { it != m }
        }
    }

    fun isGroupStageComplete(matches: List<TournamentMatch>): Boolean {
        val group = matches.filter { it.phase == TournamentPhase.GROUP_STAGE.name }
        return group.isNotEmpty() && group.all { it.status == TournamentMatchStatus.FINISHED.name }
    }

    fun hasKnockoutMatches(matches: List<TournamentMatch>): Boolean =
        matches.any { it.phase == TournamentPhase.KNOCKOUT.name }

    /** O campeonato terminou (todas as partidas decididas, incluindo mata-mata e 3º lugar). */
    fun isComplete(matches: List<TournamentMatch>, hasKnockoutStage: Boolean): Boolean {
        if (matches.isEmpty()) return false
        if (hasKnockoutStage && !hasKnockoutMatches(matches)) return false
        return matches.all {
            it.status == TournamentMatchStatus.FINISHED.name || it.status == TournamentMatchStatus.BYE.name
        }
    }

    /** Final do mata-mata (maior rodada, fase KNOCKOUT). */
    fun finalMatch(matches: List<TournamentMatch>): TournamentMatch? =
        matches.filter { it.phase == TournamentPhase.KNOCKOUT.name }.maxByOrNull { it.roundIndex }

    /**
     * Pódio (1º, 2º, 3º) quando o campeonato terminou: pela final e pelo 3º lugar no mata-mata,
     * ou pelas 3 primeiras posições da tabela nos pontos corridos.
     */
    fun podium(matches: List<TournamentMatch>, roundRobinStandings: List<StandingRow>?): List<Int> {
        val final = finalMatch(matches)
        if (final != null) {
            val (champion, runnerUp) = winnerAndLoser(final)
            val third = matches.firstOrNull { it.phase == TournamentPhase.THIRD_PLACE.name }?.let { winnerAndLoser(it).first }
            return listOfNotNull(champion, runnerUp, third)
        }
        return roundRobinStandings.orEmpty().take(3).map { it.teamId }
    }
}
