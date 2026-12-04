package com.bismarck.voleimanager.app.util

import com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor

/**
 * Cores dos dois times de uma partida de campeonato: a cor escolhida para cada time (Premium) ou,
 * sem escolha, a cor padrão do lado ([defaultHome] = Time A, [defaultAway] = Time B). Se as duas
 * ficarem iguais, o visitante volta para a cor padrão dele (ou a do mandante, se essa também
 * coincidir), para os cards nunca ficarem da mesma cor.
 */
fun resolveTournamentTeamColors(
    homeChoice: TeamAccentColor?,
    awayChoice: TeamAccentColor?,
    defaultHome: TeamAccentColor,
    defaultAway: TeamAccentColor
): Pair<TeamAccentColor, TeamAccentColor> {
    val home = homeChoice ?: defaultHome
    var away = awayChoice ?: defaultAway
    if (away == home) away = if (defaultAway != home) defaultAway else defaultHome
    if (away == home) away = TeamAccentColor.entries.first { it != home }
    return home to away
}
