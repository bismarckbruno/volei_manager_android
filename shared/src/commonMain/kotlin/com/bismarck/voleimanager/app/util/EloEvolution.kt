package com.bismarck.voleimanager.app.util

import com.bismarck.voleimanager.app.data.model.PlayerEloLog

/** Um ponto da evolução do Elo: o Elo depois de uma partida, no dia [date] (`yyyy-MM-dd`). */
data class EloPoint(val date: String, val elo: Double, val won: Boolean?)

/** Como os pontos do gráfico são agrupados: uma partida por ponto ou um dia/semana/mês por ponto. */
enum class EloGrouping { MATCH, DAY, WEEK, MONTH }

/**
 * Um ponto do gráfico: uma partida ou um grupo de partidas ([EloGrouping]). [elo] é o Elo ao fim
 * do grupo; [min]/[max] são o menor e o maior Elo dentro dele (a faixa do dia/semana/mês);
 * [firstDate]/[lastDate] (`yyyy-MM-dd`) são as datas da primeira e da última partida do grupo e
 * [lastMatchIndex] é a posição da última em [EloEvolution.points].
 */
data class EloChartPoint(
    val elo: Double,
    val min: Double,
    val max: Double,
    val firstDate: String,
    val lastDate: String,
    val lastMatchIndex: Int,
    val matches: Int
)

/** Pontos prontos para desenhar, já agrupados se o período tiver partidas demais. */
data class EloChart(val points: List<EloChartPoint>, val grouping: EloGrouping)

/**
 * Resumo da evolução do Elo de um jogador (recurso Premium no histórico), num período: todo o
 * histórico ou só o período recente ([recent]: últimos 30 dias, com no mínimo 10 partidas).
 * [startIndex] é a posição do primeiro ponto no histórico completo, para numerar as partidas
 * igual nos dois períodos.
 */
data class EloEvolution(
    val points: List<EloPoint>,
    val first: Double,
    val current: Double,
    val peak: Double,
    val low: Double,
    val startIndex: Int = 0
) {
    val hasEnoughData: Boolean get() = points.size >= 2

    /** Elo médio no período (média dos pontos do gráfico); referência da variação. */
    val average: Double get() = if (points.isEmpty()) current else points.sumOf { it.elo } / points.size

    /**
     * Variação de um Elo (o ponto escolhido no gráfico) contra a média do próprio jogador no
     * período: mostra se ele estava acima ou abaixo do nível normal dele. A comparação com os
     * outros jogadores fica nos valores absolutos (Pico, Menor, Média, Atual).
     */
    fun changeFromAverage(elo: Double): Double = elo - average

    /** Quantas partidas do fim do histórico caem nos últimos [RECENT_DAYS] dias até [todayIso]. */
    private fun matchesInRecentDays(todayIso: String): Int = points.takeLastWhile { p ->
        val days = AppDateTime.daysBetweenIso(p.date, todayIso)
        days != null && days < RECENT_DAYS
    }.size

    /**
     * Período "Recente": as partidas dos últimos [RECENT_DAYS] dias (contando hoje, [todayIso] em
     * `yyyy-MM-dd`); se forem menos de [RECENT_MIN_MATCHES], completa com as anteriores até esse
     * mínimo, para quem jogou pouco no mês não ficar com o gráfico quase vazio.
     */
    fun recent(todayIso: String): EloEvolution {
        val count = maxOf(matchesInRecentDays(todayIso), RECENT_MIN_MATCHES)
        return if (points.size <= count) this else of(points.takeLast(count), startIndex + points.size - count)
    }

    /**
     * Pontos do gráfico: um por partida até [maxPoints]; acima disso, um por dia de jogo e, se
     * ainda passar, um por semana (segunda a domingo) ou por mês. Com mais pontos que isso a linha
     * vira uma mancha e o toque não consegue escolher um ponto. Pico, menor e média continuam
     * vindo das partidas.
     */
    fun chart(maxPoints: Int = MAX_CHART_POINTS): EloChart {
        for (grouping in EloGrouping.entries) {
            val grouped = grouped(grouping)
            if (grouped.size <= maxPoints || grouping == EloGrouping.MONTH) return EloChart(grouped, grouping)
        }
        error("unreachable")
    }

    private fun grouped(grouping: EloGrouping): List<EloChartPoint> {
        val result = mutableListOf<EloChartPoint>()
        var currentKey: String? = null
        points.forEachIndexed { index, point ->
            val key = if (grouping == EloGrouping.MATCH) null else groupKey(point.date, grouping)
            val last = result.lastOrNull()
            // Partida sem data válida fica no grupo anterior (só acontece com dados antigos).
            if (last != null && grouping != EloGrouping.MATCH && (key == null || key == currentKey)) {
                result[result.lastIndex] = last.copy(
                    elo = point.elo,
                    min = minOf(last.min, point.elo),
                    max = maxOf(last.max, point.elo),
                    lastDate = point.date.ifEmpty { last.lastDate },
                    lastMatchIndex = index,
                    matches = last.matches + 1
                )
            } else {
                result += EloChartPoint(point.elo, point.elo, point.elo, point.date, point.date, index, 1)
                currentKey = key
            }
        }
        return result
    }

    /** `true` quando o período recente precisou do mínimo de partidas (poucas nos últimos 30 dias). */
    fun recentUsesMinimum(todayIso: String): Boolean = matchesInRecentDays(todayIso) < RECENT_MIN_MATCHES

    companion object {
        /** Janela do período "Recente" (padrão do gráfico), em dias. */
        const val RECENT_DAYS = 30

        /** Mínimo de partidas no período "Recente", mesmo que caiam fora da janela de dias. */
        const val RECENT_MIN_MATCHES = 10

        /** Máximo de pontos no gráfico antes de agrupar por dia/semana/mês. */
        const val MAX_CHART_POINTS = 200

        private const val MILLIS_PER_DAY = 86_400_000L

        /** Chave do grupo de uma data `yyyy-MM-dd`; `null` se a data for inválida. */
        private fun groupKey(date: String, grouping: EloGrouping): String? {
            val millis = AppDateTime.utcMillisFromIsoDate(date) ?: return null
            return when (grouping) {
                EloGrouping.MATCH -> null
                EloGrouping.DAY -> date
                // Dia 0 (01/01/1970) foi uma quinta: +3 faz as semanas começarem na segunda.
                EloGrouping.WEEK -> (millis.floorDiv(MILLIS_PER_DAY) + 3).floorDiv(7L).toString()
                EloGrouping.MONTH -> date.take(7)
            }
        }

        fun of(points: List<EloPoint>, startIndex: Int = 0): EloEvolution {
            val values = points.map { it.elo }
            return EloEvolution(
                points = points,
                first = values.first(),
                current = values.last(),
                peak = values.max(),
                low = values.min(),
                startIndex = startIndex
            )
        }

        /**
         * Monta a evolução a partir dos logs do grupo, em ordem de partida (id crescente): um
         * ponto por partida, com o Elo depois dela. Logs locais casam pelo [playerId]; logs
         * espelhados da nuvem chegam com `playerId = 0` e casam pelo nome.
         */
        fun forPlayer(logs: List<PlayerEloLog>, playerId: Int?, name: String): EloEvolution? {
            val byId = if (playerId != null && playerId != 0) logs.filter { it.playerId == playerId } else emptyList()
            val own = byId.ifEmpty { logs.filter { it.playerNameSnapshot == name } }.sortedBy { it.id }
            if (own.isEmpty()) return null
            return of(own.map { EloPoint(it.date, it.elo, it.won) })
        }
    }
}
