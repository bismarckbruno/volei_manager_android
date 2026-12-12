package com.bismarck.voleimanager.app.ui.tournament

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import com.bismarck.voleimanager.app.ui.theme.teamAccentColorFamily
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bismarck.voleimanager.app.data.model.GroupConfig
import com.bismarck.voleimanager.app.data.model.MatchFormat
import com.bismarck.voleimanager.app.data.model.Player
import com.bismarck.voleimanager.app.data.model.TOURNAMENT_SETUP_STEP_COUNT
import com.bismarck.voleimanager.app.data.model.TOURNAMENT_SETUP_STEP_FORMAT
import com.bismarck.voleimanager.app.data.model.TOURNAMENT_SETUP_STEP_PARTICIPANTS
import com.bismarck.voleimanager.app.data.model.TOURNAMENT_SETUP_STEP_PREVIEW
import com.bismarck.voleimanager.app.data.model.TOURNAMENT_SETUP_STEP_RULES
import com.bismarck.voleimanager.app.data.model.TOURNAMENT_SETUP_STEP_TEAMS
import com.bismarck.voleimanager.app.data.model.TournamentCalendar
import com.bismarck.voleimanager.app.data.model.TournamentFormat
import com.bismarck.voleimanager.app.resources.*
import com.bismarck.voleimanager.app.ui.components.PlayerPositionBadges
import com.bismarck.voleimanager.app.ui.components.WizardProgress
import com.bismarck.voleimanager.app.ui.viewmodel.TournamentTeamView
import com.bismarck.voleimanager.app.ui.viewmodel.TournamentView
import com.bismarck.voleimanager.app.ui.viewmodel.VoleiViewModel
import com.bismarck.voleimanager.app.util.EloCalculator
import com.bismarck.voleimanager.app.util.TournamentEngine
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Etapas do onboarding do grupo (nome e tipo) que vêm antes do assistente do campeonato. */
internal const val TOURNAMENT_ONBOARDING_OFFSET = 2

internal val WizardCardShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 38.dp, bottomEnd = 38.dp)

/** Card de etapa, no mesmo formato dos cards do onboarding de grupo. */
@Composable
internal fun WizardCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = WizardCardShape
    ) {
        Column(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
internal fun WizardQuestion(title: String, hint: String? = null) {
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    if (hint != null) {
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun WizardFooter(
    onBack: (() -> Unit)?,
    continueLabel: String,
    continueEnabled: Boolean = true,
    onContinue: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
            }
        } else {
            Spacer(Modifier.size(48.dp))
        }
        Button(onClick = onContinue, enabled = continueEnabled) { Text(continueLabel) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun OptionRow(
    label: String,
    selected: Boolean,
    icon: ImageVector?,
    onSelect: () -> Unit,
    description: String? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(32.dp))
            .clickable(onClick = onSelect)
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Spacer(Modifier.width(8.dp))
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(label, fontWeight = FontWeight.Medium)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Rótulo + seletor numérico −/+ em pílula (mesma linguagem do contador de placar). */
@Composable
internal fun StepperRow(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    description: String? = null,
    enabled: Boolean = true
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.Medium)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
        ) {
            IconButton(onClick = { onValueChange(value - 1) }, enabled = enabled && value > range.first) {
                Icon(Icons.Default.Remove, contentDescription = stringResource(Res.string.decrease_score), tint = MaterialTheme.colorScheme.primary)
            }
            Text(
                value.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(32.dp)
            )
            IconButton(onClick = { onValueChange(value + 1) }, enabled = enabled && value < range.last) {
                Icon(Icons.Default.Add, contentDescription = stringResource(Res.string.increase_score), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
internal fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, description: String? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.Medium)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> SegmentedChoice(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = value == selected,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                icon = { if (value == selected) Icon(Icons.Default.Check, null, Modifier.size(SegmentedButtonDefaults.IconSize)) }
            ) { Text(label, maxLines = 1) }
        }
    }
}

/**
 * Ação secundária dentro de um card do assistente. O destaque usa primaryContainer com borda primary (o
 * azul claro sozinho quase some no surfaceVariant do card); a outra ação é contornada em cinza.
 */
@Composable
internal fun WizardActionButton(icon: ImageVector, label: String, emphasized: Boolean, onClick: () -> Unit) {
    val content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label)
    }
    if (emphasized) {
        Button(
            onClick = onClick,
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            // Borda azul: o azul claro sozinho quase some no surfaceVariant do card.
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            content = content
        )
    } else {
        OutlinedButton(
            onClick = onClick,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            content = content
        )
    }
}

