package com.bismarck.voleimanager.app.ui.tournament

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import com.bismarck.voleimanager.app.ui.platform.PlatformBackHandler
import com.bismarck.voleimanager.app.ui.platform.LocalPlatformActions
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bismarck.voleimanager.app.data.model.MatchFormat
import com.bismarck.voleimanager.app.data.model.Player
import com.bismarck.voleimanager.app.data.model.TournamentCalendar
import com.bismarck.voleimanager.app.data.model.TournamentFormat
import com.bismarck.voleimanager.app.data.model.TournamentMatch
import com.bismarck.voleimanager.app.data.model.TournamentMatchStatus
import com.bismarck.voleimanager.app.data.model.TournamentPhase
import com.bismarck.voleimanager.app.resources.*
import com.bismarck.voleimanager.app.ui.components.PlayerPositionBadges
import com.bismarck.voleimanager.app.ui.game.RepeatingScoreButton
import com.bismarck.voleimanager.app.ui.theme.ColorFamily
import com.bismarck.voleimanager.app.ui.theme.teamAccentColorFamily
import com.bismarck.voleimanager.app.ui.viewmodel.TournamentManager
import com.bismarck.voleimanager.app.ui.viewmodel.TournamentSide
import com.bismarck.voleimanager.app.ui.viewmodel.TournamentTeamView
import com.bismarck.voleimanager.app.ui.viewmodel.TournamentView
import com.bismarck.voleimanager.app.ui.viewmodel.VoleiViewModel
import com.bismarck.voleimanager.app.util.AppDateTime
import com.bismarck.voleimanager.app.util.EloCalculator
import com.bismarck.voleimanager.app.util.TournamentEngine
import com.bismarck.voleimanager.app.util.resolveTournamentTeamColors
import org.jetbrains.compose.resources.pluralStringResource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.bismarck.voleimanager.app.ui.game.SetScoreChip
import com.bismarck.voleimanager.app.ui.game.SetScoreChipState

// ----------------------------------------------------------------------------------------------
// Textos compartilhados
// ----------------------------------------------------------------------------------------------

@Composable
internal fun tournamentTeamName(team: TournamentTeamView?): String =
    team?.customName?.takeIf { it.isNotBlank() }
        ?: team?.let { "${stringResource(Res.string.tournament_team_prefix)} ${it.key}" }
        ?: stringResource(Res.string.tournament_team_tbd)

@Composable
internal fun tournamentTeamNamePlain(team: TournamentTeamView?): String = tournamentTeamName(team)

@Composable
internal fun poolName(index: Int): String = stringResource(Res.string.tournament_pool_name, ('A' + index).toString())

/** Nome da fase/rodada de uma partida ("Semifinal", "Grupo A", "Rodada 3", "3º lugar"). */
@Composable
internal fun matchPhaseLabel(match: TournamentMatch, all: List<TournamentMatch>): String = when (match.phase) {
    TournamentPhase.THIRD_PLACE.name -> stringResource(Res.string.tournament_third_place_short)
    TournamentPhase.GROUP_STAGE.name -> poolName(match.phaseLabel?.toIntOrNull() ?: 0)
    TournamentPhase.ROUND_ROBIN.name -> stringResource(Res.string.tournament_round_n, match.roundIndex + 1)
    else -> knockoutRoundName(TournamentEngine.roundsFromFinal(match, all))
}

@Composable
internal fun knockoutRoundName(roundsFromFinal: Int): String = when (roundsFromFinal) {
    0 -> stringResource(Res.string.tournament_final)
    1 -> stringResource(Res.string.tournament_semifinal)
    2 -> stringResource(Res.string.tournament_quarterfinal)
    3 -> stringResource(Res.string.tournament_round_of_16)
    else -> stringResource(Res.string.tournament_knockout_round, roundsFromFinal)
}

@Composable
internal fun matchFormatLabel(format: MatchFormat): String = stringResource(
    when (format) {
        MatchFormat.BO1 -> Res.string.tournament_bo1_long
        MatchFormat.BO3 -> Res.string.tournament_bo3_long
        MatchFormat.BO5 -> Res.string.tournament_bo5_long
    }
)

// ----------------------------------------------------------------------------------------------
// Entrada do campeonato (dentro da tela "Jogo", abaixo do cabeçalho padrão do app)
// ----------------------------------------------------------------------------------------------

