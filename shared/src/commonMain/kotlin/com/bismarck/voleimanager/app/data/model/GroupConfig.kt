package com.bismarck.voleimanager.app.data.model

import kotlinx.serialization.Serializable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class BalancingMode {
    REBALANCE,
    REST;

    companion object {
        fun fromStoredValue(value: String?): BalancingMode {
            return when (value) {
                REST.name,
                "BOTH_REST",
                "WINNER_RESTS" -> REST
                else -> REBALANCE
            }
        }
    }
}

/**
 * Formato de disputa da partida (número de sets). O Elo é sempre calculado 1x por partida
 * completa, nunca por set individual, independente do formato.
 */
enum class MatchFormat {
    BO1,
    BO3,
    BO5;

    /** Sets necessários para vencer a partida neste formato. */
    val setsToWin: Int
        get() = when (this) {
            BO1 -> 1
            BO3 -> 2
            BO5 -> 3
        }

    companion object {
        fun fromStoredValue(value: String?): MatchFormat {
            return entries.firstOrNull { it.name == value } ?: BO1
        }
    }
}

/** Sistema de jogo do modo Posições Fixas: um levantador (5x1) ou dois por time (4x2). */
enum class SetterSystem {
    FIVE_ONE,
    FOUR_TWO;

    companion object {
        const val MIN_TEAM_SIZE_FOUR_TWO = 6

        fun fromStoredValue(value: String?): SetterSystem =
            entries.firstOrNull { it.name == value } ?: FIVE_ONE

        /** O 4x2 só existe em tipos com posições e com 6 ou 7 jogadores por time. */
        fun isAvailable(type: GroupType, teamSize: Int): Boolean =
            type.usesPositions && teamSize >= MIN_TEAM_SIZE_FOUR_TWO

        fun isTwoSetters(type: GroupType, teamSize: Int, stored: String?): Boolean =
            isAvailable(type, teamSize) && fromStoredValue(stored) == FOUR_TWO
    }
}

const val ONBOARDING_STEP_GROUP_NAME = 0
const val ONBOARDING_STEP_GROUP_TYPE = 1
const val ONBOARDING_STEP_BALANCING_MODE = 2
const val ONBOARDING_STEP_TEAM_SIZE = 3
const val ONBOARDING_STEP_MIN_PLAYERS = 4
const val ONBOARDING_STEP_COMPLETE = 5

/** Etapas do assistente de montagem do campeonato (após o onboarding do grupo). */
const val TOURNAMENT_SETUP_STEP_FORMAT = 0
const val TOURNAMENT_SETUP_STEP_RULES = 1
const val TOURNAMENT_SETUP_STEP_PARTICIPANTS = 2
const val TOURNAMENT_SETUP_STEP_TEAMS = 3
const val TOURNAMENT_SETUP_STEP_PREVIEW = 4
const val TOURNAMENT_SETUP_STEP_COUNT = 5

