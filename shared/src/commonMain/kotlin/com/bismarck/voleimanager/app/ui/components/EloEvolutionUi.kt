package com.bismarck.voleimanager.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bismarck.voleimanager.app.resources.*
import com.bismarck.voleimanager.app.ui.formatLocalizedDate
import com.bismarck.voleimanager.app.util.AppDateTime
import com.bismarck.voleimanager.app.util.EloEvolution
import com.bismarck.voleimanager.app.util.EloPoint
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private fun eloText(value: Double): String = value.roundToInt().toString()

private fun signedEloText(value: Double): String {
    val rounded = value.roundToInt()
    return if (rounded > 0) "+$rounded" else rounded.toString()
}

/** Exemplo fixo mostrado (esmaecido) atrás do convite ao Premium, sem revelar dados reais. */
private val sampleEvolution: EloEvolution = listOf(1200.0, 1216.0, 1201.0, 1218.0, 1233.0, 1219.0, 1236.0, 1251.0)
    .map { EloPoint("", it, null) }
    .let { EloEvolution.of(it) }

/**
 * Evolução do Elo de um jogador (Premium): gráfico de linha, uma marca por partida, e os números
 * de início, atual, pico e menor. Sem Premium, mostra um exemplo esmaecido com o convite.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerEloEvolutionSheet(
    playerName: String,
    evolution: EloEvolution?,
    unlocked: Boolean,
    trialDays: Int,
    onSeePremium: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, contentWindowInsets = { WindowInsets(0, 0, 0, 0) }) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Período: Recente (últimos 30 dias, mín. 10 partidas; padrão) ou Tudo. O seletor só
            // aparece quando o recente é menor que o histórico; senão os dois seriam iguais.
            var recentOnly by remember { mutableStateOf(true) }
            val todayIso = remember { AppDateTime.todayIsoDate() }
            val recentEvolution = remember(evolution, todayIso) { evolution?.recent(todayIso) }
            val canSwitchPeriod = unlocked && evolution != null && recentEvolution != null &&
                recentEvolution.points.size < evolution.points.size
            val isRecentPeriod = canSwitchPeriod && recentOnly
            val shownEvolution = if (isRecentPeriod) recentEvolution else evolution
            val recentByMinimum = isRecentPeriod && evolution?.recentUsesMinimum(todayIso) == true
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.elo_evolution_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (canSwitchPeriod) {
                    EloPeriodToggle(recent = recentOnly, onToggle = { recentOnly = !recentOnly })
                }
            }
            Text(playerName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            when {
                !unlocked -> LockedEloEvolution(trialDays, onSeePremium)
                shownEvolution == null || !shownEvolution.hasEnoughData -> Text(
                    stringResource(Res.string.elo_evolution_not_enough),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                else -> {
                    // Seleção compartilhada: a variação compara o ponto escolhido com a média do período.
                    var selected by remember(shownEvolution) { mutableStateOf<Int?>(null) }
                    EloStatsRow(shownEvolution)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    EloLineChart(shownEvolution, selected = selected, onSelect = { selected = it })
                    Text(
                        when {
                            recentByMinimum -> stringResource(Res.string.elo_evolution_note_recent, EloEvolution.RECENT_MIN_MATCHES)
                            isRecentPeriod -> stringResource(Res.string.elo_evolution_note_recent_days, EloEvolution.RECENT_DAYS)
                            else -> stringResource(Res.string.elo_evolution_note_all)
                        } + " " +
                            stringResource(Res.string.elo_evolution_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LockedEloEvolution(trialDays: Int, onSeePremium: () -> Unit) {
    Box(contentAlignment = Alignment.Center) {
        Column(Modifier.alpha(0.25f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EloStatsRow(sampleEvolution)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            EloLineChart(sampleEvolution, selected = null, onSelect = null)
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Column(
                Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(Res.string.elo_evolution_locked),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Button(onClick = onSeePremium) { Text(premiumCtaLabel(trialDays)) }
            }
        }
    }
}

/** Troca o período com um toque: mostra o período atual ("Recente" ou "Tudo") e o ícone de troca. */
@Composable
private fun EloPeriodToggle(recent: Boolean, onToggle: () -> Unit) {
    val label = stringResource(if (recent) Res.string.elo_evolution_period_recent else Res.string.elo_evolution_period_all)
    val switchLabel = stringResource(Res.string.elo_evolution_period_switch)
    AssistChip(
        onClick = onToggle,
        label = { Text(label) },
        leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize)) },
        modifier = Modifier.semantics { onClick(label = switchLabel) { onToggle(); true } }
    )
}

@Composable
/** Dados do período; a variação fica junto do ponto escolhido, acima do gráfico. */
private fun EloStatsRow(evolution: EloEvolution) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        EloStat(stringResource(Res.string.elo_evolution_peak), eloText(evolution.peak))
        EloStat(stringResource(Res.string.elo_evolution_low), eloText(evolution.low))
        EloStat(stringResource(Res.string.elo_evolution_average), eloText(evolution.average))
        EloStat(stringResource(Res.string.elo_evolution_current), eloText(evolution.current))
    }
}