@Composable
fun TournamentHome(
    viewModel: VoleiViewModel,
    isDarkTheme: Boolean,
    showElo: Boolean,
    onAddPlayerRequest: () -> Unit = {},
    headerDoubleTapTick: Int = 0
) {
    val config by viewModel.currentGroupConfig.collectAsState()
    val view by viewModel.tournament.view.collectAsState()
    val isSpectator by viewModel.isSpectatorOfCurrentGroup.collectAsState()
    val reserves by viewModel.tournament.reserves.collectAsState()
    val indicators by viewModel.tournament.liveIndicators.collectAsState()
    val isRemote = config.remoteRole != null
    val tm = viewModel.tournament
    val canEditTeams = !isRemote && !isSpectator
    val hasPremium by viewModel.hasPremiumAccess.collectAsState()
    val platformActions = LocalPlatformActions.current
    val onSeePremium = {
        viewModel.logPaywallShown("team_color")
        viewModel.navigateTo(com.bismarck.voleimanager.app.ui.viewmodel.Screen.CLOUD_SYNC)
    }

    // Times e jogadores com o campeonato em andamento: substituições e quem chegou atrasado.
    var editingTeamId by remember { mutableStateOf<Int?>(null) }
    var showTeams by remember { mutableStateOf(false) }
    if (showTeams) {
        TournamentTeamsSheet(
            view = view,
            reserves = reserves,
            showElo = showElo,
            canEdit = canEditTeams,
            onDismiss = { showTeams = false },
            onEditTeam = { editingTeamId = it.id },
            onNewPlayer = onAddPlayerRequest
        )
    }
    editingTeamId?.let { id ->
        val team = view.teams.firstOrNull { it.id == id }
        if (team == null) {
            editingTeamId = null
        } else {
            TournamentTeamEditSheet(
                team = team,
                allTeams = view.teams,
                reserves = reserves,
                usesPositions = config.type.usesPositions,
                showElo = showElo,
                tournamentStarted = true,
                onDismiss = { editingTeamId = null },
                onSave = { name, seed, color ->
                    tm.updateTeam(team.id, name, seed)
                    if (color != team.accent) tm.updateTeamColor(team.id, color)
                    editingTeamId = null
                },
                onRemovePlayer = { tm.movePlayer(it.id, null) },
                onAddPlayer = { tm.movePlayer(it.id, team.id) },
                onMovePlayer = { player, target, swapWith -> tm.movePlayer(player.id, target, swapWith) },
                onDeleteTeam = {},
                onNewPlayer = onAddPlayerRequest,
                colorUnlocked = hasPremium,
                isDarkTheme = isDarkTheme,
                onLockedColorClick = onSeePremium
            )
        }
    }

    when {
        !view.settings.started && !isRemote -> TournamentSetupWizard(viewModel, showElo, onAddPlayerRequest, isDarkTheme)
        !view.settings.started -> WaitingForOrganizer()
        else -> {
            val live = view.liveMatch
            var showDashboard by rememberSaveable(live?.id) { mutableStateOf(false) }
            if (live != null && !showDashboard) {
                TournamentMatchScreen(
                    view = view,
                    match = live,
                    tm = tm,
                    isDarkTheme = isDarkTheme,
                    teamAColor = viewModel.effectiveTeamAColor.collectAsState().value,
                    teamBColor = viewModel.effectiveTeamBColor.collectAsState().value,
                    readOnly = isSpectator,
                    indicators = indicators,
                    headerDoubleTapTick = headerDoubleTapTick,
                    onEditTeam = if (canEditTeams) ({ team -> editingTeamId = team.id }) else null,
                    onOpenDashboard = { showDashboard = true }
                )
            } else {
                TournamentDashboard(
                    view = view,
                    tm = tm,
                    readOnly = isSpectator,
                    isDarkTheme = isDarkTheme,
                    teamAColor = viewModel.effectiveTeamAColor.collectAsState().value,
                    teamBColor = viewModel.effectiveTeamBColor.collectAsState().value,
                    isOrganizer = !isRemote,
                    showElo = showElo,
                    onBackToLiveMatch = if (live != null) ({ showDashboard = false }) else null,
                    onShowTeams = { showTeams = true },
                    onShareChampion = {
                        // Liberada para todos (divulga o app nos grupos); o Premium tira o rodapé.
                        captureChampionImage(platformActions, view, config.groupName, isDarkTheme, showFooter = !hasPremium) { png ->
                            viewModel.shareImage(png, "campeao")
                        }
                    }
                )
            }
        }
    }
}

