package com.bismarck.voleimanager.app.ui.game
import com.bismarck.voleimanager.app.ui.platform.*

import org.jetbrains.compose.resources.DrawableResource
import com.bismarck.voleimanager.app.platform.AppStrings
import com.bismarck.voleimanager.app.resources.*
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Scoreboard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsVolleyball
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bismarck.voleimanager.app.data.model.BalancingMode
import com.bismarck.voleimanager.app.data.model.GroupType
import com.bismarck.voleimanager.app.data.model.MatchFormat
import com.bismarck.voleimanager.app.data.model.PlayerPosition
import com.bismarck.voleimanager.app.data.model.ONBOARDING_STEP_BALANCING_MODE
import com.bismarck.voleimanager.app.data.model.ONBOARDING_STEP_COMPLETE
import com.bismarck.voleimanager.app.data.model.ONBOARDING_STEP_GROUP_NAME
import com.bismarck.voleimanager.app.data.model.ONBOARDING_STEP_GROUP_TYPE
import com.bismarck.voleimanager.app.data.model.ONBOARDING_STEP_MIN_PLAYERS
import com.bismarck.voleimanager.app.data.model.ONBOARDING_STEP_TEAM_SIZE
import com.bismarck.voleimanager.app.data.model.Player
import com.bismarck.voleimanager.app.ui.ManualSetupScreen
import com.bismarck.voleimanager.app.ui.components.EditPlayerDialog
import com.bismarck.voleimanager.app.ui.components.GroupTypeOptionRow
import com.bismarck.voleimanager.app.ui.components.AssignedPositionBadge
import com.bismarck.voleimanager.app.ui.components.PlayerNameWithPositionBadges
import com.bismarck.voleimanager.app.ui.components.PlayerPositionBadges
import com.bismarck.voleimanager.app.ui.components.assignedPositionTooltip
import com.bismarck.voleimanager.app.ui.components.RoundedSearchTextField
import com.bismarck.voleimanager.app.ui.components.SubstitutionDialog
import com.bismarck.voleimanager.app.ui.components.setterIconRes
import com.bismarck.voleimanager.app.ui.components.WizardProgress
import com.bismarck.voleimanager.app.ui.tournament.TournamentHome
import com.bismarck.voleimanager.app.data.model.TOURNAMENT_SETUP_STEP_COUNT
import com.bismarck.voleimanager.app.ui.getDisplayGroupName
import com.bismarck.voleimanager.app.ui.theme.teamAccentColorFamily
import com.bismarck.voleimanager.app.ui.viewmodel.MAX_GROUP_NAME_LENGTH
import com.bismarck.voleimanager.app.ui.viewmodel.MAX_PLAYER_NAME_LENGTH
import com.bismarck.voleimanager.app.ui.viewmodel.ManualStreakAdjustmentLog
import com.bismarck.voleimanager.app.ui.viewmodel.ManualSubstitutionLog
import com.bismarck.voleimanager.app.ui.viewmodel.VoleiViewModel
import com.bismarck.voleimanager.app.util.AppDateTime
import com.bismarck.voleimanager.app.util.EloCalculator
import com.bismarck.voleimanager.app.util.containsIgnoreDiacritics
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt



private fun orderedActiveTeamPlayers(
    players: List<Player>,
    assignedSlotIndices: Map<Int, Int>?,
    reverseOrder: Boolean
): List<Player> {
    if (assignedSlotIndices.isNullOrEmpty()) return players
    val ordered = players.sortedWith(
        compareBy<Player>({ assignedSlotIndices[it.id] ?: Int.MAX_VALUE }, { it.name.lowercase() })
    )
    return if (reverseOrder) ordered.asReversed() else ordered
}

// Ordem em que os jogadores de um time aparecem no card. Portrait: o card de cima mostra quem
// jogou menos partidas primeiro e o de baixo quem jogou mais; em landscape vale a ordem original.
private fun displayedTeamOrder(
    players: List<Player>,
    isFirstCard: Boolean,
    usesPositions: Boolean,
    assignedSlotIndices: Map<Int, Int>?,
    isLandscape: Boolean,
    gamesPlayedMap: Map<Int, Int>
): List<Player> = when {
    usesPositions -> orderedActiveTeamPlayers(players, assignedSlotIndices, reverseOrder = isFirstCard && !isLandscape)
    isLandscape -> players
    isFirstCard -> players.sortedBy { gamesPlayedMap[it.id] ?: 0 }
    else -> players.sortedByDescending { gamesPlayedMap[it.id] ?: 0 }
}

