package com.bismarck.voleimanager.app.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CloudBackupChunksTest {

    @Test
    fun shortTextStaysInOneChunk() {
        assertEquals(listOf("{\"a\":1}"), splitCloudBackup("{\"a\":1}", size = 100))
        assertEquals(listOf(""), splitCloudBackup(""))
    }

    @Test
    fun chunksRejoinToTheOriginalText() {
        val json = (1..1000).joinToString(",") { "\"jogador $it\"" }
        val chunks = splitCloudBackup(json, size = 97)
        assertTrue(chunks.size > 1)
        assertTrue(chunks.all { it.length <= 97 })
        assertEquals(json, chunks.joinToString(""))
    }

    @Test
    fun neverSplitsASurrogatePair() {
        // "🏐" ocupa dois chars (par surrogate); com size 4 o corte cairia no meio dele.
        val json = "abc🏐def🏐🏐g"
        val chunks = splitCloudBackup(json, size = 4)
        chunks.forEach { chunk ->
            assertTrue(chunk.isEmpty() || !chunk.last().isHighSurrogate(), "pedaço termina no meio de um emoji: $chunk")
            assertTrue(chunk.isEmpty() || !chunk.first().isLowSurrogate(), "pedaço começa no meio de um emoji: $chunk")
        }
        assertEquals(json, chunks.joinToString(""))
    }
}
