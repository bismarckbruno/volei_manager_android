package com.bismarck.voleimanager.app.ui.tournament

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bismarck.voleimanager.app.resources.*
import com.bismarck.voleimanager.app.ui.getDisplayGroupName
import com.bismarck.voleimanager.app.ui.platform.PlatformActions
import com.bismarck.voleimanager.app.ui.theme.AppTheme
import com.bismarck.voleimanager.app.ui.theme.teamAccentColorFamily
import com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor
import com.bismarck.voleimanager.app.ui.viewmodel.TournamentView
import com.bismarck.voleimanager.app.util.TournamentEngine
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Largura fixa (em dp) da imagem do campeão; a captura usa a densidade real do aparelho. */
private const val CHAMPION_IMAGE_WIDTH_DP = 400

/**
 * Gera a imagem de compartilhamento do campeão fora da tela e entrega o PNG em [onPng]. Liberada
 * para todos; [showFooter] ("Feito com o Voleizin") fica desligado para quem tem Premium.
 * Usa sempre as cores da marca (sem cor dinâmica), como a imagem do histórico.
 */
fun captureChampionImage(
    actions: PlatformActions,
    view: TournamentView,
    groupName: String,
    isDarkTheme: Boolean,
    showFooter: Boolean = true,
    onPng: (ByteArray) -> Unit
) {
    actions.captureComposableAsPng(
        widthDp = CHAMPION_IMAGE_WIDTH_DP,
        content = {
            AppTheme(darkTheme = isDarkTheme, dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ChampionShareContent(view, groupName, isDarkTheme, showFooter)
                }
            }
        },
        onPng = onPng
    )
}

/** Conteúdo da imagem: marca, troféu, time campeão com elenco, placar da final e pódio. */
@Composable
fun ChampionShareContent(view: TournamentView, groupName: String, isDarkTheme: Boolean, showFooter: Boolean = true) {
    val podium = view.podium
    val champion = view.team(podium.firstOrNull())
    val championFamily = teamAccentColorFamily(champion?.accent ?: TeamAccentColor.BLUE, isDarkTheme)
    val final = TournamentEngine.finalMatch(view.matches)

    Column(
        Modifier.width(CHAMPION_IMAGE_WIDTH_DP.dp).padding(horizontal = 20.dp).padding(top = 32.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(if (isDarkTheme) Res.drawable.bola_volei_fundo_escuro else Res.drawable.logo_volei_manager),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(Res.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isDarkTheme) MaterialTheme.colorScheme.primary else com.bismarck.voleimanager.app.ui.theme.voleiManagerBlue
            )
        }
        Text(
            getDisplayGroupName(groupName),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(championFamily.colorContainer).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = championFamily.onColorContainer, modifier = Modifier.size(72.dp))
            Text(
                stringResource(Res.string.tournament_champion).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = championFamily.onColorContainer
            )
            Text(
                tournamentTeamName(champion),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = championFamily.onColorContainer,
                textAlign = TextAlign.Center
            )
            champion?.let {
                Text(
                    it.members.joinToString(", ") { p -> p.name },
                    style = MaterialTheme.typography.bodyMedium,
                    color = championFamily.onColorContainer,
                    textAlign = TextAlign.Center
                )
            }
        }

        final?.let { match ->
            val sets = TournamentEngine.parseSetScores(match.setScores)
            val home = tournamentTeamName(view.team(match.homeTeamId))
            val away = tournamentTeamName(view.team(match.awayTeamId))
            val score = if (sets.size > 1) {
                val (h, a) = TournamentEngine.setsWon(sets)
                "$h × $a"
            } else {
                "${sets.firstOrNull()?.first ?: match.homeScore ?: 0} × ${sets.firstOrNull()?.second ?: match.awayScore ?: 0}"
            }
            Spacer(Modifier.height(4.dp))
            Text(stringResource(Res.string.tournament_final), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(home, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                Text(score, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp))
                Text(away, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }
            if (sets.size > 1) {
                Text(
                    sets.joinToString("  ·  ") { (h, a) -> "$h-$a" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (podium.size > 1) {
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Column(Modifier.widthIn(max = 320.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                podium.forEachIndexed { i, id ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.MilitaryTech,
                            contentDescription = null,
                            tint = when (i) {
                                0 -> MaterialTheme.colorScheme.primary
                                1 -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.tertiary
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("${i + 1}º", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Text(tournamentTeamName(view.team(id)), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        if (showFooter) {
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(Res.string.share_made_with_app),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