@Composable
fun GameScreenContent(
    viewModel: VoleiViewModel,
    selectedGroup: String,
    onSelectedGroupChange: (String) -> Unit,
    isDarkTheme: Boolean,
    showElo: Boolean,
    showToll: Boolean,
    showScore: Boolean,
    isSetupMode: Boolean,
    onSetupModeChange: (Boolean) -> Unit,
    onDeleteRequest: (Player) -> Unit,
    onShowSnackbar: (String, String?, (() -> Unit)?) -> Unit,
    headerDoubleTapTick: Int = 0,
    /** Abre o diálogo de novo jogador (usado no assistente do campeonato). */
    onAddPlayerRequest: () -> Unit = {},
    /** Grupo somente leitura (plano): assinar, escolher grupos ativos, exportar, ver histórico. */
    onPlanSubscribe: () -> Unit = {},
    onPlanChooseGroups: () -> Unit = {},
    onPlanExport: () -> Unit = {},
    onPlanOpenHistory: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    val undoLabel = stringResource(Res.string.undo)
    val sortedPlayersFromRoom by viewModel.sortedPlayersForPresence.collectAsState()
    val remoteSelectedPlayers by viewModel.remoteSelectedPlayers.collectAsState()
    val remoteAllPlayers by viewModel.remoteAllPlayers.collectAsState()
    val currentGroupHistory by viewModel.currentGroupHistory.collectAsState()
    val gamesPlayedMap by viewModel.gamesPlayedTodayMap.collectAsState()
    val remoteGamesPlayedToday by viewModel.remoteGamesPlayedToday.collectAsState()
    val targetDate by viewModel.targetDate.collectAsState()
    val teamA by viewModel.teamA.collectAsState()
    val teamB by viewModel.teamB.collectAsState()
    val waitingList by viewModel.waitingList.collectAsState()
    val presentIdsFromVm by viewModel.presentPlayerIds.collectAsState()
    val hasPrev by viewModel.hasPreviousMatch.collectAsState()
    val canUndoLastMatch by viewModel.canUndoLastMatch.collectAsState()
    val config by viewModel.currentGroupConfig.collectAsState()
    val isSpectator by viewModel.isSpectatorOfCurrentGroup.collectAsState()
    val isAuxiliarRemote by viewModel.isAuxiliarOfCurrentGroup.collectAsState()
    // Espectador não tem roster real no Room (nunca cria jogadores localmente para um grupo de
    // outra pessoa), então a lista "selecionada no momento" vem espelhada do organizador via
    // LiveGameState.presentPlayers, em vez do roster completo local (ver `spectator-player-list-visible`).
    // Auxiliar também não tem roster real no Room, mas tem permissão de edição total: usa o
    // elenco completo espelhado (LiveGameState.allPlayers) e a presença remota calculada a partir
    // de LiveGameState.presentPlayers (ver `aux-full-roster-sync`).
    val sortedPlayers = when {
        isSpectator -> remoteSelectedPlayers
        isAuxiliarRemote -> remoteAllPlayers
        else -> sortedPlayersFromRoom
    }
    val presentIds = when {
        isSpectator -> remoteSelectedPlayers.map { it.id }.toSet()
        isAuxiliarRemote -> remoteSelectedPlayers.map { it.id }.toSet()
        else -> presentIdsFromVm
    }
    // "Jogos hoje" (badge/ordenação da fila): Auxiliar/Espectador não têm registros locais de Elo
    // para o grupo remoto, então usam o mapa espelhado pelo organizador em vez do derivado do
    // Room local (ver `sync-missing-player-fields`).
    val effectiveGamesPlayedMap = if (isSpectator || isAuxiliarRemote) remoteGamesPlayedToday else gamesPlayedMap
    val assignedPositions by viewModel.assignedPositions.collectAsState()
    val assignedSlotIndices by viewModel.assignedSlotIndices.collectAsState()
    val streak by viewModel.currentStreak.collectAsState()
    val owner by viewModel.streakOwner.collectAsState()
    val winners by viewModel.lastWinners.collectAsState()
    val rebalancedPlayerIds by viewModel.rebalancedPlayerIds.collectAsState()
    val autoSelectedLoserPlayerIds by viewModel.autoSelectedLoserPlayerIds.collectAsState()
    val guaranteedNextMatchPlayerIds by viewModel.guaranteedNextMatchPlayerIds.collectAsState()
    val restNextMatchPlayerIds by viewModel.restNextMatchPlayerIds.collectAsState()
    val manualStreakAdjustments by viewModel.manualStreakAdjustments.collectAsState()
    val manualSubstitutions by viewModel.manualSubstitutions.collectAsState()
    val teamAAccentColor by viewModel.effectiveTeamAColor.collectAsState()
    val teamBAccentColor by viewModel.effectiveTeamBColor.collectAsState()
    val teamAColorFamily = teamAccentColorFamily(teamAAccentColor, isDarkTheme)
    val teamBColorFamily = teamAccentColorFamily(teamBAccentColor, isDarkTheme)

    var showCancel by remember { mutableStateOf(false) }
    var subOut by remember { mutableStateOf<Player?>(null) }
    var editP by remember { mutableStateOf<Player?>(null) }
    var confirmWinTeam by remember { mutableStateOf<String?>(null) }
    var playerSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var playerSearchQuery by rememberSaveable { mutableStateOf("") }
    PlatformBackHandler(enabled = playerSearchExpanded) {
        playerSearchQuery = ""
        playerSearchExpanded = false
        focusManager.clearFocus(force = true)
    }
    val visiblePlayers = remember(sortedPlayers, playerSearchQuery) {
        if (playerSearchQuery.isBlank()) {
            sortedPlayers
        } else {
            val query = playerSearchQuery.trim()
            sortedPlayers.filter { it.name.containsIgnoreDiacritics(query) }
        }
    }
    val historyPlayerIds = remember(currentGroupHistory) {
        currentGroupHistory.asSequence()
            .flatMap { match ->
                sequenceOf(match.teamAIds, match.teamBIds).flatMap { rawIds ->
                    rawIds.split(",").asSequence().mapNotNull { idText -> idText.trim().toIntOrNull() }
                }
            }
            .toSet()
    }
    val historyPlayerNames = remember(currentGroupHistory) {
        fun canonicalName(name: String): String {
            return name.trim().lowercase()
        }
        currentGroupHistory.asSequence()
            .flatMap { match ->
                sequenceOf(match.teamA, match.teamB).flatMap { rawNames ->
                    rawNames.split(",").asSequence()
                        .map { canonicalName(it) }
                        .filter { it.isNotEmpty() }
                }
            }
            .toSet()
    }

    if (showCancel) AlertDialog(
        onDismissRequest = { showCancel = false },
        title = { Text(stringResource(Res.string.cancel_match)) },
        text = { Text(stringResource(Res.string.progress_lost)) },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                onClick = {
                    viewModel.cancelGame()
                    showCancel = false
                }) { Text(stringResource(Res.string.yes)) }
        },
        dismissButton = {
            TextButton(onClick = { showCancel = false }) {
                Text(
                    stringResource(Res.string.no),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        })

    subOut?.let { p ->
        val teamsSwappedForSub by viewModel.teamsSwapped.collectAsState()
        val isLandscapeForSub = rememberIsLandscape()
        val usesPositionsForSub = config.type.usesPositions
        val displayedTeamA = displayedTeamOrder(
            teamA, teamsSwappedForSub, usesPositionsForSub, assignedSlotIndices, isLandscapeForSub, gamesPlayedMap
        )
        val displayedTeamB = displayedTeamOrder(
            teamB, !teamsSwappedForSub, usesPositionsForSub, assignedSlotIndices, isLandscapeForSub, gamesPlayedMap
        )
        SubstitutionDialog(
            p,
            waitingList,
            displayedTeamA,
            displayedTeamB,
            config.type.usesPositions,
            config.teamSize,
            assignedPositions,
            assignedSlotIndices,
            { subOut = null },
            onConfirm = { replacement ->
                viewModel.substitutePlayer(p, replacement)
                subOut = null
                val message = AppStrings.get(Res.string.substitution_snackbar, p.name, replacement.name)
                onShowSnackbar(
                    message,
                    undoLabel
                ) {
                    viewModel.substitutePlayer(replacement, p)
                }
            },
            moveToOtherTeamLabel = if (viewModel.canMovePlayerToOtherTeam(p)) {
                stringResource(if (teamA.any { it.id == p.id }) Res.string.team_b else Res.string.team_a)
            } else null,
            onMoveToOtherTeam = if (viewModel.canMovePlayerToOtherTeam(p)) {
                {
                    viewModel.movePlayerToOtherTeam(p)
                    subOut = null
                }
            } else null
        )
    }
    editP?.let { p ->
        EditPlayerDialog(
            player = p,
            usesPositions = config.type.usesPositions,
            onDismiss = { editP = null },
            onConfirm = { name, prio, preferred, secondary ->
                viewModel.editPlayer(p, name, prio, preferred, secondary)
                editP = null
            })
    }

    confirmWinTeam?.let { team ->
        val selectedTeamNames = if (team == "B") {
            teamB.joinToString(", ") { it.name }
        } else {
            teamA.joinToString(", ") { it.name }
        }.ifBlank { "-" }
        AlertDialog(
            onDismissRequest = { confirmWinTeam = null },
            title = {
                // Melhor de 3/5: o botão fecha o set em andamento (a partida só termina no último).
                if (config.usesSets) {
                    val setNumber = viewModel.currentSetScores.collectAsState().value.size + 1
                    Text(stringResource(Res.string.close_set_for_team, setNumber, stringResource(if (team == "B") Res.string.team_b else Res.string.team_a)))
                } else {
                    Text(stringResource(Res.string.victorious_team, team))
                }
            },
            text = {
                Text(
                    text = "$selectedTeamNames.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.closeSetOrFinish(team)
                        confirmWinTeam = null
                    }
                ) { Text(stringResource(Res.string.confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmWinTeam = null }) {
                    Text(
                        stringResource(Res.string.cancel),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }

    val presentPlayers =
        remember(sortedPlayers, presentIds) { sortedPlayers.filter { presentIds.contains(it.id) } }
    val recentStreakAdjustments = remember(manualStreakAdjustments, selectedGroup) {
        manualStreakAdjustments
            .filter { it.groupName == selectedGroup }
            .takeLast(6)
            .asReversed()
    }
    val recentSubstitutions = remember(manualSubstitutions, selectedGroup) {
        manualSubstitutions
            .filter { it.groupName == selectedGroup }
            .takeLast(6)
            .asReversed()
    }
    val onboardingStep = config.onboardingStep
    val minimumPlayersNeeded = config.teamSize * 2
    val isOnboardingComplete = onboardingStep >= ONBOARDING_STEP_COMPLETE
    var onboardingGroupName by rememberSaveable {
        mutableStateOf(config.groupName)
    }
    var onboardingGroupNameSource by rememberSaveable { mutableStateOf<String?>(null) }
    var onboardingBalanceMode by rememberSaveable(selectedGroup) {
        mutableStateOf(config.balancingMode)
    }
    var onboardingGroupType by rememberSaveable(selectedGroup) {
        mutableStateOf(config.type)
    }
    var wentThroughBalanceMode by rememberSaveable(selectedGroup) {
        mutableStateOf(false)
    }
    var onboardingMatchFormat by rememberSaveable(selectedGroup) { mutableStateOf(config.format.name) }
    var onboardingTeamSizeSelection: Int? by rememberSaveable(selectedGroup) {
        mutableStateOf(
            if (onboardingStep == ONBOARDING_STEP_TEAM_SIZE) null else config.type.coerceTeamSize(config.teamSize)
        )
    }
    LaunchedEffect(onboardingStep, config.groupName) {
        if (onboardingStep == ONBOARDING_STEP_GROUP_NAME && onboardingGroupNameSource != config.groupName) {
            onboardingGroupName = config.groupName
            onboardingGroupNameSource = config.groupName
        }
    }
    LaunchedEffect(isSpectator) {
        if (isSpectator) {
            showCancel = false
            subOut = null
            editP = null
            confirmWinTeam = null
            playerSearchQuery = ""
            playerSearchExpanded = false
            focusManager.clearFocus(force = true)
            if (isSetupMode) onSetupModeChange(false)
        }
    }

    // Campeonatos: depois do onboarding do grupo, a tela "Jogo" vira o assistente de montagem /
    // painel do campeonato (o cabeçalho continua o mesmo do app).
    // Grupo acima do plano grátis depois do fim da assinatura: somente leitura (nada é apagado).
    if (config.lockedByPlan && config.remoteRole == null) {
        com.bismarck.voleimanager.app.ui.components.LockedGroupCard(
            onSubscribe = onPlanSubscribe,
            onChooseGroups = onPlanChooseGroups,
            onExport = onPlanExport,
            onOpenHistory = onPlanOpenHistory
        )
        return
    }
    if (config.type.isTournament && isOnboardingComplete) {
        TournamentHome(viewModel, isDarkTheme, showElo, onAddPlayerRequest, headerDoubleTapTick)
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = isSetupMode && !isSpectator,
            transitionSpec = {
                fadeIn(animationSpec = tween(500)) togetherWith fadeOut(
                    animationSpec = tween(500)
                )
            },
            label = "SetupModeAnim"
        ) { inSetup ->
            if (inSetup) {
                ManualSetupScreen(
                    players = presentPlayers,
                    showElo = showElo,
                    groupType = config.type,
                    setterSystem = config.setterSystem,
                    allowShortTeam = config.allowsShortTeam,
                    teamAColorFamily = teamAColorFamily,
                    teamBColorFamily = teamBColorFamily,
                    onConfirm = { tA, tB, b, teamSize ->
                        viewModel.updateConfig(
                            teamSize,
                            config.victoryLimit,
                            config.priorityEnabled,
                            config.scoreEnabled
                        )
                        viewModel.startManualGame(tA, tB, b)
                        onSetupModeChange(false)
                    },
                    onCancel = { onSetupModeChange(false) }
                )
            } else {
                AnimatedContent(
                    targetState = teamA.isNotEmpty() || teamB.isNotEmpty(),
                    transitionSpec = {
                        fadeIn(animationSpec = tween(350)) togetherWith fadeOut(
                            animationSpec = tween(350)
                        ) using SizeTransform(clip = false) { _, _ -> tween(350) }
                    },
                    label = "GameActiveAnim"
                ) { active ->
                    if (active) {
                        ActiveGameView(
                            viewModel,
                            teamA,
                            teamB,
                            waitingList,
                            recentStreakAdjustments,
                            recentSubstitutions,
                            owner,
                            streak,
                            config.victoryLimit,
                            isDarkTheme,
                            showElo,
                            showToll,
                            showScore,
                            rebalancedPlayerIds,
                            autoSelectedLoserPlayerIds,
                            { showCancel = true },
                            { subOut = it },
                            { confirmWinTeam = it },
                            presentIds,
                            sortedPlayers,
                            headerDoubleTapTick,
                            isSpectator = isSpectator
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            val listState = rememberLazyListState()
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = 80.dp,
                                    top = 0.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (!isOnboardingComplete) {
                                    item {
                                        GroupOnboardingProgress(
                                            step = onboardingStep,
                                            groupType = if (onboardingStep <= ONBOARDING_STEP_GROUP_TYPE) onboardingGroupType else config.type
                                        )
                                    }
                                }
                                when (onboardingStep) {
                                    ONBOARDING_STEP_GROUP_NAME -> {
                                        item {
                                            GroupOnboardingNameCard(
                                                groupName = onboardingGroupName,
                                                onGroupNameChange = { newValue ->
                                                    if (newValue.length <= MAX_GROUP_NAME_LENGTH) onboardingGroupName = newValue
                                                },
                                                onContinue = {
                                                    val normalizedName = onboardingGroupName.trim()
                                                        .replace(Regex("\\s+"), " ")
                                                        .take(MAX_GROUP_NAME_LENGTH)
                                                    if (normalizedName.isNotBlank()) {
                                                        onboardingGroupName = normalizedName
                                                        onSelectedGroupChange(normalizedName)
                                                        viewModel.continueCurrentGroupOnboardingWithGroupName(normalizedName)
                                                    }
                                                }
                                            )
                                        }
                                    }

                                    ONBOARDING_STEP_GROUP_TYPE -> {
                                        item {
                                            GroupOnboardingGroupTypeCard(
                                                selectedType = onboardingGroupType,
                                                onTypeSelected = { onboardingGroupType = it },
                                                onBack = { viewModel.returnCurrentGroupOnboardingToGroupNameStep() },
                                                onContinue = {
                                                    viewModel.continueCurrentGroupOnboardingWithGroupType(onboardingGroupType.name)
                                                }
                                            )
                                        }
                                    }

                                    ONBOARDING_STEP_BALANCING_MODE -> {
                                        item {
                                            GroupOnboardingBalanceModeCard(
                                                selectedMode = onboardingBalanceMode,
                                                onModeSelected = { onboardingBalanceMode = it },
                                                onBack = { viewModel.returnCurrentGroupOnboardingToGroupTypeStep() },
                                                onContinue = {
                                                    wentThroughBalanceMode = true
                                                    viewModel.continueCurrentGroupOnboardingWithBalancingMode(onboardingBalanceMode)
                                                }
                                            )
                                        }
                                    }

                                    ONBOARDING_STEP_TEAM_SIZE -> {
                                        item {
                                            GroupOnboardingTeamSizeCard(
                                                selectedTeamSize = onboardingTeamSizeSelection,
                                                onTeamSizeSelected = { onboardingTeamSizeSelection = it },
                                                showBack = wentThroughBalanceMode,
                                                groupType = config.type,
                                                matchFormat = MatchFormat.fromStoredValue(onboardingMatchFormat),
                                                onMatchFormatSelected = { onboardingMatchFormat = it.name },
                                                onBack = { viewModel.returnCurrentGroupOnboardingToBalancingModeStep() },
                                                onContinue = {
                                                    val chosenTeamSize = onboardingTeamSizeSelection
                                                    if (chosenTeamSize != null) {
                                                        viewModel.continueCurrentGroupOnboardingWithTeamSize(chosenTeamSize, onboardingMatchFormat)
                                                    }
                                                }
                                            )
                                        }
                                    }

                                    ONBOARDING_STEP_MIN_PLAYERS -> {
                                        item {
                                            GroupOnboardingMinimumPlayersCard(
                                                minimumPlayers = minimumPlayersNeeded,
                                                currentPlayers = sortedPlayers.size,
                                                groupType = config.type,
                                                onBack = {
                                                    onboardingTeamSizeSelection = config.type.coerceTeamSize(config.teamSize)
                                                    viewModel.returnCurrentGroupOnboardingToTeamSizeStep()
                                                },
                                                onContinue = { viewModel.completeCurrentGroupOnboarding() }
                                            )
                                        }

                                        if (sortedPlayers.isNotEmpty()) {
                                            item {
                                                PlayerListHeader(
                                                    title = stringResource(Res.string.players_word),
                                                    allPlayersSelected = visiblePlayers.isNotEmpty() && visiblePlayers.all { presentIds.contains(it.id) },
                                                    visiblePlayerCount = visiblePlayers.size,
                                                    onToggleAll = { checked -> viewModel.setAllPlayersPresence(visiblePlayers, checked) },
                                                    searchExpanded = playerSearchExpanded,
                                                    searchQuery = playerSearchQuery,
                                                    onSearchExpandedChange = { playerSearchExpanded = it },
                                                    onSearchQueryChange = { playerSearchQuery = it },
                                                    isSpectator = isSpectator
                                                )
                                            }
                                            items(visiblePlayers) { p ->
                                                PlayerCard(
                                                    p,
                                                    presentIds.contains(p.id),
                                                    guaranteedNextMatchPlayerIds.contains(p.id),
                                                    effectiveGamesPlayedMap[p.id],
                                                    targetDate,
                                                    showElo,
                                                    showToll,
                                                    !historyPlayerIds.contains(p.id) && !historyPlayerNames.contains(p.name.trim().lowercase()),
                                                    config.type.usesPositions,
                                                    { viewModel.togglePlayerPresence(p) },
                                                    { viewModel.toggleGuaranteedNextMatchPlayer(p) },
                                                    { onDeleteRequest(p) },
                                                    { editP = p },
                                                    isSpectator = isSpectator,
                                                    isRestingNextMatch = restNextMatchPlayerIds.contains(p.id),
                                                    onToggleRestNextMatch = if (config.type.isTournament) null else ({ viewModel.toggleRestNextMatchPlayer(p) }))
                                            }
                                            if (visiblePlayers.isEmpty()) {
                                                item {
                                                    Text(
                                                        text = stringResource(Res.string.no_players),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(24.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    else -> {
                                        val dynamicFullTeamsInWaitingQueue = if (config.teamSize <= 0) {
                                            0
                                        } else {
                                            val winnerIds = winners.map { it.id }.toSet()
                                            val waitingIds = waitingList.map { it.id }.toSet()
                                            val waitingWithoutWinners =
                                                waitingList.count { !winnerIds.contains(it.id) }
                                            val newlyPresentOutsideWaiting = presentIds.count { id ->
                                                !winnerIds.contains(id) && !waitingIds.contains(id)
                                            }
                                            (waitingWithoutWinners + newlyPresentOutsideWaiting) / config.teamSize
                                        }
                                        item {
                                            EmptyStateCard(
                                                presentIds.size,
                                                selectedGroup,
                                                config.teamSize,
                                                { onSetupModeChange(true) },
                                                {
                                                    if (presentIds.size >= config.minPlayersToStart) viewModel.startNewAutomaticGame(
                                                        sortedPlayers,
                                                        config.teamSize
                                                    )
                                                },
                                                hasPrev,
                                                { viewModel.startNextRound() },
                                                winners,
                                                presentIds,
                                                owner,
                                                streak,
                                                config.victoryLimit,
                                                config.balancingMode,
                                                dynamicFullTeamsInWaitingQueue,
                                                waitingList.size,
                                                isDarkTheme,
                                                onShowSnackbar = onShowSnackbar,
                                                onClearRecent = { viewModel.clearRecentGameData() },
                                                canUndoLastMatch = canUndoLastMatch,
                                                onUndoLastMatch = { viewModel.undoLastMatch() },
                                                isSpectator = isSpectator,
                                                minPlayersToStart = config.minPlayersToStart
                                            )
                                        }

                                        if (sortedPlayers.isEmpty()) {
                                            if (!isSpectator) {
                                                item {
                                                    Text(
                                                        text = stringResource(Res.string.to_start_add_players),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(32.dp)
                                                    )
                                                }
                                            }
                                        } else {
                                            item {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                PlayerListHeader(
                                                    title = stringResource(Res.string.players_word),
                                                    allPlayersSelected = visiblePlayers.isNotEmpty() && visiblePlayers.all { presentIds.contains(it.id) },
                                                    visiblePlayerCount = visiblePlayers.size,
                                                    onToggleAll = { checked -> viewModel.setAllPlayersPresence(visiblePlayers, checked) },
                                                    searchExpanded = playerSearchExpanded,
                                                    searchQuery = playerSearchQuery,
                                                    onSearchExpandedChange = { playerSearchExpanded = it },
                                                    onSearchQueryChange = { playerSearchQuery = it },
                                                    isSpectator = isSpectator
                                                )
                                            }
                                            items(visiblePlayers) { p ->
                                                PlayerCard(
                                                    p,
                                                    presentIds.contains(p.id),
                                                    guaranteedNextMatchPlayerIds.contains(p.id),
                                                    effectiveGamesPlayedMap[p.id],
                                                    targetDate,
                                                    showElo,
                                                    showToll,
                                                    !historyPlayerIds.contains(p.id) && !historyPlayerNames.contains(p.name.trim().lowercase()),
                                                    config.type.usesPositions,
                                                    { viewModel.togglePlayerPresence(p) },
                                                    { viewModel.toggleGuaranteedNextMatchPlayer(p) },
                                                    { onDeleteRequest(p) },
                                                    { editP = p },
                                                    isSpectator = isSpectator,
                                                    isRestingNextMatch = restNextMatchPlayerIds.contains(p.id),
                                                    onToggleRestNextMatch = if (config.type.isTournament) null else ({ viewModel.toggleRestNextMatchPlayer(p) }))
                                            }
                                            if (visiblePlayers.isEmpty()) {
                                                item {
                                                    Text(
                                                        text = stringResource(Res.string.no_players),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(24.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (isOnboardingComplete || onboardingStep == ONBOARDING_STEP_MIN_PLAYERS) {

                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .width(IntrinsicSize.Max)
                                        .padding(start = 22.dp, end = 22.dp, bottom = 8.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shadowElevation = 2.dp
                                ) {
                                    val selCount = presentIds.size
                                    // Espectador só vê os NOMES dos selecionados (remoteSelectedPlayers),
                                    // mas o total de "cadastrados" no cabeçalho deve refletir o elenco
                                    // completo do grupo (remoteAllPlayers, já espelhado independente do
                                    // papel), não a mesma lista de selecionados usada para renderizar os
                                    // cards — senão os dois números do cabeçalho ficam iguais.
                                    val totalCount = if (isSpectator) remoteAllPlayers.size else sortedPlayers.size
                                    if (totalCount == 0) {
                                        Text(
                                            text = stringResource(Res.string.no_entries),
                                            modifier = Modifier.padding(16.dp),
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    } else {
                                        val iconSize = with(LocalDensity.current) {
                                            MaterialTheme.typography.titleLarge.fontSize.toDp()
                                        }
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(iconSize),
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = selCount.toString(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Spacer(Modifier.width(16.dp))
                                            Icon(
                                                Icons.Default.Groups,
                                                contentDescription = null,
                                                modifier = Modifier.size(iconSize),
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = totalCount.toString(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ActiveGameView(
    viewModel: VoleiViewModel,
    teamA: List<Player>,
    teamB: List<Player>,
    waitingList: List<Player>,
    streakAdjustments: List<ManualStreakAdjustmentLog>,
    substitutionAdjustments: List<ManualSubstitutionLog>,
    streakOwner: String?,
    currentStreak: Int,
    victoryLimit: Int,
    isDarkTheme: Boolean,
    showElo: Boolean,
    showToll: Boolean,
    showScore: Boolean,
    rebalancedPlayerIds: Set<Int>,
    autoSelectedLoserPlayerIds: Set<Int>,
    onCancelRequest: () -> Unit,
    onSubRequest: (Player) -> Unit,
    onWinRequest: (String) -> Unit,
    presentPlayerIds: Set<Int>,
    allPlayers: List<Player>,
    headerDoubleTapTick: Int = 0,
    isSpectator: Boolean = false
) {
    val locale = currentLanguage()
    val assignedPositions by viewModel.assignedPositions.collectAsState()
    val assignedSlotIndices by viewModel.assignedSlotIndices.collectAsState()
    val compositionIncomplete by viewModel.compositionIncomplete.collectAsState()
    val groupConfig by viewModel.currentGroupConfig.collectAsState()
    val currentSetScores by viewModel.currentSetScores.collectAsState()
    val setWinLabel = if (groupConfig.usesSets) stringResource(Res.string.tournament_won_set).uppercase() else null
    val usesPositions = groupConfig.type.usesPositions
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val undoLabel = stringResource(Res.string.undo)
    val waitingSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showWaitingListSheet by remember { mutableStateOf(false) }
    var waitingPreviewDragProgress by remember { mutableFloatStateOf(0f) }
    val teamAStreak = if (streakOwner == "A") currentStreak else 0
    val teamBStreak = if (streakOwner == "B") currentStreak else 0

    // Closing crossfade: only computed once the sheet has settled into Expanded.
    // During opening, the phantom overlay handles the visual fade-in instead.
    val sheetFadeProgress = if (showWaitingListSheet) {
        val sheetSettled = waitingSheetState.currentValue == SheetValue.Expanded
        if (!sheetSettled) {
            0f
        } else {
            val screenHeightPx = LocalWindowInfo.current.containerSize.height.toFloat().coerceAtLeast(1f)
            val offset = try {
                waitingSheetState.requireOffset()
            } catch (_: Exception) {
                0f
            }
            val sheetTopFraction = (offset / screenHeightPx).coerceIn(0f, 1f)
            val fadeStart = 0.80f
            if (sheetTopFraction >= fadeStart) {
                ((sheetTopFraction - fadeStart) / (1f - fadeStart)).coerceIn(0f, 1f)
            } else {
                0f
            }
        }
    } else {
        0f
    }

    // Preview: hidden during opening (0), crossfades in during closing
    val waitingPreviewAlpha = if (showWaitingListSheet) {
        sheetFadeProgress
    } else {
        1f - waitingPreviewDragProgress.coerceIn(0f, 1f)
    }

    // Sheet: fully opaque during opening, crossfades out during closing
    val sheetContentAlpha = 1f - sheetFadeProgress

    fun openWaitingSheet() {
        waitingPreviewDragProgress = 0f
        showWaitingListSheet = true
    }

    fun closeWaitingSheet() {
        showWaitingListSheet = false
        waitingPreviewDragProgress = 0f
    }

    val scoreA by viewModel.scoreA.collectAsState()
    val scoreB by viewModel.scoreB.collectAsState()
    val gamesPlayedMapLocal by viewModel.gamesPlayedStrictTodayMap.collectAsState()
    val remoteGamesPlayedToday by viewModel.remoteGamesPlayedToday.collectAsState()
    val isAuxiliarRemote by viewModel.isAuxiliarOfCurrentGroup.collectAsState()
    // Auxiliar/Espectador não têm registros locais de Elo para o grupo remoto: usam o mapa
    // espelhado pelo organizador em vez do derivado do Room local (ver `sync-missing-player-fields`).
    val gamesPlayedMap = if (isSpectator || isAuxiliarRemote) remoteGamesPlayedToday else gamesPlayedMapLocal
    val lastScoringTeamId by viewModel.lastScoringTeam.collectAsState()
    val rotationRequiredForTeamId by viewModel.rotationRequiredForTeam.collectAsState()
    val restingMap by viewModel.restingPlayers.collectAsState()
    val targetDate = remember(locale) {
        AppDateTime.todayIsoDate()
    }
    var streakDialogTeam by remember { mutableStateOf<String?>(null) }
    var streakDraftValue by remember { mutableIntStateOf(0) }
    val maxEditableStreak = (victoryLimit - 1).coerceAtLeast(0)

    // Big scoreboard: full-screen, landscape-only, larger scoreboard reachable from the
    // regular game screen without leaving the app or cancelling the match.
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
    PlatformBackHandler(enabled = showBigScoreboard) {
        showBigScoreboard = false
    }
    // If "Usar placar" gets disabled while the big scoreboard is open, close it and
    // return to the regular detailed game screen (the big scoreboard requires scoring).
    LaunchedEffect(showScore) {
        if (!showScore) {
            showBigScoreboard = false
        }
    }

    fun teamName(teamId: String?): String = when (teamId) {
        "A" -> AppStrings.get(Res.string.team_a)
        "B" -> AppStrings.get(Res.string.team_b)
        else -> AppStrings.get(Res.string.winner)
    }

    fun buildStreakAdjustmentMessage(
        oldOwner: String?,
        oldStreak: Int,
        newOwner: String?,
        newStreak: Int
    ): String {
        return when {
            oldOwner != null && newOwner != null && oldOwner != newOwner -> {
                AppStrings.get(
                    Res.string.streak_transferred_snackbar,
                    teamName(oldOwner),
                    teamName(newOwner),
                    oldStreak,
                    newStreak
                )
            }

            newOwner != null && oldOwner == newOwner -> {
                AppStrings.get(
                    Res.string.streak_adjusted_same_team_snackbar,
                    teamName(newOwner),
                    oldStreak,
                    newStreak
                )
            }

            oldOwner == null && newOwner != null -> {
                AppStrings.get(
                    Res.string.streak_started_snackbar,
                    teamName(newOwner),
                    oldStreak,
                    newStreak
                )
            }

            oldOwner != null && newOwner == null -> {
                AppStrings.get(
                    Res.string.streak_cleared_snackbar,
                    teamName(oldOwner),
                    oldStreak,
                    newStreak
                )
            }

            else -> {
                AppStrings.get(
                    Res.string.streak_adjusted_same_team_snackbar,
                    teamName(newOwner),
                    oldStreak,
                    newStreak
                )
            }
        }
    }

    @Composable
    fun buildStreakHistoryLine(log: ManualStreakAdjustmentLog): String {
        val timeLabel = AppDateTime.formatTime(log.timestamp)
        val teamLabel = when (log.team) {
            "A" -> stringResource(Res.string.team_a)
            "B" -> stringResource(Res.string.team_b)
            else -> stringResource(Res.string.winner)
        }
        val ownerLabel: String = when {
            log.oldOwner != null && log.newOwner != null && log.oldOwner != log.newOwner -> {
                val fromLabel = when (log.oldOwner) {
                    "A" -> stringResource(Res.string.team_a)
                    "B" -> stringResource(Res.string.team_b)
                    else -> stringResource(Res.string.winner)
                }
                val toLabel = when (log.newOwner) {
                    "A" -> stringResource(Res.string.team_a)
                    "B" -> stringResource(Res.string.team_b)
                    else -> stringResource(Res.string.winner)
                }
                stringResource(Res.string.streak_history_transferred, fromLabel, toLabel)
            }

            log.newOwner != null && log.oldOwner == log.newOwner -> {
                stringResource(Res.string.streak_history_same_team, teamLabel)
            }

            log.oldOwner == null && log.newOwner != null -> {
                stringResource(Res.string.streak_history_started, teamLabel)
            }

            log.oldOwner != null && log.newOwner == null -> {
                stringResource(Res.string.streak_history_cleared, teamLabel)
            }

            else -> {
                stringResource(Res.string.streak_history_same_team, teamLabel)
            }
        }

        return "$timeLabel • $ownerLabel (${log.oldStreak} → ${log.newStreak})"
    }

    fun substitutionLocationLabel(location: String): String = when (location) {
        "A" -> AppStrings.get(Res.string.team_a)
        "B" -> AppStrings.get(Res.string.team_b)
        "WAIT" -> AppStrings.get(Res.string.waiting_list_label)
        else -> AppStrings.get(Res.string.waiting_list_label)
    }

    fun buildSubstitutionHistoryLine(log: ManualSubstitutionLog): String {
        val timeLabel = AppDateTime.formatTime(log.timestamp)
        val targetTeamLabel = substitutionLocationLabel(log.targetTeam)
        val sourceLabel = substitutionLocationLabel(log.incomingSource)
        val description = when (log.incomingSource) {
            "WAIT" -> AppStrings.get(
                Res.string.substitution_history_from_waiting,
                log.playerInName,
                targetTeamLabel,
                log.playerOutName
            )
            "BENCH" -> AppStrings.get(
                Res.string.substitution_history_from_team_bench,
                log.playerInName,
                targetTeamLabel,
                log.playerOutName
            )
            else -> AppStrings.get(
                Res.string.substitution_history_team_swap,
                log.playerInName,
                targetTeamLabel,
                sourceLabel,
                log.playerOutName
            )
        }
        return "$timeLabel • $description"
    }

    data class RecentActivityEntry(
        val timestamp: Long,
        val streakLog: ManualStreakAdjustmentLog? = null,
        val substitutionLog: ManualSubstitutionLog? = null
    )

    val recentActivityEntries = remember(streakAdjustments, substitutionAdjustments) {
        (
            streakAdjustments.map { RecentActivityEntry(timestamp = it.timestamp, streakLog = it) } +
                substitutionAdjustments.map {
                    RecentActivityEntry(timestamp = it.timestamp, substitutionLog = it)
                }
            )
            .sortedByDescending { it.timestamp }
            .take(6)
    }

    @Composable
    fun RecentActivityCard(modifier: Modifier = Modifier) {
        if (recentActivityEntries.isEmpty()) return

        Card(
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(Res.string.recent_activity_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                recentActivityEntries.forEachIndexed { index, entry ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (entry.streakLog != null) {
                                Icons.Default.LocalFireDepartment
                            } else {
                                Icons.Default.Groups
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(with(LocalDensity.current) { MaterialTheme.typography.bodyLarge.fontSize.toDp() })
                        )
                        Text(
                            text = entry.streakLog?.let { buildStreakHistoryLine(it) }
                                ?: entry.substitutionLog?.let { buildSubstitutionHistoryLine(it) }
                                ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    fun openStreakDialog(teamId: String) {
        if (isSpectator) return
        streakDialogTeam = teamId
    }

    fun requestWinConfirmation(teamId: String) {
        if (isSpectator) return
        val selectedScore = if (teamId == "A") scoreA else scoreB
        val otherScore = if (teamId == "A") scoreB else scoreA
        val bothScoresAreZero = scoreA == 0 && scoreB == 0
        val isSelectedTeamLeading = selectedScore > otherScore

        if (bothScoresAreZero || isSelectedTeamLeading) {
            onWinRequest(teamId)
            return
        }

        scope.launch {
            snackbarHostState.showSnackbar(
                message = AppStrings.get(Res.string.winner_score_validation_snackbar),
                duration = SnackbarDuration.Short
            )
        }
    }

    LaunchedEffect(streakDialogTeam, streakOwner, currentStreak, maxEditableStreak) {
        val selectedTeam = streakDialogTeam ?: return@LaunchedEffect
        streakDraftValue = if (streakOwner == selectedTeam) currentStreak else 0
        streakDraftValue = streakDraftValue.coerceIn(0, maxEditableStreak)
    }

    streakDialogTeam?.let { teamId ->
        val teamName = if (teamId == "A") stringResource(Res.string.team_a) else stringResource(Res.string.team_b)
        AlertDialog(
            onDismissRequest = { streakDialogTeam = null },
            title = { Text(stringResource(Res.string.edit_streak_title, teamName)) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(Res.string.edit_streak_description),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            RepeatingScoreButton(
                                onClick = {
                                    streakDraftValue = (streakDraftValue - 1).coerceAtLeast(0)
                                },
                                canRepeat = { streakDraftValue > 0 },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Default.Remove,
                                    contentDescription = stringResource(Res.string.decrease_score),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        Text(
                            text = streakDraftValue.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp)
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            RepeatingScoreButton(
                                onClick = {
                                    streakDraftValue = (streakDraftValue + 1).coerceAtMost(maxEditableStreak)
                                },
                                canRepeat = { streakDraftValue < maxEditableStreak },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = stringResource(Res.string.increase_score),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val applied = viewModel.setStreakForTeam(
                            team = teamId,
                            streakValue = streakDraftValue.coerceIn(0, maxEditableStreak)
                        )
                        streakDialogTeam = null
                        if (applied != null) {
                            scope.launch {
                                val message = buildStreakAdjustmentMessage(
                                    oldOwner = applied.oldOwner,
                                    oldStreak = applied.oldStreak,
                                    newOwner = applied.newOwner,
                                    newStreak = applied.newStreak
                                )
                                val result = snackbarHostState.showSnackbar(
                                    message = message,
                                    actionLabel = undoLabel,
                                    withDismissAction = true,
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    val undone = viewModel.undoLastManualStreakAdjustment()
                                    if (!undone) {
                                        snackbarHostState.showSnackbar(
                                            message = AppStrings.get(Res.string.streak_undo_unavailable),
                                            duration = SnackbarDuration.Short
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { Text(stringResource(Res.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { streakDialogTeam = null }) {
                    Text(
                        stringResource(Res.string.cancel),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }

    val teamAColor by viewModel.effectiveTeamAColor.collectAsState()
    val teamBColor by viewModel.effectiveTeamBColor.collectAsState()
    val teamAFamily = teamAccentColorFamily(teamAColor, isDarkTheme)
    val teamBFamily = teamAccentColorFamily(teamBColor, isDarkTheme)

    val cardColorA = teamAFamily.colorContainer
    val btnColorA = teamAFamily.color
    val btnTextColorA = teamAFamily.onColor

    val cardColorB = teamBFamily.colorContainer
    val btnColorB = teamBFamily.color
    val btnTextColorB = teamBFamily.onColor

    // O nÃºmero do placar em si Ã© sempre 100% branco (tema escuro) ou 100% preto (tema claro),
    // independentemente da cor escolhida para os cards/botÃµes â€” garante legibilidade mÃ¡xima
    // de longe, jÃ¡ que os tons de destaque (vermelho/verde/roxo/azul) tÃªm contrastes variados
    // entre si e com o fundo do card.
    val scoreTextColor = if (isDarkTheme) Color.White else Color.Black

    val defaultStreakColor = Color(0xFFFF6F00)
    val yellowStreakColor = Color(0xFFFFD600)
    val streakColorA = if (isDarkTheme) yellowStreakColor else defaultStreakColor
    val streakColorB = if (isDarkTheme) yellowStreakColor else defaultStreakColor

    val teamsSwapped by viewModel.teamsSwapped.collectAsState()

    // Display-order slots: first = top/left, second = bottom/right
    val firstTeamId = if (teamsSwapped) "B" else "A"
    val secondTeamId = if (teamsSwapped) "A" else "B"
    val firstName =
        if (teamsSwapped) stringResource(Res.string.team_b) else stringResource(Res.string.team_a)
    val firstPlayers = if (teamsSwapped) teamB else teamA
    val firstCardColor = if (teamsSwapped) cardColorB else cardColorA
    val firstBtnColor = if (teamsSwapped) btnColorB else btnColorA
    val firstBtnTextColor = if (teamsSwapped) btnTextColorB else btnTextColorA
    val firstStreakColor = if (teamsSwapped) streakColorB else streakColorA
    val firstStreak = if (teamsSwapped) teamBStreak else teamAStreak
    val firstScore = if (teamsSwapped) scoreB else scoreA
    val firstOnIncrement: () -> Unit = if (isSpectator) {
        { }
    } else if (teamsSwapped) {
        { viewModel.incrementScoreB() }
    } else {
        { viewModel.incrementScoreA() }
    }
    val firstOnDecrement: () -> Unit = if (isSpectator) {
        { }
    } else if (teamsSwapped) {
        { viewModel.decrementScoreB() }
    } else {
        { viewModel.decrementScoreA() }
    }
    val firstWinId = firstTeamId
    val firstStreakTeamId = firstTeamId

    val secondName =
        if (teamsSwapped) stringResource(Res.string.team_a) else stringResource(Res.string.team_b)
    val secondPlayers = if (teamsSwapped) teamA else teamB
    val secondCardColor = if (teamsSwapped) cardColorA else cardColorB
    val secondBtnColor = if (teamsSwapped) btnColorA else btnColorB
    val secondBtnTextColor = if (teamsSwapped) btnTextColorA else btnTextColorB
    val secondStreakColor = if (teamsSwapped) streakColorA else streakColorB
    val secondStreak = if (teamsSwapped) teamAStreak else teamBStreak
    val secondStreakTeamId = secondTeamId
    val secondScore = if (teamsSwapped) scoreA else scoreB
    val secondOnIncrement: () -> Unit = if (isSpectator) {
        { }
    } else if (teamsSwapped) {
        { viewModel.incrementScoreA() }
    } else {
        { viewModel.incrementScoreB() }
    }
    val secondOnDecrement: () -> Unit = if (isSpectator) {
        { }
    } else if (teamsSwapped) {
        { viewModel.decrementScoreA() }
    } else {
        { viewModel.decrementScoreB() }
    }
    val secondWinId = secondTeamId
    // These "last point"/"rotation" indicators only make sense when the scoreboard itself
    // is enabled; hide them entirely when "Usar placar" is off.
    val servingTeamId by viewModel.servingTeam.collectAsState()
    val canSelectServing = showScore && !isSpectator && scoreA == 0 && scoreB == 0
    val firstOnSelectServing: (() -> Unit)? = if (canSelectServing) { { viewModel.setServingTeam(firstTeamId) } } else null
    val secondOnSelectServing: (() -> Unit)? = if (canSelectServing) { { viewModel.setServingTeam(secondTeamId) } } else null
    val effectiveLastTeamId = lastScoringTeamId ?: servingTeamId
    val firstShowRotationIndicator = showScore && rotationRequiredForTeamId == firstTeamId
    val firstShowLatestPointBorder = showScore && !firstShowRotationIndicator && effectiveLastTeamId == firstTeamId
    val firstScoreTooltip = when {
        firstShowRotationIndicator -> stringResource(Res.string.score_rotation_tooltip, firstName)
        firstShowLatestPointBorder && lastScoringTeamId == null -> stringResource(Res.string.score_serving_tooltip, firstName)
        firstShowLatestPointBorder -> stringResource(Res.string.score_latest_point_tooltip, firstName)
        canSelectServing && servingTeamId == null -> stringResource(Res.string.score_select_serving_hint)
        else -> null
    }

    val secondShowRotationIndicator = showScore && rotationRequiredForTeamId == secondTeamId
    val secondShowLatestPointBorder = showScore && !secondShowRotationIndicator && effectiveLastTeamId == secondTeamId
    val secondScoreTooltip = when {
        secondShowRotationIndicator -> stringResource(Res.string.score_rotation_tooltip, secondName)
        secondShowLatestPointBorder && lastScoringTeamId == null -> stringResource(Res.string.score_serving_tooltip, secondName)
        secondShowLatestPointBorder -> stringResource(Res.string.score_latest_point_tooltip, secondName)
        canSelectServing && servingTeamId == null -> stringResource(Res.string.score_select_serving_hint)
        else -> null
    }
    val useCompactTeamCards = !showScore && firstPlayers.size <= 2 && secondPlayers.size <= 2

    val isLandscape = rememberIsLandscape()
    val (setsWonA, setsWonB) = com.bismarck.voleimanager.app.util.TournamentEngine.setsWon(currentSetScores)
    val orderedFirstPlayers = remember(firstPlayers, assignedSlotIndices, isLandscape, usesPositions, gamesPlayedMap) {
        displayedTeamOrder(firstPlayers, true, usesPositions, assignedSlotIndices, isLandscape, gamesPlayedMap)
    }
    val orderedSecondPlayers = remember(secondPlayers, assignedSlotIndices, isLandscape, usesPositions, gamesPlayedMap) {
        displayedTeamOrder(secondPlayers, false, usesPositions, assignedSlotIndices, isLandscape, gamesPlayedMap)
    }

    val navBarColor = MaterialTheme.colorScheme.surfaceContainerLow

    LaunchedEffect(isLandscape) {
        if (isLandscape) showWaitingListSheet = false
    }

    // Portrait: centers the "VS" button roughly at the vertical center of the screen when the
    // screen is entered or rotated back to portrait. Landscape: keeps the players/cards column
    // scrolled to the top so the TeamControlPanel stays in view. No more time-based auto-scroll.
    val portraitScrollState = rememberScrollState()
    val landscapeScrollState = rememberScrollState()
    var portraitViewportHeightPx by remember { mutableFloatStateOf(0f) }
    var portraitViewportTopInRootPx by remember { mutableFloatStateOf(0f) }
    var vsContentPositionPx by remember { mutableFloatStateOf(-1f) }
    var vsHeightPx by remember { mutableFloatStateOf(0f) }

    val portraitVsTargetScrollPx by remember {
        derivedStateOf {
            if (portraitViewportHeightPx <= 0f || vsContentPositionPx < 0f) {
                null
            } else {
                val maxValue = portraitScrollState.maxValue.toFloat().coerceAtLeast(0f)
                (vsContentPositionPx + vsHeightPx / 2f - portraitViewportHeightPx / 2f)
                    .coerceIn(0f, maxValue)
            }
        }
    }

    // Recenter/scroll-to-top on entering the screen and whenever the orientation flips.
    LaunchedEffect(isLandscape) {
        if (isLandscape) {
            landscapeScrollState.scrollTo(0)
        } else {
            val target = snapshotFlow { portraitVsTargetScrollPx }.filterNotNull().first()
            portraitScrollState.scrollTo(target.roundToInt())
        }
    }

    // Double-tap on the app header: quick recenter (portrait), with a small
    // overshoot-and-settle bounce, or a clean slide-to-top (landscape), no bounce.
    val headerTapPortraitAnimationSpec = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val headerTapLandscapeAnimationSpec = tween<Float>(durationMillis = 350, easing = FastOutSlowInEasing)
    // Fechou um set: no retrato, volta ao topo para mostrar a faixa de sets atualizada.
    var lastSetCount by remember { mutableIntStateOf(currentSetScores.size) }
    LaunchedEffect(currentSetScores.size) {
        if (currentSetScores.size > lastSetCount && !isLandscape) {
            portraitScrollState.animateScrollTo(0, animationSpec = headerTapLandscapeAnimationSpec)
        }
        lastSetCount = currentSetScores.size
    }

    LaunchedEffect(headerDoubleTapTick) {
        if (headerDoubleTapTick <= 0) return@LaunchedEffect
        if (isLandscape) {
            landscapeScrollState.animateScrollTo(0, animationSpec = headerTapLandscapeAnimationSpec)
        } else {
            val target = portraitVsTargetScrollPx?.roundToInt() ?: return@LaunchedEffect
            portraitScrollState.animateScrollTo(target, animationSpec = headerTapPortraitAnimationSpec)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = showBigScoreboard,
            transitionSpec = {
                fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
            },
            label = "BigScoreboardAnim",
            modifier = Modifier.fillMaxSize()
        ) { big ->
        if (big) {
            BigScoreboardScreen(
                firstName = firstName,
                firstCardColor = firstCardColor,
                firstBtnColor = firstBtnColor,
                firstBtnTextColor = firstBtnTextColor,
                scoreTextColor = scoreTextColor,
                firstStreakColor = firstStreakColor,
                firstStreak = firstStreak,
                firstStreakTeamId = firstStreakTeamId,
                firstScore = firstScore,
                firstShowLatestPointBorder = firstShowLatestPointBorder,
                firstShowRotationIndicator = firstShowRotationIndicator,
                firstScoreTooltip = firstScoreTooltip,
                onFirstIncrement = firstOnIncrement,
                onFirstDecrement = firstOnDecrement,
                onFirstWin = { requestWinConfirmation(firstWinId) },
                secondName = secondName,
                secondCardColor = secondCardColor,
                secondBtnColor = secondBtnColor,
                secondBtnTextColor = secondBtnTextColor,
                secondStreakColor = secondStreakColor,
                secondStreak = secondStreak,
                secondStreakTeamId = secondStreakTeamId,
                secondScore = secondScore,
                secondShowLatestPointBorder = secondShowLatestPointBorder,
                secondShowRotationIndicator = secondShowRotationIndicator,
                secondScoreTooltip = secondScoreTooltip,
                onSecondIncrement = secondOnIncrement,
                onSecondDecrement = secondOnDecrement,
                onSecondWin = { requestWinConfirmation(secondWinId) },
                onStreakLongClick = ::openStreakDialog,
                onSwapTeams = { viewModel.toggleTeamsSwapped() },
                onBack = { showBigScoreboard = false },
                isSpectator = isSpectator,
                winLabel = setWinLabel,
                firstSetsWon = if (groupConfig.usesSets) (if (teamsSwapped) setsWonB else setsWonA) else null,
                secondSetsWon = if (groupConfig.usesSets) (if (teamsSwapped) setsWonA else setsWonB) else null
            )
            return@AnimatedContent
        }
    Box(modifier = Modifier.fillMaxSize()) {
        // Draws a scrim behind the (transparent, edge-to-edge) system navigation bar in portrait
        // so it visually blends with the screen background instead of setting a deprecated
        // Window.navigationBarColor.
        if (!isLandscape) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
                    .background(navBarColor)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            if (isLandscape) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.75f)
                                .fillMaxHeight()
                                .verticalScroll(landscapeScrollState)
                        ) {
                            if (groupConfig.usesSets) {
                                MatchSetsStrip(currentSetScores, scoreA, scoreB, groupConfig.format.setsToWin, stringResource(Res.string.team_a), stringResource(Res.string.team_b), teamAFamily, teamBFamily)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(
                                            if (useCompactTeamCards) Modifier else Modifier.heightIn(
                                                min = 250.dp
                                            )
                                        )
                                ) {
                                    ActiveTeamCard(
                                        firstName,
                                        firstTeamId,
                                        orderedFirstPlayers,
                                        firstCardColor,
                                        firstBtnColor,
                                        firstBtnTextColor,
                                        scoreTextColor,
                                        firstStreakColor,
                                        firstStreak,
                                        firstStreakTeamId,
                                        showElo,
                                        showToll,
                                        targetDate,
                                        gamesPlayedMap,
                                        rebalancedPlayerIds,
                                        autoSelectedLoserPlayerIds,
                                        assignedPositions = assignedPositions,
                                        usesPositions = usesPositions,
                                        positionTeamSize = groupConfig.teamSize,
                                        portraitPlayersFirst = true,
                                        score = firstScore,
                                        showScore = showScore,
                                        showLatestPointBorder = firstShowLatestPointBorder,
                                        showRotationIndicator = firstShowRotationIndicator,

                                        scoreIndicatorTooltip = firstScoreTooltip,
                                        onSelectServing = firstOnSelectServing,
                                        autoShowScoreTooltip = firstOnSelectServing != null && servingTeamId == null,
                                        onIncrementScore = firstOnIncrement,
                                        onDecrementScore = firstOnDecrement,
                                        onStreakLongClick = ::openStreakDialog,
                                        onPlayerClick = onSubRequest,
                                        onWin = { requestWinConfirmation(firstWinId) },
                                        isSpectator = isSpectator,
                                        winLabel = setWinLabel
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))

                                Column(
                                    modifier = Modifier.fillMaxHeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ){
                                    if (showScore) {
                                        // Top spacer nudges the toggle button down so it lines
                                        // up vertically with the streak indicator inside each
                                        // team card's header (inset by the control panel's
                                        // 16.dp top padding).
                                        Spacer(modifier = Modifier.height(16.dp))
                                        BigScoreboardToggleButton(isBack = false) {
                                            showBigScoreboard = true
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))
                                    } else {
                                        // Compensates for the missing scoreboard toggle
                                        // button (48.dp) + spacers (16.dp + 4.dp) above, so the
                                        // VS swap button keeps the same vertical position.
                                        Spacer(modifier = Modifier.height(68.dp))
                                    }

                                    VsSwapButton(
                                        isLandscape = true
                                    ) { viewModel.toggleTeamsSwapped() }
                                }

                                Spacer(modifier = Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(
                                            if (useCompactTeamCards) Modifier else Modifier.heightIn(
                                                min = 250.dp
                                            )
                                        )
                                ) {
                                    ActiveTeamCard(
                                        secondName,
                                        secondTeamId,
                                        orderedSecondPlayers,
                                        secondCardColor,
                                        secondBtnColor,
                                        secondBtnTextColor,
                                        scoreTextColor,
                                        secondStreakColor,
                                        secondStreak,
                                        secondStreakTeamId,
                                        showElo,
                                        showToll,
                                        targetDate,
                                        gamesPlayedMap,
                                        rebalancedPlayerIds,
                                        autoSelectedLoserPlayerIds,
                                        assignedPositions = assignedPositions,
                                        usesPositions = usesPositions,
                                        positionTeamSize = groupConfig.teamSize,
                                        portraitPlayersFirst = false,
                                        score = secondScore,
                                        showScore = showScore,
                                        showLatestPointBorder = secondShowLatestPointBorder,
                                        showRotationIndicator = secondShowRotationIndicator,

                                        scoreIndicatorTooltip = secondScoreTooltip,
                                        onSelectServing = secondOnSelectServing,
                                        onIncrementScore = secondOnIncrement,
                                        onDecrementScore = secondOnDecrement,
                                        onStreakLongClick = ::openStreakDialog,
                                        onPlayerClick = onSubRequest,
                                        onWin = { requestWinConfirmation(secondWinId) },
                                        isSpectator = isSpectator,
                                        winLabel = setWinLabel
                                    )
                                }

                            }
                            if (!isSpectator) {
                                TextButton(
                                    onClick = onCancelRequest,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .align(Alignment.CenterHorizontally)
                                        .padding(top = 4.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp)
                                ) {
                                    Text(
                                        stringResource(Res.string.cancel_match_action),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.titleSmall,
                                        textDecoration = TextDecoration.Underline
                                    )
                                }
                            }
                            RecentActivityCard(modifier = Modifier.padding(top = 8.dp))
                            Spacer(Modifier.height(8.dp))
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(
                            modifier = Modifier
                                .weight(0.25f)
                                .fillMaxHeight()
                        ) {
                            Text(
                                text = stringResource(Res.string.waiting_list, waitingList.size),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            )
                            WaitingListContent(
                                viewModel = viewModel,
                                waitingList = waitingList,
                                presentPlayerIds = presentPlayerIds,
                                allPlayers = allPlayers,
                                showElo = showElo,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalPadding = 4.dp,
                                externalSnackbarHostState = snackbarHostState,
                                isSpectator = isSpectator
                            )
                        }
                    } // end Row
                } // end Box
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .onGloballyPositioned { coordinates ->
                            portraitViewportHeightPx = coordinates.size.height.toFloat()
                            portraitViewportTopInRootPx = coordinates.positionInRoot().y
                        }
                        .verticalScroll(portraitScrollState),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (groupConfig.usesSets) {
                        MatchSetsStrip(currentSetScores, scoreA, scoreB, groupConfig.format.setsToWin, stringResource(Res.string.team_a), stringResource(Res.string.team_b), teamAFamily, teamBFamily)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (useCompactTeamCards) Modifier else Modifier.heightIn(min = 250.dp)
                            )
                    ) {
                        ActiveTeamCard(
                            firstName,
                            firstTeamId,
                            orderedFirstPlayers,
                            firstCardColor,
                            firstBtnColor,
                            firstBtnTextColor,
                            scoreTextColor,
                            firstStreakColor,
                            firstStreak,
                            firstStreakTeamId,
                            showElo,
                            showToll,
                            targetDate,
                            gamesPlayedMap,
                            rebalancedPlayerIds,
                            autoSelectedLoserPlayerIds,
                            assignedPositions = assignedPositions,
                            usesPositions = usesPositions,
                            positionTeamSize = groupConfig.teamSize,
                            portraitPlayersFirst = true,
                            score = firstScore,
                            showScore = showScore,
                            showLatestPointBorder = firstShowLatestPointBorder,
                            showRotationIndicator = firstShowRotationIndicator,
                            scoreIndicatorTooltip = firstScoreTooltip,
                            onSelectServing = firstOnSelectServing,
                            autoShowScoreTooltip = firstOnSelectServing != null && servingTeamId == null,
                            onIncrementScore = firstOnIncrement,
                            onDecrementScore = firstOnDecrement,
                            onStreakLongClick = ::openStreakDialog,
                            onPlayerClick = onSubRequest,
                            onWin = { requestWinConfirmation(firstWinId) },
                            isSpectator = isSpectator,
                            winLabel = setWinLabel
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Leading spacer balances the trailing toggle button's width (48.dp
                        // button + 16.dp end padding, see below) so the VS button stays
                        // centered on the row regardless of whether the toggle is shown.
                        Spacer(modifier = Modifier.width(64.dp))
                        Spacer(modifier = Modifier.weight(1f))
                        VsSwapButton(
                            isLandscape = false,
                            modifier = Modifier
                                .onGloballyPositioned { coordinates ->
                                    val displayedOffsetWithinViewport =
                                        coordinates.positionInRoot().y - portraitViewportTopInRootPx
                                    vsContentPositionPx = displayedOffsetWithinViewport + portraitScrollState.value
                                    vsHeightPx = coordinates.size.height.toFloat()
                                }
                        ) { viewModel.toggleTeamsSwapped() }
                        Spacer(modifier = Modifier.weight(1f))

                        if (showScore) {
                            // End padding nudges the button left so it lines up horizontally
                            // with the streak indicator inside each team card's header (inset
                            // by the control panel's 16.dp side padding).
                            BigScoreboardToggleButton(
                                isBack = false,
                                modifier = Modifier.padding(end = 16.dp)
                            ) {
                                showBigScoreboard = true
                            }
                        } else {
                            Spacer(modifier = Modifier.width(64.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (useCompactTeamCards) Modifier else Modifier.heightIn(min = 250.dp)
                            )
                    ) {
                        ActiveTeamCard(
                            secondName,
                            secondTeamId,
                            orderedSecondPlayers,
                            secondCardColor,
                            secondBtnColor,
                            secondBtnTextColor,
                            scoreTextColor,
                            secondStreakColor,
                            secondStreak,
                            secondStreakTeamId,
                            showElo,
                            showToll,
                            targetDate,
                            gamesPlayedMap,
                            rebalancedPlayerIds,
                            autoSelectedLoserPlayerIds,
                            assignedPositions = assignedPositions,
                            usesPositions = usesPositions,
                            positionTeamSize = groupConfig.teamSize,
                            portraitPlayersFirst = false,
                            score = secondScore,
                            showScore = showScore,
                            showLatestPointBorder = secondShowLatestPointBorder,
                            showRotationIndicator = secondShowRotationIndicator,
                            scoreIndicatorTooltip = secondScoreTooltip,
                            onSelectServing = secondOnSelectServing,
                            onIncrementScore = secondOnIncrement,
                            onDecrementScore = secondOnDecrement,
                            onStreakLongClick = ::openStreakDialog,
                            onPlayerClick = onSubRequest,
                            onWin = { requestWinConfirmation(secondWinId) },
                            isSpectator = isSpectator,
                            winLabel = setWinLabel
                        )
                    }
                    if (!isSpectator) {
                        TextButton(
                            onClick = onCancelRequest,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .defaultMinSize(minHeight = 48.dp)
                                .fillMaxWidth()
                        ) {
                            Text(
                                stringResource(Res.string.cancel_match_action),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.titleSmall,
                                textDecoration = TextDecoration.Underline
                            )
                        }
                    }
                    RecentActivityCard(modifier = Modifier.padding(top = 8.dp))
                    Spacer(Modifier.height(8.dp))
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(waitingPreviewAlpha),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column {
                        WaitingListPreviewHeader(
                            waitingCount = waitingList.size,
                            onOpen = ::openWaitingSheet,
                            onDragProgress = { waitingPreviewDragProgress = it },
                            onDragRelease = { shouldOpen ->
                                if (shouldOpen) {
                                    openWaitingSheet()
                                } else {
                                    waitingPreviewDragProgress = 0f
                                }
                            },
                            interactionEnabled = !showWaitingListSheet,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .heightIn(min = 60.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            if (waitingList.isEmpty()) {
                                item(key = "empty_active") {
                                    Card(
                                        modifier = Modifier
                                            .animateItem()
                                            .fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        onClick = ::openWaitingSheet
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.no_player_waiting),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp)
                                        )
                                    }
                                }
                            } else {
                                itemsIndexed(waitingList) { i, p ->
                                    WaitingPlayerCard(
                                        i + 1,
                                        p,
                                        showElo,
                                        restingMap.containsKey(p.id),
                                        usesPositions = usesPositions,
                                        onClick = ::openWaitingSheet
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Phantom sheet overlay during drag-to-open (portrait only).
        // Fades in and rises from the bottom in sync with the preview fading out.
        if (!isLandscape && !showWaitingListSheet && waitingPreviewDragProgress > 0f) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .alpha(waitingPreviewDragProgress)
                    .offset(y = 48.dp * (1f - waitingPreviewDragProgress)),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BottomSheetDefaults.DragHandle()
                    Text(
                        text = stringResource(Res.string.waiting_list, waitingList.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                    Spacer(Modifier.height(47.dp))
                }
            }
        }
    } // end Box

    // Bottom Sheet for waiting list management (portrait only)
    if (!isLandscape && showWaitingListSheet) {
        WaitingListBottomSheet(
            viewModel = viewModel,
            waitingList = waitingList,
            presentPlayerIds = presentPlayerIds,
            allPlayers = allPlayers,
            showElo = showElo,
            sheetState = waitingSheetState,
            contentAlpha = sheetContentAlpha,
            onDismiss = ::closeWaitingSheet,
            isSpectator = isSpectator
        )
    }
    } // end AnimatedContent(showBigScoreboard) branch

        // Shown for both the regular detailed game screen and the big scoreboard screen,
        // so validation messages (e.g. trying to declare a winner with fewer points) are
        // visible regardless of which one is currently open.
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp)
        )
    } // end outer Box
}

@Composable
private fun PlayerListHeader(
    title: String,
    allPlayersSelected: Boolean,
    visiblePlayerCount: Int,
    onToggleAll: (Boolean) -> Unit,
    searchExpanded: Boolean,
    searchQuery: String,
    onSearchExpandedChange: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    isSpectator: Boolean = false
) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var hasFocus by remember { mutableStateOf(false) }

    LaunchedEffect(searchExpanded) {
        if (searchExpanded) {
            hasFocus = false
            focusRequester.requestFocus()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (searchExpanded) {
                RoundedSearchTextField(
                    value = searchQuery,
                    onValueChange = { onSearchQueryChange(it.take(MAX_PLAYER_NAME_LENGTH)) },
                    placeholder = { Text(stringResource(Res.string.search_player), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        IconButton(onClick = {
                            onSearchQueryChange("")
                            onSearchExpandedChange(false)
                            focusManager.clearFocus()
                        }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.cancel))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    focusRequester = focusRequester,
                    onFocusChanged = { state ->
                        if (state.isFocused) {
                            hasFocus = true
                        } else if (hasFocus) {
                            hasFocus = false
                            onSearchQueryChange("")
                            onSearchExpandedChange(false)
                        }
                    }
                )
            } else {
                IconButton(
                    onClick = { onSearchExpandedChange(true) },
                    modifier = Modifier
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline,
                            CircleShape)
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = stringResource(Res.string.search_player),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = !searchExpanded,
                enter = fadeIn(animationSpec = tween(100)),
                exit = fadeOut(animationSpec = tween(5)),
                modifier = Modifier.padding(start = 54.dp)
            ) {
                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (!isSpectator) {
            Spacer(Modifier.width(8.dp))
            TextButton(
                onClick = { onToggleAll(!allPlayersSelected) },
                modifier = Modifier.height(48.dp),
                enabled = visiblePlayerCount > 0
            ) {
                Text(
                    "${if (allPlayersSelected) stringResource(Res.string.uncheck_all) else stringResource(Res.string.check_all)} ($visiblePlayerCount)",
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun VsSwapButton(
    isLandscape: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var rotationTurns by remember { mutableIntStateOf(0) }
    val rotation by animateFloatAsState(
        targetValue = rotationTurns * 180f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "vsSwapRotation"
    )

    val arrowColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.30f)
    val vsColor = MaterialTheme.colorScheme.onSurface

    val switchTeamsLabel = stringResource(Res.string.switch_teams)

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = switchTeamsLabel, role = Role.Button) {
                rotationTurns++
                onClick()
            }
            .semantics { contentDescription = switchTeamsLabel },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(
                if (isLandscape) Res.drawable.yin_yang_horizontal
                else Res.drawable.yin_yang_vertical
            ),
            contentDescription = null,
            modifier = Modifier
                .size(48.dp)
                .rotate(rotation),
            tint = arrowColor
        )
        Icon(
            painter = painterResource(Res.drawable.vs_text),
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = vsColor
        )
    }
}

/**
 * Toggle button placed alongside [VsSwapButton] that opens/closes the big scoreboard
 * screen. Shows a scoreboard icon on the regular game screen and an arrow-back icon
 * once inside the big scoreboard. A long press shows an explanatory tooltip, matching
 * the existing pattern used by the average Elo and streak indicators.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun BigScoreboardToggleButton(
    isBack: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val tooltipState = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    val tooltipText = if (isBack) {
        stringResource(Res.string.big_scoreboard_back_tooltip)
    } else {
        stringResource(Res.string.big_scoreboard_tooltip)
    }
    val contentDescription = if (isBack) {
        stringResource(Res.string.big_scoreboard_back_cd)
    } else {
        stringResource(Res.string.big_scoreboard_cd)
    }
    val tint = MaterialTheme.colorScheme.onSurfaceVariant

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip(modifier = Modifier.padding(horizontal = 8.dp)) {
                Text(text = tooltipText, style = MaterialTheme.typography.bodySmall)
            }
        },
        state = tooltipState,
        enableUserInput = false
    ) {
        Box(
            modifier = modifier
                .size(48.dp)
                .clip(CircleShape)
                .combinedClickable(
                    onClickLabel = contentDescription,
                    onClick = onClick,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch {
                            tooltipState.dismiss()
                            tooltipState.show()
                        }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isBack) Icons.AutoMirrored.Filled.ArrowBack else Icons.Default.Scoreboard,
                contentDescription = contentDescription,
                tint = tint
            )
        }
    }
}

/**
 * Icon shown in the top-left corner of each big scoreboard card indicating whether that
 * team scored the most recent point (optionally also winning back the serve/rotation).
 * Reuses the same [showRotationIndicator]/[showLatestPointBorder] logic already computed
 * for the regular score border indicator. A long press shows the same explanatory
 * tooltip text used by that indicator.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun PointIndicatorIcon(
    showRotationIndicator: Boolean,
    showLatestPointBorder: Boolean,
    tooltipText: String?,
    tint: Color,
    modifier: Modifier = Modifier
) {
    if (!showRotationIndicator && !showLatestPointBorder) return

    val haptic = LocalHapticFeedback.current
    val tooltipState = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    val drawableRes = if (showRotationIndicator) {
        Res.drawable.point_and_rotation_icon
    } else {
        Res.drawable.point_icon
    }

    val iconContent: @Composable () -> Unit = {
        Icon(
            painter = painterResource(drawableRes),
            contentDescription = tooltipText,
            tint = tint,
            modifier = Modifier.size(28.dp)
        )
    }

    if (tooltipText.isNullOrBlank()) {
        Box(
            modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
            contentAlignment = Alignment.Center
        ) { iconContent() }
        return
    }

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip(modifier = Modifier.padding(horizontal = 8.dp)) {
                Text(text = tooltipText, style = MaterialTheme.typography.bodySmall)
            }
        },
        state = tooltipState,
        enableUserInput = false
    ) {
        Box(
            modifier = modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(CircleShape)
                .combinedClickable(
                    onClick = {},
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch {
                            tooltipState.dismiss()
                            tooltipState.show()
                        }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            iconContent()
        }
    }
}

/**
 * Full-screen, landscape-only "big scoreboard" view: two large team cards with a giant,
 * far-visible score, reachable from [ActiveGameView] without leaving the game or losing
 * any in-progress state. No average Elo, player lists, app header, or waiting list here.
 */
@Composable
internal fun BigScoreboardScreen(
    firstName: String,
    firstCardColor: Color,
    firstBtnColor: Color,
    firstBtnTextColor: Color,
    scoreTextColor: Color,
    firstStreakColor: Color,
    firstStreak: Int,
    firstStreakTeamId: String,
    firstScore: Int,
    firstShowLatestPointBorder: Boolean,
    firstShowRotationIndicator: Boolean,
    firstScoreTooltip: String?,
    onFirstIncrement: () -> Unit,
    onFirstDecrement: () -> Unit,
    onFirstWin: () -> Unit,
    secondName: String,
    secondCardColor: Color,
    secondBtnColor: Color,
    secondBtnTextColor: Color,
    secondStreakColor: Color,
    secondStreak: Int,
    secondStreakTeamId: String,
    secondScore: Int,
    secondShowLatestPointBorder: Boolean,
    secondShowRotationIndicator: Boolean,
    secondScoreTooltip: String?,
    onSecondIncrement: () -> Unit,
    onSecondDecrement: () -> Unit,
    onSecondWin: () -> Unit,
    onStreakLongClick: (String) -> Unit,
    onSwapTeams: () -> Unit,
    onBack: () -> Unit,
    isSpectator: Boolean = false,
    showStreak: Boolean = true,
    winLabel: String? = null,
    /** Partidas em sets: sets já fechados por cada time (nulo = set único, não mostra). */
    firstSetsWon: Int? = null,
    secondSetsWon: Int? = null
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 0.dp, bottom = 8.dp, start = 16.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BigScoreCard(
            name = firstName,
            isLeftCard = true,
            cardColor = firstCardColor,
            buttonColor = firstBtnColor,
            buttonTextColor = firstBtnTextColor,
            scoreTextColor = scoreTextColor,
            streakColor = firstStreakColor,
            streak = firstStreak,
            streakTeamId = firstStreakTeamId,
            score = firstScore,
            showLatestPointBorder = firstShowLatestPointBorder,
            showRotationIndicator = firstShowRotationIndicator,
            scoreTooltip = firstScoreTooltip,
            onIncrementScore = onFirstIncrement,
            onDecrementScore = onFirstDecrement,
            onStreakLongClick = onStreakLongClick,
            onWin = onFirstWin,
            isSpectator = isSpectator,
            showStreak = showStreak,
            winLabel = winLabel,
            setsWon = firstSetsWon,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 8.dp)
        ) {
            BigScoreboardToggleButton(
                isBack = true,
                onClick = onBack,
                // Top padding nudges the button down so it lines up vertically with the
                // streak indicator inside each card's header (inset by the card's 16.dp
                // top padding).
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
            )

            VsSwapButton(
                isLandscape = true,
                onClick = onSwapTeams,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        BigScoreCard(
            name = secondName,
            isLeftCard = false,
            cardColor = secondCardColor,
            buttonColor = secondBtnColor,
            buttonTextColor = secondBtnTextColor,
            scoreTextColor = scoreTextColor,
            streakColor = secondStreakColor,
            streak = secondStreak,
            streakTeamId = secondStreakTeamId,
            score = secondScore,
            showLatestPointBorder = secondShowLatestPointBorder,
            showRotationIndicator = secondShowRotationIndicator,
            scoreTooltip = secondScoreTooltip,
            onIncrementScore = onSecondIncrement,
            onDecrementScore = onSecondDecrement,
            onStreakLongClick = onStreakLongClick,
            onWin = onSecondWin,
            isSpectator = isSpectator,
            showStreak = showStreak,
            winLabel = winLabel,
            setsWon = secondSetsWon,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun BigScoreCard(
    name: String,
    isLeftCard: Boolean,
    cardColor: Color,
    buttonColor: Color,
    buttonTextColor: Color,
    scoreTextColor: Color,
    streakColor: Color,
    streak: Int,
    streakTeamId: String,
    score: Int,
    showLatestPointBorder: Boolean,
    showRotationIndicator: Boolean,
    scoreTooltip: String?,
    onIncrementScore: () -> Unit,
    onDecrementScore: () -> Unit,
    onStreakLongClick: (String) -> Unit,
    onWin: () -> Unit,
    isSpectator: Boolean = false,
    modifier: Modifier = Modifier,
    showStreak: Boolean = true,
    winLabel: String? = null,
    setsWon: Int? = null
) {
    val contentColor = if (cardColor.luminance() < 0.5f) Color.White.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.8f)
    val victoryLabel = winLabel ?: stringResource(Res.string.victory_short)

    Card(
        modifier = modifier.clip(RoundedCornerShape(32.dp)),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = RoundedCornerShape(32.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!isSpectator) {
                // Tap zones covering the whole card. The zone closer to the center of the
                // screen (the "inner" side) decreases the score and is narrower (1/3 of the
                // card width); the outer zone (2/3) increases it. Placed behind the content
                // so the streak chip, point icon and victory button (each individually
                // clickable) still intercept their own taps.
                // As zonas não têm conteúdo visível: rótulo e ação explícitos para o TalkBack.
                val increaseLabel = stringResource(Res.string.increase_score_of, name)
                val decreaseLabel = stringResource(Res.string.decrease_score_of, name)
                Row(modifier = Modifier.matchParentSize()) {
                    val incrementZone = @Composable {
                        Box(
                            modifier = Modifier
                                .weight(3f)
                                .fillMaxHeight()
                                .rememberHoldToRepeatModifier(
                                    onTrigger = onIncrementScore,
                                    canRepeat = { score < 99 }
                                )
                                .semantics {
                                    contentDescription = increaseLabel
                                    role = Role.Button
                                    onClick(label = increaseLabel) { onIncrementScore(); true }
                                }
                        )
                    }
                    val decrementZone = @Composable {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .rememberHoldToRepeatModifier(
                                    onTrigger = onDecrementScore,
                                    canRepeat = { score > 0 }
                                )
                                .semantics {
                                    contentDescription = decreaseLabel
                                    role = Role.Button
                                    onClick(label = decreaseLabel) { onDecrementScore(); true }
                                }
                        )
                    }
                    if (isLeftCard) {
                        incrementZone()
                        decrementZone()
                    } else {
                        decrementZone()
                        incrementZone()
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header: point/rotation icon and streak swap sides depending on which
                // side of the screen this card is on (left card: icon on the left,
                // streak on the right; right card: mirrored). Fixed min height so the
                // point icon (48dp) appearing/disappearing doesn't shift the score when
                // there's no streak chip (tournaments).
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val pointIcon: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier.width(56.dp),
                            contentAlignment = if (isLeftCard) Alignment.CenterStart else Alignment.CenterEnd
                        ) {
                            PointIndicatorIcon(
                                showRotationIndicator = showRotationIndicator,
                                showLatestPointBorder = showLatestPointBorder,
                                tooltipText = scoreTooltip,
                                tint = contentColor
                            )
                        }
                    }
                    val streakChip: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier.width(56.dp),
                            contentAlignment = if (isLeftCard) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            if (showStreak) StreakIndicator(
                                streak = streak,
                                streakColor = streakColor,
                                contentColor = contentColor,
                                onLongClick = { onStreakLongClick(streakTeamId) },
                                enabled = !isSpectator
                            )
                        }
                    }

                    if (isLeftCard) {
                        pointIcon()
                    } else {
                        streakChip()
                    }
                    Text(
                        text = name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = buttonColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    if (isLeftCard) {
                        streakChip()
                    } else {
                        pointIcon()
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                ScoreValueIndicator(
                    score = score,
                    textColor = scoreTextColor,
                    indicatorColor = buttonColor,
                    showLatestPointBorder = showLatestPointBorder,
                    showRotationIndicator = showRotationIndicator,
                    tooltipText = null,
                    circleSize = 260.dp,
                    strokeWidth = 5.dp,
                    textStyle = MaterialTheme.typography.displayLarge.copy(fontSize = 110.sp)
                )

                Spacer(modifier = Modifier.weight(1f))
            }

            // Purely decorative +/- indicators, mirrored so the "+" sits on the outer
            // edge of the card (away from the center of the screen) and the "-" sits on
            // the inner edge (matching the wider/narrower tap zones above). Centered
            // vertically relative to the whole card, not just the score row.
            if (!isSpectator) {
                val plusMinusStyle = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold
                )
                val plusIndicator: @Composable () -> Unit = {
                    Text(
                        text = "+",
                        style = plusMinusStyle,
                        color = contentColor.copy(alpha = 0.4f)
                    )
                }
                val minusIndicator: @Composable () -> Unit = {
                    Text(
                        text = "\u2212",
                        style = plusMinusStyle,
                        color = contentColor.copy(alpha = 0.4f)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(if (isLeftCard) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = 30.dp)
                ) {
                    plusIndicator()
                }
                Box(
                    modifier = Modifier
                        .align(if (isLeftCard) Alignment.CenterEnd else Alignment.CenterStart)
                        .padding(horizontal = 30.dp)
                ) {
                    minusIndicator()
                }
            }

            if (!isSpectator) {
                FilledIconButton(
                    onClick = onWin,
                    modifier = Modifier
                        .align(if (isLeftCard) Alignment.BottomStart else Alignment.BottomEnd)
                        .padding(16.dp)
                        .size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = buttonColor,
                        contentColor = buttonTextColor
                    )
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.crown_icon),
                        contentDescription = victoryLabel,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Sets fechados pelo time, no canto de dentro (oposto ao botão de vitória). Só texto,
            // sem fundo, para não parecer um botão.
            if (setsWon != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(if (isLeftCard) Alignment.BottomEnd else Alignment.BottomStart)
                        .padding(horizontal = 30.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.big_score_sets),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                    Text(
                        text = setsWon.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = buttonColor
                    )
                }
            }
        }
    }
}

/**
 * Remembers a press-and-hold gesture modifier that fires [onTrigger] once on a quick
 * tap, or repeatedly (with an initial delay and a shorter delay between repeats) while
 * the touch is held down, matching the existing behavior of [RepeatingScoreButton].
 * Also fires the same discreet haptic feedback used by the +/- buttons on the regular
 * game screen.
 */
@Composable
private fun Modifier.rememberHoldToRepeatModifier(
    onTrigger: () -> Unit,
    canRepeat: () -> Boolean,
    initialDelayMs: Long = 400L,
    repeatDelayMs: Long = 80L
): Modifier {
    val haptic = LocalHapticFeedback.current
    val currentOnTrigger by rememberUpdatedState(onTrigger)
    val currentCanRepeat by rememberUpdatedState(canRepeat)

    return this.pointerInput(Unit) {
        detectTapGestures(
            onPress = {
                var holdFired = false
                coroutineScope {
                    val job = launch {
                        delay(initialDelayMs)
                        holdFired = true
                        while (currentCanRepeat()) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnTrigger()
                            delay(repeatDelayMs)
                        }
                    }
                    // tryAwaitRelease() returns false when the gesture is canceled by an
                    // ancestor (e.g. the nav drawer intercepting a horizontal swipe from
                    // the edge to open the side menu). Only count the tap when the touch
                    // was actually released here, so swiping to the drawer doesn't also
                    // score a point.
                    val released = tryAwaitRelease()
                    job.cancel()
                    if (released && !holdFired) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentOnTrigger()
                    }
                }
            }
        )
    }
}

/** Streak indicator reused by [BigScoreCard], matching [ActiveTeamCard]'s streak chip. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StreakIndicator(
    streak: Int,
    streakColor: Color,
    contentColor: Color,
    onLongClick: () -> Unit,
    enabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .then(
                if (enabled) {
                    Modifier.combinedClickable(
                        onClick = {},
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongClick()
                        }
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LocalFireDepartment,
                contentDescription = stringResource(Res.string.edit_streak_cd),
                tint = if (streak > 0) streakColor else contentColor.copy(alpha = 0.5f),
                modifier = Modifier.size(with(LocalDensity.current) { MaterialTheme.typography.titleMedium.fontSize.toDp() })
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = if (streak > 0) streak.toString() else "--",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (streak > 0) streakColor else contentColor.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
private fun WaitingListPreviewHeader(
    waitingCount: Int,
    onOpen: () -> Unit,
    onDragProgress: (Float) -> Unit,
    onDragRelease: (Boolean) -> Unit,
    interactionEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val dragRangePx = with(LocalDensity.current) { 200.dp.toPx() }
    val openThreshold = 0.35f
    var accumulatedDragPx by remember { mutableFloatStateOf(0f) }

    fun updateProgress(valuePx: Float) {
        val clamped = valuePx.coerceIn(0f, dragRangePx)
        onDragProgress((clamped / dragRangePx).coerceIn(0f, 1f))
    }

    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = interactionEnabled,
                onClick = onOpen
            )
            .pointerInput(onOpen, interactionEnabled) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        if (!interactionEnabled) return@detectVerticalDragGestures
                        change.consume()
                        if (dragAmount < 0f || accumulatedDragPx > 0f) {
                            accumulatedDragPx = (accumulatedDragPx - dragAmount).coerceAtLeast(0f)
                            updateProgress(accumulatedDragPx)
                        } else {
                            accumulatedDragPx = 0f
                            onDragProgress(0f)
                        }
                    },
                    onDragEnd = {
                        if (interactionEnabled) {
                            val progress = (accumulatedDragPx / dragRangePx).coerceIn(0f, 1f)
                            onDragRelease(progress >= openThreshold)
                        }
                        accumulatedDragPx = 0f
                        onDragProgress(0f)
                    },
                    onDragCancel = {
                        accumulatedDragPx = 0f
                        onDragProgress(0f)
                    }
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .width(32.dp)
                .height(4.dp)
                .background(
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    shape = CircleShape
                )
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(Res.string.waiting_list, waitingCount),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )
        Spacer(Modifier.height(4.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ActiveTeamCard(
    name: String,
    shortName: String,
    players: List<Player>,
    cardColor: Color,
    buttonColor: Color,
    buttonTextColor: Color,
    scoreTextColor: Color,
    streakColor: Color,
    streak: Int,
    streakTeamId: String,
    showElo: Boolean,
    showToll: Boolean,
    targetDate: String,
    gamesPlayedMap: Map<Int, Int>,
    rebalancedPlayerIds: Set<Int>,
    autoSelectedLoserPlayerIds: Set<Int>,
    assignedPositions: Map<Int, PlayerPosition> = emptyMap(),
    usesPositions: Boolean = false,
    positionTeamSize: Int = 6,
    portraitPlayersFirst: Boolean = false,
    score: Int,
    showScore: Boolean = true,
    showLatestPointBorder: Boolean = false,
    showRotationIndicator: Boolean = false,
    scoreIndicatorTooltip: String? = null,
    onSelectServing: (() -> Unit)? = null,
    autoShowScoreTooltip: Boolean = false,
    onIncrementScore: () -> Unit,
    onDecrementScore: () -> Unit,
    onStreakLongClick: (String) -> Unit,
    onPlayerClick: (Player) -> Unit,
    onWin: () -> Unit,
    isSpectator: Boolean = false,
    /** Campeonato: sem sequência de vitórias (não há "rei da quadra"). */
    showStreak: Boolean = true,
    /** Campeonato: sem Elo médio no cabeçalho. */
    showAvgElo: Boolean = true,
    /** Texto do botão de vitória (ex.: "VENCEU O SET" nas partidas em sets). */
    winLabel: String? = null
) {
    val avgElo = if (players.isNotEmpty()) players.map { it.elo }.average() else 0.0
    val contentColor = if (cardColor.luminance() < 0.5f) Color.White.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.8f)
    val haptic = LocalHapticFeedback.current
    val avgEloTooltipState = rememberTooltipState(isPersistent = true)
    val avgEloTooltipScope = rememberCoroutineScope()
    val avgEloTooltipText = stringResource(Res.string.average_elo_indicator_tooltip)
    val avgEloIndicatorCd = stringResource(Res.string.average_elo_indicator_cd)

    val isLandscape = rememberIsLandscape()
    val teamNameStyle = if (!isLandscape) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium

    @Composable
    fun TeamHeader() {
        // In landscape (small scoreboard side-by-side layout), the average Elo and streak
        // indicators are mirrored on the right-side team card so their positions match the
        // big scoreboard layout (relative to the central VS button). Portrait is unaffected.
        val mirrorHeader = isLandscape && !portraitPlayersFirst
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SubcomposeLayout(modifier = Modifier.fillMaxWidth()) { constraints ->
                val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)

                val avgEloContent: @Composable () -> Unit = {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                        tooltip = {
                            PlainTooltip(
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = avgEloTooltipText,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        },
                        state = avgEloTooltipState,
                        enableUserInput = false
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CircleShape)
                                .defaultMinSize(minHeight = 48.dp, minWidth = 48.dp)
                                .combinedClickable(
                                    onClick = { avgEloTooltipState.dismiss() },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        avgEloTooltipScope.launch {
                                            avgEloTooltipState.dismiss()
                                            avgEloTooltipState.show()
                                        }
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = avgEloIndicatorCd,
                                modifier = Modifier.size(with(LocalDensity.current) { MaterialTheme.typography.bodyLarge.fontSize.toDp() }),
                                tint = contentColor.copy(alpha = 0.7f)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                EloCalculator.formatElo(avgElo),
                                fontSize = 14.sp,
                                color = contentColor.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                val streakContent: @Composable () -> Unit = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .defaultMinSize(minHeight = 48.dp, minWidth = 48.dp)
                            .then(
                                if (isSpectator) {
                                    Modifier
                                } else {
                                    Modifier.combinedClickable(
                                        onClick = { },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onStreakLongClick(streakTeamId)
                                        }
                                    )
                                }
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = stringResource(Res.string.edit_streak_cd),
                            tint = if (streak > 0) streakColor else contentColor.copy(alpha = 0.5f),
                            modifier = Modifier.size(with(LocalDensity.current) { MaterialTheme.typography.bodyLarge.fontSize.toDp() })
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = if (streak > 0) streak.toString() else "--",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (streak > 0) streakColor else contentColor.copy(alpha = 0.5f)
                        )
                    }
                }

                // In landscape, the point/rotation indicator replaces the average Elo
                // indicator, matching the big scoreboard's header layout. Portrait keeps
                // the average Elo indicator unchanged.
                val primaryContent: @Composable () -> Unit = if (isLandscape) {
                    {
                        // Wrapped in a Box so a measurable is always emitted, even when
                        // PointIndicatorIcon renders nothing (no border/rotation to show).
                        Box(
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            PointIndicatorIcon(
                                showRotationIndicator = showRotationIndicator,
                                showLatestPointBorder = showLatestPointBorder,
                                tooltipText = scoreIndicatorTooltip,
                                tint = contentColor
                            )
                        }
                    }
                } else {
                    avgEloContent
                }

                // Indicadores ocultos (campeonato) viram um espaço do mesmo tamanho, para o nome
                // continuar centralizado.
                val emptySlot: @Composable () -> Unit = { Box(Modifier.size(48.dp)) }
                val streakSlot: @Composable () -> Unit = if (showStreak) streakContent else emptySlot
                val primarySlot: @Composable () -> Unit = if (isLandscape || showAvgElo) primaryContent else emptySlot

                val leadingPlaceable = subcompose("leading") {
                    if (mirrorHeader) streakSlot() else primarySlot()
                }.first().measure(looseConstraints)

                val trailingPlaceable = subcompose("trailing") {
                    if (mirrorHeader) primarySlot() else streakSlot()
                }.first().measure(looseConstraints)

                val sideReserve = maxOf(leadingPlaceable.width, trailingPlaceable.width)
                val centerMaxWidth = (constraints.maxWidth - sideReserve * 2).coerceAtLeast(0)

                val unboundedConstraints = Constraints(
                    minWidth = 0,
                    minHeight = 0,
                    maxWidth = Constraints.Infinity,
                    maxHeight = Constraints.Infinity
                )
                val fullNameNaturalWidth = subcompose("nameMeasure") {
                    Text(
                        name,
                        style = teamNameStyle,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }.first().measure(unboundedConstraints).width
                val displayName = if (fullNameNaturalWidth > centerMaxWidth) shortName else name

                val centerPlaceable = subcompose("name") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            displayName,
                            style = teamNameStyle,
                            fontWeight = FontWeight.Bold,
                            color = buttonColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }.first().measure(looseConstraints.copy(maxWidth = centerMaxWidth))

                val layoutWidth = constraints.maxWidth
                val layoutHeight = maxOf(leadingPlaceable.height, trailingPlaceable.height, centerPlaceable.height)

                layout(layoutWidth, layoutHeight) {
                    leadingPlaceable.placeRelative(0, (layoutHeight - leadingPlaceable.height) / 2)
                    trailingPlaceable.placeRelative(
                        layoutWidth - trailingPlaceable.width,
                        (layoutHeight - trailingPlaceable.height) / 2
                    )
                    centerPlaceable.placeRelative(
                        (layoutWidth - centerPlaceable.width) / 2,
                        (layoutHeight - centerPlaceable.height) / 2
                    )
                }
            }
        }
    }

    @Composable
    fun ScoreCounter() {
        if (isSpectator) {
            // Espectador não vê o botão "VITÓRIA" (só o Organizador/Auxiliar decretam vitória),
            // então o placar pode ocupar um pouco mais do espaço liberado por ele.
            ScoreValueIndicator(
                score = score,
                textColor = scoreTextColor,
                indicatorColor = buttonColor,
                showLatestPointBorder = showLatestPointBorder,
                showRotationIndicator = showRotationIndicator,
                tooltipText = scoreIndicatorTooltip,
                circleSize = 64.dp,
                textStyle = MaterialTheme.typography.displaySmall
            )
            return
        }
        // In landscape, mirror the -/+ buttons on the left team card so they match the big
        // scoreboard layout (relative to the central VS button). Portrait is unaffected.
        val swapButtons = isLandscape && portraitPlayersFirst
        val decrementButton: @Composable () -> Unit = {
            RepeatingScoreButton(
                onClick = onDecrementScore,
                canRepeat = { score > 0 },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Default.Remove,
                    contentDescription = stringResource(Res.string.decrease_score),
                    tint = buttonColor
                )
            }
        }
        val incrementButton: @Composable () -> Unit = {
            RepeatingScoreButton(
                onClick = onIncrementScore,
                canRepeat = { score < 99 },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = stringResource(Res.string.increase_score),
                    tint = buttonColor
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .background(buttonColor.copy(alpha = 0.1f), shape = CircleShape)
                .padding(horizontal = 0.dp, vertical = 0.dp)
        ) {
            if (swapButtons) incrementButton() else decrementButton()
            Spacer(Modifier.width(4.dp))
            ScoreValueIndicator(
                score = score,
                textColor = scoreTextColor,
                indicatorColor = buttonColor,
                showLatestPointBorder = showLatestPointBorder,
                showRotationIndicator = showRotationIndicator,
                tooltipText = scoreIndicatorTooltip,
                onClick = onSelectServing,
                autoShowTooltip = autoShowScoreTooltip,
                servingBall = if (onSelectServing != null) showLatestPointBorder else null,
                servingBallBackground = cardColor
            )
            Spacer(Modifier.width(4.dp))
            if (swapButtons) decrementButton() else incrementButton()
        }
    }

    @Composable
    fun TeamPlayers() {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            players.forEach { p ->
                key(p.id) {
                    val isRebalancedPlayer = rebalancedPlayerIds.contains(p.id)
                    val isAutoSelectedLoser = autoSelectedLoserPlayerIds.contains(p.id)
                    val assignedPosition = assignedPositions[p.id]
                    val isBenchLibero = usesPositions && positionTeamSize == 7 && assignedPosition == PlayerPosition.LIBERO
                    val positionTooltip = listOfNotNull(
                        if (isBenchLibero) stringResource(Res.string.team_bench_libero_tooltip) else null,
                        assignedPosition?.let { assignedPositionTooltip(p, it, positionTeamSize) }
                    ).joinToString("\n\n").ifBlank { null }
                    val statusTooltip = playerStatusTooltipText(isRebalancedPlayer, isAutoSelectedLoser)
                    val rowTooltipText = listOfNotNull(positionTooltip, statusTooltip)
                        .joinToString("\n\n")
                        .ifBlank { null }
                    val tooltipState = rememberTooltipState(isPersistent = true)
                    val playerRowScope = rememberCoroutineScope()
                    val actualGamesToday = gamesPlayedMap[p.id] ?: 0
                    val hasToll = p.dailyToll > 0 && p.tollDate == targetDate

                    SubcomposeLayout(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(CircleShape)
                            .then(
                                if (isBenchLibero) {
                                    Modifier.border(1.dp, contentColor.copy(alpha = 0.4f), CircleShape)
                                } else {
                                    Modifier
                                }
                            )
                            .then(
                                if (isSpectator) {
                                    Modifier.clickable(enabled = rowTooltipText != null) {
                                        playerRowScope.launch { tooltipState.show() }
                                    }
                                } else {
                                    Modifier.combinedClickable(
                                        onClick = {
                                            if (rowTooltipText != null) {
                                                playerRowScope.launch { tooltipState.show() }
                                            }
                                        },
                                        onLongClick = {
                                            tooltipState.dismiss()
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onPlayerClick(p)
                                        }
                                    )
                                }
                            )
                    ) { constraints ->
                        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)

                        val leadingPlaceable = subcompose("statusIcons") {
                            if (isRebalancedPlayer || isAutoSelectedLoser || assignedPosition != null) {
                                val leadingRow: @Composable () -> Unit = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 8.dp)
                                    ) {
                                        if (assignedPosition != null) {
                                            AssignedPositionBadge(
                                                player = p,
                                                position = assignedPosition,
                                                teamSize = positionTeamSize,
                                                contentColor = contentColor.copy(alpha = 0.7f)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        if (isRebalancedPlayer || isAutoSelectedLoser) {
                                            PlayerStatusIcons(
                                                isRebalancedPlayer = isRebalancedPlayer,
                                                isAutoSelectedLoser = isAutoSelectedLoser,
                                                contentColor = contentColor
                                            )
                                        }
                                    }
                                }
                                if (rowTooltipText != null) {
                                    TooltipBox(
                                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                            TooltipAnchorPosition.Above
                                        ),
                                        tooltip = {
                                            PlainTooltip(modifier = Modifier.padding(horizontal = 8.dp)) {
                                                Text(
                                                    text = rowTooltipText,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        },
                                        state = tooltipState,
                                        enableUserInput = false
                                    ) {
                                        leadingRow()
                                    }
                                } else {
                                    leadingRow()
                                }
                            } else {
                                Spacer(Modifier)
                            }
                        }.first().measure(looseConstraints)

                        val trailingPlaceable = subcompose("toll") {
                            if (showToll) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Icon(
                                        painter = painterResource(Res.drawable.volei_manager_icon),
                                        contentDescription = null,
                                        tint = contentColor.copy(alpha = 0.7f),
                                        modifier = Modifier.size(
                                            with(LocalDensity.current) {
                                                MaterialTheme.typography.bodyMedium.fontSize.toDp()
                                            }
                                        )
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        text = actualGamesToday.toString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = contentColor.copy(alpha = 0.7f),
                                        maxLines = 1
                                    )
                                    if (hasToll) {
                                        Spacer(Modifier.width(2.dp))
                                        Text(
                                            text = "+${p.dailyToll}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = contentColor.copy(alpha = 0.7f),
                                            maxLines = 1
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                }
                            } else {
                                Spacer(Modifier)
                            }
                        }.first().measure(looseConstraints)

                        val sideReserve = maxOf(leadingPlaceable.width, trailingPlaceable.width)
                        val centerMaxWidth = (constraints.maxWidth - sideReserve * 2).coerceAtLeast(0)

                        val centerPlaceable = subcompose("identity") {
                            PlayerIdentityInlineRow(
                                name = p.name,
                                showPriority = !usesPositions && p.isPriority,
                                showElo = showElo,
                                eloText = EloCalculator.formatElo(p.elo),
                                contentColor = contentColor,
                                enableMarquee = isLandscape
                            )
                        }.first().measure(looseConstraints.copy(maxWidth = centerMaxWidth))

                        val layoutWidth = constraints.maxWidth
                        val layoutHeight = maxOf(
                            leadingPlaceable.height,
                            trailingPlaceable.height,
                            centerPlaceable.height,
                            constraints.minHeight
                        )

                        layout(layoutWidth, layoutHeight) {
                            leadingPlaceable.placeRelative(0, (layoutHeight - leadingPlaceable.height) / 2)
                            trailingPlaceable.placeRelative(
                                layoutWidth - trailingPlaceable.width,
                                (layoutHeight - trailingPlaceable.height) / 2
                            )
                            centerPlaceable.placeRelative(
                                (layoutWidth - centerPlaceable.width) / 2,
                                (layoutHeight - centerPlaceable.height) / 2
                            )
                        }
                    }
                }
            }
        }
    }

    // Corner radius of the outer card, so the control panel can align flush with it
    // on whichever edge (top or bottom) it occupies.
    val cardTopCorner = 32.dp
    val cardBottomCorner = 32.dp
    val panelInnerCorner = 32.dp

    @Composable
    fun TeamControlPanel(atTop: Boolean, content: @Composable ColumnScope.() -> Unit) {
        val topCorner = if (atTop) cardTopCorner else panelInnerCorner
        val bottomCorner = if (atTop) panelInnerCorner else cardBottomCorner
        val shape = RoundedCornerShape(
            topStart = topCorner,
            topEnd = topCorner,
            bottomStart = bottomCorner,
            bottomEnd = bottomCorner
        )
        // Cards with a light (light-theme) background need a much subtler scrim, otherwise
        // the panel reads as a heavy dark smudge; dark cards can take a stronger overlay.
        val isDarkCard = cardColor.luminance() < 0.5f
        val panelBackgroundAlpha = if (isDarkCard) 0.10f else 0.07f
        val ringColor = MaterialTheme.colorScheme.background
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // The ring is drawn OUTSIDE the panel's own layout bounds (from the edge out to
                // ~4dp), so it must be placed before .clip() in the chain: modifiers listed
                // earlier are unaffected by a later .clip(), letting this overflow past both the
                // panel and (since the outer team card no longer clips) past the card itself.
                .drawWithCache {
                    val borderPx = 4.dp.toPx()
                    val topCornerPx = topCorner.toPx()
                    val bottomCornerPx = bottomCorner.toPx()
                    val innerPath = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(0f, 0f, size.width, size.height),
                                topLeft = CornerRadius(topCornerPx),
                                topRight = CornerRadius(topCornerPx),
                                bottomLeft = CornerRadius(bottomCornerPx),
                                bottomRight = CornerRadius(bottomCornerPx)
                            )
                        )
                    }
                    val outerPath = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(-borderPx, -borderPx, size.width + borderPx, size.height + borderPx),
                                topLeft = CornerRadius(topCornerPx + borderPx),
                                topRight = CornerRadius(topCornerPx + borderPx),
                                bottomLeft = CornerRadius(bottomCornerPx + borderPx),
                                bottomRight = CornerRadius(bottomCornerPx + borderPx)
                            )
                        )
                    }
                    val ringPath = Path().apply {
                        op(outerPath, innerPath, PathOperation.Difference)
                    }
                    onDrawBehind {
                        drawPath(ringPath, color = ringColor)
                    }
                }
                .clip(shape)
                .background(Color.Black.copy(alpha = panelBackgroundAlpha))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }

    // The outer team card paints its own rounded background without clipping its content,
    // so TeamControlPanel's outward ring can spill past the card's true edges instead of
    // being cut off at them.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                cardColor,
                RoundedCornerShape(topStart = cardTopCorner, topEnd = cardTopCorner, bottomStart = cardBottomCorner, bottomEnd = cardBottomCorner)
            )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isLandscape) {
                TeamControlPanel(atTop = true) {
                    TeamHeader()
                    if (showScore) {
                        Spacer(Modifier.height(4.dp))
                        ScoreCounter()
                        Spacer(Modifier.height(8.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    if (!isSpectator) {
                        Button(
                            onClick = onWin,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                winLabel ?: stringResource(Res.string.victory),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = buttonTextColor
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 0.dp)) {
                    TeamPlayers()
                }

            } else {
                if (portraitPlayersFirst) {
                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 0.dp)) {
                        TeamPlayers()
                    }
                    Spacer(Modifier.height(8.dp))
                    TeamControlPanel(atTop = false) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (!isSpectator) {
                                Button(
                                    onClick = onWin,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = winLabel ?: stringResource(Res.string.victory_short),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = buttonTextColor
                                    )
                                }
                            }

                            if (showScore) {
                                Spacer(Modifier.height(2.dp))
                                ScoreCounter()
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        TeamHeader()
                    }
                } else {
                    TeamControlPanel(atTop = true) {
                        TeamHeader()
                        Spacer(Modifier.height(6.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (showScore) {
                                ScoreCounter()
                                Spacer(Modifier.height(2.dp))
                            }
                            if (!isSpectator) {
                                Button(
                                    onClick = onWin,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = winLabel ?: stringResource(Res.string.victory_short),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = buttonTextColor
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 0.dp)) {
                        TeamPlayers()
                    }
                }
            }
        }
    }
}

/** Texto de status do jogador (rebalanceado / perdedor reaproveitado), ou `null` se nÃ£o houver. */
@Composable
private fun playerStatusTooltipText(
    isRebalancedPlayer: Boolean,
    isAutoSelectedLoser: Boolean
): String? = when {
    isRebalancedPlayer && isAutoSelectedLoser ->
        stringResource(Res.string.rebalanced_and_auto_selected_loser_player_tooltip)
    isRebalancedPlayer -> stringResource(Res.string.rebalanced_player_tooltip)
    isAutoSelectedLoser -> stringResource(Res.string.auto_selected_loser_player_tooltip)
    else -> null
}

/** Ãcones de status. A tooltip Ã© responsabilidade da linha do jogador, que a unifica. */
@Composable
private fun PlayerStatusIcons(
    isRebalancedPlayer: Boolean,
    isAutoSelectedLoser: Boolean,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    val inlineIconSize = with(LocalDensity.current) { MaterialTheme.typography.bodyMedium.fontSize.toDp() }
    val rebalancedIconCd = stringResource(Res.string.rebalanced_player_icon_cd)
    val autoSelectedLoserIconCd = stringResource(Res.string.auto_selected_loser_player_icon_cd)

    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        if (isRebalancedPlayer) {
            Icon(
                painter = painterResource(Res.drawable.arrowsbothsides),
                contentDescription = rebalancedIconCd,
                tint = contentColor.copy(alpha = 0.7f),
                modifier = Modifier.size(inlineIconSize)
            )
            Spacer(Modifier.width(4.dp))
        }
        if (isAutoSelectedLoser) {
            Icon(
                imageVector = vectorResource(Res.drawable.arrowdown),
                contentDescription = autoSelectedLoserIconCd,
                tint = contentColor.copy(alpha = 0.7f),
                modifier = Modifier.size(inlineIconSize)
            )
        }
    }
}

@Composable
private fun PlayerIdentityInlineRow(
    name: String,
    showPriority: Boolean,
    showElo: Boolean,
    eloText: String,
    contentColor: Color,
    enableMarquee: Boolean,
    modifier: Modifier = Modifier
) {
    val inlineIconSize = with(LocalDensity.current) { MaterialTheme.typography.bodyMedium.fontSize.toDp() }
    val priorityCd = stringResource(Res.string.priority)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (enableMarquee) {
                    Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                } else {
                    Modifier
                }
            )
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            softWrap = false,
            overflow = if (enableMarquee) TextOverflow.Clip else TextOverflow.Ellipsis,
            color = contentColor
        )
        if (showPriority) {
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Default.Star,
                contentDescription = priorityCd,
                modifier = Modifier.size(inlineIconSize),
                tint = contentColor.copy(alpha = 0.7f)
            )
        }
        if (showElo) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.WorkspacePremium,
                contentDescription = null,
                modifier = Modifier.size(inlineIconSize),
                tint = contentColor.copy(alpha = 0.7f)
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = eloText,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.7f),
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ScoreValueIndicator(
    score: Int,
    textColor: Color,
    indicatorColor: Color,
    showLatestPointBorder: Boolean,
    showRotationIndicator: Boolean,
    tooltipText: String?,
    circleSize: Dp = 48.dp,
    strokeWidth: Dp = 1.dp,
    textStyle: TextStyle = MaterialTheme.typography.headlineMedium,
    onClick: (() -> Unit)? = null,
    servingBall: Boolean? = null,
    servingBallBackground: Color = Color.Transparent,
    autoShowTooltip: Boolean = false
) {
    // O ícone fica fora do conteúdo recortado (clip circular) para não ser cortado.
    Box {
        ScoreValueIndicatorContent(
            score, textColor, indicatorColor, showLatestPointBorder, showRotationIndicator,
            tooltipText, circleSize, strokeWidth, textStyle, onClick, autoShowTooltip
        )
        if (servingBall != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(16.dp)
                    .background(servingBallBackground, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.SportsVolleyball,
                    contentDescription = null,
                    tint = indicatorColor.copy(alpha = if (servingBall) 1f else 0.35f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ScoreValueIndicatorContent(
    score: Int,
    textColor: Color,
    indicatorColor: Color,
    showLatestPointBorder: Boolean,
    showRotationIndicator: Boolean,
    tooltipText: String?,
    circleSize: Dp,
    strokeWidth: Dp,
    textStyle: TextStyle,
    onClick: (() -> Unit)?,
    autoShowTooltip: Boolean
) {
    val hasTooltip = !tooltipText.isNullOrBlank()
    val tooltipState = rememberTooltipState(isPersistent = true)
    LaunchedEffect(autoShowTooltip && hasTooltip) {
        if (autoShowTooltip && hasTooltip) tooltipState.show() else tooltipState.dismiss()
    }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    // Os anéis são só visuais: o mesmo texto da dica vira o estado lido pelo TalkBack.
    val indicatorState = tooltipText?.takeIf { showRotationIndicator || showLatestPointBorder }
    val scoreContent: @Composable () -> Unit = {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .defaultMinSize(minWidth = circleSize, minHeight = circleSize)
                .then(if (indicatorState != null) Modifier.semantics { stateDescription = indicatorState } else Modifier)
        ) {
            when {
                showRotationIndicator -> {
                    val infiniteTransition = rememberInfiniteTransition(label = "rotationIndicator")
                    val rotationAngle by infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 12000, easing = LinearEasing)
                        ),
                        label = "rotationIndicatorAngle"
                    )
                    Canvas(
                        modifier = Modifier
                            .size(circleSize)
                            .rotate(rotationAngle)
                    ) {
                        // O tracejado escala com o tamanho do círculo (mínimo igual ao anterior)
                        // para continuar visível de longe nos placares grandes (circleSize maior),
                        // sem alterar a aparência dos placares pequenos que já funcionavam bem.
                        val dashLengthPx = (circleSize.toPx() * 0.1f).coerceAtLeast(6.dp.toPx())
                        val dashGapPx = (circleSize.toPx() * 0.07f).coerceAtLeast(4.dp.toPx())
                        val radiusPx = size.minDimension / 2f - strokeWidth.toPx()
                        // Ajusta traço e espaço para caberem um número inteiro de vezes na
                        // circunferência, mantendo a proporção original entre eles. Isso evita
                        // que o último segmento "cole" no primeiro e fique com tamanho diferente.
                        val circumferencePx = 2f * PI.toFloat() * radiusPx
                        val idealPeriodPx = dashLengthPx + dashGapPx
                        val dashRatio = dashLengthPx / idealPeriodPx
                        val segmentCount = (circumferencePx / idealPeriodPx).roundToInt().coerceAtLeast(1)
                        val actualPeriodPx = circumferencePx / segmentCount
                        val actualDashPx = actualPeriodPx * dashRatio
                        val actualGapPx = actualPeriodPx - actualDashPx
                        drawCircle(
                            color = indicatorColor,
                            radius = radiusPx,
                            style = Stroke(
                                width = strokeWidth.toPx(),
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(actualDashPx, actualGapPx)
                                )
                            )
                        )
                    }
                }

                showLatestPointBorder -> {
                    Canvas(modifier = Modifier.size(circleSize)) {
                        drawCircle(
                            color = indicatorColor,
                            radius = size.minDimension / 2f - strokeWidth.toPx(),
                            style = Stroke(width = strokeWidth.toPx())
                        )
                    }
                }
            }

            Text(
                text = score.toString(),
                style = textStyle,
                fontWeight = FontWeight.Bold,
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }

    if (!hasTooltip) {
        if (onClick == null) {
            scoreContent()
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .combinedClickable(onClick = onClick)
            ) { scoreContent() }
        }
        return
    }

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip {
                Text(
                    text = tooltipText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        state = tooltipState,
        enableUserInput = false
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .combinedClickable(
                    onClick = { onClick?.invoke() },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch {
                            tooltipState.dismiss()
                            tooltipState.show()
                        }
                    }
                )
        ) {
            scoreContent()
        }
    }
}

@Composable
private fun GroupOnboardingNameCard(
    groupName: String,
    onGroupNameChange: (String) -> Unit,
    onContinue: () -> Unit
) {
    var didSetInitialCursor by remember(groupName) { mutableStateOf(false) }
    var textFieldValue by rememberSaveable(groupName, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(
            TextFieldValue(
                text = groupName,
                selection = TextRange(groupName.length)
            )
        )
    }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(100)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 38.dp, bottomEnd = 38.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(Res.string.onboarding_group_name_question),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = textFieldValue,
                onValueChange = {
                    val truncated = if (it.text.length > MAX_GROUP_NAME_LENGTH) {
                        it.copy(
                            text = it.text.take(MAX_GROUP_NAME_LENGTH),
                            selection = TextRange(it.selection.end.coerceAtMost(MAX_GROUP_NAME_LENGTH))
                        )
                    } else {
                        it
                    }
                    textFieldValue = truncated
                    onGroupNameChange(truncated.text)
                },
                label = { Text(stringResource(Res.string.group_name)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused && !didSetInitialCursor) {
                            didSetInitialCursor = true
                            textFieldValue =
                                textFieldValue.copy(selection = TextRange(textFieldValue.text.length))
                        }
                    }
            )
            Text(
                text = stringResource(Res.string.onboarding_group_name_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onContinue,
                    enabled = groupName.trim().isNotBlank()
                ) {
                    Text(stringResource(Res.string.continue_word))
                }
            }
        }
    }
}

@Composable
private fun GroupOnboardingGroupTypeCard(
    selectedType: GroupType,
    onTypeSelected: (GroupType) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 38.dp, bottomEnd = 38.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth()
        ) {
            Text(
                text = stringResource(Res.string.onboarding_group_type_question),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.group_type_long_press_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            GroupType.selectableTypes.forEach { type ->
                GroupTypeOptionRow(
                    type = type,
                    selected = selectedType == type,
                    onSelect = { onTypeSelected(type) }
                )
            }
            Spacer(Modifier.height(16.dp))
            // Campeonatos não mudam de tipo depois de criados; os grupos rotativos mudam à vontade.
            Text(
                text = stringResource(
                    if (selectedType.isTournament) Res.string.onboarding_group_type_tournament_locked_hint
                    else Res.string.onboarding_team_size_hint
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(Res.string.back)
                    )
                }
                Button(onClick = onContinue) {
                    Text(stringResource(Res.string.continue_word))
                }
            }
        }
    }
}

@Composable
private fun GroupOnboardingBalanceModeCard(
    selectedMode: String,
    onModeSelected: (String) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    val modes = remember {
        listOf(
            Triple(
                com.bismarck.voleimanager.app.data.model.BalancingMode.REBALANCE.name,
                Res.string.mode_rebalance,
                Res.string.mode_rebalance_tooltip
            ),
            Triple(
                com.bismarck.voleimanager.app.data.model.BalancingMode.REST.name,
                Res.string.mode_rest,
                Res.string.mode_rest_tooltip
            )
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 38.dp, bottomEnd = 38.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth()
        ) {
            Text(
                text = stringResource(Res.string.onboarding_balance_mode_question),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.group_type_long_press_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            modes.forEach { (value, labelRes, tooltipRes) ->
                OnboardingBalanceModeRow(
                    label = stringResource(labelRes),
                    tooltip = stringResource(tooltipRes),
                    selected = selectedMode == value,
                    onSelect = { onModeSelected(value) },
                    iconRes = if (value == com.bismarck.voleimanager.app.data.model.BalancingMode.REBALANCE.name) {
                        Res.drawable.arrowsbothsides
                    } else {
                        Res.drawable.zzz_rest
                    }
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.onboarding_team_size_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(Res.string.back)
                    )
                }
                Button(onClick = onContinue) {
                    Text(stringResource(Res.string.continue_word))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun OnboardingBalanceModeRow(
    label: String,
    tooltip: String,
    selected: Boolean,
    onSelect: () -> Unit,
    iconRes: DrawableResource,
    iconSize: Dp = 20.dp
) {
    val scope = rememberCoroutineScope()
    val tooltipState = rememberTooltipState(isPersistent = true)
    val haptic = LocalHapticFeedback.current

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip {
                Text(text = tooltip, style = MaterialTheme.typography.bodySmall)
            }
        },
        state = tooltipState
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .combinedClickable(
                    onClick = {
                        tooltipState.dismiss()
                        onSelect()
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch { tooltipState.show() }
                    }
                )
        ) {
            RadioButton(
                selected = selected,
                onClick = {
                    tooltipState.dismiss()
                    onSelect()
                }
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(iconSize)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * "Etapa X de N" do onboarding de grupo (todos os tipos). A etapa de modo de balanceamento só
 * conta nos tipos que a têm; nos campeonatos o assistente de montagem segue depois com sua
 * própria barra.
 */
@Composable
private fun GroupOnboardingProgress(step: Int, groupType: GroupType) {
    val steps = buildList {
        add(ONBOARDING_STEP_GROUP_NAME to stringResource(Res.string.onboarding_step_name))
        add(ONBOARDING_STEP_GROUP_TYPE to stringResource(Res.string.onboarding_step_type))
        if (!groupType.isTournament) {
            if (groupType.supportsBalancingMode) add(ONBOARDING_STEP_BALANCING_MODE to stringResource(Res.string.onboarding_step_mode))
            add(ONBOARDING_STEP_TEAM_SIZE to stringResource(Res.string.onboarding_step_team_size))
            add(ONBOARDING_STEP_MIN_PLAYERS to stringResource(Res.string.onboarding_step_players))
        }
    }
    val index = steps.indexOfFirst { it.first == step }.coerceAtLeast(0)
    // Campeonato: nome e tipo são as 2 primeiras etapas de um passo a passo só, que continua no
    // assistente do campeonato (ver TournamentSetupWizard / TOURNAMENT_ONBOARDING_OFFSET).
    val total = if (groupType.isTournament) steps.size + TOURNAMENT_SETUP_STEP_COUNT else steps.size
    WizardProgress(
        step = index + 1,
        total = total,
        label = steps[index].second,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun GroupOnboardingTeamSizeCard(
    selectedTeamSize: Int?,
    onTeamSizeSelected: (Int) -> Unit,
    showBack: Boolean,
    groupType: GroupType,
    matchFormat: MatchFormat,
    onMatchFormatSelected: (MatchFormat) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    val options = remember(groupType) { groupType.teamSizeRange.toList() }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 38.dp, bottomEnd = 38.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(Res.string.onboarding_team_size_question),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            // Campeonatos vão de 2 a 14 (com reservas): quebra em linhas de até 7 opções para os
            // botões não ficarem estreitos demais.
            options.chunked(7).forEach { rowOptions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowOptions.forEach { teamSize ->
                    val isSelected = selectedTeamSize == teamSize
                    Card(
                        onClick = { onTeamSizeSelected(teamSize) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ),
                        border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(teamSize.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                // Completa a última linha para os botões manterem a mesma largura.
                if (options.size > 7) {
                    repeat(7 - rowOptions.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            }
            Text(
                text = stringResource(Res.string.onboarding_team_size_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (groupType.usesPositions && selectedTeamSize == 7) {
                Text(
                    text = stringResource(Res.string.onboarding_team_size_seven_bench_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            } else if (groupType == GroupType.RECREATIONAL && selectedTeamSize == 7) {
                Text(
                    text = stringResource(Res.string.onboarding_team_size_seven_rotation_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            // Mesma etapa do tamanho do time: como são as partidas (set único é o padrão).
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
            Text(
                text = stringResource(Res.string.onboarding_match_format_question),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            com.bismarck.voleimanager.app.ui.components.MatchFormatSelector(selected = matchFormat, onSelect = onMatchFormatSelected)
            Text(
                text = stringResource(Res.string.match_format_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBack) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.back)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
                Button(
                    onClick = onContinue,
                    enabled = selectedTeamSize != null
                ) {
                    Text(stringResource(Res.string.continue_word))
                }
            }
        }
    }
}

@Composable
private fun GroupOnboardingMinimumPlayersCard(
    minimumPlayers: Int,
    currentPlayers: Int,
    groupType: GroupType,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    val showFieldHints = currentPlayers < minimumPlayers

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 38.dp, bottomEnd = 38.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(Res.string.onboarding_add_players_instruction, minimumPlayers),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (showFieldHints) {
                HorizontalDivider(
                    modifier = Modifier.padding(top = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.Person, contentDescription = null)
                    Text(
                        text = stringResource(Res.string.onboarding_name_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = stringResource(Res.string.onboarding_name_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.WorkspacePremium, contentDescription = null)
                    Text(
                        text = stringResource(Res.string.onboarding_elo_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = stringResource(Res.string.onboarding_elo_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (groupType.usesPositions) {
                        Icon(painter = painterResource(setterIconRes()), contentDescription = null)
                    } else {
                        Icon(imageVector = Icons.Default.Star, contentDescription = null)
                    }
                    Text(
                        text = stringResource(
                            if (groupType.usesPositions) Res.string.onboarding_position_title
                            else Res.string.onboarding_priority_title
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = stringResource(
                            if (groupType.usesPositions) Res.string.onboarding_position_description
                            else Res.string.onboarding_priority_description
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(bottom = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(Res.string.back)
                    )
                }
                Button(
                    onClick = onContinue,
                    enabled = currentPlayers >= minimumPlayers
                ) {
                    Text(stringResource(Res.string.continue_word))
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    selectedCount: Int,
    currentGroup: String,
    currentTeamSize: Int,
    onStartManualClick: () -> Unit,
    onStartAutoClick: () -> Unit,
    hasPreviousMatch: Boolean = false,
    onNextRoundClick: () -> Unit = {},
    lastWinners: List<Player> = emptyList(),
    presentPlayerIds: Set<Int> = emptySet(),
    streakOwner: String? = null,
    currentStreak: Int = 0,
    victoryLimit: Int = 3,
    balancingMode: String = com.bismarck.voleimanager.app.data.model.BalancingMode.REBALANCE.name,
    fullTeamsInWaitingQueue: Int = 0,
    waitingCount: Int = 0,
    isDarkTheme: Boolean = false,
    onShowSnackbar: (String, String?, (() -> Unit)?) -> Unit,
    onClearRecent: () -> Unit,
    canUndoLastMatch: Boolean = false,
    onUndoLastMatch: () -> Unit = {},
    isSpectator: Boolean = false,
    /** `2 × time`, ou `2 × time − 1` com "time com um a menos" ligado (GroupConfig.minPlayersToStart). */
    minPlayersToStart: Int = currentTeamSize * 2
) {
    var showClearConfirmation by remember { mutableStateOf(false) }
    var showSecondaryMenu by remember { mutableStateOf(false) }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text(stringResource(Res.string.clear_match_title)) },
            text = { Text(stringResource(Res.string.clear_match_desc)) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onClearRecent()
                        showClearConfirmation = false
                    }) { Text(stringResource(Res.string.yes_clear)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) {
                    Text(
                        stringResource(Res.string.no),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            })
    }

    val minNeeded = minPlayersToStart
    val startsShortHanded = selectedCount == currentTeamSize * 2 - 1 && minNeeded < currentTeamSize * 2
    val selectMinimumPlayers = stringResource(Res.string.select_minimum_players, minNeeded)
    val selectMinimumPlayersLong =
        stringResource(Res.string.select_minimum_players_long, minNeeded)
    val spectatorWaitingGameStart = stringResource(Res.string.spectator_waiting_game_start)
    val winnerNamesAnnotated = remember(lastWinners, presentPlayerIds) {
        buildAnnotatedString {
            append("(")
            lastWinners.forEachIndexed { index, player ->
                if (index > 0) append(", ")
                if (presentPlayerIds.contains(player.id)) {
                    append(player.name)
                } else {
                    withStyle(SpanStyle(fontWeight = FontWeight.Normal)) {
                        append(player.name)
                    }
                }
            }
            append(")")
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = null,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 48.dp, bottomEnd = 48.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .padding(top = 16.dp, bottom = 24.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val limitReached = hasPreviousMatch && currentStreak >= victoryLimit
            val winnerNames = lastWinners.map { it.name }
            val kingTextColor = MaterialTheme.colorScheme.tertiary
            val mainLogo = if (isDarkTheme) {
                Res.drawable.bola_volei_fundo_escuro
            } else {
                Res.drawable.logo_volei_manager
            }
            if (limitReached) {
                Icon(
                    painter = painterResource(Res.drawable.crown_icon),
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = kingTextColor
                )
            } else {
                Icon(
                    painter = painterResource(mainLogo),
                    contentDescription = null,
                    modifier = Modifier.size(52.dp),
                    tint = Color.Unspecified
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (hasPreviousMatch) {
                if (limitReached) {
                    Text(
                        text = stringResource(Res.string.limit_reached_title),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = kingTextColor,
                        textAlign = TextAlign.Center
                    )
                    if (winnerNames.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = winnerNamesAnnotated,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    // Adapta a mensagem dependendo do modo de balanceamento
                    val body = when (BalancingMode.fromStoredValue(balancingMode)) {
                        BalancingMode.REBALANCE -> stringResource(Res.string.limit_reached_text, currentStreak)
                        BalancingMode.REST -> {
                            when {
                                selectedCount >= currentTeamSize * 4 -> stringResource(
                                    Res.string.limit_reached_text_rest_selected_gte_four_teams,
                                    currentStreak
                                )
                                selectedCount >= currentTeamSize * 3 -> stringResource(
                                    Res.string.limit_reached_text_rest_selected_gte_three_teams,
                                    currentStreak
                                )
                                selectedCount == (currentTeamSize * 3) - 1 -> stringResource(
                                    Res.string.limit_reached_text_rest_selected_eq_two_teams_plus_one,
                                    currentStreak
                                )
                                selectedCount > currentTeamSize * 2 -> stringResource(
                                    Res.string.limit_reached_text_rest_selected_gt_two_teams_plus_one,
                                    currentStreak
                                )
                                selectedCount == currentTeamSize * 2 -> stringResource(
                                    Res.string.limit_reached_text_rest_selected_eq_two_teams,
                                    currentStreak
                                )
                                else -> stringResource(
                                    Res.string.limit_reached_text_rest_selected_lt_two_teams,
                                    currentStreak,
                                    currentTeamSize * 2
                                )
                            }
                        }
                    }
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                 } else {
                    val teamName =
                        if (streakOwner == "A") stringResource(Res.string.team_a) else if (streakOwner == "B") stringResource(
                            Res.string.team_b
                        ) else stringResource(
                            Res.string.winner
                        )
                    Text(
                        text = stringResource(Res.string.team_x_wins, teamName),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = winnerNamesAnnotated,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                 }
            } else {
                Text(
                    stringResource(Res.string.selected_group, getDisplayGroupName(currentGroup)),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                // Para Espectador, a mesma mensagem já aparece dentro do botão desabilitado
                // "Aguardando início do jogo" logo abaixo — evita duplicar o texto na tela.
                if (!isSpectator) {
                    val emptyStateMessage = if (selectedCount < minNeeded) {
                        stringResource(Res.string.select_minimum_players, minNeeded)
                    } else if (startsShortHanded) {
                        stringResource(Res.string.short_team_start_hint, currentTeamSize, currentTeamSize - 1)
                    } else {
                        stringResource(Res.string.click_to_start_match)
                    }
                    Text(
                        text = emptyStateMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selectedCount < minNeeded) MaterialTheme.colorScheme.error else Color.Unspecified,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (isSpectator) {
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(56.dp)
                    ) {
                        Text(
                            spectatorWaitingGameStart,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        // Leading Button: Iniciar jogo / Iniciar prÃ³ximo jogo
                        Button(
                            onClick = {
                                if (hasPreviousMatch) {
                                    if (selectedCount >= minNeeded) {
                                        onNextRoundClick()
                                    } else {
                                        onShowSnackbar(selectMinimumPlayers, null, null)
                                    }
                                } else {
                                    val canStartAuto = selectedCount >= minNeeded
                                    if (canStartAuto) {
                                        onStartAutoClick()
                                    } else {
                                        onShowSnackbar(selectMinimumPlayersLong, null, null)
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(
                                topEnd = 4.dp,
                                topStart = 56.dp,
                                bottomStart = 56.dp,
                                bottomEnd = 4.dp
                            )
                        ) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (hasPreviousMatch) stringResource(Res.string.start_next_match)
                                else stringResource(Res.string.start_match),
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Trailing Button: Dropdown menu
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .fillMaxHeight()
                        ) {
                            val rotation by animateFloatAsState(
                                targetValue = if (showSecondaryMenu) 180f else 0f,
                                animationSpec = tween(durationMillis = 200),
                                label = "MenuRotation"
                            )
                            val iconOffset by animateDpAsState(
                                targetValue = if (showSecondaryMenu) 0.dp else (-2).dp,
                                animationSpec = tween(durationMillis = 200),
                                label = "MenuIconOffset"
                            )
                            val cornerRadius by animateDpAsState(
                                targetValue = if (showSecondaryMenu) 28.dp else 4.dp,
                                animationSpec = tween(durationMillis = 200),
                                label = "MenuCornerRadius"
                            )
                            val trailingColor =
                                if (showSecondaryMenu) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.primary
                            val trailingIconColor = MaterialTheme.colorScheme.onPrimary
                            val select_minimum_4_players =
                                stringResource(Res.string.select_minimum_4_players)

                            Button(
                                onClick = { showSecondaryMenu = !showSecondaryMenu },
                                modifier = Modifier.fillMaxSize(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = trailingColor
                                ),
                                contentPadding = PaddingValues(0.dp),
                                shape = RoundedCornerShape(
                                    topStart = cornerRadius,
                                    topEnd = 28.dp,
                                    bottomEnd = 28.dp,
                                    bottomStart = cornerRadius
                                )
                            ) {
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    contentDescription = stringResource(Res.string.options_menu),
                                    modifier = Modifier
                                        .size(26.dp)
                                        .offset(x = iconOffset)
                                        .rotate(rotation),
                                    tint = trailingIconColor
                                )
                            }

                            DropdownMenu(
                                expanded = showSecondaryMenu,
                                onDismissRequest = { showSecondaryMenu = false },
                                offset = DpOffset(0.dp, 4.dp)
                            ) {
                                // OpÃ§Ã£o: Montar times manualmente
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.manual_teams)) },
                                    onClick = {
                                        showSecondaryMenu = false
                                        if (selectedCount >= 4) {
                                            onStartManualClick()
                                        } else {
                                            onShowSnackbar(select_minimum_4_players, null, null)
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Groups,
                                            contentDescription = null
                                        )
                                    }
                                )

                                // Opção: Desfazer última vitória (só aparece dentro da janela em
                                // que a partida ainda pode ser desfeita com segurança)
                                if (canUndoLastMatch) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(Res.string.undo_last_match)) },
                                        onClick = {
                                            showSecondaryMenu = false
                                            onUndoLastMatch()
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.AutoMirrored.Filled.Undo,
                                                contentDescription = null
                                            )
                                        }
                                    )
                                }

                                // OpÃ§Ã£o: Limpar jogo atual
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.clear_match)) },
                                    onClick = {
                                        showSecondaryMenu = false
                                        showClearConfirmation = true
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.DeleteSweep,
                                            contentDescription = null
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerCard(
    player: Player,
    isPresent: Boolean,
    isGuaranteedNextMatch: Boolean,
    gamesPlayed: Int?,
    targetDate: String,
    showElo: Boolean,
    showToll: Boolean,
    isWithoutHistory: Boolean,
    usesPositions: Boolean = false,
    onTogglePresence: () -> Unit,
    onToggleGuaranteedNextMatch: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    isSpectator: Boolean = false,
    /** Marcado para descansar na próxima partida (só Recreativo/Posições Fixas). */
    isRestingNextMatch: Boolean = false,
    onToggleRestNextMatch: (() -> Unit)? = null
) {
    var showMenu by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val playerOptionsLabel = stringResource(Res.string.options_menu)
    val locale = currentLanguage()
    val isLandscape = rememberIsLandscape()
    val cardShape = RoundedCornerShape(12.dp)
    // Cor/espessura da borda e cor do fundo animadas suavemente (animateColorAsState/animateDpAsState)
    // para que, quando o Administrador marca/desmarca presença, a mudança apareça de forma fluida
    // também para o Espectador (cujo estado é só um espelho remoto, sem interação própria).
    val targetBorderColor = when {
        isGuaranteedNextMatch -> MaterialTheme.colorScheme.tertiary
        isPresent -> MaterialTheme.colorScheme.primary
        isWithoutHistory -> MaterialTheme.colorScheme.outline
        else -> Color.Transparent
    }
    val borderColor by animateColorAsState(targetValue = targetBorderColor, label = "PlayerCardBorderColor")
    val borderWidth by animateDpAsState(
        targetValue = if (isGuaranteedNextMatch) 2.dp else 1.dp,
        label = "PlayerCardBorderWidth"
    )
    val border = BorderStroke(borderWidth, borderColor)
    val targetContainerColor = when {
        isGuaranteedNextMatch -> MaterialTheme.colorScheme.tertiaryContainer
        isPresent -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val containerColor by animateColorAsState(targetValue = targetContainerColor, label = "PlayerCardContainerColor")

    Box(modifier = Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier
                .padding(vertical = 4.dp)
                .fillMaxWidth(),
            shape = cardShape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = border
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 64.dp)
                    .clip(cardShape)
                    .then(
                        if (isSpectator) {
                            Modifier
                        } else {
                            Modifier
                                .combinedClickable(
                                    role = Role.Checkbox,
                                    onLongClickLabel = playerOptionsLabel,
                                    onClick = onTogglePresence,
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showMenu = true
                                    }
                                )
                                .semantics { toggleableState = ToggleableState(isPresent) }
                        }
                    )
                    .padding(start = 2.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSpectator) {
                    // Crossfade suave em vez de troca abrupta do ícone quando o Administrador
                    // marca/desmarca presença remotamente (o Espectador só espelha esse estado).
                    AnimatedContent(
                        targetState = isPresent,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(220)) },
                        label = "PlayerCardPresenceIcon"
                    ) { present ->
                        Icon(
                            imageVector = if (present) Icons.Default.Check else Icons.Default.Person,
                            contentDescription = null,
                            tint = if (present) {
                                if (isGuaranteedNextMatch) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .padding(horizontal = 14.dp)
                                .size(20.dp)
                        )
                    }
                } else {
                    // Sem onCheckedChange: a linha inteira é o checkbox (um foco só no TalkBack).
                    Checkbox(
                        checked = isPresent,
                        onCheckedChange = null,
                        modifier = Modifier.padding(12.dp),
                        colors = CheckboxDefaults.colors(
                            checkedColor = if(isGuaranteedNextMatch) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                            uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (isLandscape && usesPositions) {
                        // Em paisagem, nomes longos jÃ¡ rolam via marquee; a quebra de linha dos
                        // selos nÃ£o se aplica aqui (a linha inteira jÃ¡ tem espaÃ§o ilimitado).
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                        ) {
                            Text(
                                text = player.name,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                            PlayerPositionBadges(
                                player = player,
                                usesPositions = true,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    } else {
                        PlayerNameWithPositionBadges(
                            player = player,
                            usesPositions = usesPositions,
                            nameFontWeight = FontWeight.Bold,
                            isPriority = player.isPriority,
                            priorityIconSize = with(LocalDensity.current) { MaterialTheme.typography.bodyMedium.fontSize.toDp() },
                            priorityTint = if (isGuaranteedNextMatch) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                        )
                    }
                    if (isRestingNextMatch) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(Res.drawable.zzz_rest),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(with(LocalDensity.current) { MaterialTheme.typography.bodyMedium.fontSize.toDp() })
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(Res.string.resting_next_match_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    if (showElo) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                modifier = Modifier.size(with(LocalDensity.current) { MaterialTheme.typography.bodyMedium.fontSize.toDp() })
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = EloCalculator.formatElo(player.elo),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    val actualGames = gamesPlayed ?: 0
                    val today = remember(locale) {
                        AppDateTime.todayIsoDate()
                    }
                    val hasToll =
                        player.dailyToll > 0 && (player.tollDate == targetDate || player.tollDate == today)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(Res.drawable.volei_manager_icon),
                            contentDescription = null,
                            modifier = Modifier.size(with(LocalDensity.current) { MaterialTheme.typography.bodyMedium.fontSize.toDp() })
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = actualGames.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (showToll && hasToll) {
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = "+${player.dailyToll}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        if (!isSpectator) {
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                offset = DpOffset(x = 16.dp, y = 0.dp)
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            if (isGuaranteedNextMatch) {
                                stringResource(Res.string.remove_next_match_guarantee)
                            } else {
                                stringResource(Res.string.guarantee_next_match)
                            }
                        )
                    },
                    onClick = { showMenu = false; onToggleGuaranteedNextMatch() },
                    leadingIcon = { Icon(Icons.Default.PlayArrow, null) }
                )
                if (onToggleRestNextMatch != null) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (isRestingNextMatch) Res.string.remove_rest_next_match else Res.string.rest_next_match
                                )
                            )
                        },
                        onClick = { showMenu = false; onToggleRestNextMatch() },
                        leadingIcon = { Icon(painterResource(Res.drawable.zzz_rest), null, modifier = Modifier.size(24.dp)) }
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.edit)) },
                    onClick = { showMenu = false; onEdit() },
                    leadingIcon = { Icon(Icons.Default.Edit, null) })
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(Res.string.delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = { showMenu = false; onDelete() },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Delete,
                            null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    })
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WaitingPlayerCard(
    index: Int,
    player: Player,
    showElo: Boolean,
    isResting: Boolean,
    usesPositions: Boolean = false,
    onClick: () -> Unit
) {
    val isLandscape = rememberIsLandscape()
    // In portrait every fillMaxWidth()/weight() below is skipped so the whole card hugs its
    // content (name + star/position badges); those only make sense to enable the landscape
    // marquee, which needs a fixed width range to scroll long names within.
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier
            .then(
                if (isLandscape) Modifier.widthIn(min = 120.dp, max = 220.dp) else Modifier
            )
            .clip(CardDefaults.shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .then(if (isLandscape) Modifier.fillMaxWidth() else Modifier)
                .heightIn(min = 60.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier
                    .then(if (isLandscape) Modifier.fillMaxWidth() else Modifier)
                    .padding(12.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "$index.",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 16.sp
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = if (isLandscape) Modifier.weight(1f) else Modifier) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .then(if (isLandscape) Modifier.fillMaxWidth() else Modifier)
                            .then(
                                if (isLandscape) {
                                    Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Text(
                            player.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = if (isLandscape) TextOverflow.Clip else TextOverflow.Ellipsis
                        )
                        if (usesPositions) {
                            PlayerPositionBadges(
                                player = player,
                                usesPositions = true,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        } else if (player.isPriority) {
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                Icons.Default.Star,
                                contentDescription = stringResource(Res.string.priority),
                                modifier = Modifier.size(with(LocalDensity.current) { MaterialTheme.typography.bodyMedium.fontSize.toDp() }),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isResting) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                painter = painterResource(Res.drawable.zzz_rest),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .offset(y = (-4).dp)
                                    .size(with(LocalDensity.current) { MaterialTheme.typography.bodyMedium.fontSize.toDp() })
                            )
                        }
                    }
                    if (showElo) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                modifier = Modifier.size(with(LocalDensity.current) { MaterialTheme.typography.bodyMedium.fontSize.toDp() }),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                EloCalculator.formatElo(player.elo),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * A button that fires [onClick] on confirmed tap (with haptic feedback),
 * or repeats it continuously while the finger is held down.
 * If [canRepeat] is provided and returns false, the repeat loop (and vibration) stops
 * until the user lifts and presses again.
 */
@Composable
fun RepeatingScoreButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    canRepeat: (() -> Boolean)? = null,
    initialDelayMs: Long = 400L,
    repeatDelayMs: Long = 80L,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val currentOnClick by rememberUpdatedState(onClick)
    val currentCanRepeat by rememberUpdatedState(canRepeat)
    val interactionSource = remember { MutableInteractionSource() }
    // Tracks whether the hold-repeat already fired, to avoid double-fire in onTap.
    var holdFired by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .indication(interactionSource, LocalIndication.current)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { offset ->
                        holdFired = false
                        var holdPress: PressInteraction.Press? = null
                        // launch runs concurrently while tryAwaitRelease() waits for finger up.
                        // coroutineScope {} creates a child scope tied to this suspend lambda.
                        coroutineScope {
                            val job = launch {
                                delay(initialDelayMs)
                                holdFired = true
                                // Show visual press state only when the hold action actually starts.
                                holdPress = PressInteraction.Press(offset)
                                interactionSource.emit(holdPress!!)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnClick()
                                while (currentCanRepeat?.invoke() != false) {
                                    delay(repeatDelayMs)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnClick()
                                }
                            }
                            val released = tryAwaitRelease()
                            job.cancel()
                            holdPress?.let { press ->
                                if (released) interactionSource.emit(PressInteraction.Release(press))
                                else interactionSource.emit(PressInteraction.Cancel(press))
                            }
                        }
                    },
                    // onTap only fires on a confirmed tap (not on scroll/drag),
                    // so the score only changes when the user actually taps the button.
                    onTap = { offset ->
                        if (!holdFired) {
                            val tapPress = PressInteraction.Press(offset)
                            interactionSource.tryEmit(tapPress)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnClick()
                            interactionSource.tryEmit(PressInteraction.Release(tapPress))
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}


/**
 * Faixa de sets da partida em melhor de 3/5 (Recreativo/Posições Fixas): placar em sets e as
 * parciais já fechadas, sempre do ponto de vista do Time A × Time B.
 */
@Composable
private fun MatchSetsStrip(
    sets: List<Pair<Int, Int>>,
    scoreA: Int,
    scoreB: Int,
    setsToWin: Int,
    nameA: String,
    nameB: String,
    familyA: com.bismarck.voleimanager.app.ui.theme.ColorFamily,
    familyB: com.bismarck.voleimanager.app.ui.theme.ColorFamily
) {
    val (setsA, setsB) = com.bismarck.voleimanager.app.util.TournamentEngine.setsWon(sets)
    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            stringResource(Res.string.match_sets_summary, sets.size + 1, setsA, setsB, setsToWin),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sets.forEachIndexed { index, (a, b) ->
                SetScoreChip(index + 1, if (a > b) nameA else nameB, "$a–$b", SetScoreChipState.CLOSED, winnerColors = if (a > b) familyA else familyB)
            }
            SetScoreChip(sets.size + 1, null, "$scoreA–$scoreB", SetScoreChipState.CURRENT)
        }
    }
}

internal enum class SetScoreChipState { CLOSED, CURRENT }

/**
 * Cartãozinho de um set: "SET 1", o time que venceu (uma linha, com reticências) e o placar.
 * O set encerrado usa a cor do card do time que venceu ([winnerColors]: Container / On Container);
 * o set em andamento tem só contorno e deixa a linha do vencedor em branco (mesma altura).
 */
@Composable
internal fun SetScoreChip(
    setNumber: Int,
    winnerName: String?,
    score: String,
    state: SetScoreChipState,
    winnerColors: com.bismarck.voleimanager.app.ui.theme.ColorFamily? = null
) {
    val (bg, fg) = when (state) {
        SetScoreChipState.CLOSED -> if (winnerColors != null) {
            winnerColors.colorContainer to winnerColors.onColorContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        }
        SetScoreChipState.CURRENT -> Color.Transparent to MaterialTheme.colorScheme.primary
    }
    val shape = RoundedCornerShape(12.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(min = 64.dp, max = 112.dp)
            .clip(shape)
            .background(bg)
            .then(if (state == SetScoreChipState.CURRENT) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(stringResource(Res.string.tournament_set_n, setNumber).uppercase(), style = MaterialTheme.typography.labelSmall, color = fg)
        Text(
            winnerName.orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(score, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = fg)
    }
}