@Composable
internal fun WizardDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
}

// ----------------------------------------------------------------------------------------------
// Assistente
// ----------------------------------------------------------------------------------------------

@Composable
fun TournamentSetupWizard(viewModel: VoleiViewModel, showElo: Boolean, onAddPlayerRequest: () -> Unit = {}, isDarkTheme: Boolean = false) {
    val config by viewModel.currentGroupConfig.collectAsState()
    val hasPremiumForColors by viewModel.hasPremiumAccess.collectAsState()
    val isDarkThemeForColors = isDarkTheme
    val view by viewModel.tournament.view.collectAsState()
    val players by viewModel.currentGroupPlayers.collectAsState()
    val reserves by viewModel.tournament.reserves.collectAsState()
    val tm = viewModel.tournament
    val step = config.tournamentSetupStep.coerceIn(TOURNAMENT_SETUP_STEP_FORMAT, TOURNAMENT_SETUP_STEP_COUNT - 1)
    val stepLabels = listOf(
        stringResource(Res.string.tournament_step_format),
        stringResource(Res.string.tournament_step_rules),
        stringResource(Res.string.tournament_step_players),
        stringResource(Res.string.tournament_step_teams),
        stringResource(Res.string.tournament_step_preview)
    )
    var editingTeam by remember { mutableStateOf<TournamentTeamView?>(null) }
    var copyingPlayers by remember { mutableStateOf(false) }
    val platformActions = com.bismarck.voleimanager.app.ui.platform.LocalPlatformActions.current
    val selectedNow = players.count { config.participantIdSet.contains(it.id) }
    // O limite é o nº de times; quem ainda não estava escolhido passa a contar ao virar cabeça.
    val limitIfSelected = stringResource(Res.string.tournament_captain_limit, TournamentEngine.teamCountFor(selectedNow, config.teamSize))
    val limitIfNew = stringResource(Res.string.tournament_captain_limit, TournamentEngine.teamCountFor(selectedNow + 1, config.teamSize))
    if (copyingPlayers) {
        CopyPlayersFromGroupDialog(
            tm = tm,
            showElo = showElo,
            existingNames = players.map { it.name.trim().lowercase() }.toSet(),
            onDismiss = { copyingPlayers = false }
        )
    }

    editingTeam?.let { team ->
        val current = view.teams.firstOrNull { it.id == team.id } ?: team
        TournamentTeamEditSheet(
            team = current,
            allTeams = view.teams,
            reserves = reserves,
            usesPositions = config.type.usesPositions,
            showElo = showElo,
            tournamentStarted = config.tournamentStarted,
            onDismiss = { editingTeam = null },
            onSave = { name, seed, color ->
                tm.updateTeam(current.id, name, seed)
                if (color != current.accent) tm.updateTeamColor(current.id, color)
                editingTeam = null
            },
            onRemovePlayer = { tm.movePlayer(it.id, null) },
            onAddPlayer = { tm.movePlayer(it.id, current.id) },
            onMovePlayer = { player, target, swapWith -> tm.movePlayer(player.id, target, swapWith) },
            onDeleteTeam = { tm.deleteTeam(current.id); editingTeam = null },
            colorUnlocked = hasPremiumForColors,
            isDarkTheme = isDarkThemeForColors,
            onLockedColorClick = {
                viewModel.logPaywallShown("team_color")
                viewModel.navigateTo(com.bismarck.voleimanager.app.ui.viewmodel.Screen.CLOUD_SYNC)
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            // Continuação do onboarding do grupo (nome e tipo): um passo a passo só, de 7 etapas.
            WizardProgress(
                step = TOURNAMENT_ONBOARDING_OFFSET + step + 1,
                total = TOURNAMENT_ONBOARDING_OFFSET + TOURNAMENT_SETUP_STEP_COUNT,
                label = stepLabels[step]
            )
        }
        when (step) {
            TOURNAMENT_SETUP_STEP_FORMAT -> item {
                FormatStep(
                    config,
                    tm = tm,
                    onBack = { viewModel.returnCurrentGroupOnboardingToGroupTypeStep() },
                    onNext = { tm.goToSetupStep(step + 1) }
                )
            }
            TOURNAMENT_SETUP_STEP_RULES -> item { RulesStep(config, tm = tm, onBack = { tm.goToSetupStep(step - 1) }, onNext = { tm.goToSetupStep(step + 1) }) }
            TOURNAMENT_SETUP_STEP_PARTICIPANTS -> participantsStep(
                config = config,
                players = players,
                showElo = showElo,
                onToggle = { tm.toggleParticipant(it.id) },
                onToggleCaptain = { player ->
                    if (!tm.toggleCaptain(player.id)) {
                        platformActions.showToast(if (config.participantIdSet.contains(player.id)) limitIfSelected else limitIfNew)
                    }
                },
                onSetAll = { ids, sel -> tm.setParticipants(ids, sel) },
                onAddPlayer = onAddPlayerRequest,
                onCopyFromGroup = { copyingPlayers = true },
                onBack = { tm.goToSetupStep(step - 1) },
                onNext = {
                    if (view.teams.isEmpty()) tm.drawTeams()
                    tm.goToSetupStep(step + 1)
                }
            )
            TOURNAMENT_SETUP_STEP_TEAMS -> teamsStep(
                view = view,
                reserves = reserves,
                config = config,
                showElo = showElo,
                onRedraw = { tm.drawTeams() },
                onAddTeam = { tm.addEmptyTeam() },
                onEditTeam = { editingTeam = it },
                onBack = { tm.goToSetupStep(step - 1) },
                onNext = { tm.goToSetupStep(step + 1) }
            )
            TOURNAMENT_SETUP_STEP_PREVIEW -> item {
                PreviewStep(view = view, config = config, onBack = { tm.goToSetupStep(step - 1) }, onStart = { tm.startTournament() })
            }
        }
    }
}

@Composable
private fun FormatStep(config: GroupConfig, tm: com.bismarck.voleimanager.app.ui.viewmodel.TournamentManager, onBack: () -> Unit, onNext: () -> Unit) {
    val format = config.tournamentFormatOrDefault
    WizardCard {
        WizardQuestion(stringResource(Res.string.tournament_format_question), stringResource(Res.string.tournament_format_hint))
        OptionRow(stringResource(Res.string.tournament_format_knockout), format == TournamentFormat.KNOCKOUT, Icons.Default.AccountTree, { tm.setFormat(TournamentFormat.KNOCKOUT) }, stringResource(Res.string.tournament_format_knockout_desc))
        OptionRow(stringResource(Res.string.tournament_format_round_robin), format == TournamentFormat.ROUND_ROBIN, Icons.Default.TableRows, { tm.setFormat(TournamentFormat.ROUND_ROBIN) }, stringResource(Res.string.tournament_format_round_robin_desc))
        OptionRow(stringResource(Res.string.tournament_format_groups), format == TournamentFormat.GROUPS_KNOCKOUT, Icons.Default.GridView, { tm.setFormat(TournamentFormat.GROUPS_KNOCKOUT) }, stringResource(Res.string.tournament_format_groups_desc))
        WizardDivider()
        WizardQuestion(stringResource(Res.string.tournament_calendar_question))
        SegmentedChoice(
            listOf(
                TournamentCalendar.SINGLE_DAY to stringResource(Res.string.tournament_calendar_single_day),
                TournamentCalendar.LEAGUE to stringResource(Res.string.tournament_calendar_league)
            ),
            config.calendar
        ) { tm.setCalendar(it) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (config.calendar == TournamentCalendar.LEAGUE) Icons.Default.CalendarMonth else Icons.Default.Today,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(if (config.calendar == TournamentCalendar.LEAGUE) Res.string.tournament_calendar_league_desc else Res.string.tournament_calendar_single_day_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        WizardFooter(onBack = onBack, continueLabel = stringResource(Res.string.continue_word), onContinue = {
            if (config.tournamentFormat == null) tm.setFormat(format)
            onNext()
        })
    }
}

@Composable
private fun RulesStep(
    config: GroupConfig,
    tm: com.bismarck.voleimanager.app.ui.viewmodel.TournamentManager,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val format = config.tournamentFormatOrDefault
    WizardCard {
        WizardQuestion(stringResource(Res.string.tournament_rules_question), stringResource(Res.string.tournament_rules_hint))
        SegmentedChoice(
            listOf(
                MatchFormat.BO1 to stringResource(Res.string.tournament_bo1),
                MatchFormat.BO3 to stringResource(Res.string.tournament_bo3),
                MatchFormat.BO5 to stringResource(Res.string.tournament_bo5)
            ),
            config.format
        ) { tm.setMatchFormat(it) }
        StepperRow(
            label = stringResource(Res.string.tournament_set_points),
            value = config.regularSetPoints,
            onValueChange = tm::setRegularSetPoints,
            range = 5..50
        )
        if (config.format != MatchFormat.BO1) {
            StepperRow(
                label = stringResource(Res.string.tournament_tiebreak_points),
                description = stringResource(Res.string.tournament_tiebreak_points_desc),
                value = config.tiebreakSetPoints,
                onValueChange = tm::setTiebreakSetPoints,
                range = 5..50
            )
        }
        StepperRow(
            label = stringResource(Res.string.players_per_team, config.teamSize),
            value = config.teamSize,
            onValueChange = tm::setTeamSize,
            range = config.type.teamSizeRange,
            description = stringResource(Res.string.tournament_team_size_desc)
        )
        if (format.hasStandings) {
            WizardDivider()
            WizardQuestion(stringResource(if (format == TournamentFormat.GROUPS_KNOCKOUT) Res.string.tournament_group_stage else Res.string.tournament_format_round_robin))
            if (format == TournamentFormat.GROUPS_KNOCKOUT) {
                StepperRow(stringResource(Res.string.tournament_group_count), config.tournamentGroupCount, tm::setGroupCount, 1..8)
                StepperRow(
                    stringResource(Res.string.tournament_qualifiers_per_group),
                    config.qualifiersPerGroup,
                    tm::setQualifiersPerGroup,
                    1..8,
                    description = stringResource(Res.string.tournament_qualifiers_desc)
                )
            }
            SwitchRow(
                stringResource(Res.string.tournament_double_round_robin),
                config.doubleRoundRobin,
                tm::setDoubleRoundRobin,
                stringResource(Res.string.tournament_double_round_robin_desc)
            )
        }
        if (format.hasKnockout) {
            WizardDivider()
            WizardQuestion(stringResource(Res.string.tournament_format_knockout))
            SwitchRow(
                stringResource(Res.string.tournament_third_place),
                config.thirdPlaceMatch,
                tm::setThirdPlaceMatch,
                stringResource(Res.string.tournament_third_place_desc)
            )
        }
        WizardFooter(onBack = onBack, continueLabel = stringResource(Res.string.continue_word), onContinue = onNext)
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.participantsStep(
    config: GroupConfig,
    players: List<Player>,
    showElo: Boolean,
    onToggle: (Player) -> Unit,
    onToggleCaptain: (Player) -> Unit,
    onSetAll: (List<Int>, Boolean) -> Unit,
    onAddPlayer: () -> Unit,
    onCopyFromGroup: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val selected = config.participantIdSet
    val selectedCount = players.count { selected.contains(it.id) }
    val teamCount = TournamentEngine.teamCountFor(selectedCount, config.teamSize)
    val captains = config.captainIdSet.filter { id -> players.any { it.id == id } && selected.contains(id) }
    // Quem sobra entra nos times (alguns ficam com um a mais), não vira reserva.
    val leftover = if (teamCount >= 2) selectedCount - teamCount * config.teamSize else 0
    item {
        WizardCard {
            WizardQuestion(
                stringResource(Res.string.tournament_players_question),
                stringResource(Res.string.tournament_players_summary, selectedCount, teamCount, config.teamSize) +
                    (if (leftover > 0) " " + pluralStringResource(Res.plurals.tournament_players_leftover, leftover, leftover) else "")
            )
            if (players.isNotEmpty()) {
                Row(verticalAlignment = Alignment.Top) {
                    CaptainBadge(Modifier.padding(top = 2.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(Res.string.tournament_captains_hint, captains.size, teamCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (players.isEmpty()) {
                Text(stringResource(Res.string.tournament_players_empty_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // Um botão embaixo do outro: cabe numa linha só mesmo com fonte grande (acessibilidade).
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WizardActionButton(Icons.Default.PersonAdd, stringResource(Res.string.tournament_new_player), emphasized = true, onClick = onAddPlayer)
                WizardActionButton(Icons.Default.ContentCopy, stringResource(Res.string.tournament_copy_from_group), emphasized = false, onClick = onCopyFromGroup)
            }
            WizardFooter(
                onBack = onBack,
                continueLabel = stringResource(Res.string.tournament_draw_teams),
                continueEnabled = teamCount >= 2,
                onContinue = onNext
            )
        }
    }
    if (players.isNotEmpty()) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.tournament_selected_of, selectedCount, players.size),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                val allSelected = selectedCount == players.size
                TextButton(onClick = { onSetAll(players.map { it.id }, !allSelected) }) {
                    Text(stringResource(if (allSelected) Res.string.tournament_clear_selection else Res.string.tournament_select_all))
                }
            }
        }
        items(players, key = { it.id }) { p ->
            ParticipantRow(
                player = p,
                selected = selected.contains(p.id),
                isCaptain = p.id in captains,
                usesPositions = config.type.usesPositions,
                showElo = showElo,
                onClick = { onToggle(p) },
                onLongClick = { onToggleCaptain(p) }
            )
        }
    }
}

/** Selo "C" de cabeça de time (como a braçadeira de capitão). */
@Composable
internal fun CaptainBadge(modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.tournament_captain)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clearAndSetSemantics { contentDescription = label }
            .size(18.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.tertiary)
    ) {
        Text(
            "C",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onTertiary
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ParticipantRow(
    player: Player,
    selected: Boolean,
    isCaptain: Boolean,
    usesPositions: Boolean,
    showElo: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val captainActionLabel = stringResource(if (isCaptain) Res.string.tournament_captain_unmark else Res.string.tournament_captain_mark)
    val shape = RoundedCornerShape(12.dp)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
        ),
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(shape)
                .combinedClickable(
                    role = Role.Checkbox,
                    onLongClickLabel = captainActionLabel,
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .semantics { toggleableState = ToggleableState(selected) }
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // A linha é o checkbox: um foco só no TalkBack.
            Checkbox(checked = selected, onCheckedChange = null, modifier = Modifier.padding(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(player.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (isCaptain) {
                        Spacer(Modifier.width(6.dp))
                        CaptainBadge()
                    }
                    if (usesPositions) {
                        PlayerPositionBadges(player, usesPositions = true, modifier = Modifier.padding(start = 6.dp))
                    } else if (player.isPriority) {
                        Icon(Icons.Default.Star, contentDescription = stringResource(Res.string.priority), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp).size(14.dp))
                    }
                }
            }
            if (showElo) {
                Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
                Text(EloCalculator.formatElo(player.elo), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.teamsStep(
    view: TournamentView,
    reserves: List<Player>,
    config: GroupConfig,
    showElo: Boolean,
    onRedraw: () -> Unit,
    onAddTeam: () -> Unit,
    onEditTeam: (TournamentTeamView) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val teams = view.teams
    val playersInTeams = teams.sumOf { it.members.size }
    val eloSpread = teams.filter { it.members.isNotEmpty() }.map { it.averageElo }.let { if (it.size < 2) 0.0 else it.max() - it.min() }
    item {
        WizardCard {
            WizardQuestion(
                stringResource(Res.string.tournament_teams_summary, teams.size, playersInTeams),
                if (showElo && teams.size >= 2) stringResource(Res.string.tournament_teams_elo_spread, EloCalculator.formatElo(eloSpread))
                else stringResource(Res.string.tournament_teams_hint)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WizardActionButton(Icons.Default.Shuffle, stringResource(Res.string.tournament_redraw), emphasized = true, onClick = onRedraw)
                WizardActionButton(Icons.Default.Add, stringResource(Res.string.tournament_add_team), emphasized = false, onClick = onAddTeam)
            }
            WizardFooter(
                onBack = onBack,
                continueLabel = stringResource(Res.string.continue_word),
                continueEnabled = teams.count { it.members.isNotEmpty() } >= 2,
                onContinue = onNext
            )
        }
    }
    items(teams, key = { it.id }) { team ->
        TournamentTeamCard(team, showElo = showElo, onClick = { onEditTeam(team) })
    }
    if (reserves.isNotEmpty()) {
        item {
            Text(
                stringResource(Res.string.tournament_reserves, reserves.size),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                reserves.joinToString(", ") { it.name },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Time do campeonato: cabeça de chave, nome, Elo médio e jogadores. */
@Composable
internal fun TournamentTeamCard(team: TournamentTeamView, showElo: Boolean, onClick: (() -> Unit)?) {
    val shape = RoundedCornerShape(12.dp)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.fillMaxWidth().clip(shape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                team.seed?.let { SeedChip(it) ; Spacer(Modifier.width(8.dp)) }
                team.accent?.let { accent ->
                    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                    Box(Modifier.size(12.dp).clip(CircleShape).background(teamAccentColorFamily(accent, dark).color))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    tournamentTeamName(team),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (showElo && team.members.isNotEmpty()) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(2.dp))
                    Text(EloCalculator.formatElo(team.averageElo), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (onClick != null) {
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Default.Edit, contentDescription = stringResource(Res.string.edit), modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                if (team.members.isEmpty()) stringResource(Res.string.tournament_team_empty) else team.members.joinToString(", ") { it.name },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun SeedChip(seed: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(start = 6.dp, end = 8.dp, top = 2.dp, bottom = 2.dp)
    ) {
        Icon(Icons.Default.Star, contentDescription = stringResource(Res.string.tournament_seed), tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(2.dp))
        Text(seed.toString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
    }
}

@Composable
private fun PreviewStep(view: TournamentView, config: GroupConfig, onBack: () -> Unit, onStart: () -> Unit) {
    val teams = view.teams.filter { it.members.isNotEmpty() }
    val seeded = teams.sortedWith(
        compareBy<TournamentTeamView> { it.seed ?: Int.MAX_VALUE }.thenByDescending { it.averageElo }.thenBy { it.key }
    )
    val ids = seeded.map { it.id }
    val format = config.tournamentFormatOrDefault
    val groupCount = TournamentEngine.coerceGroupCount(teams.size, config.tournamentGroupCount)
    val qualifiers = TournamentEngine.coerceQualifiers(teams.size, groupCount, config.qualifiersPerGroup)
    val plan = when (format) {
        TournamentFormat.KNOCKOUT -> TournamentEngine.planKnockout(ids, config.thirdPlaceMatch)
        TournamentFormat.ROUND_ROBIN -> TournamentEngine.planRoundRobin(ids, config.doubleRoundRobin)
        TournamentFormat.GROUPS_KNOCKOUT -> TournamentEngine.planGroupStage(TournamentEngine.assignPools(ids, groupCount), groupCount, config.doubleRoundRobin)
    }
    val knockoutAfterGroups = if (format == TournamentFormat.GROUPS_KNOCKOUT) {
        TournamentEngine.planKnockout(List<Int?>(groupCount * qualifiers) { it }, config.thirdPlaceMatch).count { !it.isBye }
    } else 0
    val matchCount = plan.count { !it.isBye } + knockoutAfterGroups
    WizardCard {
        WizardQuestion(
            stringResource(Res.string.tournament_preview_title),
            stringResource(Res.string.tournament_preview_summary, teams.size, matchCount)
        )
        when (format) {
            TournamentFormat.GROUPS_KNOCKOUT -> {
                val pools = TournamentEngine.assignPools(ids, groupCount)
                (0 until groupCount).forEach { pool ->
                    Text(poolName(pool), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(
                        seeded.filter { pools[it.id] == pool }.map { tournamentTeamNamePlain(it) }.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Text(
                    stringResource(Res.string.tournament_preview_groups_rule, qualifiers),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TournamentFormat.KNOCKOUT -> {
                plan.filter { it.roundIndex == 0 && it.phase == com.bismarck.voleimanager.app.data.model.TournamentPhase.KNOCKOUT }.forEach { m ->
                    val home = seeded.firstOrNull { it.id == m.homeTeamId }
                    val away = seeded.firstOrNull { it.id == m.awayTeamId }
                    Text(
                        if (m.isBye) stringResource(Res.string.tournament_bye_line, tournamentTeamNamePlain(home ?: away))
                        else "${tournamentTeamNamePlain(home)}  ×  ${tournamentTeamNamePlain(away)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            TournamentFormat.ROUND_ROBIN -> {
                seeded.forEachIndexed { i, t -> Text("${i + 1}. ${tournamentTeamNamePlain(t)}", style = MaterialTheme.typography.bodyMedium) }
            }
        }
        Text(stringResource(Res.string.tournament_preview_lock_warning), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        WizardFooter(
            onBack = onBack,
            continueLabel = stringResource(Res.string.tournament_start),
            continueEnabled = teams.size >= 2,
            onContinue = onStart
        )
    }
}

/**
 * Copia jogadores de outro grupo para o campeonato: primeiro escolhe o grupo, depois quem vem
 * (nome, Elo atual, prioridade e posições). Quem já existe aqui com o mesmo nome não é duplicado.
 */
@Composable
internal fun CopyPlayersFromGroupDialog(
    tm: com.bismarck.voleimanager.app.ui.viewmodel.TournamentManager,
    showElo: Boolean,
    /** Nomes (minúsculos, sem espaços nas pontas) que já existem neste grupo: aparecem inativos. */
    existingNames: Set<String> = emptySet(),
    onDismiss: () -> Unit
) {
    var groups by remember { mutableStateOf<List<String>?>(null) }
    var sourceGroup by remember { mutableStateOf<String?>(null) }
    var sourcePlayers by remember { mutableStateOf<List<Player>>(emptyList()) }
    var checked by remember { mutableStateOf(emptySet<Int>()) }
    androidx.compose.runtime.LaunchedEffect(Unit) { groups = tm.groupsToCopyFrom() }
    androidx.compose.runtime.LaunchedEffect(sourceGroup) {
        val g = sourceGroup
        sourcePlayers = if (g == null) emptyList() else tm.playersOfGroup(g)
        checked = emptySet()
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                sourceGroup?.let { stringResource(Res.string.tournament_copy_from_named_group, it) }
                    ?: stringResource(Res.string.tournament_copy_from_group)
            )
        },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                val g = sourceGroup
                if (g == null) {
                    val list = groups
                    when {
                        list == null -> Unit
                        list.isEmpty() -> Text(stringResource(Res.string.tournament_copy_no_groups), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        else -> {
                            Text(stringResource(Res.string.tournament_copy_choose_group), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            list.forEach { name -> OptionRow(name, selected = false, icon = null, onSelect = { sourceGroup = name }) }
                        }
                    }
                } else {
                    // Quem já está neste grupo (mesmo nome) não é copiado de novo: aparece inativo.
                    val alreadyHere = sourcePlayers.filter { it.name.trim().lowercase() in existingNames }.map { it.id }.toSet()
                    val copiable = sourcePlayers.filter { it.id !in alreadyHere }
                    if (copiable.isEmpty() && sourcePlayers.isNotEmpty()) {
                        Text(
                            stringResource(Res.string.tournament_copy_all_already_here),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    } else {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(Res.string.tournament_selected_of, checked.size, copiable.size),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.weight(1f)
                            )
                            val all = copiable.isNotEmpty() && checked.size == copiable.size
                            TextButton(onClick = { checked = if (all) emptySet() else copiable.map { it.id }.toSet() }) {
                                Text(stringResource(if (all) Res.string.tournament_clear_selection else Res.string.tournament_select_all))
                            }
                        }
                    }
                    val alreadyLabel = stringResource(Res.string.tournament_copy_already_here)
                    // Copiáveis primeiro; os que já estão no grupo vão para o fim da lista.
                    (copiable + sourcePlayers.filter { it.id in alreadyHere }).forEach { p ->
                        val inactive = p.id in alreadyHere
                        val isChecked = inactive || checked.contains(p.id)
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                                .toggleable(
                                    value = isChecked,
                                    enabled = !inactive,
                                    role = Role.Checkbox,
                                    onValueChange = { checked = if (it) checked + p.id else checked - p.id }
                                )
                                .alpha(if (inactive) 0.38f else 1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = isChecked, onCheckedChange = null, enabled = !inactive, modifier = Modifier.padding(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (inactive) {
                                    Text(alreadyLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (showElo) {
                                Text(EloCalculator.formatElo(p.elo), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (sourceGroup != null) {
                Button(
                    enabled = checked.isNotEmpty(),
                    onClick = {
                        tm.copyPlayersFromGroup(sourcePlayers.filter { checked.contains(it.id) })
                        onDismiss()
                    }
                ) { Text(stringResource(Res.string.tournament_copy_n_players, checked.size)) }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (sourceGroup != null) sourceGroup = null else onDismiss() }) {
                Text(
                    stringResource(if (sourceGroup != null) Res.string.back else Res.string.cancel),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}