@Composable
private fun EloStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Linha única (2dp, cor primária) com grade recessiva em três níveis (menor, meio, pico) e marca
 * no último ponto. Tocar ou arrastar seleciona a partida mais próxima e mostra Elo e data acima.
 */
@Composable
private fun EloLineChart(evolution: EloEvolution, selected: Int?, onSelect: ((Int) -> Unit)?) {
    val points = evolution.points
    val interactive = onSelect != null
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val surfaceColor = MaterialTheme.colorScheme.surface
    val labelStyle = MaterialTheme.typography.labelSmall
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val chartDescription = stringResource(
        Res.string.elo_evolution_chart_description,
        points.size, eloText(evolution.average), eloText(evolution.current), eloText(evolution.peak), eloText(evolution.low)
    )
    // A média do período sempre fica entre o menor e o pico, então a escala é só a dos dados.
    val average = evolution.average
    val axisTop = evolution.peak
    val axisBottom = evolution.low

    val shown = selected?.let { points.getOrNull(it) } ?: points.last()
    val shownIndex = selected ?: points.lastIndex
    // Ponto escolhido (ou o mais recente) à esquerda, com "Partida N · data" sempre abaixo; à
    // direita, a variação contra a média do período no mesmo estilo. A coluna da variação tem largura
    // fixa (a do maior valor plausível), centrada, para o rótulo não andar quando o valor muda.
    val bigStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
    val subStyle = MaterialTheme.typography.bodySmall
    val changeLabel = stringResource(Res.string.elo_evolution_change)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val changeColumnWidth = with(density) {
        maxOf(
            textMeasurer.measure("+8888", bigStyle).size.width,
            textMeasurer.measure(changeLabel, subStyle).size.width
        ).toDp()
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(eloText(shown.elo), style = bigStyle, color = lineColor)
            Text(
                buildString {
                    append(stringResource(Res.string.elo_evolution_match_n, evolution.startIndex + shownIndex + 1))
                    if (shown.date.isNotEmpty()) append(" · ").append(formatLocalizedDate(AppDateTime.isoToDisplayDate(shown.date)))
                },
                style = subStyle,
                color = labelColor
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.width(changeColumnWidth), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(signedEloText(evolution.changeFromAverage(shown.elo)), style = bigStyle, color = lineColor, maxLines = 1)
            Text(changeLabel, style = subStyle, color = labelColor, maxLines = 1)
        }
    }

    Row(Modifier.fillMaxWidth().height(180.dp)) {
        // Rótulos do eixo: topo, meio e base da escala — mesma grade desenhada no gráfico.
        Column(Modifier.width(40.dp).height(180.dp), verticalArrangement = Arrangement.SpaceBetween) {
            val mid = (axisTop + axisBottom) / 2
            listOf(axisTop, mid, axisBottom).forEach {
                Text(eloText(it), style = labelStyle, color = labelColor)
            }
        }
        Canvas(
            Modifier.weight(1f).height(180.dp)
                .semantics { contentDescription = chartDescription }
                .then(
                    if (interactive && points.size > 1) {
                        Modifier
                            .pointerInput(points) {
                                detectTapGestures { offset -> onSelect?.invoke(nearestIndex(offset.x, size.width.toFloat(), points.size)) }
                            }
                            .pointerInput(points) {
                                detectDragGestures(onDragEnd = {}) { change, _ ->
                                    onSelect?.invoke(nearestIndex(change.position.x, size.width.toFloat(), points.size))
                                }
                            }
                    } else Modifier
                )
        ) {
            val top = 8.dp.toPx()
            val bottom = size.height - 8.dp.toPx()
            val range = (axisTop - axisBottom).takeIf { it > 0.0 } ?: 1.0
            fun x(i: Int) = if (points.size <= 1) size.width / 2 else size.width * i / (points.size - 1)
            fun y(v: Double) = (bottom - (v - axisBottom) / range * (bottom - top)).toFloat()

            listOf(top, (top + bottom) / 2, bottom).forEach { gy ->
                drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
            }

            // Média do período: só a linha tracejada, recessiva (explicada no texto abaixo).
            val by = y(average)
            drawLine(
                labelColor.copy(alpha = 0.6f), Offset(0f, by), Offset(size.width, by), strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
            )

            val path = Path()
            points.forEachIndexed { i, p -> if (i == 0) path.moveTo(x(i), y(p.elo)) else path.lineTo(x(i), y(p.elo)) }
            drawPath(path, lineColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

            val markIndex = shownIndex
            val mx = x(markIndex)
            val my = y(points[markIndex].elo)
            if (selected != null) {
                drawLine(
                    labelColor, Offset(mx, top), Offset(mx, bottom), strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                )
            }
            // Marca de 8dp com anel da cor da superfície para destacar sobre a linha.
            drawCircle(surfaceColor, radius = 6.dp.toPx(), center = Offset(mx, my))
            drawCircle(lineColor, radius = 4.dp.toPx(), center = Offset(mx, my))
        }
    }
}

private fun nearestIndex(x: Float, width: Float, count: Int): Int {
    if (count <= 1 || width <= 0f) return 0
    return ((x / width) * (count - 1)).roundToInt().coerceIn(0, count - 1)
}
