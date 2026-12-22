package com.bismarck.voleimanager.app.data

import com.bismarck.voleimanager.app.data.model.GroupConfig
import com.bismarck.voleimanager.app.data.model.MatchHistory
import com.bismarck.voleimanager.app.data.model.Player
import com.bismarck.voleimanager.app.data.model.PlayerEloLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine

class VoleiRepository(private val voleiDao: com.bismarck.voleimanager.app.data.VoleiDao) {

    val allPlayers: Flow<List<com.bismarck.voleimanager.app.data.model.Player>> = voleiDao.getAllPlayers()
    val history: Flow<List<com.bismarck.voleimanager.app.data.model.MatchHistory>> = voleiDao.getHistory()
    /**
     * Conta do app ativa ([GroupConfig.accountUid]); `null` = sem conta. As listas de grupos
     * abaixo só trazem os grupos dessa conta, para várias contas no mesmo celular não misturarem
     * os grupos. Quem define é o `VoleiViewModel`, ao trocar de conta. As versões `OnDevice`
     * ignoram a conta (ex.: checar se um nome de grupo já existe no celular).
     */
    private val _accountScope = MutableStateFlow<String?>(null)
    val accountScope: StateFlow<String?> = _accountScope.asStateFlow()

    fun setAccountScope(uid: String?) {
        _accountScope.value = uid
    }

    val allGroupConfigs: Flow<List<com.bismarck.voleimanager.app.data.model.GroupConfig>> =
        combine(voleiDao.getAllGroupConfigsFlow(), _accountScope) { configs, uid ->
            configs.filter { it.accountUid == uid }
        }

    /** Nomes dos grupos de outras contas deste celular (escondidos da conta ativa). Jogadores,
     *  partidas e Elo não guardam a conta, então quem monta listas a partir deles filtra por aqui. */
    val otherAccountsGroupNames: Flow<Set<String>> =
        combine(voleiDao.getAllGroupConfigsFlow(), _accountScope) { configs, uid ->
            configs.filter { it.accountUid != uid }.map { it.groupName }.toSet()
        }

    // --- ESTA LINHA CORRIGE O ERRO 'eloLogs' ---
    val eloLogs: Flow<List<com.bismarck.voleimanager.app.data.model.PlayerEloLog>> = voleiDao.getAllEloLogs()
    fun playersByGroup(groupName: String): Flow<List<com.bismarck.voleimanager.app.data.model.Player>> =
        voleiDao.getPlayersByGroup(groupName)

    fun historyByGroup(groupName: String): Flow<List<com.bismarck.voleimanager.app.data.model.MatchHistory>> =
        voleiDao.getHistoryByGroup(groupName)

    fun eloLogsByGroup(groupName: String): Flow<List<com.bismarck.voleimanager.app.data.model.PlayerEloLog>> =
        voleiDao.getEloLogsByGroup(groupName)

    // --- Players ---
    suspend fun insertPlayer(player: com.bismarck.voleimanager.app.data.model.Player): Long = voleiDao.insertPlayer(player)
    suspend fun insertPlayers(players: List<com.bismarck.voleimanager.app.data.model.Player>) = voleiDao.insertPlayers(players)
    suspend fun updatePlayers(players: List<com.bismarck.voleimanager.app.data.model.Player>) = voleiDao.updatePlayers(players)
    suspend fun updatePlayer(player: com.bismarck.voleimanager.app.data.model.Player) = voleiDao.updatePlayer(player)
    suspend fun getAllPlayerIds(): List<Int> = voleiDao.getAllPlayerIdsSync()
    suspend fun getAllPlayerPublicIds(): List<String> = voleiDao.getAllPlayerPublicIdsSync()

