package com.bismarck.voleimanager.app.ui.viewmodel

import com.bismarck.voleimanager.app.data.VoleiRepository
import com.bismarck.voleimanager.app.data.model.GroupConfig
import com.bismarck.voleimanager.app.data.model.MatchFormat
import com.bismarck.voleimanager.app.data.model.MatchHistory
import com.bismarck.voleimanager.app.data.model.Player
import com.bismarck.voleimanager.app.data.model.PlayerEloLog
import com.bismarck.voleimanager.app.data.model.TOURNAMENT_SETUP_STEP_COUNT
import com.bismarck.voleimanager.app.data.model.TOURNAMENT_SETUP_STEP_FORMAT
import com.bismarck.voleimanager.app.data.model.TournamentCalendar
import com.bismarck.voleimanager.app.data.model.TournamentFormat
import com.bismarck.voleimanager.app.data.model.TournamentMatch
import com.bismarck.voleimanager.app.data.model.TournamentMatchStatus
import com.bismarck.voleimanager.app.data.model.TournamentPhase
import com.bismarck.voleimanager.app.data.model.TournamentTeam
import com.bismarck.voleimanager.app.data.model.TournamentTeamMember
import com.bismarck.voleimanager.app.platform.CloudSyncService
import com.bismarck.voleimanager.app.platform.StringProvider
import com.bismarck.voleimanager.app.platform.ioDispatcher
import com.bismarck.voleimanager.app.resources.*
import com.bismarck.voleimanager.app.util.AppDateTime
import com.bismarck.voleimanager.app.util.EloCalculator
import com.bismarck.voleimanager.app.util.RemoteEloLogEntry
import com.bismarck.voleimanager.app.util.RemoteHistoryEntry
import com.bismarck.voleimanager.app.util.RemoteTournamentMatch
import com.bismarck.voleimanager.app.util.RemoteTournamentRequest
import com.bismarck.voleimanager.app.util.RemoteTournamentSettings
import com.bismarck.voleimanager.app.util.RemoteTournamentState
import com.bismarck.voleimanager.app.util.RemoteTournamentTeam
import com.bismarck.voleimanager.app.util.TournamentEngine
import com.bismarck.voleimanager.app.util.TournamentRequestType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.uuid.Uuid

/** Lado de uma partida de campeonato: time da casa (Time A no histórico) ou visitante (Time B). */
enum class TournamentSide { HOME, AWAY }

/** Time do campeonato pronto para a UI, com os jogadores resolvidos. */
data class TournamentTeamView(
    val id: Int,
    val key: String,
    val customName: String?,
    val seed: Int?,
    val poolIndex: Int?,
    val members: List<Player>,
    /** Cor escolhida para o time (Premium); nula = usa a cor padrão do lado (Time A/B). */
    val colorName: String? = null
) {
    val accent: TeamAccentColor?
        get() = colorName?.let(::parseTeamAccentColorOrNull)

    val averageElo: Double
        get() = if (members.isEmpty()) 0.0 else members.map { it.elo }.average()
}

/**
 * Tudo que as telas do campeonato precisam, igual para organizador (montado a partir do Room) e
 * para Auxiliar/Espectador (montado a partir de [RemoteTournamentState]). Em grupos remotos os
 * ids de time são `teamKey.hashCode()` e os de partida são o id local do organizador.
 */
data class TournamentView(
    val settings: RemoteTournamentSettings = RemoteTournamentSettings(),
    val teams: List<TournamentTeamView> = emptyList(),
    val matches: List<TournamentMatch> = emptyList(),
    val isRemote: Boolean = false
) {
    val format: TournamentFormat
        get() = TournamentFormat.fromStoredValue(settings.format) ?: TournamentFormat.GROUPS_KNOCKOUT
    val matchFormat: MatchFormat
        get() = MatchFormat.fromStoredValue(settings.matchFormat)
    val calendar: TournamentCalendar
        get() = TournamentCalendar.fromStoredValue(settings.calendar)
    val liveMatch: TournamentMatch?
        get() = matches.firstOrNull { it.status == TournamentMatchStatus.IN_PROGRESS.name }
    val matchNumbers: Map<Int, Int>
        get() = TournamentEngine.matchNumbers(matches)
    fun team(id: Int?): TournamentTeamView? = id?.let { wanted -> teams.firstOrNull { it.id == wanted } }

    /** Próxima partida a jogar: a primeira pendente com os dois times definidos. */
    val nextMatch: TournamentMatch?
        get() = matches.sortedWith(TournamentEngine.matchOrder).firstOrNull {
            it.status == TournamentMatchStatus.PENDING.name && it.homeTeamId != null && it.awayTeamId != null
        }

    /** Tabela por grupo (fase de grupos) ou uma tabela única (pontos corridos). */
    fun standingsByPool(): List<List<TournamentEngine.StandingRow>> = when (format) {
        TournamentFormat.ROUND_ROBIN -> listOf(TournamentEngine.standings(teams.map { it.id }, matches, matchFormat))
        TournamentFormat.GROUPS_KNOCKOUT -> {
            val pools = teams.mapNotNull { it.poolIndex }.distinct().sorted()
            pools.map { pool ->
                TournamentEngine.standings(teams.filter { it.poolIndex == pool }.map { it.id }, matches, matchFormat)
            }
        }
        TournamentFormat.KNOCKOUT -> emptyList()
    }

    val isComplete: Boolean
        get() = settings.started && TournamentEngine.isComplete(matches, format.hasKnockout)

    val podium: List<Int>
        get() = if (!isComplete) emptyList() else TournamentEngine.podium(
            matches,
            if (format == TournamentFormat.ROUND_ROBIN) standingsByPool().firstOrNull() else null
        )
}

