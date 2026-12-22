package com.bismarck.voleimanager.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.key
import com.bismarck.voleimanager.app.util.EloGrouping
import com.bismarck.voleimanager.app.util.EloChart
import androidx.compose.ui.graphics.drawscope.clipRect
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.launch
import kotlin.math.floor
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.ui.text.drawText
import com.bismarck.voleimanager.app.ui.platform.formatInteger
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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

/** Elo arredondado com separador de milhar do idioma (1.505 / 1,505), como no resto do app. */
private fun eloText(value: Double): String = formatInteger(value.roundToInt().toLong())

private fun signedEloText(value: Double): String {
    val rounded = value.roundToInt()
    return if (rounded > 0) "+${formatInteger(rounded.toLong())}" else formatInteger(rounded.toLong())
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
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, modifier = Modifier.statusBarsPadding(), contentWindowInsets = { WindowInsets(0, 0, 0, 0) }) {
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
                    // Acima de 200 partidas, um ponto por dia/semana/mês (ver EloEvolution.chart).
                    val chart = remember(shownEvolution) { shownEvolution.chart() }
                    // Sem divisória: um respiro a mais separa o nome do bloco do Elo.
                    Spacer(Modifier.height(4.dp))
                    EloLineChart(shownEvolution, chart, selected = selected, onSelect = { selected = it })
                    Text(
                        when {
                            recentByMinimum -> stringResource(Res.string.elo_evolution_note_recent, EloEvolution.RECENT_MIN_MATCHES)
                            isRecentPeriod -> stringResource(Res.string.elo_evolution_note_recent_days, EloEvolution.RECENT_DAYS)
                            else -> stringResource(Res.string.elo_evolution_note_all)
                        } + " " + when (chart.grouping) {
                            EloGrouping.MATCH -> stringResource(Res.string.elo_evolution_hint)
                            EloGrouping.DAY -> stringResource(Res.string.elo_evolution_note_grouped_day, EloEvolution.MAX_CHART_POINTS)
                            EloGrouping.WEEK -> stringResource(Res.string.elo_evolution_note_grouped_week, EloEvolution.MAX_CHART_POINTS)
                            EloGrouping.MONTH -> stringResource(Res.string.elo_evolution_note_grouped_month, EloEvolution.MAX_CHART_POINTS)
                        },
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
            Spacer(Modifier.height(4.dp))
            EloLineChart(sampleEvolution, sampleEvolution.chart(), selected = null, onSelect = null)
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

/**
 * Gráfico da evolução do Elo. Acima dele, "Partida N · data" e o bloco "Elo | Variação" andam
 * junto com a marca do ponto escolhido (Elo alinhado à direita da barra, variação à esquerda).
 * Na margem esquerda: ˄ pico, média (linha tracejada) e ˅ menor; abaixo, as datas do primeiro,
 * do meio e do último ponto do período. Na entrada, a linha é desenhada da esquerda para a
 * direita puxada pela marca, e o bloco acompanha, sugerindo que ele responde ao toque.
 */
@Composable
private fun EloLineChart(evolution: EloEvolution, chart: EloChart, selected: Int?, onSelect: ((Int) -> Unit)?) {
    val points = chart.points
    val values = remember(chart) { points.map { it.elo } }
    val grouped = chart.grouping != EloGrouping.MATCH
    val interactive = onSelect != null
    val lastIndex = points.lastIndex
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val surfaceColor = MaterialTheme.colorScheme.surface
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val valueStyle = MaterialTheme.typography.labelSmall.copy(color = labelColor, fontWeight = FontWeight.Bold)
    val bigStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
    val subStyle = MaterialTheme.typography.bodySmall
    val chartDescription = stringResource(
        Res.string.elo_evolution_chart_description,
        evolution.points.size, eloText(evolution.average), eloText(evolution.current), eloText(evolution.peak), eloText(evolution.low)
    )
    // A média do período sempre fica entre o menor e o pico, então a escala é só a dos dados.
    val average = evolution.average
    val axisTop = evolution.peak
    val axisBottom = evolution.low

    // Entrada animada (só no gráfico real, não no exemplo esmaecido). Tocar durante a animação
    // a encerra na hora e seleciona o ponto.
    val progress = remember(evolution) { Animatable(if (interactive) 0f else 1f) }
    LaunchedEffect(evolution) {
        if (interactive) progress.animateTo(1f, tween(durationMillis = 1400, easing = FastOutSlowInEasing))
    }
    val scope = rememberCoroutineScope()
    val select: (Int) -> Unit = { index ->
        scope.launch { progress.snapTo(1f) }
        onSelect?.invoke(index)
    }

    // Posição (fracionária) da marca: o ponto escolhido, ou a ponta da animação até o último.
    // Até onde a linha já foi desenhada: tudo quando há seleção.
    val drawEnd = if (selected != null) lastIndex.toFloat() else progress.value * lastIndex
    val markPosition = selected?.toFloat() ?: drawEnd
    val markIndex = markPosition.roundToInt().coerceIn(0, lastIndex)
    val markElo = interpolatedElo(values, markPosition)
    val markPoint = points[markIndex]
    val markFraction = if (lastIndex == 0) 1f else markPosition / lastIndex

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val peakLayout = textMeasurer.measure(eloText(axisTop), valueStyle)
    val lowLayout = textMeasurer.measure(eloText(axisBottom), valueStyle)
    val avgLayout = textMeasurer.measure(eloText(average), valueStyle)
    val chevronWidthPx = with(density) { 8.dp.toPx() }
    val chevronGapPx = with(density) { 3.dp.toPx() }
    val gutterEndPadPx = with(density) { 6.dp.toPx() }
    // Margem esquerda: largura do maior texto, para caber em qualquer idioma.
    val gutterWidthPx = maxOf(
        chevronWidthPx + chevronGapPx + maxOf(peakLayout.size.width, lowLayout.size.width),
        avgLayout.size.width.toFloat()
    ) + gutterEndPadPx
    val gutterWidth = with(density) { gutterWidthPx.toDp() }
    val valueHeight = peakLayout.size.height.toFloat()
    val edgePadPx = with(density) { 2.dp.toPx() }
    // Topo e base: metade do valor do pico/menor cabe acima/abaixo da linha.
    fun chartTop(): Float = valueHeight / 2 + edgePadPx
    fun chartBottom(height: Float): Float = height - valueHeight / 2 - edgePadPx

    val matchNumber = evolution.startIndex + markPoint.lastMatchIndex + 1
    val matchDescription = stringResource(Res.string.elo_evolution_match_n, matchNumber)
    val dateText = markPoint.lastDate.takeIf { it.isNotEmpty() }?.let { displayDate(it) }
    // Agrupado: o período do ponto (dia, ou primeira – última partida da semana/mês).
    val periodText = if (markPoint.firstDate.isEmpty() || markPoint.firstDate == markPoint.lastDate) dateText
        else "${displayDate(markPoint.firstDate)} – ${dateText.orEmpty()}"
    val matchesText = if (markPoint.matches == 1) stringResource(Res.string.elo_evolution_one_match)
        else stringResource(Res.string.elo_evolution_matches_n, markPoint.matches)
    val eloLabel = stringResource(Res.string.elo_evolution_elo)
    val changeLabel = stringResource(Res.string.elo_evolution_change)
    EloMarkHeader(
        fraction = markFraction,
        gutterWidthPx = gutterWidthPx,
        barColor = labelColor.copy(alpha = 0.4f),
        modifier = Modifier.padding(bottom = 8.dp),
        matchLabel = {
            // Por partida: "(bolinha) N" em cima e a data embaixo. Agrupado: o período em cima e
            // "(bolinha) N partidas" embaixo. Tudo centralizado sobre a barra.
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (grouped) {
                    if (periodText != null) Text(periodText, style = subStyle, color = labelColor, fontWeight = FontWeight.Bold, maxLines = 1)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(vectorResource(Res.drawable.volei_manager_icon), contentDescription = null, tint = labelColor, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(matchesText, style = subStyle, color = labelColor, maxLines = 1)
                    }
                } else {
                    // Bolinha de vôlei = partida (mesmo ícone da contagem de partidas no histórico).
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clearAndSetSemantics { contentDescription = matchDescription }
                    ) {
                        Icon(vectorResource(Res.drawable.volei_manager_icon), contentDescription = null, tint = labelColor, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(formatInteger(matchNumber.toLong()), style = subStyle, color = labelColor, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    if (dateText != null) Text(dateText, style = subStyle, color = labelColor, maxLines = 1)
                }
            }
        },
        eloBlock = {
            Column(horizontalAlignment = Alignment.End) {
                Text(eloText(markElo), style = bigStyle, color = lineColor, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Mesmo ícone do "Elo médio" no histórico; decorativo (o texto ao lado já diz o que é).
                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = labelColor, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(eloLabel, style = subStyle, color = labelColor, maxLines = 1)
                }
            }
        },
        changeBlock = {
            Column(horizontalAlignment = Alignment.Start) {
                Text(signedEloText(evolution.changeFromAverage(markElo)), style = bigStyle, color = lineColor, maxLines = 1)
                Text(changeLabel, style = subStyle, color = labelColor, maxLines = 1)
            }
        }
    )

    Row(Modifier.fillMaxWidth().height(200.dp)) {
        Canvas(Modifier.width(gutterWidth).height(200.dp)) {
            val top = chartTop()
            val bottom = chartBottom(size.height)
            val range = (axisTop - axisBottom).takeIf { it > 0.0 } ?: 1.0
            fun y(v: Double) = (bottom - (v - axisBottom) / range * (bottom - top)).toFloat()
            val valueRight = size.width - gutterEndPadPx
            // Pico e menor: só o valor, com um chevron discreto (˄ / ˅) antes dele.
            fun drawExtreme(layout: TextLayoutResult, lineY: Float, up: Boolean) {
                val valueX = valueRight - layout.size.width
                drawText(layout, topLeft = Offset(valueX, lineY - valueHeight / 2))
                val half = 2.5.dp.toPx()
                val cx = valueX - chevronGapPx - chevronWidthPx
                val tipY = if (up) lineY - half else lineY + half
                val baseY = if (up) lineY + half else lineY - half
                val chevron = Path().apply {
                    moveTo(cx, baseY)
                    lineTo(cx + chevronWidthPx / 2, tipY)
                    lineTo(cx + chevronWidthPx, baseY)
                }
                drawPath(chevron, labelColor, style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            drawExtreme(peakLayout, top, up = true)
            drawExtreme(lowLayout, bottom, up = false)
            // Média: só o valor, na altura da linha tracejada; desliza para não encostar no
            // pico/menor e some se não houver espaço.
            val gap = 2.dp.toPx()
            val minCenter = top + valueHeight + gap
            val maxCenter = bottom - valueHeight - gap
            if (maxCenter >= minCenter) {
                val center = y(average).coerceIn(minCenter, maxCenter)
                drawText(avgLayout, topLeft = Offset(valueRight - avgLayout.size.width, center - valueHeight / 2))
            }
        }
        Canvas(
            Modifier.weight(1f).height(200.dp)
                .semantics { contentDescription = chartDescription }
                .then(
                    if (interactive && points.size > 1) {
                        Modifier
                            .pointerInput(points) {
                                detectTapGestures { offset -> select(nearestIndex(offset.x, size.width.toFloat(), points.size)) }
                            }
                            .pointerInput(points) {
                                detectDragGestures(onDragEnd = {}) { change, _ ->
                                    select(nearestIndex(change.position.x, size.width.toFloat(), points.size))
                                }
                            }
                    } else Modifier
                )
        ) {
            val top = chartTop()
            val bottom = chartBottom(size.height)
            val range = (axisTop - axisBottom).takeIf { it > 0.0 } ?: 1.0
            fun x(position: Float) = if (lastIndex == 0) size.width / 2 else size.width * position / lastIndex
            fun y(v: Double) = (bottom - (v - axisBottom) / range * (bottom - top)).toFloat()

            // Grade só no pico e no menor; a média é a linha tracejada, que acompanha a entrada.
            listOf(top, bottom).forEach { gy ->
                drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
            }
            val by = y(average)
            drawLine(
                labelColor.copy(alpha = 0.6f), Offset(0f, by), Offset(x(drawEnd), by), strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
            )

            val whole = drawEnd.toInt().coerceIn(0, lastIndex)
            // Agrupado: faixa clara do menor ao maior Elo de cada dia/semana/mês, até a ponta.
            if (grouped && lastIndex > 0) {
                val band = Path()
                for (i in 0..lastIndex) {
                    val px = x(i.toFloat())
                    if (i == 0) band.moveTo(px, y(points[i].max)) else band.lineTo(px, y(points[i].max))
                }
                for (i in lastIndex downTo 0) band.lineTo(x(i.toFloat()), y(points[i].min))
                band.close()
                clipRect(right = x(drawEnd)) { drawPath(band, lineColor.copy(alpha = 0.15f)) }
            }

            // Linha até a ponta (interpolada entre dois pontos durante a animação).
            val path = Path()
            for (i in 0..whole) {
                val px = x(i.toFloat())
                val py = y(points[i].elo)
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            if (drawEnd > whole) path.lineTo(x(drawEnd), y(interpolatedElo(values, drawEnd)))
            drawPath(path, lineColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

            val mx = x(markPosition)
            val my = y(markElo)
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

    // Eixo X: datas do primeiro, do meio e do último ponto do período, aparecendo conforme a
    // linha chega. Uma data igual à anterior (vários pontos no mesmo dia) não se repete.
    val axisEntries = listOf(0, lastIndex / 2, lastIndex).distinct()
        .map { index -> index to points[index].let { displayDate(if (index == 0) it.firstDate else it.lastDate) } }
        .filter { (_, text) -> text.isNotEmpty() }
        .fold(emptyList<Pair<Int, String>>()) { acc, entry -> if (acc.lastOrNull()?.second == entry.second) acc else acc + entry }
    val axisIndexes = axisEntries.map { it.first }
    val axisTexts = axisEntries.map { it.second }
    val axisLayouts = axisTexts.map { textMeasurer.measure(it, valueStyle) }
    // Cada data esmaece para dentro quando a linha chega até ela (no exemplo estático, já visível).
    val axisAlphas = remember(chart) { List(axisIndexes.size) { Animatable(if (interactive) 0f else 1f) } }
    axisIndexes.forEachIndexed { k, index ->
        val reached = drawEnd + 0.001f >= index
        key(k) {
            LaunchedEffect(chart, reached) {
                if (reached) axisAlphas[k].animateTo(1f, tween(durationMillis = 450, easing = FastOutSlowInEasing))
            }
        }
    }
    Canvas(Modifier.fillMaxWidth().height(with(density) { valueHeight.toDp() })) {
        val chartWidth = size.width - gutterWidthPx
        axisIndexes.forEachIndexed { k, index ->
            val alpha = axisAlphas[k].value
            if (alpha <= 0f) return@forEachIndexed
            val layout = axisLayouts[k]
            val centerX = gutterWidthPx + if (lastIndex == 0) chartWidth / 2 else chartWidth * index / lastIndex
            val left = (centerX - layout.size.width / 2f).coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f))
            drawText(layout, topLeft = Offset(left, 0f), alpha = alpha)
        }
    }
}

/** Data `yyyy-MM-dd` no formato de exibição do idioma. */
@Composable
private fun displayDate(isoDate: String): String = formatLocalizedDate(AppDateTime.isoToDisplayDate(isoDate))

/** Elo na posição fracionária [position] da lista (interpola entre dois pontos vizinhos). */
private fun interpolatedElo(values: List<Double>, position: Float): Double {
    val last = values.lastIndex
    val i = floor(position).toInt().coerceIn(0, last)
    val j = minOf(i + 1, last)
    val t = (position - i).coerceIn(0f, 1f)
    return values[i] + (values[j] - values[i]) * t
}

/**
 * "Partida N · data" em cima e, embaixo, [eloBlock] | barra | [changeBlock], com a barra na
 * altura horizontal da marca do gráfico ([fraction] da largura depois da margem [gutterWidthPx]).
 * Perto das bordas o grupo para de andar para não sair da tela (a barra então deixa de ficar
 * exatamente sobre a marca); o texto da partida fica centralizado sobre a barra.
 */
@Composable
private fun EloMarkHeader(
    fraction: Float,
    gutterWidthPx: Float,
    barColor: Color,
    modifier: Modifier = Modifier,
    matchLabel: @Composable () -> Unit,
    eloBlock: @Composable () -> Unit,
    changeBlock: @Composable () -> Unit
) {
    Layout(
        content = {
            matchLabel()
            eloBlock()
            Box(Modifier.background(barColor))
            changeBlock()
        },
        modifier = modifier.fillMaxWidth()
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val label = measurables[0].measure(loose)
        val elo = measurables[1].measure(loose)
        val change = measurables[3].measure(loose)
        val gap = 10.dp.roundToPx()
        val barWidth = 1.dp.roundToPx()
        val rowHeight = maxOf(elo.height, change.height)
        val bar = measurables[2].measure(Constraints.fixed(barWidth, rowHeight))
        val labelGap = 2.dp.roundToPx()
        val groupWidth = elo.width + gap + barWidth + gap + change.width
        val targetX = gutterWidthPx + fraction * (width - gutterWidthPx)
        val groupStart = (targetX - elo.width - gap - barWidth / 2f)
            .coerceIn(0f, (width - groupWidth).coerceAtLeast(0).toFloat())
            .roundToInt()
        val barX = groupStart + elo.width + gap
        layout(width, label.height + labelGap + rowHeight) {
            val labelX = (barX + barWidth / 2 - label.width / 2).coerceIn(0, (width - label.width).coerceAtLeast(0))
            label.place(labelX, 0)
            val rowY = label.height + labelGap
            elo.place(groupStart, rowY)
            bar.place(barX, rowY)
            change.place(barX + barWidth + gap, rowY)
        }
    }
}

private fun nearestIndex(x: Float, width: Float, count: Int): Int {
    if (count <= 1 || width <= 0f) return 0
    return ((x / width) * (count - 1)).roundToInt().coerceIn(0, count - 1)
}