    suspend fun renamePlayerCascade(playerId: Int, oldName: String, newName: String, groupName: String) {
        val historyToUpdate = voleiDao.getAllHistorySync().filter { match ->
            val idsA = if (match.teamAIds.isBlank()) emptyList() else match.teamAIds.split(",").map { it.trim() }
            val idsB = if (match.teamBIds.isBlank()) emptyList() else match.teamBIds.split(",").map { it.trim() }
            match.groupName == groupName && (
                idsA.contains(playerId.toString()) ||
                idsB.contains(playerId.toString()) ||
                (idsA.isEmpty() && match.teamA.split(", ").contains(oldName)) ||
                (idsB.isEmpty() && match.teamB.split(", ").contains(oldName))
            )
        }.map { match ->
            val namesA = match.teamA.split(", ").toMutableList()
            val idsA = if (match.teamAIds.isBlank()) emptyList() else match.teamAIds.split(",").map { it.trim() }
            val mutableIdsA = idsA.toMutableList()
            
            if (idsA.contains(playerId.toString())) {
                val index = idsA.indexOf(playerId.toString())
                if (index >= 0 && index < namesA.size) namesA[index] = newName
            } else if (idsA.isEmpty()) {
                val index = namesA.indexOf(oldName)
                if (index >= 0) namesA[index] = newName
            }
            
            val pairedA = namesA.zip(if (idsA.isEmpty()) List(namesA.size) { "" } else mutableIdsA).sortedBy { it.first.lowercase() }
            val newTeamA = pairedA.joinToString(", ") { it.first }
            val newTeamAIds = pairedA.joinToString(",") { it.second }.takeIf { idsA.isNotEmpty() } ?: ""

            val namesB = match.teamB.split(", ").toMutableList()
            val idsB = if (match.teamBIds.isBlank()) emptyList() else match.teamBIds.split(",").map { it.trim() }
            val mutableIdsB = idsB.toMutableList()
            
            if (idsB.contains(playerId.toString())) {
                val index = idsB.indexOf(playerId.toString())
                if (index >= 0 && index < namesB.size) namesB[index] = newName
            } else if (idsB.isEmpty()) {
                val index = namesB.indexOf(oldName)
                if (index >= 0) namesB[index] = newName
            }

            val pairedB = namesB.zip(if (idsB.isEmpty()) List(namesB.size) { "" } else mutableIdsB).sortedBy { it.first.lowercase() }
            val newTeamB = pairedB.joinToString(", ") { it.first }
            val newTeamBIds = pairedB.joinToString(",") { it.second }.takeIf { idsB.isNotEmpty() } ?: ""

            match.copy(teamA = newTeamA, teamAIds = newTeamAIds, teamB = newTeamB, teamBIds = newTeamBIds)
        }
        if (historyToUpdate.isNotEmpty()) {
            voleiDao.updateMatchHistories(historyToUpdate)
        }

        val logsToUpdate = voleiDao.getAllEloLogsSync().filter {
            it.groupName == groupName && it.playerId == playerId
        }.map { log ->
            log.copy(playerNameSnapshot = newName)
        }
        if (logsToUpdate.isNotEmpty()) {
            voleiDao.updatePlayerEloLogs(logsToUpdate)
        }
    }
    suspend fun deletePlayer(player: com.bismarck.voleimanager.app.data.model.Player) = voleiDao.deletePlayer(player)

    // --- History ---
    suspend fun insertMatch(match: com.bismarck.voleimanager.app.data.model.MatchHistory): Long = voleiDao.insertMatch(match)
    suspend fun insertHistoryList(history: List<com.bismarck.voleimanager.app.data.model.MatchHistory>) = voleiDao.insertHistoryList(history)
    suspend fun deleteMatch(match: com.bismarck.voleimanager.app.data.model.MatchHistory) = voleiDao.deleteMatch(match)
    suspend fun getLastMatchForGroupSync(groupName: String) = voleiDao.getLastMatchForGroupSync(groupName)

    // --- Elo Logs (ESTA FUNÇÃO CORRIGE O ERRO 'insertEloLog') ---
    suspend fun insertEloLog(log: com.bismarck.voleimanager.app.data.model.PlayerEloLog) = voleiDao.insertEloLog(log)
    suspend fun insertEloLogs(logs: List<com.bismarck.voleimanager.app.data.model.PlayerEloLog>) = voleiDao.insertEloLogs(logs)
    suspend fun getEloLogsForMatchSync(matchHistoryId: Int) = voleiDao.getEloLogsForMatchSync(matchHistoryId)
    suspend fun getPreviousEloLogSync(groupName: String, playerId: Int, beforeId: Int) =
        voleiDao.getPreviousEloLogSync(groupName, playerId, beforeId)
    suspend fun deleteEloLogsForMatch(matchHistoryId: Int) = voleiDao.deleteEloLogsForMatch(matchHistoryId)

