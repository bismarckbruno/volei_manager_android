package com.bismarck.voleimanager.app.data

import com.bismarck.voleimanager.app.data.model.GroupConfig
import com.bismarck.voleimanager.app.ui.viewmodel.FakeVoleiDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** Grupos separados por conta do app ([GroupConfig.accountUid]) no mesmo celular. */
class AccountScopeRepositoryTest {

    @Test
    fun eachAccountSeesOnlyItsGroups() = runBlocking {
        val repo = VoleiRepository(FakeVoleiDao())
        repo.saveGroupConfig(GroupConfig(groupName = "Antigo"))

        // A primeira conta assume os grupos que já estavam no celular.
        repo.claimUnownedGroups("A")
        repo.setAccountScope("A")
        repo.saveGroupConfig(GroupConfig(groupName = "Da A"))
        assertEquals(listOf("Antigo", "Da A"), repo.getAllGroupNames().sorted())

        repo.setAccountScope("B")
        assertEquals(emptyList<String>(), repo.getAllGroupNames())
        repo.saveGroupConfig(GroupConfig(groupName = "Da B"))
        assertEquals(listOf("Da B"), repo.allGroupConfigs.first().map { it.groupName })
        assertEquals("B", repo.getGroupConfig("Da B")?.accountUid)

        // Salvar um grupo existente não muda a conta dele.
        repo.saveGroupConfig(repo.getGroupConfig("Da A")!!.copy(teamSize = 6))
        assertEquals("A", repo.getGroupConfig("Da A")?.accountUid)

        assertEquals(3, repo.getAllGroupNamesOnDevice().size)
        assertEquals(listOf("Antigo", "Da A"), repo.getGroupNamesOfAccount("A").sorted())

        // Grupos das outras contas, para esconder das listas montadas a partir de jogadores/partidas.
        repo.setAccountScope("A")
        assertEquals(setOf("Da B"), repo.otherAccountsGroupNames.first())

        // Sem conta: só grupos sem dono.
        repo.setAccountScope(null)
        assertEquals(emptyList<String>(), repo.getAllGroupNames())
    }
}