/** Lista dos times do campeonato em andamento (tocar num time abre a edição) e as reservas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TournamentTeamsSheet(
    view: TournamentView,
    reserves: List<Player>,
    showElo: Boolean,
    canEdit: Boolean,
    onDismiss: () -> Unit,
    onEditTeam: (TournamentTeamView) -> Unit,
    onNewPlayer: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, modifier = Modifier.statusBarsPadding(), contentWindowInsets = { WindowInsets(0, 0, 0, 0) }) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(Res.string.tournament_teams_and_players), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (canEdit) {
                Text(stringResource(Res.string.tournament_live_edit_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                WizardActionButton(Icons.Default.PersonAdd, stringResource(Res.string.tournament_new_player), emphasized = true, onClick = onNewPlayer)
            }
            view.teams.forEach { team ->
                TournamentTeamCard(team, showElo = showElo, onClick = if (canEdit) ({ onEditTeam(team) }) else null)
            }
            if (reserves.isNotEmpty()) {
                Text(
                    stringResource(Res.string.tournament_reserves, reserves.size),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(reserves.joinToString(", ") { it.name }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun WaitingForOrganizer() {
    Box(Modifier.fillMaxSize().padding(16.dp)) {
        WizardCard {
            WizardQuestion(stringResource(Res.string.tournament_waiting_title), stringResource(Res.string.tournament_waiting_desc))
        }
    }
}

// ----------------------------------------------------------------------------------------------
// Painel: Jogos · Chave · Classificação
// ----------------------------------------------------------------------------------------------

private enum class DashboardTab { GAMES, BRACKET, STANDINGS }

@Composable
fun TournamentDashboard(
    view: TournamentView,
    tm: TournamentManager,
    readOnly: Boolean,
    isOrganizer: Boolean,
    showElo: Boolean,
    onBackToLiveMatch: (() -> Unit)?,
    onShowTeams: () -> Unit = {},
    onShareChampion: (() -> Unit)? = null,
    isDarkTheme: Boolean = false,
    teamAColor: com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor = com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor.BLUE,
    teamBColor: com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor = com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor.YELLOW
) {
    val tabs = buildList {
        add(DashboardTab.GAMES)
        if (view.format.hasKnockout) add(DashboardTab.BRACKET)
        if (view.format.hasStandings) add(DashboardTab.STANDINGS)
    }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val current = tabs.getOrElse(selected) { tabs.first() }
    var confirmStart by remember { mutableStateOf<TournamentMatch?>(null) }

    confirmStart?.let { match ->
        AlertDialog(
            onDismissRequest = { confirmStart = null },
            title = { Text(stringResource(Res.string.tournament_start_match_title)) },
            text = {
                Text("${tournamentTeamName(view.team(match.homeTeamId))}  ×  ${tournamentTeamName(view.team(match.awayTeamId))}")
            },
            confirmButton = { Button(onClick = { tm.startMatch(match.id); confirmStart = null }) { Text(stringResource(Res.string.tournament_start_match)) } },
            dismissButton = { TextButton(onClick = { confirmStart = null }) { Text(stringResource(Res.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        )
    }

    val onMatchClick: ((TournamentMatch) -> Unit)? = if (readOnly) null else { m ->
        if (m.status == TournamentMatchStatus.IN_PROGRESS.name) onBackToLiveMatch?.invoke()
        else if (m.status == TournamentMatchStatus.PENDING.name && m.homeTeamId != null && m.awayTeamId != null && view.liveMatch == null) confirmStart = m
    }

    Column(Modifier.fillMaxSize()) {
        if (tabs.size > 1) {
            PrimaryTabRow(selectedTabIndex = tabs.indexOf(current), containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEachIndexed { index, tab ->
                    Tab(
                        selected = tab == current,
                        onClick = { selected = index },
                        text = {
                            Text(
                                stringResource(
                                    when (tab) {
                                        DashboardTab.GAMES -> Res.string.tournament_tab_games
                                        DashboardTab.BRACKET -> Res.string.tournament_tab_bracket
                                        DashboardTab.STANDINGS -> Res.string.tournament_tab_standings
                                    }
                                ),
                                maxLines = 2,
                                textAlign = TextAlign.Center
                            )
                        }
                    )
                }
            }
        }
        when (current) {
            DashboardTab.GAMES -> GamesTab(view, tm, readOnly, isOrganizer, showElo, onMatchClick, onBackToLiveMatch, onStart = { confirmStart = it }, onShowTeams = onShowTeams, onShareChampion = onShareChampion, isDarkTheme = isDarkTheme, teamAColor = teamAColor, teamBColor = teamBColor)
            DashboardTab.BRACKET -> BracketTab(view, onMatchClick)
            DashboardTab.STANDINGS -> StandingsTab(view)
        }
    }
}

@Composable
private fun SectionHeader(title: String, trailing: String? = null, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        action?.invoke()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GamesTab(
    view: TournamentView,
    tm: TournamentManager,
    readOnly: Boolean,
    isOrganizer: Boolean,
    showElo: Boolean,
    onMatchClick: ((TournamentMatch) -> Unit)?,
    onBackToLiveMatch: (() -> Unit)?,
    onStart: (TournamentMatch) -> Unit,
    onShowTeams: () -> Unit,
    onShareChampion: (() -> Unit)? = null,
    isDarkTheme: Boolean = false,
    teamAColor: com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor = com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor.BLUE,
    teamBColor: com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor = com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor.YELLOW
) {
    val numbers = view.matchNumbers
    val ordered = view.matches.sortedWith(TournamentEngine.matchOrder).filter { it.status != TournamentMatchStatus.BYE.name }
    val live = ordered.filter { it.status == TournamentMatchStatus.IN_PROGRESS.name }
    val pending = ordered.filter { it.status == TournamentMatchStatus.PENDING.name }
    val finished = ordered.filter { it.status == TournamentMatchStatus.FINISHED.name }.reversed()
    val next = view.nextMatch
    var editingRound by remember { mutableStateOf<Int?>(null) }

    editingRound?.let { round ->
        val initial = view.matches.firstOrNull { it.roundIndex == round }?.scheduledDate
        val state = rememberDatePickerState(initialSelectedDateMillis = initial?.let(AppDateTime::utcMillisFromIsoDate))
        DatePickerDialog(
            onDismissRequest = { editingRound = null },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { tm.setRoundDate(round, AppDateTime.isoDateFromUtcMillis(it)) }
                    editingRound = null
                }) { Text(stringResource(Res.string.save)) }
            },
            dismissButton = { TextButton(onClick = { editingRound = null }) { Text(stringResource(Res.string.cancel)) } }
        ) { DatePicker(state = state) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (view.isComplete) {
            item { ChampionCard(view, onShareChampion) }
        }
        if (readOnly) {
            item { SpectatorBanner() }
        }
        item {
            WizardActionButton(Icons.Default.Groups, stringResource(Res.string.tournament_teams_and_players), emphasized = false, onClick = onShowTeams)
        }
        if (next != null && live.isEmpty()) {
            item {
                NextMatchCard(
                    view = view,
                    match = next,
                    number = numbers[next.id],
                    onStart = if (readOnly) null else ({ onStart(next) }),
                    isDarkTheme = isDarkTheme,
                    teamAColor = teamAColor,
                    teamBColor = teamBColor
                )
            }
        }
        if (live.isNotEmpty()) {
            item { SectionHeader(stringResource(Res.string.tournament_live)) }
            items(live, key = { "live-${it.id}" }) { m ->
                BracketMatchCard(view, m, numbers[m.id], onClick = if (readOnly) null else ({ onBackToLiveMatch?.invoke() }))
            }
        }
        if (view.calendar == TournamentCalendar.LEAGUE) {
            val rounds = (pending + finished).groupBy { it.roundIndex }.entries.sortedBy { it.key }.associate { it.key to it.value }
            rounds.forEach { (round, list) ->
                val date = list.firstNotNullOfOrNull { it.scheduledDate }
                item(key = "round-$round") {
                    SectionHeader(
                        title = stringResource(Res.string.tournament_round_n, round + 1),
                        trailing = date?.let(AppDateTime::isoToDisplayDate),
                        action = if (isOrganizer && !readOnly) ({
                            IconButton(onClick = { editingRound = round }) {
                                Icon(Icons.Default.EditCalendar, contentDescription = stringResource(Res.string.tournament_edit_round_date), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }) else null
                    )
                }
                items(list.sortedWith(TournamentEngine.matchOrder), key = { "m-${it.id}" }) { m ->
                    BracketMatchCard(view, m, numbers[m.id], onClick = onMatchClick?.let { { it(m) } })
                }
            }
        } else {
            if (pending.isNotEmpty()) {
                item { SectionHeader(stringResource(Res.string.tournament_queue), pluralStringResource(Res.plurals.tournament_n_games, pending.size, pending.size)) }
                items(pending, key = { "p-${it.id}" }) { m ->
                    BracketMatchCard(view, m, numbers[m.id], onClick = onMatchClick?.let { { it(m) } })
                }
            }
            if (finished.isNotEmpty()) {
                item { SectionHeader(stringResource(Res.string.tournament_finished), pluralStringResource(Res.plurals.tournament_n_games, finished.size, finished.size)) }
                items(finished, key = { "f-${it.id}" }) { m -> BracketMatchCard(view, m, numbers[m.id], onClick = null) }
            }
        }
        if (isOrganizer && !readOnly && finished.isEmpty() && live.isEmpty()) {
            item {
                TextButton(onClick = { tm.resetTournament() }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.tournament_back_to_setup), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SpectatorBanner() {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.error))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(Res.string.tournament_live_updated), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        Icon(Icons.Default.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(stringResource(Res.string.tournament_spectator), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Destaque do próximo confronto (mesma forma arredondada do card de time). Cada metade do card leva
 * a cor do time daquele lado (a escolhida por um admin Premium ou a padrão do lado, como na tela da
 * partida), separadas por uma barra diagonal na cor da superfície que marca o embate.
 */