    suspend fun getPlayersByGroupSync(groupName: String) = voleiDao.getPlayersByGroupSync(groupName)
    suspend fun getHistoryByGroupSync(groupName: String) = voleiDao.getHistoryByGroupSync(groupName)
    suspend fun getEloLogsByGroupSync(groupName: String) = voleiDao.getEloLogsByGroupSync(groupName)

    // --- Configs ---
    suspend fun getGroupConfig(groupName: String) = voleiDao.getGroupConfig(groupName)
    /** Grupo novo (sem dono) fica com a conta ativa; grupos existentes mantêm a conta deles. */
    suspend fun saveGroupConfig(config: com.bismarck.voleimanager.app.data.model.GroupConfig) =
        voleiDao.saveGroupConfig(
            if (config.accountUid == null && _accountScope.value != null) config.copy(accountUid = _accountScope.value) else config
        )

    /** Grupos da conta ativa. */
    suspend fun getAllGroupConfigs(): List<GroupConfig> {
        val uid = _accountScope.value
        return voleiDao.getAllGroupConfigs().filter { it.accountUid == uid }
    }

    /** Nomes dos grupos da conta ativa (inclui nomes antigos sem configuração, que são de quem
     *  está sem conta). */
    suspend fun getAllGroupNames(): List<String> {
        val uid = _accountScope.value
        val owners = voleiDao.getAllGroupConfigs().associate { it.groupName to it.accountUid }
        return voleiDao.getAllGroupNames().filter { owners[it] == uid }
    }

    suspend fun getAllGroupConfigsOnDevice() = voleiDao.getAllGroupConfigs()
    suspend fun getAllGroupNamesOnDevice() = voleiDao.getAllGroupNames()

    /** Passa para [uid] os grupos sem dono (criados sem conta ou antes da v24). */
    suspend fun claimUnownedGroups(uid: String) {
        voleiDao.getAllGroupConfigs().filter { it.accountUid == null }
            .forEach { voleiDao.saveGroupConfig(it.copy(accountUid = uid)) }
    }

    /** Grupos de [uid] neste celular (para apagar ao sair da conta). */
    suspend fun getGroupNamesOfAccount(uid: String): List<String> =
        voleiDao.getAllGroupConfigs().filter { it.accountUid == uid }.map { it.groupName }

    /** Devolve os grupos de [uid] para o modo sem conta (ex.: a conta foi apagada). */
    suspend fun releaseGroupsOfAccount(uid: String) {
        voleiDao.getAllGroupConfigs().filter { it.accountUid == uid }
            .forEach { voleiDao.saveGroupConfig(it.copy(accountUid = null)) }
    }

    // --- Group Management ---
    suspend fun renameGroup(oldName: String, newName: String) {
        voleiDao.updatePlayerGroupNames(oldName, newName)
        voleiDao.updateHistoryGroupNames(oldName, newName)
        voleiDao.updateConfigGroupNames(oldName, newName)
        // Atualiza logs também
        voleiDao.updateEloLogGroupNames(oldName, newName)
        voleiDao.updateTournamentTeamGroupNames(oldName, newName)
        voleiDao.updateTournamentTeamMemberGroupNames(oldName, newName)
        voleiDao.updateTournamentMatchGroupNames(oldName, newName)
        voleiDao.updateGroupLogGroupNames(oldName, newName)
    }

    suspend fun deleteGroup(groupName: String) {
        voleiDao.deletePlayersByGroup(groupName)
        voleiDao.deleteHistoryByGroup(groupName)
        voleiDao.deleteConfigByGroup(groupName)
        // Deleta logs também
        voleiDao.deleteEloLogsByGroup(groupName)
        voleiDao.deleteTournamentTeamsByGroup(groupName)
        voleiDao.deleteTournamentTeamMembersByGroup(groupName)
        voleiDao.deleteTournamentMatchesByGroup(groupName)
        voleiDao.deleteGroupLogsByGroup(groupName)
    }