/**
 * Motor de campeonato do [VoleiViewModel] (não é outro ViewModel: é um auxiliar com estado,
 * criado e dono do mesmo `viewModelScope`). Organizador grava tudo no Room e publica
 * [RemoteTournamentState]; Auxiliar envia [RemoteTournamentRequest] que o organizador aplica;
 * Espectador só observa.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class TournamentManager(
    private val scope: CoroutineScope,
    private val repository: VoleiRepository,
    private val cloudSync: CloudSyncService,
    private val strings: StringProvider,
    private val config: StateFlow<GroupConfig>,
    private val saveConfig: (GroupConfig) -> Unit,
    private val groupPlayers: StateFlow<List<Player>>,
    private val isLocalAdminAllowed: StateFlow<Boolean>,
    private val isRemoteGroupActive: StateFlow<Boolean>,
    private val sessionId: String,
    private val showMessage: (String) -> Unit
) {
    private val writeMutex = Mutex()
    private var lastProcessedRequestId: String? = null

    private val groupName = config.map { it.groupName }.distinctUntilChanged()

    private val localTeams = groupName.flatMapLatest { repository.tournamentTeamsByGroup(it) }
    private val localMembers = groupName.flatMapLatest { repository.tournamentTeamMembersByGroup(it) }
    private val localMatches = groupName.flatMapLatest { repository.tournamentMatchesByGroup(it) }

    private val localView = combine(config, localTeams, localMembers, localMatches, groupPlayers) { conf, teams, members, matches, players ->
        val byId = players.associateBy { it.id }
        TournamentView(
            settings = conf.toRemoteSettings(),
            teams = teams.filter { it.isActive }.map { t ->
                TournamentTeamView(
                    id = t.id,
                    key = t.teamKey,
                    customName = t.customName,
                    seed = t.seed,
                    poolIndex = t.poolIndex,
                    members = members.filter { it.teamId == t.id && it.isActive }.mapNotNull { byId[it.playerId] },
                    colorName = t.colorName
                )
            },
            matches = matches,
            isRemote = false
        )
    }

    private val remoteState: StateFlow<RemoteTournamentState?> = combine(config, isRemoteGroupActive) { c, active -> Triple(c.cloudGroupId, c.remoteRole, active) }
        .distinctUntilChanged()
        .flatMapLatest { (cloudGroupId, role, active) ->
            if (cloudGroupId == null || role == null || !active) flowOf(null) else cloudSync.observeTournamentState(cloudGroupId)
        }
        .stateIn(scope, SharingStarted.Eagerly, null)

    /** Estado atual do campeonato do grupo ativo (local ou espelhado da nuvem). */
    val view: StateFlow<TournamentView> = combine(config, localView, remoteState) { conf, local, remote ->
        if (conf.remoteRole == null) local else remote?.toView(conf.groupName) ?: TournamentView(isRemote = true)
    }.stateIn(scope, SharingStarted.Eagerly, TournamentView())

    /** Reservas: participantes escolhidos que não estão em nenhum time. */
    val reserves: StateFlow<List<Player>> = combine(config, view, groupPlayers) { conf, v, players ->
        val inTeams = v.teams.flatMap { t -> t.members.map { it.id } }.toSet()
        val participants = conf.participantIdSet
        players.filter { participants.contains(it.id) && !inTeams.contains(it.id) }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    // Declarado antes do init: observeAndPublish() já o usa.
    private val _localIndicators = MutableStateFlow(LiveIndicators())

    init {
        observeAndPublish()
        observeAuxRequests()
    }

    private val isOrganizer: Boolean get() = config.value.remoteRole == null
    private val isAuxiliar: Boolean get() = config.value.remoteRole == UserProfileType.AUXILIAR.name

    private fun defaultTeamPrefix(): String = strings.get(Res.string.tournament_team_prefix)

    fun teamDisplayName(team: TournamentTeamView?): String =
        team?.customName?.takeIf { it.isNotBlank() } ?: team?.let { "${defaultTeamPrefix()} ${it.key}" } ?: "—"

    // ------------------------------------------------------------------------------------------
    // Assistente de montagem
    // ------------------------------------------------------------------------------------------

    private fun update(transform: (GroupConfig) -> GroupConfig) {
        if (!isOrganizer) return
        val current = config.value
        if (!current.type.isTournament) return
        saveConfig(transform(current))
    }

    fun goToSetupStep(step: Int) = update {
        it.copy(tournamentSetupStep = step.coerceIn(TOURNAMENT_SETUP_STEP_FORMAT, TOURNAMENT_SETUP_STEP_COUNT - 1))
    }

    fun setFormat(format: TournamentFormat) = update { it.copy(tournamentFormat = format.name) }
    fun setCalendar(calendar: TournamentCalendar) = update { it.copy(tournamentCalendar = calendar.name) }
    fun setMatchFormat(format: MatchFormat) = update { it.copy(matchFormat = format.name) }
    fun setRegularSetPoints(points: Int) = update { it.copy(regularSetPoints = points.coerceIn(5, 50)) }
    fun setTiebreakSetPoints(points: Int) = update { it.copy(tiebreakSetPoints = points.coerceIn(5, 50)) }
    fun setThirdPlaceMatch(enabled: Boolean) = update { it.copy(thirdPlaceMatch = enabled) }
    fun setGroupCount(count: Int) = update { it.copy(tournamentGroupCount = count.coerceIn(1, 8)) }
    fun setQualifiersPerGroup(count: Int) = update { it.copy(qualifiersPerGroup = count.coerceIn(1, 8)) }
    fun setDoubleRoundRobin(enabled: Boolean) = update { it.copy(doubleRoundRobin = enabled) }
    fun setTeamSize(size: Int) = update { it.copy(teamSize = it.type.coerceTeamSize(size)) }

    fun toggleParticipant(playerId: Int) = update {
        val ids = it.participantIdSet.toMutableSet()
        val captains = it.captainIdSet.toMutableSet()
        if (!ids.add(playerId)) {
            ids.remove(playerId)
            captains.remove(playerId)
        }
        it.copy(tournamentParticipantIds = ids.sorted().joinToString(","), tournamentCaptainIds = captains.sorted().joinToString(","))
    }

    /**
     * Marca/desmarca [playerId] como cabeça de time (toque longo na lista de participantes).
     * Quem não estava escolhido passa a participar. Há no máximo um cabeça por time, então o
     * limite é o número de times que os participantes formam; acima disso nada muda e o retorno
     * é `false` (a tela avisa).
     */
    fun toggleCaptain(playerId: Int): Boolean {
        val conf = config.value
        if (!isOrganizer || !conf.type.isTournament || conf.tournamentStarted) return false
        val captains = conf.captainIdSet.toMutableSet()
        val participants = conf.participantIdSet.toMutableSet()
        if (captains.remove(playerId)) {
            saveConfig(conf.copy(tournamentCaptainIds = captains.sorted().joinToString(",")))
            return true
        }
        participants.add(playerId)
        val validParticipants = groupPlayers.value.count { it.id in participants }
        val limit = TournamentEngine.teamCountFor(validParticipants, conf.teamSize)
        if (captains.size >= limit) return false
        captains.add(playerId)
        saveConfig(
            conf.copy(
                tournamentParticipantIds = participants.sorted().joinToString(","),
                tournamentCaptainIds = captains.sorted().joinToString(",")
            )
        )
        return true
    }

    fun setParticipants(playerIds: Collection<Int>, selected: Boolean) = update {
        val ids = it.participantIdSet.toMutableSet()
        val captains = it.captainIdSet.toMutableSet()
        if (selected) ids.addAll(playerIds) else {
            ids.removeAll(playerIds.toSet())
            captains.removeAll(playerIds.toSet())
        }
        it.copy(tournamentParticipantIds = ids.sorted().joinToString(","), tournamentCaptainIds = captains.sorted().joinToString(","))
    }

    /**
     * Inclui [playerIds] nos participantes do campeonato. Com o campeonato em andamento, eles
     * ficam como reservas, prontos para entrar num time (ex.: quem chegou atrasado).
     */
    fun markAsParticipants(playerIds: Collection<Int>) {
        val conf = config.value
        if (!isOrganizer || !conf.type.isTournament || playerIds.isEmpty()) return
        setParticipants(playerIds, true)
    }

    /** Outros grupos locais (próprios, não remotos) de onde dá para copiar jogadores. */
    suspend fun groupsToCopyFrom(): List<String> {
        val current = config.value.groupName
        val remote = repository.getAllGroupConfigs().filter { it.remoteRole != null }.map { it.groupName }.toSet()
        return repository.getAllGroupNames().filter { it != current && it !in remote }
    }

    suspend fun playersOfGroup(groupName: String): List<Player> =
        repository.getPlayersByGroupSync(groupName).sortedBy { it.name.lowercase() }

    /**
     * Copia jogadores de outro grupo para este campeonato: nome, Elo atual, prioridade e posições
     * (o histórico fica no grupo de origem). Quem já existe aqui com o mesmo nome não é duplicado.
     * Todos passam a ser participantes.
     */
    fun copyPlayersFromGroup(players: List<Player>) = scope.launch(ioDispatcher) {
        if (!isOrganizer) return@launch
        val conf = config.value
        if (!conf.type.isTournament || conf.tournamentStarted) return@launch
        writeMutex.withLock {
            val existingByName = repository.getPlayersByGroupSync(conf.groupName)
                .associateBy { it.name.trim().lowercase() }
            val ids = players.map { source ->
                existingByName[source.name.trim().lowercase()]?.id ?: repository.insertPlayer(
                    Player(
                        name = source.name,
                        elo = source.elo,
                        isPriority = source.isPriority,
                        groupName = conf.groupName,
                        preferredPosition = source.preferredPosition,
                        secondaryPosition = source.secondaryPosition
                    )
                ).toInt()
            }
            markAsParticipants(ids)
        }
    }

    private fun teamKeyFor(index: Int): String {
        // A..Z, depois AA, AB...
        var n = index
        val sb = StringBuilder()
        do {
            sb.insert(0, ('A' + (n % 26)))
            n = n / 26 - 1
        } while (n >= 0)
        return sb.toString()
    }

    /** Sorteia (ou sorteia de novo) os times com os participantes escolhidos, equilibrando o Elo. */
    fun drawTeams() = scope.launch(ioDispatcher) {
        if (!isOrganizer) return@launch
        writeMutex.withLock {
            val conf = config.value
            if (!conf.type.isTournament || conf.tournamentStarted) return@withLock
            val participants = groupPlayers.value.filter { conf.participantIdSet.contains(it.id) }
            val teamCount = TournamentEngine.teamCountFor(participants.size, conf.teamSize)
            if (teamCount < 2) {
                showMessage(strings.get(Res.string.tournament_not_enough_players, conf.teamSize * 2))
                return@withLock
            }
            val drawn = TournamentEngine.drawBalancedTeams(
                participants,
                teamCount,
                usesPositions = conf.type.usesPositions,
                usePriority = conf.type.supportsPriority && conf.priorityEnabled,
                captainIds = conf.captainIdSet
            )
            clearTeamsAndMatches(conf.groupName)
            val now = AppDateTime.nowMillis()
            drawn.forEachIndexed { index, players ->
                val teamId = repository.insertTournamentTeam(
                    TournamentTeam(groupName = conf.groupName, teamKey = teamKeyFor(index), createdAt = now)
                ).toInt()
                repository.insertTournamentTeamMembers(
                    players.map { TournamentTeamMember(groupName = conf.groupName, teamId = teamId, playerId = it.id, joinedAt = now) }
                )
            }
        }
    }

    private suspend fun clearTeamsAndMatches(group: String) {
        repository.getTournamentMatchesByGroupSync(group).forEach { repository.deleteTournamentMatch(it) }
        repository.getTournamentTeamMembersByGroupSync(group).forEach { repository.deleteTournamentTeamMember(it) }
        repository.getTournamentTeamsByGroupSync(group).forEach { repository.deleteTournamentTeam(it) }
    }

    fun addEmptyTeam() = scope.launch(ioDispatcher) {
        if (!isOrganizer) return@launch
        writeMutex.withLock {
            val conf = config.value
            if (conf.tournamentStarted) return@withLock
            val existingKeys = repository.getTournamentTeamsByGroupSync(conf.groupName).map { it.teamKey }.toSet()
            var i = 0
            while (existingKeys.contains(teamKeyFor(i))) i++
            repository.insertTournamentTeam(
                TournamentTeam(groupName = conf.groupName, teamKey = teamKeyFor(i), createdAt = AppDateTime.nowMillis())
            )
        }
    }

    fun deleteTeam(teamId: Int) = scope.launch(ioDispatcher) {
        if (!isOrganizer) return@launch
        writeMutex.withLock {
            val conf = config.value
            if (conf.tournamentStarted) return@withLock
            repository.getTournamentTeamMembersByGroupSync(conf.groupName).filter { it.teamId == teamId }
                .forEach { repository.deleteTournamentTeamMember(it) }
            repository.getTournamentTeamsByGroupSync(conf.groupName).firstOrNull { it.id == teamId }
                ?.let { repository.deleteTournamentTeam(it) }
        }
    }

    /** Salva nome (vazio = nome padrão "Time X") e cabeça de chave (0/nulo = sem) do time. */
    fun updateTeam(teamId: Int, name: String, seed: Int?) = scope.launch(ioDispatcher) {
        if (!isOrganizer) return@launch
        writeMutex.withLock {
            val conf = config.value
            val team = repository.getTournamentTeamsByGroupSync(conf.groupName).firstOrNull { it.id == teamId } ?: return@withLock
            val cleanName = name.trim().replace(Regex("\\s+"), " ").take(MAX_TOURNAMENT_TEAM_NAME_LENGTH).ifBlank { null }
            val cleanSeed = if (conf.tournamentStarted) team.seed else seed?.takeIf { it > 0 }
            repository.updateTournamentTeam(team.copy(customName = cleanName, seed = cleanSeed))
        }
    }

    /** Cor do time (Premium, checado na tela); `null` volta às cores padrão. Vale com o campeonato em andamento. */
    fun updateTeamColor(teamId: Int, color: TeamAccentColor?) = scope.launch(ioDispatcher) {
        if (!isOrganizer) return@launch
        writeMutex.withLock {
            val team = repository.getTournamentTeamsByGroupSync(config.value.groupName).firstOrNull { it.id == teamId } ?: return@withLock
            repository.updateTournamentTeam(team.copy(colorName = color?.name))
        }
    }

    /**
     * Coloca [playerId] em [teamId] (tirando de onde estiver; `null` = volta para as reservas).
     * Com [swapWithPlayerId], o outro faz o caminho inverso. Vale também com o campeonato em
     * andamento (substituições, atrasados): o histórico e o Elo de cada partida usam os
     * jogadores do time no momento em que ela termina.
     */
    fun movePlayer(playerId: Int, teamId: Int?, swapWithPlayerId: Int? = null) = scope.launch(ioDispatcher) {
        if (!isOrganizer) return@launch
        writeMutex.withLock {
            val conf = config.value
            val members = repository.getTournamentTeamMembersByGroupSync(conf.groupName)
            val current = members.firstOrNull { it.playerId == playerId && it.isActive }
            val fromTeam = current?.teamId
            current?.let { repository.deleteTournamentTeamMember(it) }
            val now = AppDateTime.nowMillis()
            if (teamId != null) {
                repository.insertTournamentTeamMember(TournamentTeamMember(groupName = conf.groupName, teamId = teamId, playerId = playerId, joinedAt = now))
            }
            if (swapWithPlayerId != null) {
                members.firstOrNull { it.playerId == swapWithPlayerId && it.isActive }?.let { repository.deleteTournamentTeamMember(it) }
                if (fromTeam != null) {
                    repository.insertTournamentTeamMember(TournamentTeamMember(groupName = conf.groupName, teamId = fromTeam, playerId = swapWithPlayerId, joinedAt = now))
                }
            }
        }
    }

    /** Gera os jogos e começa o campeonato (formato, regras e times ficam travados). */
    fun startTournament() = scope.launch(ioDispatcher) {
        if (!isOrganizer) return@launch
        writeMutex.withLock {
            val conf = config.value
            if (!conf.type.isTournament || conf.tournamentStarted) return@withLock
            val teams = view.value.teams.filter { it.members.isNotEmpty() }
            if (teams.size < 2) {
                showMessage(strings.get(Res.string.tournament_need_two_teams))
                return@withLock
            }
            val seeded = seededOrder(teams)
            val format = conf.tournamentFormatOrDefault
            val groupCount = TournamentEngine.coerceGroupCount(teams.size, conf.tournamentGroupCount)
            val plan = when (format) {
                TournamentFormat.KNOCKOUT -> TournamentEngine.planKnockout(seeded, conf.thirdPlaceMatch)
                TournamentFormat.ROUND_ROBIN -> TournamentEngine.planRoundRobin(seeded, conf.doubleRoundRobin)
                TournamentFormat.GROUPS_KNOCKOUT -> {
                    val pools = TournamentEngine.assignPools(seeded, groupCount)
                    repository.getTournamentTeamsByGroupSync(conf.groupName).forEach { t ->
                        pools[t.id]?.let { repository.updateTournamentTeam(t.copy(poolIndex = it)) }
                    }
                    TournamentEngine.planGroupStage(pools, groupCount, conf.doubleRoundRobin)
                }
            }
            repository.getTournamentMatchesByGroupSync(conf.groupName).forEach { repository.deleteTournamentMatch(it) }
            insertPlan(conf, plan)
            saveConfig(
                config.value.copy(
                    tournamentFormat = format.name,
                    tournamentStarted = true,
                    tournamentGroupCount = groupCount,
                    qualifiersPerGroup = TournamentEngine.coerceQualifiers(teams.size, groupCount, conf.qualifiersPerGroup)
                )
            )
        }
    }

    /** Ordem de cabeças de chave: primeiro os com seed definido (1, 2...), depois por Elo médio. */
    private fun seededOrder(teams: List<TournamentTeamView>): List<Int> =
        teams.sortedWith(
            compareBy<TournamentTeamView> { it.seed ?: Int.MAX_VALUE }
                .thenByDescending { it.averageElo }
                .thenBy { it.key }
        ).map { it.id }

    /** Insere as partidas planejadas (trocando índices locais por ids reais) e resolve os byes. */
    private suspend fun insertPlan(conf: GroupConfig, plan: List<TournamentEngine.PlannedMatch>) {
        val ids = mutableListOf<Int>()
        val startDate = AppDateTime.todayIsoDate()
        val league = conf.calendar == TournamentCalendar.LEAGUE
        plan.forEach { p ->
            val id = repository.insertTournamentMatch(
                TournamentMatch(
                    groupName = conf.groupName,
                    phase = p.phase.name,
                    phaseLabel = p.poolIndex?.toString(),
                    roundIndex = p.roundIndex,
                    orderInRound = p.orderInRound,
                    homeTeamId = p.homeTeamId,
                    awayTeamId = p.awayTeamId,
                    homeSourceMatchId = p.homeSourceIndex?.let { ids[it] },
                    awaySourceMatchId = p.awaySourceIndex?.let { ids[it] },
                    matchFormat = conf.matchFormat,
                    scheduledDate = if (league) AppDateTime.plusDaysIso(startDate, 7 * p.roundIndex) else null
                )
            ).toInt()
            ids.add(id)
        }
        // Byes: o time sozinho avança direto.
        var matches = repository.getTournamentMatchesByGroupSync(conf.groupName)
        plan.forEachIndexed { index, p ->
            if (!p.isBye) return@forEachIndexed
            val match = matches.first { it.id == ids[index] }
            val bye = match.copy(winnerTeamId = match.homeTeamId ?: match.awayTeamId, status = TournamentMatchStatus.BYE.name)
            repository.updateTournamentMatch(bye)
            val changed = TournamentEngine.propagate(bye, matches)
            if (changed.isNotEmpty()) repository.updateTournamentMatches(changed)
            matches = repository.getTournamentMatchesByGroupSync(conf.groupName)
        }
    }

    /** Apaga os jogos e volta para a montagem (os times são mantidos). */
    fun resetTournament() = scope.launch(ioDispatcher) {
        if (!isOrganizer) return@launch
        writeMutex.withLock {
            val conf = config.value
            repository.getTournamentMatchesByGroupSync(conf.groupName).forEach { repository.deleteTournamentMatch(it) }
            repository.getTournamentTeamsByGroupSync(conf.groupName).forEach {
                repository.updateTournamentTeam(
                    it.copy(poolIndex = null, matchesPlayed = 0, wins = 0, losses = 0, setsWon = 0, setsLost = 0, pointsWon = 0, pointsLost = 0, tournamentPoints = 0)
                )
            }
            saveConfig(config.value.copy(tournamentStarted = false, tournamentSetupStep = TOURNAMENT_SETUP_STEP_COUNT - 1))
        }
    }

    /** Liga: muda a data de todos os jogos da rodada [roundIndex]. */
    fun setRoundDate(roundIndex: Int, isoDate: String) = scope.launch(ioDispatcher) {
        if (!isOrganizer) return@launch
        writeMutex.withLock {
            val changed = repository.getTournamentMatchesByGroupSync(config.value.groupName)
                .filter { it.roundIndex == roundIndex }
                .map { it.copy(scheduledDate = isoDate) }
            if (changed.isNotEmpty()) repository.updateTournamentMatches(changed)
        }
    }

    // ------------------------------------------------------------------------------------------
    // Partida em andamento
    // ------------------------------------------------------------------------------------------

    /**
     * Saque e rotação da partida ao vivo (mesma regra do jogo rotativo): quem saca no começo do
     * set, quem fez o último ponto e quem precisa rodar (ganhou o saque do adversário). Fica em
     * memória no organizador e vai para Espectadores junto com o estado publicado.
     */
    data class LiveIndicators(
        val matchId: Int? = null,
        val servingSide: TournamentSide? = null,
        val lastPointSide: TournamentSide? = null,
        val rotationSide: TournamentSide? = null
    )


    /** Indicadores da partida ao vivo (locais no organizador, publicados para quem assiste). */
    val liveIndicators: StateFlow<LiveIndicators> = combine(config, _localIndicators, remoteState, view) { conf, local, remote, v ->
        val liveId = v.liveMatch?.id
        if (conf.remoteRole == null) {
            if (local.matchId == liveId) local else LiveIndicators(liveId)
        } else {
            fun side(s: String?) = s?.let { name -> TournamentSide.entries.firstOrNull { it.name == name } }
            LiveIndicators(liveId, side(remote?.liveServingSide), side(remote?.liveLastPointSide), side(remote?.liveRotationSide))
        }
    }.stateIn(scope, SharingStarted.Eagerly, LiveIndicators())

    /** Escolhe (ou desmarca) quem começa sacando; só antes do primeiro ponto do set. */
    fun setServingSide(side: TournamentSide) {
        if (!isOrganizer) return
        val live = view.value.liveMatch ?: return
        if ((live.homeScore ?: 0) != 0 || (live.awayScore ?: 0) != 0) return
        val current = currentIndicators(live.id)
        _localIndicators.value = current.copy(servingSide = if (current.servingSide == side) null else side)
    }

    private fun currentIndicators(matchId: Int): LiveIndicators =
        _localIndicators.value.takeIf { it.matchId == matchId } ?: LiveIndicators(matchId)

    private fun registerPoint(matchId: Int, side: TournamentSide, delta: Int) {
        val current = currentIndicators(matchId)
        _localIndicators.value = if (delta > 0) {
            // Só roda quem recupera o saque depois de já ter havido ponto no set: o primeiro ponto
            // de quem começou recebendo não pede rotação (igual ao jogo rotativo).
            val previous = current.lastPointSide
            current.copy(lastPointSide = side, rotationSide = if (previous != null && previous != side) side else null)
        } else {
            current.copy(lastPointSide = null, rotationSide = null)
        }
    }

    /** Novo set: zera último ponto/rotação e o saque, para escolher de novo quem começa. */
    private fun resetIndicatorsForNewSet(matchId: Int) {
        _localIndicators.value = LiveIndicators(matchId)
    }

    fun startMatch(matchId: Int) {
        if (isAuxiliar) return sendRequest(TournamentRequestType.START_MATCH, matchId)
        scope.launch(ioDispatcher) { writeMutex.withLock { applyStartMatch(matchId) } }
    }

    fun adjustPoints(side: TournamentSide, delta: Int) {
        val live = view.value.liveMatch ?: return
        if (isAuxiliar) return sendRequest(TournamentRequestType.ADJUST_POINTS, live.id, side, delta)
        scope.launch(ioDispatcher) { writeMutex.withLock { applyAdjustPoints(live.id, side, delta) } }
    }

    /** Fecha o set em andamento a favor de [side]. Encerra a partida quando atinge os sets necessários. */
    fun closeSet(side: TournamentSide) {
        val live = view.value.liveMatch ?: return
        if (isAuxiliar) return sendRequest(TournamentRequestType.CLOSE_SET, live.id, side)
        scope.launch(ioDispatcher) { writeMutex.withLock { applyCloseSet(live.id, side) } }
    }

    fun cancelMatch() {
        val live = view.value.liveMatch ?: return
        if (isAuxiliar) return sendRequest(TournamentRequestType.CANCEL_MATCH, live.id)
        scope.launch(ioDispatcher) { writeMutex.withLock { applyCancelMatch(live.id) } }
    }

    private suspend fun matchById(id: Int): TournamentMatch? =
        repository.getTournamentMatchesByGroupSync(config.value.groupName).firstOrNull { it.id == id }

    private suspend fun applyStartMatch(matchId: Int) {
        if (view.value.liveMatch != null) {
            showMessage(strings.get(Res.string.tournament_match_already_live))
            return
        }
        val m = matchById(matchId) ?: return
        if (m.status != TournamentMatchStatus.PENDING.name || m.homeTeamId == null || m.awayTeamId == null) return
        repository.updateTournamentMatch(
            m.copy(status = TournamentMatchStatus.IN_PROGRESS.name, homeScore = 0, awayScore = 0, setScores = null, homeSetsWon = 0, awaySetsWon = 0, startTimestamp = AppDateTime.nowMillis())
        )
    }

    private suspend fun applyAdjustPoints(matchId: Int, side: TournamentSide, delta: Int) {
        val m = matchById(matchId) ?: return
        if (m.status != TournamentMatchStatus.IN_PROGRESS.name) return
        val oldHome = m.homeScore ?: 0
        val oldAway = m.awayScore ?: 0
        val home = (oldHome + if (side == TournamentSide.HOME) delta else 0).coerceIn(0, 99)
        val away = (oldAway + if (side == TournamentSide.AWAY) delta else 0).coerceIn(0, 99)
        if (home == oldHome && away == oldAway) return
        registerPoint(matchId, side, delta)
        repository.updateTournamentMatch(m.copy(homeScore = home, awayScore = away))
    }

    private suspend fun applyCancelMatch(matchId: Int) {
        val m = matchById(matchId) ?: return
        if (m.status != TournamentMatchStatus.IN_PROGRESS.name) return
        repository.updateTournamentMatch(
            m.copy(status = TournamentMatchStatus.PENDING.name, homeScore = null, awayScore = null, setScores = null, homeSetsWon = null, awaySetsWon = null, startTimestamp = null)
        )
    }

    private suspend fun applyCloseSet(matchId: Int, side: TournamentSide) {
        val m = matchById(matchId) ?: return
        if (m.status != TournamentMatchStatus.IN_PROGRESS.name) return
        val home = m.homeScore ?: 0
        val away = m.awayScore ?: 0
        val winnerAhead = if (side == TournamentSide.HOME) home > away else away > home
        if (!winnerAhead) {
            showMessage(strings.get(Res.string.tournament_set_score_mismatch))
            return
        }
        val sets = TournamentEngine.parseSetScores(m.setScores) + (home to away)
        val (homeSets, awaySets) = TournamentEngine.setsWon(sets)
        val format = MatchFormat.fromStoredValue(m.matchFormat ?: config.value.matchFormat)
        val updated = m.copy(
            setScores = TournamentEngine.formatSetScores(sets),
            homeSetsWon = homeSets,
            awaySetsWon = awaySets,
            homeScore = 0,
            awayScore = 0
        )
        resetIndicatorsForNewSet(matchId)
        if (homeSets >= format.setsToWin || awaySets >= format.setsToWin) {
            finishMatch(updated, sets, format)
        } else {
            repository.updateTournamentMatch(updated)
        }
    }

    /** Encerra a partida: tabela/chave, histórico do grupo e Elo dos jogadores (como no recreativo). */
    private suspend fun finishMatch(match: TournamentMatch, sets: List<Pair<Int, Int>>, format: MatchFormat) {
        val conf = config.value
        val (homeSets, awaySets) = TournamentEngine.setsWon(sets)
        val homeWon = homeSets > awaySets
        val winnerId = if (homeWon) match.homeTeamId else match.awayTeamId
        val endTimestamp = AppDateTime.nowMillis()
        val last = sets.last()
        val finished = match.copy(
            status = TournamentMatchStatus.FINISHED.name,
            winnerTeamId = winnerId,
            homeScore = if (format == MatchFormat.BO1) last.first else homeSets,
            awayScore = if (format == MatchFormat.BO1) last.second else awaySets,
            endTimestamp = endTimestamp
        )

        val homeTeam = view.value.team(match.homeTeamId)
        val awayTeam = view.value.team(match.awayTeamId)
        val historyId = recordHistoryAndElo(conf, finished, homeTeam, awayTeam, homeWon, sets, format)
        repository.updateTournamentMatch(finished.copy(matchHistoryId = historyId))

        var all = repository.getTournamentMatchesByGroupSync(conf.groupName)
        val decided = all.first { it.id == finished.id }
        val changed = TournamentEngine.propagate(decided, all)
        if (changed.isNotEmpty()) repository.updateTournamentMatches(changed)
        all = repository.getTournamentMatchesByGroupSync(conf.groupName)
        refreshTeamAggregates(conf, all)

        if (conf.tournamentFormatOrDefault == TournamentFormat.GROUPS_KNOCKOUT &&
            TournamentEngine.isGroupStageComplete(all) && !TournamentEngine.hasKnockoutMatches(all)
        ) {
            generateKnockoutFromGroups(conf, all)
        }
    }

    private suspend fun generateKnockoutFromGroups(conf: GroupConfig, all: List<TournamentMatch>) {
        val teams = repository.getTournamentTeamsByGroupSync(conf.groupName).filter { it.isActive }
        val pools = teams.mapNotNull { it.poolIndex }.distinct().sorted()
        val format = MatchFormat.fromStoredValue(conf.matchFormat)
        val standings = pools.map { pool -> TournamentEngine.standings(teams.filter { it.poolIndex == pool }.map { it.id }, all, format) }
        val seeds = TournamentEngine.knockoutSeedsFromPools(standings, conf.qualifiersPerGroup)
        val offset = (all.maxOfOrNull { it.roundIndex } ?: -1) + 1
        insertPlan(conf, TournamentEngine.planKnockout(seeds, conf.thirdPlaceMatch, roundOffset = offset))
    }

    /** Recalcula os agregados de [TournamentTeam] (J/V/D, sets, pontos, pontos de classificação). */
    private suspend fun refreshTeamAggregates(conf: GroupConfig, all: List<TournamentMatch>) {
        val teams = repository.getTournamentTeamsByGroupSync(conf.groupName)
        val format = MatchFormat.fromStoredValue(conf.matchFormat)
        val allPhasesAsTable = all.map {
            if (it.phase == TournamentPhase.GROUP_STAGE.name) it else it.copy(phase = TournamentPhase.ROUND_ROBIN.name)
        }
        val rows = TournamentEngine.standings(teams.map { it.id }, allPhasesAsTable, format).associateBy { it.teamId }
        teams.forEach { t ->
            val r = rows[t.id] ?: return@forEach
            repository.updateTournamentTeam(
                t.copy(
                    matchesPlayed = r.played, wins = r.wins, losses = r.losses,
                    setsWon = r.setsWon, setsLost = r.setsLost,
                    pointsWon = r.pointsWon, pointsLost = r.pointsLost, tournamentPoints = r.points
                )
            )
        }
    }

    private suspend fun recordHistoryAndElo(
        conf: GroupConfig,
        match: TournamentMatch,
        home: TournamentTeamView?,
        away: TournamentTeamView?,
        homeWon: Boolean,
        sets: List<Pair<Int, Int>>,
        format: MatchFormat
    ): Int? {
        val homePlayers = home?.members.orEmpty()
        val awayPlayers = away?.members.orEmpty()
        if (homePlayers.isEmpty() || awayPlayers.isEmpty()) return null
        val cloudGroupId = conf.cloudGroupId.takeIf { conf.isCloudSynced && conf.remoteRole == null }
        val avgHome = homePlayers.map { it.elo }.average()
        val avgAway = awayPlayers.map { it.elo }.average()
        val delta = if (homeWon) EloCalculator.calculateEloChange(avgHome, avgAway) else EloCalculator.calculateEloChange(avgAway, avgHome)
        val endTimestamp = match.endTimestamp ?: AppDateTime.nowMillis()
        val dateLog = AppDateTime.formatIsoDate(endTimestamp)
        val dateDisplay = AppDateTime.formatMatchDateTime(endTimestamp)
        fun names(list: List<Player>) = list.sortedBy { it.name.lowercase() }
        val sortedHome = names(homePlayers)
        val sortedAway = names(awayPlayers)
        val (homeSets, awaySets) = TournamentEngine.setsWon(sets)
        val multiSet = format != MatchFormat.BO1
        val scoreA = if (multiSet) homeSets else sets.last().first
        val scoreB = if (multiSet) awaySets else sets.last().second
        val homeLabel = teamDisplayName(home)
        val awayLabel = teamDisplayName(away)
        val historyId = repository.insertMatch(
            MatchHistory(
                date = dateDisplay,
                teamA = sortedHome.joinToString(", ") { it.name },
                teamB = sortedAway.joinToString(", ") { it.name },
                teamAIds = sortedHome.joinToString(",") { it.id.toString() },
                teamBIds = sortedAway.joinToString(",") { it.id.toString() },
                winner = if (homeWon) "A" else "B",
                eloPoints = delta,
                groupName = conf.groupName,
                teamAAverageElo = avgHome,
                teamBAverageElo = avgAway,
                teamAScore = scoreA,
                teamBScore = scoreB,
                startTimestamp = match.startTimestamp,
                endTimestamp = endTimestamp,
                teamAId = home?.id,
                teamBId = away?.id,
                teamALabel = homeLabel,
                teamBLabel = awayLabel,
                matchFormat = format.name,
                setScores = TournamentEngine.formatSetScores(sets),
                teamASetsWon = if (multiSet) homeSets else null,
                teamBSetsWon = if (multiSet) awaySets else null
            )
        ).toInt()
        cloudGroupId?.let {
            cloudSync.pushHistoryEntry(
                it,
                RemoteHistoryEntry(
                    date = dateDisplay,
                    teamA = sortedHome.joinToString(", ") { p -> p.name },
                    teamB = sortedAway.joinToString(", ") { p -> p.name },
                    winner = if (homeWon) "A" else "B",
                    teamAScore = scoreA,
                    teamBScore = scoreB,
                    endTimestamp = endTimestamp,
                    startTimestamp = match.startTimestamp,
                    eloPoints = delta,
                    teamAAverageElo = avgHome,
                    teamBAverageElo = avgAway,
                    teamALabel = homeLabel,
                    teamBLabel = awayLabel
                )
            )
        }
        val updated = mutableListOf<Player>()
        suspend fun process(list: List<Player>, won: Boolean, opponentAvg: Double) {
            val deltas = EloCalculator.calculateNormalizedDeltas(list, opponentAvg, won, delta)
            list.forEachIndexed { i, p ->
                val newElo = p.elo + deltas[i]
                val u = p.copy(elo = newElo, matchesPlayed = p.matchesPlayed + 1, victories = if (won) p.victories + 1 else p.victories)
                updated.add(u)
                repository.insertEloLog(
                    PlayerEloLog(playerId = u.id, playerNameSnapshot = u.name, date = dateLog, elo = newElo, groupName = u.groupName, won = won, matchHistoryId = historyId)
                )
                cloudGroupId?.let { id ->
                    cloudSync.pushEloLogEntry(id, RemoteEloLogEntry(playerNameSnapshot = u.name, date = dateLog, elo = newElo, won = won, endTimestamp = endTimestamp))
                }
            }
        }
        process(homePlayers, homeWon, avgAway)
        process(awayPlayers, !homeWon, avgHome)
        repository.updatePlayers(updated)
        return historyId
    }

    // ------------------------------------------------------------------------------------------
    // Sincronização premium
    // ------------------------------------------------------------------------------------------

    private fun sendRequest(type: TournamentRequestType, matchId: Int, side: TournamentSide? = null, delta: Int = 0) {
        val cloudGroupId = config.value.cloudGroupId ?: return
        cloudSync.pushTournamentRequest(
            cloudGroupId,
            RemoteTournamentRequest(
                requestId = Uuid.random().toString(),
                type = type.name,
                matchKey = matchId.toString(),
                side = side?.name,
                delta = delta,
                createdAt = AppDateTime.nowMillis()
            )
        )
    }

    private fun canPublish(conf: GroupConfig, adminOk: Boolean): Boolean =
        conf.type.isTournament && conf.isCloudSynced && conf.cloudGroupId != null && conf.remoteRole == null && adminOk

    /** Organizador: publica o estado do campeonato a cada mudança (com debounce). */
    private fun observeAndPublish() {
        scope.launch {
            combine(config, localView, isLocalAdminAllowed, _localIndicators) { conf, v, adminOk, indicators ->
                if (!canPublish(conf, adminOk)) null else conf.cloudGroupId!! to v.toRemote(conf.groupName, indicators)
            }
                .debounce(400)
                .collect { pushable ->
                    if (pushable != null) cloudSync.pushTournamentState(pushable.first, pushable.second)
                }
        }
    }

    /** Organizador: aplica os pedidos de um Auxiliar remoto (iniciar, placar, fechar set, cancelar). */
    private fun observeAuxRequests() {
        scope.launch {
            combine(config, isLocalAdminAllowed) { conf, adminOk -> if (canPublish(conf, adminOk)) conf.cloudGroupId else null }
                .distinctUntilChanged()
                .flatMapLatest { id -> if (id == null) flowOf(null) else cloudSync.observeTournamentRequest(id) }
                .collect { request ->
                    if (request == null || request.requestId.isBlank() || request.requestId == lastProcessedRequestId) return@collect
                    // Ignora pedidos antigos que ficaram no documento (ex.: de uma sessão anterior).
                    if (AppDateTime.nowMillis() - request.createdAt > REQUEST_MAX_AGE_MILLIS) {
                        lastProcessedRequestId = request.requestId
                        return@collect
                    }
                    lastProcessedRequestId = request.requestId
                    val matchId = request.matchKey?.toIntOrNull() ?: return@collect
                    val side = request.side?.let { s -> TournamentSide.entries.firstOrNull { it.name == s } }
                    scope.launch(ioDispatcher) {
                        writeMutex.withLock {
                            when (TournamentRequestType.entries.firstOrNull { it.name == request.type }) {
                                TournamentRequestType.START_MATCH -> applyStartMatch(matchId)
                                TournamentRequestType.ADJUST_POINTS -> side?.let { applyAdjustPoints(matchId, it, request.delta) }
                                TournamentRequestType.CLOSE_SET -> side?.let { applyCloseSet(matchId, it) }
                                TournamentRequestType.CANCEL_MATCH -> applyCancelMatch(matchId)
                                null -> Unit
                            }
                        }
                    }
                }
        }
    }

    private fun TournamentView.toRemote(groupName: String, indicators: LiveIndicators): RemoteTournamentState {
        val keyById = teams.associate { it.id to it.key }
        return RemoteTournamentState(
            groupName = groupName,
            settings = settings,
            teams = teams.map { t ->
                RemoteTournamentTeam(teamKey = t.key, name = t.customName, seed = t.seed, poolIndex = t.poolIndex, members = t.members.map { it.toRemoteSnapshot() }, color = t.colorName)
            },
            matches = matches.map { m ->
                RemoteTournamentMatch(
                    matchKey = m.id.toString(),
                    phase = m.phase,
                    phaseLabel = m.phaseLabel,
                    roundIndex = m.roundIndex,
                    orderInRound = m.orderInRound,
                    homeTeamKey = m.homeTeamId?.let(keyById::get),
                    awayTeamKey = m.awayTeamId?.let(keyById::get),
                    homeSourceKey = m.homeSourceMatchId?.toString(),
                    awaySourceKey = m.awaySourceMatchId?.toString(),
                    homeScore = m.homeScore,
                    awayScore = m.awayScore,
                    homeSetsWon = m.homeSetsWon,
                    awaySetsWon = m.awaySetsWon,
                    setScores = m.setScores,
                    winnerTeamKey = m.winnerTeamId?.let(keyById::get),
                    status = m.status,
                    scheduledDate = m.scheduledDate,
                    startTimestamp = m.startTimestamp,
                    endTimestamp = m.endTimestamp,
                    matchFormat = m.matchFormat
                )
            },
            liveMatchKey = liveMatch?.id?.toString(),
            liveHomePoints = liveMatch?.homeScore ?: 0,
            liveAwayPoints = liveMatch?.awayScore ?: 0,
            liveServingSide = indicators.servingSide?.name?.takeIf { indicators.matchId == liveMatch?.id },
            liveLastPointSide = indicators.lastPointSide?.name?.takeIf { indicators.matchId == liveMatch?.id },
            liveRotationSide = indicators.rotationSide?.name?.takeIf { indicators.matchId == liveMatch?.id },
            updatedAt = AppDateTime.nowMillis(),
            writerSessionId = sessionId,
            lastProcessedRequestId = lastProcessedRequestId
        )
    }

    companion object {
        const val MAX_TOURNAMENT_TEAM_NAME_LENGTH = 24
        private const val REQUEST_MAX_AGE_MILLIS = 2 * 60 * 1000L

        fun GroupConfig.toRemoteSettings() = RemoteTournamentSettings(
            format = tournamentFormat,
            calendar = tournamentCalendar,
            matchFormat = matchFormat,
            regularSetPoints = regularSetPoints,
            tiebreakSetPoints = tiebreakSetPoints,
            winByTwo = winByTwo,
            thirdPlaceMatch = thirdPlaceMatch,
            groupCount = tournamentGroupCount,
            qualifiersPerGroup = qualifiersPerGroup,
            doubleRoundRobin = doubleRoundRobin,
            started = tournamentStarted,
            setupStep = tournamentSetupStep
        )

        /** Remonta a visão a partir do que o organizador publicou (Auxiliar/Espectador). */
        fun RemoteTournamentState.toView(groupName: String): TournamentView {
            fun teamId(key: String?) = key?.hashCode()
            fun matchId(key: String?) = key?.toIntOrNull() ?: key?.hashCode()
            return TournamentView(
                settings = settings,
                teams = teams.map { t ->
                    TournamentTeamView(
                        id = t.teamKey.hashCode(),
                        key = t.teamKey,
                        customName = t.name,
                        seed = t.seed,
                        poolIndex = t.poolIndex,
                        members = t.members.map { it.toSyntheticPlayer(groupName) },
                        colorName = t.color
                    )
                },
                matches = matches.map { m ->
                    TournamentMatch(
                        id = matchId(m.matchKey) ?: 0,
                        groupName = groupName,
                        phase = m.phase,
                        phaseLabel = m.phaseLabel,
                        roundIndex = m.roundIndex,
                        orderInRound = m.orderInRound,
                        homeTeamId = teamId(m.homeTeamKey),
                        awayTeamId = teamId(m.awayTeamKey),
                        homeSourceMatchId = matchId(m.homeSourceKey),
                        awaySourceMatchId = matchId(m.awaySourceKey),
                        homeScore = m.homeScore,
                        awayScore = m.awayScore,
                        homeSetsWon = m.homeSetsWon,
                        awaySetsWon = m.awaySetsWon,
                        setScores = m.setScores,
                        winnerTeamId = teamId(m.winnerTeamKey),
                        status = m.status,
                        scheduledDate = m.scheduledDate,
                        startTimestamp = m.startTimestamp,
                        endTimestamp = m.endTimestamp,
                        matchFormat = m.matchFormat
                    )
                },
                isRemote = true
            )
        }
    }
}