@Composable
private fun NextMatchCard(
    view: TournamentView,
    match: TournamentMatch,
    number: Int?,
    onStart: (() -> Unit)?,
    isDarkTheme: Boolean,
    teamAColor: com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor,
    teamBColor: com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor
) {
    val home = view.team(match.homeTeamId)
    val away = view.team(match.awayTeamId)
    val (homeAccent, awayAccent) = resolveTournamentTeamColors(home?.accent, away?.accent, teamAColor, teamBColor)
    val homeFamily = teamAccentColorFamily(homeAccent, isDarkTheme)
    val awayFamily = teamAccentColorFamily(awayAccent, isDarkTheme)
    val barColor = MaterialTheme.colorScheme.surface
    val labelColor = MaterialTheme.colorScheme.onPrimaryContainer
    val shape = RoundedCornerShape(32.dp)
    Box(
        Modifier.fillMaxWidth().clip(shape).drawBehind {
            // Fundo do visitante e, por cima, a área do mandante até a diagonal.
            drawRect(awayFamily.colorContainer)
            val slant = 22.dp.toPx()
            val top = Offset(size.width / 2 + slant, 0f)
            val bottom = Offset(size.width / 2 - slant, size.height)
            val homeArea = Path().apply {
                moveTo(0f, 0f); lineTo(top.x, top.y); lineTo(bottom.x, bottom.y); lineTo(0f, size.height); close()
            }
            drawPath(homeArea, homeFamily.colorContainer)
            drawLine(barColor, top, bottom, strokeWidth = 6.dp.toPx())
        }
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val dateText = match.scheduledDate?.let { " · " + AppDateTime.isoToDisplayDate(it) }.orEmpty()
            Text(
                stringResource(Res.string.tournament_next_match, number ?: 0).uppercase() + dateText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = labelColor
            )
            Text(
                "${matchPhaseLabel(match, view.matches)} · ${matchFormatLabel(MatchFormat.fromStoredValue(match.matchFormat ?: view.settings.matchFormat))}",
                style = MaterialTheme.typography.bodySmall,
                color = labelColor
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tournamentTeamName(home), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = homeFamily.onColorContainer, modifier = Modifier.weight(1f))
                // Espaço para a barra diagonal, que faz o papel do "×" (lido pelo leitor de tela).
                Box(Modifier.width(32.dp).semantics { contentDescription = "×" })
                Text(tournamentTeamName(away), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = awayFamily.onColorContainer, modifier = Modifier.weight(1f))
            }
            if (onStart != null) {
                Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(stringResource(Res.string.tournament_start_match), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Confronto na chave/lista de jogos: rótulo, situação e os dois times com o placar em sets. */
@Composable
internal fun BracketMatchCard(view: TournamentView, match: TournamentMatch, number: Int?, onClick: (() -> Unit)?, modifier: Modifier = Modifier.fillMaxWidth()) {
    val isLive = match.status == TournamentMatchStatus.IN_PROGRESS.name
    val isFinished = match.status == TournamentMatchStatus.FINISHED.name
    val isBye = match.status == TournamentMatchStatus.BYE.name
    val shape = RoundedCornerShape(12.dp)
    val multiSet = MatchFormat.fromStoredValue(match.matchFormat ?: view.settings.matchFormat) != MatchFormat.BO1
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(if (isLive) 2.dp else 1.dp, if (isLive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            Modifier.fillMaxWidth().clip(shape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val label = buildString {
                    if (number != null) append(stringResource(Res.string.tournament_game_n, number)).append(" · ")
                    append(matchPhaseLabel(match, view.matches))
                }
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                val (chipText, chipColor) = when {
                    isLive -> stringResource(Res.string.tournament_live_chip) to MaterialTheme.colorScheme.error
                    isFinished -> stringResource(Res.string.tournament_finished_chip) to MaterialTheme.colorScheme.onSurfaceVariant
                    isBye -> stringResource(Res.string.tournament_bye_chip) to MaterialTheme.colorScheme.onSurfaceVariant
                    match.homeTeamId == null || match.awayTeamId == null -> stringResource(Res.string.tournament_waiting_chip) to MaterialTheme.colorScheme.onSurfaceVariant
                    else -> null to MaterialTheme.colorScheme.onSurfaceVariant
                }
                if (chipText != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(chipColor.copy(alpha = 0.12f)).padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        if (isLive) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(chipColor))
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(chipText, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = chipColor)
                    }
                }
            }
            val sets = TournamentEngine.parseSetScores(match.setScores)
            listOf(TournamentSide.HOME, TournamentSide.AWAY).forEach { side ->
                val teamId = if (side == TournamentSide.HOME) match.homeTeamId else match.awayTeamId
                val team = view.team(teamId)
                val won = (isFinished || isBye) && match.winnerTeamId != null && match.winnerTeamId == teamId
                val lost = isFinished && !won
                val score: String = when {
                    isFinished || isLive -> {
                        val setsValue = if (side == TournamentSide.HOME) match.homeSetsWon else match.awaySetsWon
                        if (multiSet || isLive) (setsValue ?: 0).toString()
                        else (if (side == TournamentSide.HOME) sets.lastOrNull()?.first else sets.lastOrNull()?.second)?.toString() ?: "–"
                    }
                    else -> "–"
                }
                Row(Modifier.fillMaxWidth().heightIn(min = 28.dp), verticalAlignment = Alignment.CenterVertically) {
                    team?.seed?.let {
                        Text(it.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(16.dp))
                    }
                    Text(
                        text = if (teamId == null && isBye) stringResource(Res.string.tournament_bye) else tournamentTeamName(team),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (won) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (teamId == null) FontStyle.Italic else FontStyle.Normal,
                        color = if (lost || teamId == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (won && isFinished) {
                        Icon(Icons.Default.CheckCircle, contentDescription = stringResource(Res.string.winner), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    if (!isBye) {
                        Text(score, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (won) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            if (isFinished && multiSet && sets.isNotEmpty()) {
                Text(sets.joinToString("  ") { "${it.first}–${it.second}" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun BracketTab(view: TournamentView, onMatchClick: ((TournamentMatch) -> Unit)?) {
    val knockout = view.matches.filter { it.phase == TournamentPhase.KNOCKOUT.name }
    val third = view.matches.firstOrNull { it.phase == TournamentPhase.THIRD_PLACE.name }
    val numbers = view.matchNumbers
    if (knockout.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.TopCenter) {
            Text(stringResource(Res.string.tournament_bracket_after_groups), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val rounds = knockout.groupBy { it.roundIndex }.entries.sortedBy { it.key }.map { e -> e.value.sortedBy { m -> m.orderInRound } }
    val cardHeight = 92.dp
    val gap = 12.dp
    val columnHeight: Dp = (cardHeight + gap) * rounds.first().size
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            rounds.forEach { round ->
                Column(Modifier.width(200.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        knockoutRoundName(TournamentEngine.roundsFromFinal(round.first(), knockout)),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Column(Modifier.height(columnHeight), verticalArrangement = Arrangement.SpaceAround) {
                        round.forEach { m ->
                            BracketMatchCard(view, m, numbers[m.id], onClick = onMatchClick?.let { { it(m) } }, modifier = Modifier.fillMaxWidth().heightIn(min = cardHeight))
                        }
                    }
                }
            }
        }
        if (third != null) {
            Column(Modifier.padding(horizontal = 16.dp).width(200.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.tournament_third_place_short), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                BracketMatchCard(view, third, numbers[third.id], onClick = onMatchClick?.let { { it(third) } })
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StandingsTab(view: TournamentView) {
    val tables = view.standingsByPool()
    val qualifiers = if (view.format == TournamentFormat.GROUPS_KNOCKOUT) view.settings.qualifiersPerGroup else 0
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tables.forEachIndexed { index, rows ->
            item(key = "table-$index") {
                Column {
                    SectionHeader(
                        if (view.format == TournamentFormat.GROUPS_KNOCKOUT) poolName(index) else stringResource(Res.string.tournament_tab_standings),
                        if (qualifiers > 0) stringResource(Res.string.tournament_n_qualify, qualifiers) else null
                    )
                    StandingsLine(header = true, pos = "#", team = stringResource(Res.string.tournament_col_team), j = "J", v = "V", d = "D", sets = stringResource(Res.string.tournament_col_sets), pts = stringResource(Res.string.tournament_col_points), qualified = false)
                    rows.forEachIndexed { i, r ->
                        StandingsLine(
                            header = false,
                            pos = (i + 1).toString(),
                            team = tournamentTeamName(view.team(r.teamId)),
                            j = r.played.toString(), v = r.wins.toString(), d = r.losses.toString(),
                            sets = "${r.setsWon}:${r.setsLost}",
                            pts = r.points.toString(),
                            qualified = i < qualifiers
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
        item {
            Text(stringResource(Res.string.tournament_standings_criteria), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StandingsLine(header: Boolean, pos: String, team: String, j: String, v: String, d: String, sets: String, pts: String, qualified: Boolean) {
    val style = if (header) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium
    val color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    Column {
        Row(Modifier.fillMaxWidth().height(if (header) 32.dp else 44.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(3.dp).height(28.dp).clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp)).background(if (qualified) MaterialTheme.colorScheme.primary else Color.Transparent))
            Spacer(Modifier.width(5.dp))
            Text(pos, style = style, color = if (qualified) MaterialTheme.colorScheme.primary else color, fontWeight = if (qualified) FontWeight.Bold else null, modifier = Modifier.width(22.dp))
            Text(team, style = style, color = color, fontWeight = if (header) FontWeight.Medium else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            listOf(j to 28.dp, v to 28.dp, d to 28.dp, sets to 44.dp).forEach { (t, w) ->
                Text(t, style = style, color = color, textAlign = TextAlign.Center, modifier = Modifier.width(w))
            }
            Text(pts, style = style, color = color, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(36.dp))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun ChampionCard(view: TournamentView, onShare: (() -> Unit)?) {
    val podium = view.podium
    val champion = view.team(podium.firstOrNull())
    Card(
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
            Text(stringResource(Res.string.tournament_champion).uppercase(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(tournamentTeamName(champion), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
            champion?.let {
                Text(it.members.joinToString(", ") { p -> p.name }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(8.dp))
            podium.forEachIndexed { i, id ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.MilitaryTech,
                        contentDescription = null,
                        tint = when (i) {
                            0 -> MaterialTheme.colorScheme.primary
                            1 -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.tertiary
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("${i + 1}º", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.width(8.dp))
                    Text(tournamentTeamName(view.team(id)), color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            onShare?.let {
                Spacer(Modifier.height(8.dp))
                Button(onClick = it) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.tournament_share_champion))
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------------------------
// Partida em sets
// ----------------------------------------------------------------------------------------------

@Composable
fun TournamentMatchScreen(
    view: TournamentView,
    match: TournamentMatch,
    tm: TournamentManager,
    isDarkTheme: Boolean,
    teamAColor: com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor,
    teamBColor: com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor,
    readOnly: Boolean,
    indicators: TournamentManager.LiveIndicators = TournamentManager.LiveIndicators(),
    headerDoubleTapTick: Int = 0,
    onEditTeam: ((TournamentTeamView) -> Unit)? = null,
    onOpenDashboard: () -> Unit
) {
    val format = MatchFormat.fromStoredValue(match.matchFormat ?: view.settings.matchFormat)
    val sets = TournamentEngine.parseSetScores(match.setScores)
    val (homeSets, awaySets) = TournamentEngine.setsWon(sets)
    val currentSetIndex = sets.size
    val target = TournamentEngine.setTarget(currentSetIndex, format, view.settings.regularSetPoints, view.settings.tiebreakSetPoints)
    val homePoints = match.homeScore ?: 0
    val awayPoints = match.awayScore ?: 0
    var confirmClose by remember { mutableStateOf<TournamentSide?>(null) }
    var confirmCancel by remember { mutableStateOf(false) }
    val home = view.team(match.homeTeamId)
    val away = view.team(match.awayTeamId)
    val number = view.matchNumbers[match.id]
    val homeName = tournamentTeamName(home)
    val awayName = tournamentTeamName(away)
    val winLabel = stringResource(if (format == MatchFormat.BO1) Res.string.victory_short else Res.string.tournament_won_set).uppercase()

    // Mesmo comportamento da tela de jogo: VS inverte os lados e o placar grande é só paisagem.
    var swapped by rememberSaveable(match.id) { mutableStateOf(false) }
    var showBigScoreboard by rememberSaveable { mutableStateOf(false) }
    val platformActions = LocalPlatformActions.current
    DisposableEffect(showBigScoreboard) {
        if (showBigScoreboard) {
            platformActions.setLandscapeLocked(true)
            onDispose { platformActions.setLandscapeLocked(false) }
        } else {
            onDispose { }
        }
    }
    PlatformBackHandler(enabled = showBigScoreboard) { showBigScoreboard = false }
    // Retrato: o "voltar" do celular leva ao painel de jogos (ao vivo, fila e encerrados).
    PlatformBackHandler(enabled = !showBigScoreboard) { onOpenDashboard() }

    confirmClose?.let { side ->
        val winnerName = if (side == TournamentSide.HOME) homeName else awayName
        val complete = TournamentEngine.isSetComplete(homePoints, awayPoints, target, view.settings.winByTwo)
        val ahead = if (side == TournamentSide.HOME) homePoints > awayPoints else awayPoints > homePoints
        AlertDialog(
            onDismissRequest = { confirmClose = null },
            title = { Text(stringResource(Res.string.tournament_close_set_title, currentSetIndex + 1, winnerName)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("$homeName $homePoints – $awayPoints $awayName", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (!ahead) {
                        Text(stringResource(Res.string.tournament_set_score_mismatch), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    } else if (!complete) {
                        Text(stringResource(Res.string.tournament_set_incomplete_warning, target), color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(enabled = ahead, onClick = { tm.closeSet(side); confirmClose = null }) { Text(stringResource(Res.string.confirm)) }
            },
            dismissButton = { TextButton(onClick = { confirmClose = null }) { Text(stringResource(Res.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        )
    }
    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text(stringResource(Res.string.cancel_match)) },
            text = { Text(stringResource(Res.string.tournament_cancel_match_desc)) },
            confirmButton = {
                Button(colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error), onClick = { tm.cancelMatch(); confirmCancel = false }) { Text(stringResource(Res.string.yes)) }
            },
            dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text(stringResource(Res.string.no), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        )
    }

    // Cor escolhida para cada time (Premium) ou a cor padrão do lado; se as duas ficarem iguais,
    // o visitante volta para a cor padrão do lado dele para os cards não se confundirem.
    val (homeAccent, awayAccent) = resolveTournamentTeamColors(home?.accent, away?.accent, teamAColor, teamBColor)
    val homeFamily = teamAccentColorFamily(homeAccent, isDarkTheme)
    val awayFamily = teamAccentColorFamily(awayAccent, isDarkTheme)
    val scoreTextColor = if (isDarkTheme) Color.White else Color.Black

    // "Primeiro" = card de cima (retrato) / esquerda (paisagem); o VS troca os lados.
    val firstSide = if (swapped) TournamentSide.AWAY else TournamentSide.HOME
    val secondSide = if (swapped) TournamentSide.HOME else TournamentSide.AWAY
    fun name(side: TournamentSide) = if (side == TournamentSide.HOME) homeName else awayName
    fun teamOf(side: TournamentSide) = if (side == TournamentSide.HOME) home else away
    fun family(side: TournamentSide) = if (side == TournamentSide.HOME) homeFamily else awayFamily
    fun points(side: TournamentSide) = if (side == TournamentSide.HOME) homePoints else awayPoints
    fun setsOf(side: TournamentSide) = if (side == TournamentSide.HOME) homeSets else awaySets

    // Saque e rotação: mesma lógica do jogo rotativo (borda = sacando/último ponto, ícone = rodar).
    val canSelectServing = !readOnly && homePoints == 0 && awayPoints == 0
    val effectiveLastSide = indicators.lastPointSide ?: indicators.servingSide
    fun showsRotation(side: TournamentSide) = indicators.rotationSide == side
    fun showsLatest(side: TournamentSide) = !showsRotation(side) && effectiveLastSide == side
    val rotationTooltips = mapOf(
        TournamentSide.HOME to stringResource(Res.string.score_rotation_tooltip, homeName),
        TournamentSide.AWAY to stringResource(Res.string.score_rotation_tooltip, awayName)
    )
    val servingTooltips = mapOf(
        TournamentSide.HOME to stringResource(Res.string.score_serving_tooltip, homeName),
        TournamentSide.AWAY to stringResource(Res.string.score_serving_tooltip, awayName)
    )
    val latestTooltips = mapOf(
        TournamentSide.HOME to stringResource(Res.string.score_latest_point_tooltip, homeName),
        TournamentSide.AWAY to stringResource(Res.string.score_latest_point_tooltip, awayName)
    )
    val selectServingHint = stringResource(Res.string.score_select_serving_hint)
    fun tooltip(side: TournamentSide): String? = when {
        showsRotation(side) -> rotationTooltips[side]
        showsLatest(side) && indicators.lastPointSide == null -> servingTooltips[side]
        showsLatest(side) -> latestTooltips[side]
        canSelectServing && indicators.servingSide == null -> selectServingHint
        else -> null
    }

    @Composable
    fun teamCard(side: TournamentSide, playersFirst: Boolean) {
        val fam = family(side)
        com.bismarck.voleimanager.app.ui.game.ActiveTeamCard(
            name = name(side),
            shortName = teamOf(side)?.let { "${stringResource(Res.string.tournament_team_prefix)} ${it.key}" } ?: name(side),
            players = teamOf(side)?.members.orEmpty(),
            cardColor = fam.colorContainer,
            buttonColor = fam.color,
            buttonTextColor = fam.onColor,
            scoreTextColor = scoreTextColor,
            streakColor = fam.color,
            streak = 0,
            streakTeamId = side.name,
            showElo = false,
            showToll = false,
            targetDate = "",
            gamesPlayedMap = emptyMap(),
            rebalancedPlayerIds = emptySet(),
            autoSelectedLoserPlayerIds = emptySet(),
            portraitPlayersFirst = playersFirst,
            score = points(side),
            showScore = true,
            showLatestPointBorder = showsLatest(side),
            showRotationIndicator = showsRotation(side),
            scoreIndicatorTooltip = tooltip(side),
            onSelectServing = if (canSelectServing) ({ tm.setServingSide(side) }) else null,
            autoShowScoreTooltip = canSelectServing && indicators.servingSide == null && side == firstSide,
            onIncrementScore = { tm.adjustPoints(side, 1) },
            onDecrementScore = { if (points(side) > 0) tm.adjustPoints(side, -1) },
            onStreakLongClick = {},
            onPlayerClick = { teamOf(side)?.let { team -> onEditTeam?.invoke(team) } },
            onWin = { confirmClose = side },
            isSpectator = readOnly,
            showStreak = false,
            showAvgElo = false,
            winLabel = winLabel
        )
    }

    if (showBigScoreboard) {
        val first = family(firstSide)
        val second = family(secondSide)
        com.bismarck.voleimanager.app.ui.game.BigScoreboardScreen(
            firstName = name(firstSide),
            firstCardColor = first.colorContainer,
            firstBtnColor = first.color,
            firstBtnTextColor = first.onColor,
            scoreTextColor = scoreTextColor,
            firstStreakColor = first.color,
            firstStreak = 0,
            firstStreakTeamId = firstSide.name,
            firstScore = points(firstSide),
            firstShowLatestPointBorder = showsLatest(firstSide),
            firstShowRotationIndicator = showsRotation(firstSide),
            firstScoreTooltip = tooltip(firstSide),
            onFirstIncrement = { tm.adjustPoints(firstSide, 1) },
            onFirstDecrement = { if (points(firstSide) > 0) tm.adjustPoints(firstSide, -1) },
            onFirstWin = { confirmClose = firstSide },
            secondName = name(secondSide),
            secondCardColor = second.colorContainer,
            secondBtnColor = second.color,
            secondBtnTextColor = second.onColor,
            secondStreakColor = second.color,
            secondStreak = 0,
            secondStreakTeamId = secondSide.name,
            secondScore = points(secondSide),
            secondShowLatestPointBorder = showsLatest(secondSide),
            secondShowRotationIndicator = showsRotation(secondSide),
            secondScoreTooltip = tooltip(secondSide),
            onSecondIncrement = { tm.adjustPoints(secondSide, 1) },
            onSecondDecrement = { if (points(secondSide) > 0) tm.adjustPoints(secondSide, -1) },
            onSecondWin = { confirmClose = secondSide },
            onStreakLongClick = {},
            onSwapTeams = { swapped = !swapped },
            onBack = { showBigScoreboard = false },
            isSpectator = readOnly,
            showStreak = false,
            winLabel = winLabel,
            firstSetsWon = if (format != MatchFormat.BO1) setsOf(firstSide) else null,
            secondSetsWon = if (format != MatchFormat.BO1) setsOf(secondSide) else null
        )
        return
    }

    // Rolagem: fechar um set volta ao topo (faixa de sets mudou); toque duplo no cabeçalho
    // centraliza o VS, como no jogo rotativo.
    val scrollState = rememberScrollState()
    var viewportHeightPx by remember { mutableFloatStateOf(0f) }
    var viewportTopPx by remember { mutableFloatStateOf(0f) }
    var vsCenterInContentPx by remember { mutableFloatStateOf(-1f) }
    var lastSetCount by remember(match.id) { mutableIntStateOf(sets.size) }
    LaunchedEffect(sets.size) {
        if (sets.size > lastSetCount) {
            scrollState.animateScrollTo(0, animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing))
        }
        lastSetCount = sets.size
    }
    LaunchedEffect(headerDoubleTapTick) {
        if (headerDoubleTapTick <= 0 || viewportHeightPx <= 0f || vsCenterInContentPx < 0f) return@LaunchedEffect
        val target = (vsCenterInContentPx - viewportHeightPx / 2f).coerceIn(0f, scrollState.maxValue.toFloat().coerceAtLeast(0f))
        scrollState.animateScrollTo(
            target.toInt(),
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        )
    }

    Column(
        Modifier.fillMaxSize()
            .onGloballyPositioned {
                viewportHeightPx = it.size.height.toFloat()
                viewportTopPx = it.positionInRoot().y
            }
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onOpenDashboard) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.tournament_open_dashboard))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    listOfNotNull(number?.let { stringResource(Res.string.tournament_game_n, it) }, matchPhaseLabel(match, view.matches)).joinToString(" · "),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(matchFormatLabel(format), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (format != MatchFormat.BO1) {
                Text(stringResource(Res.string.tournament_sets_score, homeSets, awaySets), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        if (format != MatchFormat.BO1) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sets.forEachIndexed { i, s ->
                    SetScoreChip(
                        i + 1,
                        if (s.first > s.second) homeName else awayName,
                        "${s.first}–${s.second}",
                        SetScoreChipState.CLOSED,
                        winnerColors = if (s.first > s.second) homeFamily else awayFamily
                    )
                }
                SetScoreChip(currentSetIndex + 1, null, "$homePoints–$awayPoints", SetScoreChipState.CURRENT)
            }
        }
        Text(
            stringResource(Res.string.tournament_set_target, currentSetIndex + 1, target),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        teamCard(firstSide, playersFirst = true)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(64.dp))
            Spacer(Modifier.weight(1f))
            com.bismarck.voleimanager.app.ui.game.VsSwapButton(
                isLandscape = false,
                modifier = Modifier.onGloballyPositioned {
                    vsCenterInContentPx = it.positionInRoot().y - viewportTopPx + scrollState.value + it.size.height / 2f
                }
            ) { swapped = !swapped }
            Spacer(Modifier.weight(1f))
            com.bismarck.voleimanager.app.ui.game.BigScoreboardToggleButton(
                isBack = false,
                modifier = Modifier.padding(end = 16.dp)
            ) { showBigScoreboard = true }
        }
        teamCard(secondSide, playersFirst = false)
        if (!readOnly) {
            TextButton(onClick = { confirmCancel = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(Res.string.cancel_match), color = MaterialTheme.colorScheme.error)
            }
            // Embaixo do "Cancelar partida" fica só o respiro da coluna (8dp), o mesmo que há acima dele.
        } else {
            Spacer(Modifier.height(24.dp))
        }
    }
}


// ----------------------------------------------------------------------------------------------
// Edição de time (folha inferior)
// ----------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentTeamEditSheet(
    team: TournamentTeamView,
    allTeams: List<TournamentTeamView>,
    reserves: List<Player>,
    usesPositions: Boolean,
    showElo: Boolean,
    tournamentStarted: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Int?, com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor?) -> Unit,
    onRemovePlayer: (Player) -> Unit,
    onAddPlayer: (Player) -> Unit,
    onMovePlayer: (Player, Int, Int?) -> Unit,
    onDeleteTeam: () -> Unit,
    onNewPlayer: (() -> Unit)? = null,
    colorUnlocked: Boolean = false,
    isDarkTheme: Boolean = false,
    onLockedColorClick: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(team.id) { mutableStateOf(team.customName.orEmpty()) }
    var color by remember(team.id) { mutableStateOf(team.accent) }
    var seed by remember(team.id) { mutableIntStateOf(team.seed ?: 0) }
    var moving by remember { mutableStateOf<Player?>(null) }
    var addingFromReserves by remember { mutableStateOf(false) }

    moving?.let { player ->
        MovePlayerDialog(
            player = player,
            fromTeam = team,
            teams = allTeams.filter { it.id != team.id },
            onDismiss = { moving = null },
            onConfirm = { target, swapWith -> onMovePlayer(player, target, swapWith); moving = null }
        )
    }
    if (addingFromReserves) {
        AlertDialog(
            onDismissRequest = { addingFromReserves = false },
            title = { Text(stringResource(Res.string.tournament_add_player)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (reserves.isEmpty()) Text(stringResource(Res.string.tournament_no_reserves), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (onNewPlayer != null) {
                        Spacer(Modifier.height(8.dp))
                        WizardActionButton(Icons.Default.PersonAdd, stringResource(Res.string.tournament_new_player), emphasized = true) {
                            addingFromReserves = false
                            onNewPlayer()
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    reserves.forEach { p ->
                        Text(
                            p.name,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onAddPlayer(p); addingFromReserves = false }.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { addingFromReserves = false }) { Text(stringResource(Res.string.cancel)) } }
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, modifier = Modifier.statusBarsPadding(), contentWindowInsets = { WindowInsets(0, 0, 0, 0) }) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding().padding(horizontal = 24.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(Res.string.tournament_edit_team), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(TournamentManager.MAX_TOURNAMENT_TEAM_NAME_LENGTH) },
                label = { Text(stringResource(Res.string.tournament_team_name)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                placeholder = { Text("${stringResource(Res.string.tournament_team_prefix)} ${team.key}") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            com.bismarck.voleimanager.app.ui.components.SingleTeamColorPicker(
                selected = color,
                unlocked = colorUnlocked,
                isDarkTheme = isDarkTheme,
                onSelect = { color = it },
                onLockedClick = onLockedColorClick
            )
            if (!tournamentStarted) {
                StepperRow(
                    label = stringResource(Res.string.tournament_seed),
                    description = stringResource(Res.string.tournament_seed_desc),
                    value = seed,
                    onValueChange = { seed = it },
                    range = 0..allTeams.size
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.tournament_team_players, team.members.size), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (showElo && team.members.isNotEmpty()) {
                    Text(stringResource(Res.string.tournament_avg_elo, EloCalculator.formatElo(team.averageElo)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            team.members.forEach { p ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(p.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (usesPositions) PlayerPositionBadges(p, usesPositions = true, modifier = Modifier.padding(end = 4.dp))
                    if (showElo) Text(EloCalculator.formatElo(p.elo), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    run {
                        IconButton(onClick = { moving = p }) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = stringResource(Res.string.tournament_move_player), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onRemovePlayer(p) }) {
                            Icon(Icons.Default.RemoveCircleOutline, contentDescription = stringResource(Res.string.tournament_remove_player), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WizardActionButton(Icons.Default.PersonAdd, stringResource(Res.string.tournament_add_player), emphasized = false) { addingFromReserves = true }
                if (!tournamentStarted) {
                    TextButton(onClick = onDeleteTeam) { Text(stringResource(Res.string.tournament_delete_team), color = MaterialTheme.colorScheme.error) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { onSave(name, seed.takeIf { it > 0 }, color) }) { Text(stringResource(Res.string.save)) }
            }
        }
    }
}

@Composable
private fun MovePlayerDialog(
    player: Player,
    fromTeam: TournamentTeamView,
    teams: List<TournamentTeamView>,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int?) -> Unit
) {
    var target by remember { mutableStateOf(teams.firstOrNull()?.id) }
    var swap by remember { mutableStateOf(true) }
    val targetTeam = teams.firstOrNull { it.id == target }
    // Troca com o jogador de Elo mais próximo do time de destino (mantém o tamanho dos times).
    val swapPartner = targetTeam?.members?.minByOrNull { kotlin.math.abs(it.elo - player.elo) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.tournament_move_title, player.name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(Res.string.tournament_move_from, tournamentTeamName(fromTeam)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                teams.forEach { t ->
                    OptionRow(tournamentTeamName(t), target == t.id, null, { target = t.id })
                }
                if (swapPartner != null) {
                    SwitchRow(
                        stringResource(Res.string.tournament_swap),
                        swap,
                        { swap = it },
                        stringResource(Res.string.tournament_swap_desc, player.name, swapPartner.name)
                    )
                }
            }
        },
        confirmButton = {
            Button(enabled = target != null, onClick = { target?.let { onConfirm(it, if (swap) swapPartner?.id else null) } }) {
                Text(stringResource(Res.string.tournament_move))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}
