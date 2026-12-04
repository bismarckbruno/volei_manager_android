package com.bismarck.voleimanager.app.util

import com.bismarck.voleimanager.app.data.model.GroupConfig
import com.bismarck.voleimanager.app.data.model.GroupType

/** Que limite do plano grátis um grupo ocupa. */
enum class GroupLimitKind { ROTATING, TOURNAMENT }

/**
 * Regras puras dos limites do plano grátis (sem Room, sem UI).
 *
 * - Grátis: até [MAX_ROTATING_GROUPS] grupos Recreativo/Posições Fixas e [MAX_ACTIVE_TOURNAMENTS]
 *   campeonato em andamento (um campeonato encerrado vira histórico e não conta).
 * - Só contam os grupos próprios (`remoteRole == null`): acompanhar o grupo de outra pessoa não
 *   ocupa limite.
 * - O limite vale só para criar grupos novos: quem já tinha mais grupos não perde nada.
 * - Com Premium não há limite, mas o grupo criado acima do limite fica marcado
 *   ([GroupConfig.premiumOnly]). Se a assinatura acabar, depois de [GRACE_DAYS] dias de carência
 *   essa quantidade de grupos fica somente leitura ([GroupConfig.lockedByPlan]); a pessoa escolhe
 *   quais. Nada é apagado.
 */
object FreePlanLimits {
    const val MAX_ROTATING_GROUPS = 3
    const val MAX_ACTIVE_TOURNAMENTS = 1
    const val GRACE_DAYS = 14

    fun kindOf(type: GroupType): GroupLimitKind = if (type.isTournament) GroupLimitKind.TOURNAMENT else GroupLimitKind.ROTATING

    private fun owned(configs: List<GroupConfig>) = configs.filter { it.remoteRole == null }

    /**
     * Grupos que ocupam o limite de [kind]: os rotativos próprios, ou os campeonatos próprios
     * ainda não encerrados ([completedTournaments] = nomes dos encerrados).
     */
    fun counted(configs: List<GroupConfig>, completedTournaments: Set<String>, kind: GroupLimitKind): List<GroupConfig> =
        owned(configs).filter { c ->
            when (kind) {
                GroupLimitKind.ROTATING -> !c.type.isTournament
                GroupLimitKind.TOURNAMENT -> c.type.isTournament && c.groupName !in completedTournaments
            }
        }

    fun maxFor(kind: GroupLimitKind): Int = when (kind) {
        GroupLimitKind.ROTATING -> MAX_ROTATING_GROUPS
        GroupLimitKind.TOURNAMENT -> MAX_ACTIVE_TOURNAMENTS
    }

    /** `true` quando criar mais um grupo de [newType] passaria do plano grátis. */
    fun isAtFreeLimit(configs: List<GroupConfig>, completedTournaments: Set<String>, newType: GroupType): Boolean {
        val kind = kindOf(newType)
        return counted(configs, completedTournaments, kind).size >= maxFor(kind)
    }

    /**
     * Quantos grupos de [kind] podem continuar ativos sem Premium: os que contam, menos os
     * criados acima do limite. Quem já tinha mais grupos antes do limite mantém todos.
     */
    fun allowedActive(configs: List<GroupConfig>, completedTournaments: Set<String>, kind: GroupLimitKind): Int {
        val list = counted(configs, completedTournaments, kind)
        return list.size - list.count { it.premiumOnly }
    }

    /**
     * Grupos a bloquear quando a carência acaba. [keepActive] = a escolha da pessoa (nomes); se
     * ela não escolheu, ou escolheu mais do que cabe, ficam ativos os mais antigos que não foram
     * criados acima do limite, e o resto (os mais recentes) fica somente leitura.
     */
    fun groupsToLock(
        configs: List<GroupConfig>,
        completedTournaments: Set<String>,
        keepActive: Set<String>?
    ): Set<String> {
        val locked = mutableSetOf<String>()
        for (kind in GroupLimitKind.entries) {
            val list = counted(configs, completedTournaments, kind)
            val allowed = list.size - list.count { it.premiumOnly }
            if (allowed >= list.size) continue
            val chosen = keepActive?.filter { name -> list.any { it.groupName == name } }?.toSet()
            val active = if (chosen != null && chosen.size == allowed) {
                chosen
            } else {
                list.filterNot { it.premiumOnly }.map { it.groupName }.toSet()
            }
            locked += list.map { it.groupName }.filterNot { it in active }
        }
        return locked
    }

    /** Dias que faltam para o fim da carência ([lapseDate] e [today] em `yyyy-MM-dd`); 0 = acabou. */
    fun graceDaysLeft(lapseDate: String, today: String): Int {
        val end = AppDateTime.plusDaysIso(lapseDate, GRACE_DAYS) ?: return 0
        val days = AppDateTime.daysBetweenIso(today, end) ?: return 0
        return days.coerceAtLeast(0)
    }
}
