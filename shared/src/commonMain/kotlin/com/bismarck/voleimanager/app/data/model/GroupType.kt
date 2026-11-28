package com.bismarck.voleimanager.app.data.model

/**
 * Tipo de funcionamento do grupo. Não confundir com [BalancingMode], que define o modo de
 * balanceamento (rebalancear / descansar) usado apenas pelos tipos não-campeonato.
 */
enum class GroupType {
    /** Recreativo padrão: dois times genéricos, sem posições fixas. */
    RECREATIONAL,

    /** Posições fixas (com ou sem líbero): dois times genéricos, jogadores com posições preferidas. */
    FIXED_POSITIONS,

    /** Campeonato recreativo: múltiplos times nomeados, sem posições fixas. */
    TOURNAMENT_RECREATIONAL,

    /** Campeonato profissional: múltiplos times nomeados, com posições fixas e líbero. */
    TOURNAMENT_PRO;

    val isTournament: Boolean
        get() = this == TOURNAMENT_RECREATIONAL || this == TOURNAMENT_PRO

    val usesPositions: Boolean
        get() = this == FIXED_POSITIONS || this == TOURNAMENT_PRO

    val minTeamSize: Int
        get() = 2

    val maxTeamSize: Int
        get() = when (this) {
            // 7 = 6 em quadra + 1 no rodízio/líbero (no recreativo o app não controla quem está em quadra).
            RECREATIONAL, FIXED_POSITIONS -> 7
            TOURNAMENT_RECREATIONAL, TOURNAMENT_PRO -> 14
        }

    val teamSizeRange: IntRange
        get() = minTeamSize..maxTeamSize

    /** Maior limite de vitórias seguidas oferecido (2–7 no Recreativo e em Posições Fixas). */
    val maxVictoryLimit: Int
        get() = maxTeamSize

    /** Campeonatos não têm rebalanceamento nem descanso. */
    val supportsBalancingMode: Boolean
        get() = !isTournament

    /** Prioridade ("distribuir por igual") não existe nos tipos com posições fixas. */
    val supportsPriority: Boolean
        get() = !usesPositions

    /** Tipos já implementados na UI (todos, desde a v1 dos campeonatos). */
    val isImplemented: Boolean
        get() = true

    /** Garantir jogador na próxima partida só faz sentido fora dos campeonatos. */
    val supportsGuaranteedNextMatch: Boolean
        get() = !isTournament

    /** Times com nome personalizado (armazenados apenas como sufixo: "A", "B", "C"...). */
    val supportsCustomTeamNames: Boolean
        get() = isTournament

    /** Grupos de campeonato nunca podem ser convertidos em outro tipo. */
    val isImmutable: Boolean
        get() = isTournament

    /** Só é possível converter livremente entre RECREATIONAL e FIXED_POSITIONS. */
    fun canConvertTo(target: GroupType): Boolean {
        if (target == this) return true
        if (isImmutable || target.isImmutable) return false
        return true
    }

    fun coerceTeamSize(teamSize: Int): Int = teamSize.coerceIn(minTeamSize, maxTeamSize)

    companion object {
        fun fromStoredValue(value: String?): GroupType {
            return entries.firstOrNull { it.name == value } ?: RECREATIONAL
        }

        /** Tipos que o usuário pode escolher na criação do grupo (onboarding e CreateGroupDialog). */
        val selectableTypes: List<GroupType>
            get() = entries.filter { it.isImplemented }

        /**
         * Tipos oferecidos no diálogo de regras de um grupo já existente do tipo [current]: os
         * campeonatos são imutáveis (só listam a si mesmos) e os demais só convertem entre si.
         */
        fun convertibleTypes(current: GroupType): List<GroupType> =
            selectableTypes.filter { current.canConvertTo(it) }
    }
}

/** Formatos de chaveamento suportados pelos tipos de campeonato. */
enum class TournamentFormat {
    KNOCKOUT,
    ROUND_ROBIN,
    GROUPS_KNOCKOUT;

    /** Tem fase eliminatória (chave). */
    val hasKnockout: Boolean
        get() = this != ROUND_ROBIN

    /** Tem tabela de classificação (pontos corridos ou fase de grupos). */
    val hasStandings: Boolean
        get() = this != KNOCKOUT

    companion object {
        fun fromStoredValue(value: String?): TournamentFormat? =
            entries.firstOrNull { it.name == value }
    }
}

/**
 * Calendário do campeonato: tudo no mesmo dia (jogos numa fila única: Jogo 1, 2, 3...) ou liga
 * (jogos agrupados por rodada, cada rodada com uma data).
 */
enum class TournamentCalendar {
    SINGLE_DAY,
    LEAGUE;

    companion object {
        fun fromStoredValue(value: String?): TournamentCalendar =
            entries.firstOrNull { it.name == value } ?: SINGLE_DAY
    }
}