    // --- Tournament Teams ---
    fun tournamentTeamsByGroup(groupName: String): Flow<List<com.bismarck.voleimanager.app.data.model.TournamentTeam>> =
        voleiDao.getTournamentTeamsByGroup(groupName)

    suspend fun getTournamentTeamsByGroupSync(groupName: String) = voleiDao.getTournamentTeamsByGroupSync(groupName)
    suspend fun insertTournamentTeam(team: com.bismarck.voleimanager.app.data.model.TournamentTeam) = voleiDao.insertTournamentTeam(team)
    suspend fun insertTournamentTeams(teams: List<com.bismarck.voleimanager.app.data.model.TournamentTeam>) = voleiDao.insertTournamentTeams(teams)
    suspend fun updateTournamentTeam(team: com.bismarck.voleimanager.app.data.model.TournamentTeam) = voleiDao.updateTournamentTeam(team)
    suspend fun deleteTournamentTeam(team: com.bismarck.voleimanager.app.data.model.TournamentTeam) = voleiDao.deleteTournamentTeam(team)

    // --- Tournament Team Members ---
    fun tournamentTeamMembersByGroup(groupName: String): Flow<List<com.bismarck.voleimanager.app.data.model.TournamentTeamMember>> =
        voleiDao.getTournamentTeamMembersByGroup(groupName)

    suspend fun getTournamentTeamMembersByGroupSync(groupName: String) = voleiDao.getTournamentTeamMembersByGroupSync(groupName)
    suspend fun insertTournamentTeamMember(member: com.bismarck.voleimanager.app.data.model.TournamentTeamMember) = voleiDao.insertTournamentTeamMember(member)
    suspend fun insertTournamentTeamMembers(members: List<com.bismarck.voleimanager.app.data.model.TournamentTeamMember>) = voleiDao.insertTournamentTeamMembers(members)
    suspend fun updateTournamentTeamMembers(members: List<com.bismarck.voleimanager.app.data.model.TournamentTeamMember>) = voleiDao.updateTournamentTeamMembers(members)
    suspend fun deleteTournamentTeamMember(member: com.bismarck.voleimanager.app.data.model.TournamentTeamMember) = voleiDao.deleteTournamentTeamMember(member)

    // --- Tournament Matches ---
    fun tournamentMatchesByGroup(groupName: String): Flow<List<com.bismarck.voleimanager.app.data.model.TournamentMatch>> =
        voleiDao.getTournamentMatchesByGroup(groupName)

    suspend fun getTournamentMatchesByGroupSync(groupName: String) = voleiDao.getTournamentMatchesByGroupSync(groupName)
    suspend fun insertTournamentMatch(match: com.bismarck.voleimanager.app.data.model.TournamentMatch) = voleiDao.insertTournamentMatch(match)
    suspend fun insertTournamentMatches(matches: List<com.bismarck.voleimanager.app.data.model.TournamentMatch>) = voleiDao.insertTournamentMatches(matches)
    suspend fun updateTournamentMatch(match: com.bismarck.voleimanager.app.data.model.TournamentMatch) = voleiDao.updateTournamentMatch(match)
    suspend fun updateTournamentMatches(matches: List<com.bismarck.voleimanager.app.data.model.TournamentMatch>) = voleiDao.updateTournamentMatches(matches)
    suspend fun deleteTournamentMatch(match: com.bismarck.voleimanager.app.data.model.TournamentMatch) = voleiDao.deleteTournamentMatch(match)

    // --- Group Logs ---
    fun groupLogsByGroup(groupName: String): Flow<List<com.bismarck.voleimanager.app.data.model.GroupLog>> =
        voleiDao.getGroupLogsByGroup(groupName)

    suspend fun getGroupLogsByGroupSync(groupName: String) = voleiDao.getGroupLogsByGroupSync(groupName)
    suspend fun insertGroupLog(log: com.bismarck.voleimanager.app.data.model.GroupLog) = voleiDao.insertGroupLog(log)
    suspend fun insertGroupLogs(logs: List<com.bismarck.voleimanager.app.data.model.GroupLog>) = voleiDao.insertGroupLogs(logs)
}