@Serializable
@Entity(
    tableName = "group_configs",
    indices = [Index(value = ["publicId"], unique = true)]
)
data class GroupConfig(
    @PrimaryKey val groupName: String,
    val teamSize: Int = 6, // Padrão 6
    val victoryLimit: Int = 3, // Padrão 3
    val priorityEnabled: Boolean = true,
    val scoreEnabled: Boolean = true, // Exibir e registrar placar nas partidas
    val balancingMode: String = BalancingMode.REBALANCE.name, // "REBALANCE" | "REST"
    val onboardingStep: Int = ONBOARDING_STEP_GROUP_NAME,
    /** Tipo de funcionamento do grupo ([GroupType]). Imutável nos tipos de campeonato. */
    val groupType: String = GroupType.RECREATIONAL.name,
    /** Formato do chaveamento ([TournamentFormat]); nulo fora dos tipos de campeonato. */
    val tournamentFormat: String? = null,
    /** Indica que o campeonato saiu da primeira fase e não aceita mais novos times. */
    val tournamentStarted: Boolean = false,
    /**
     * Nos tipos com posições fixas, garante que a vaga de levantador seja preenchida antes das
     * demais. Desligado, essa vaga vira uma vaga de ataque. Irrelevante nos tipos recreativos.
     */
    val guaranteeSetter: Boolean = true,
    /**
     * Formato de disputa da partida ([MatchFormat]): BO1 (padrão atual), BO3 ou BO5. Preparação
     * de terreno para partidas com múltiplos sets — ainda não implementado na engine do jogo.
     */
    val matchFormat: String = MatchFormat.BO1.name,
    /** Pontos necessários para fechar um set regular (não decisivo). */
    val regularSetPoints: Int = 25,
    /** Pontos necessários para fechar o set decisivo (tie-break) em formatos BO3/BO5. */
    val tiebreakSetPoints: Int = 15,
    /** Exige diferença mínima de 2 pontos para fechar o set. */
    val winByTwo: Boolean = true,
    /**
     * Identidade estável e imutável do grupo (UUID gerado uma única vez na criação).
     * Independe de [groupName] (editável pelo usuário, cascateado manualmente em renames) —
     * preparação de terreno para uma futura referência estável de "grupo na nuvem".
     */
    val publicId: String = kotlin.uuid.Uuid.random().toString(),
    /**
     * Indica que este grupo é o "grupo premium" sincronizado em nuvem (Firestore) neste
     * dispositivo. Somente o organizador (dono do grupo) pode ligar/desligar esta flag — a
     * troca de qual grupo é premium é limitada a uma vez a cada 15 dias, validada no backend
     * (ver [lastPremiumSwitchAt] e a Cloud Function `switchPremiumGroup`).
     */
    val isCloudSynced: Boolean = false,
    /**
     * Identificador do documento em `cloudGroups/{cloudGroupId}` no Firestore, quando este grupo
     * está sincronizado. Sempre igual a [publicId] quando [isCloudSynced] é true (reaproveita a
     * identidade estável já existente); nulo quando o grupo nunca foi sincronizado.
     */
    val cloudGroupId: String? = null,
    /**
     * Timestamp (epoch millis) da última vez que o usuário trocou qual grupo é o premium.
     * Espelha o valor validado no backend (`users/{uid}.lastPremiumSwitchAt`); usado apenas para
     * a UI bloquear otimisticamente uma nova troca antes dos 15 dias — a regra de verdade é
     * sempre aplicada no servidor.
     */
    val lastPremiumSwitchAt: Long? = null,
    /**
     * Cores dos times A/B definidas pelo organizador/auxiliar deste grupo (nome de um
     * [com.bismarck.voleimanager.app.ui.viewmodel.TeamAccentColor]), aplicadas a todos que
     * visualizam este grupo — inclusive observadores sem premium — quando o grupo está
     * sincronizado. `null` significa "usar o padrão" (BLUE/YELLOW). Só quem tem acesso premium
     * pode alterar (ver [com.bismarck.voleimanager.app.ui.viewmodel.VoleiViewModel.setGroupTeamColors]);
     * um visualizador premium pode preferir uma sobreposição só para si (ver
     * `personalTeamColorOverride` nas preferências locais), sem alterar estes valores do grupo.
     */
    val teamAColorName: String? = null,
    /** Ver [teamAColorName]. */
    val teamBColorName: String? = null,
    /**
     * Papel deste dispositivo/usuário no grupo quando ele foi obtido via código de convite de
     * outra pessoa ("AUXILIAR" ou "ESPECTADOR", ver [com.bismarck.voleimanager.app.ui.viewmodel.UserProfileType]).
     * `null` significa que este grupo é local/próprio (o usuário é o organizador dele neste
     * dispositivo). Grupos remotos não podem ser renomeados nem apagados por aqui — apenas
     * "sair" (ver `VoleiViewModel.leaveRemoteGroup`) — e aparecem com um ícone de streaming no
     * menu de troca de grupo.
     */
    val remoteRole: String? = null,
    /**
     * Quando não nulo, indica que o organizador solicitou transferir a posse deste grupo premium
     * para o auxiliar identificado por este e-mail. Fica pendente até a Cloud Function de
     * sincronização (ainda não implementada) validar que o alvo é premium e efetivar a troca no
     * backend — por ora é apenas um registro local/otimista da intenção.
     */
    val pendingOwnershipTransferTo: String? = null,
    /**
     * Espelho local de `cloudGroups/{cloudGroupId}.visibility.shareHistoryWithObservers` no
     * Firestore (ver [com.bismarck.voleimanager.app.util.CloudSyncManager]). Controlado pelo
     * organizador/auxiliar do grupo; quando `false`, espectadores só veem o jogo em andamento
     * (liveState), nunca o histórico de partidas — reforçado também nas firestore.rules.
     */
    val shareHistoryWithObservers: Boolean = false,
    /**
     * Espelho local de `cloudGroups/{cloudGroupId}.visibility.showEloToObservers`. Só tem efeito
     * quando [shareHistoryWithObservers] também está ligado (um espectador não pode ver o ranking
     * de Elo sem também poder ver o histórico de partidas que o originou).
     */
    val showEloToObservers: Boolean = false,
    /**
     * Quando [shareHistoryWithObservers] está ligado, escolhe entre expor aos observadores o
     * histórico completo do grupo (`false`, padrão) ou apenas as partidas de hoje (`true`).
     * Aplica-se tanto às partidas exibidas quanto aos números derivados delas (vitórias,
     * porcentagem, tempo de jogo) para os observadores, mantendo tudo consistente.
     */
    val shareOnlyTodayHistory: Boolean = false,
    /**
     * Timestamp (epoch millis) de quando o histórico/Elo pré-existentes deste grupo terminaram
     * de subir para o Firestore (`history-backfill`), na primeira vez que a sincronização foi
     * ativada. `null` enquanto o backfill nunca rodou (grupo novo ou ainda sincronizando) — evita
     * repetir o envio em lote a cada reativação do toggle.
     */
    val historyBackfilledAt: Long? = null,
    /**
     * Identificador (`Settings.Secure.ANDROID_ID`, ver `admin-session-transfer`) do aparelho que
     * hoje está autorizado a escrever como organizador neste grupo em nuvem. `null` = nenhuma
     * restrição ainda (comportamento anterior, um único aparelho sempre foi o dono local). Ao
     * logar como organizador em um novo aparelho, o app oferece "Transferir sessão de
     * administrador", que assume este campo e faz o aparelho anterior virar somente-leitura (ver
     * [com.bismarck.voleimanager.app.ui.viewmodel.VoleiViewModel.isLocalDeviceActiveAdmin]).
     */
    val activeAdminDeviceId: String? = null,
    /** Timestamp (epoch millis) da última transferência de sessão de administrador — só para
     *  exibição ("sessão transferida em..."), sem papel na lógica de bloqueio em si. */
    val activeAdminSince: Long? = null,
    /**
     * Sistema de jogo ([SetterSystem]) dos tipos com posições: 5x1 (padrão) ou 4x2. O 4x2 só vale
     * com 6 ou 7 jogadores por time; veja [twoSetters].
     */
    val setterSystem: String = SetterSystem.FIVE_ONE.name,
    /** Calendário do campeonato ([TournamentCalendar]): dia único ou liga em rodadas (DB v19). */
    val tournamentCalendar: String = TournamentCalendar.SINGLE_DAY.name,
    /** Campeonato com mata-mata: os perdedores das semifinais disputam o 3º lugar. */
    val thirdPlaceMatch: Boolean = true,
    /** Número de grupos da fase de grupos ([TournamentFormat.GROUPS_KNOCKOUT]). */
    val tournamentGroupCount: Int = 2,
    /** Quantos times de cada grupo avançam para o mata-mata. */
    val qualifiersPerGroup: Int = 2,
    /** Pontos corridos / fase de grupos com turno e returno (cada dupla se enfrenta duas vezes). */
    val doubleRoundRobin: Boolean = false,
    /**
     * Etapa atual do assistente de montagem do campeonato (ver `TOURNAMENT_SETUP_STEP_*`), que
     * roda depois do onboarding do grupo e antes de [tournamentStarted].
     */
    val tournamentSetupStep: Int = TOURNAMENT_SETUP_STEP_FORMAT,
    /** Ids (CSV) dos jogadores que vão participar do campeonato, escolhidos no assistente. */
    val tournamentParticipantIds: String = "",
    /**
     * Permite começar/montar uma partida com um time de [teamSize] e outro de [teamSize] − 1
     * (ex.: 6×5 com 11 presentes), em vez de exigir `2 × teamSize`. Desligado por padrão; só vale
     * nos tipos não-campeonato (ver [allowsShortTeam]). DB v20.
     */
    val allowShortTeam: Boolean = false,
    /**
     * Ids (CSV) dos "cabeças de time" do campeonato: participantes marcados (toque longo) que o
     * sorteio coloca no máximo um por time, para espalhar quem é muito habilidoso. DB v21.
     */
    val tournamentCaptainIds: String = "",
    /**
     * Grupo criado com o Premium ativo quando o plano grátis já estava no limite (ver
     * `FreePlanLimits`). É o que pode ficar somente leitura se a assinatura acabar. DB v22.
     */
    val premiumOnly: Boolean = false,
    /**
     * Grupo somente leitura porque a assinatura acabou e a carência passou: dá para ver o
     * histórico e exportar o backup, mas não jogar. Nada é apagado. DB v22.
     */
    val lockedByPlan: Boolean = false,
    /**
     * Conta do app (uid do Firebase) dona do grupo neste celular: com várias contas logadas, cada
     * uma vê só os seus grupos. Nulo = grupo de quem está sem conta (ou criado antes da v24 e
     * ainda não assumido por uma conta). Só vale localmente: ao importar/restaurar, vira a conta
     * ativa. DB v24.
     */
    val accountUid: String? = null
) {
    val type: GroupType
        get() = GroupType.fromStoredValue(groupType)

    /** Time com um a menos efetivamente liberado (opção ligada e tipo de jogo rotativo). */
    val allowsShortTeam: Boolean
        get() = allowShortTeam && !type.isTournament && teamSize > type.minTeamSize

    /** Presentes necessários para começar uma partida: `2N`, ou `2N − 1` com [allowsShortTeam]. */
    val minPlayersToStart: Int
        get() = if (allowsShortTeam) teamSize * 2 - 1 else teamSize * 2

    val tournamentFormatOrDefault: TournamentFormat
        get() = TournamentFormat.fromStoredValue(tournamentFormat) ?: TournamentFormat.GROUPS_KNOCKOUT

    val calendar: TournamentCalendar
        get() = TournamentCalendar.fromStoredValue(tournamentCalendar)

    val participantIdSet: Set<Int>
        get() = tournamentParticipantIds.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()

    val captainIdSet: Set<Int>
        get() = tournamentCaptainIds.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()

    /** True quando cada time joga com dois levantadores (4x2): posições fixas e 6–7 jogadores. */
    val twoSetters: Boolean
        get() = SetterSystem.isTwoSetters(type, teamSize, setterSystem)

    val format: MatchFormat
        get() = MatchFormat.fromStoredValue(matchFormat)

    /**
     * Jogo rotativo (Recreativo/Posições Fixas) em melhor de 3/5: o botão de vitória fecha sets e
     * a partida termina ao atingir [MatchFormat.setsToWin]. Exige o placar ligado — sem placar
     * não há como contar sets, então a partida volta a ser de set único.
     */
    val usesSets: Boolean
        get() = !type.isTournament && scoreEnabled && format != MatchFormat.BO1
}
