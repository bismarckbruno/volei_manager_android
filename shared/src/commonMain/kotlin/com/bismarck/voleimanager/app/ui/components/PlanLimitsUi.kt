package com.bismarck.voleimanager.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bismarck.voleimanager.app.resources.*
import com.bismarck.voleimanager.app.ui.viewmodel.VoleiViewModel
import com.bismarck.voleimanager.app.util.FreePlanLimits
import com.bismarck.voleimanager.app.util.GroupLimitKind
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Benefícios do Premium repetidos nos avisos de limite (uma linha cada, com marca de check). */
@Composable
private fun PremiumBenefits() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            stringResource(Res.string.plan_benefit_unlimited_groups),
            stringResource(Res.string.plan_benefit_live),
            stringResource(Res.string.plan_benefit_cloud)
        ).forEach { line ->
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Aparece ao tentar criar um grupo além do plano grátis: o motivo e o que o Premium dá. */
@Composable
fun GroupLimitPaywallDialog(kind: GroupLimitKind, trialDays: Int = 0, onSeePremium: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.plan_limit_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    when (kind) {
                        GroupLimitKind.ROTATING -> stringResource(Res.string.plan_limit_rotating, FreePlanLimits.MAX_ROTATING_GROUPS)
                        GroupLimitKind.TOURNAMENT -> stringResource(Res.string.plan_limit_tournament)
                    }
                )
                Text(stringResource(Res.string.plan_limit_premium_gives), fontWeight = FontWeight.Bold)
                PremiumBenefits()
            }
        },
        confirmButton = { Button(onClick = onSeePremium) { Text(premiumCtaLabel(trialDays)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.plan_not_now), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

/** Rótulo do botão que leva ao Premium: com teste grátis disponível, convida a testar. */
@Composable
fun premiumCtaLabel(trialDays: Int): String =
    if (trialDays > 0) stringResource(Res.string.plan_try_free_days, trialDays) else stringResource(Res.string.plan_see_premium)

/**
 * Oferta num momento bom: depois da 3ª partida do dia (placar ao vivo para o grupo) ou no fim de
 * um campeonato. Aparece no máximo uma vez por momento (o ViewModel controla a frequência).
 */
@Composable
fun PremiumMomentDialog(moment: com.bismarck.voleimanager.app.ui.viewmodel.PremiumMoment, trialDays: Int, onSeePremium: () -> Unit, onDismiss: () -> Unit) {
    val live = moment == com.bismarck.voleimanager.app.ui.viewmodel.PremiumMoment.LIVE_AFTER_MATCHES
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (live) Res.string.moment_live_title else Res.string.moment_tournament_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(if (live) Res.string.moment_live_body else Res.string.moment_tournament_body))
                PremiumBenefits()
                if (trialDays > 0) {
                    Text(stringResource(Res.string.plan_trial_note, trialDays), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { Button(onClick = onSeePremium) { Text(premiumCtaLabel(trialDays)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.plan_not_now), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

/** Destaque do teste grátis na tela Premium (só aparece quando a Play oferece o teste). */
@Composable
fun FreeTrialHighlight(trialDays: Int) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(Res.string.plan_try_free_days, trialDays), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(stringResource(Res.string.plan_trial_note, trialDays), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

/** Aviso enquanto corre a carência (ou depois dela) de que grupos ficam somente leitura. */
@Composable
fun PlanGraceBanner(daysLeft: Int, groupsAtRisk: Int, onSubscribe: () -> Unit, onChooseGroups: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.plan_grace_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
            Text(
                pluralStringResource(Res.plurals.plan_grace_days, daysLeft, daysLeft) + " " +
                    pluralStringResource(Res.plurals.plan_grace_groups, groupsAtRisk, groupsAtRisk),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSubscribe) { Text(stringResource(Res.string.plan_resubscribe)) }
                OutlinedButton(onClick = onChooseGroups) { Text(stringResource(Res.string.plan_choose_groups)) }
            }
        }
    }
}

/** Grupo somente leitura: ver o histórico e exportar o backup, sem jogar. Nada é apagado. */
@Composable
fun LockedGroupCard(onSubscribe: () -> Unit, onChooseGroups: () -> Unit, onExport: () -> Unit, onOpenHistory: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Card(
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                Text(stringResource(Res.string.plan_locked_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(stringResource(Res.string.plan_locked_desc), style = MaterialTheme.typography.bodyMedium)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onSubscribe) { Text(stringResource(Res.string.plan_resubscribe)) }
                    OutlinedButton(onClick = onChooseGroups) { Text(stringResource(Res.string.plan_choose_groups)) }
                    OutlinedButton(onClick = onOpenHistory) { Text(stringResource(Res.string.plan_open_history)) }
                    OutlinedButton(onClick = onExport) { Text(stringResource(Res.string.plan_export_backup)) }
                }
            }
        }
    }
}

/** Escolhe quais grupos continuam ativos sem Premium (por tipo de limite). */
@Composable
fun ChoosePlanGroupsDialog(
    choices: List<VoleiViewModel.PlanGroupChoice>,
    onConfirm: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var active by remember(choices) { mutableStateOf(choices.flatMap { it.active }.toSet()) }
    val valid = choices.all { c -> c.groups.count { it in active } == c.allowed }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.plan_choose_groups)) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.plan_choose_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                choices.forEach { c ->
                    val count = c.groups.count { it in active }
                    Text(
                        stringResource(
                            if (c.kind == GroupLimitKind.ROTATING) Res.string.plan_choose_rotating else Res.string.plan_choose_tournament,
                            count, c.allowed
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (count == c.allowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    c.groups.forEach { name ->
                        val checked = name in active
                        val canCheck = checked || count < c.allowed
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                                .toggleable(value = checked, enabled = canCheck, role = Role.Checkbox) {
                                    active = if (it) active + name else active - name
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null, enabled = canCheck, modifier = Modifier.padding(12.dp))
                            Text(name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        },
        confirmButton = { Button(enabled = valid, onClick = { onConfirm(active) }) { Text(stringResource(Res.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

/** Texto da tela de assinatura: o que acontece com os grupos se a assinatura acabar. */
@Composable
fun PlanTermsNote() {
    Text(
        stringResource(Res.string.plan_terms_note, FreePlanLimits.MAX_ROTATING_GROUPS, FreePlanLimits.GRACE_DAYS),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
