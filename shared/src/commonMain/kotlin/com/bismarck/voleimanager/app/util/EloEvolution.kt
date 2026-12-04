package com.bismarck.voleimanager.app.util

import com.bismarck.voleimanager.app.data.model.PlayerEloLog

/** Um ponto da evolução do Elo: o Elo depois de uma partida, no dia [date] (`yyyy-MM-dd`). */
data class EloPoint(val date: String, val elo: Double, val won: Boolean?)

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

    /** `true` quando o período recente precisou do mínimo de partidas (poucas nos últimos 30 dias). */
    fun recentUsesMinimum(todayIso: String): Boolean = matchesInRecentDays(todayIso) < RECENT_MIN_MATCHES

    companion object {
        /** Janela do período "Recente" (padrão do gráfico), em dias. */
        const val RECENT_DAYS = 30

        /** Mínimo de partidas no período "Recente", mesmo que caiam fora da janela de dias. */
        const val RECENT_MIN_MATCHES = 10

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
