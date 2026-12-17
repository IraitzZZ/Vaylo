package com.vaylo.app

import com.vaylo.app.communication.voice.VOICE_SAMPLES
import com.vaylo.app.communication.voice.VoiceFrame
import com.vaylo.app.communication.voice.VoiceMember
import com.vaylo.app.communication.voice.VoicePresence
import com.vaylo.app.communication.voice.VoiceStream
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class VoicePresenceTest {
    private val room = UUID.randomUUID()
    private val local = UUID.randomUUID()
    private val peer = VoiceStream(UUID.randomUUID(), UUID.randomUUID())

    @Test fun packetCanBeRelayedAndDoesNotChangeAudioPackets() {
        val presence = VoiceFrame(room, peer, 0, 3, ByteArray(0), presenceMuted = true)
        val decoded = VoiceFrame.decode(presence.encode())!!
        assertEquals(room, decoded.room)
        assertEquals(peer, decoded.stream)
        assertEquals(true, decoded.presenceMuted)
        assertEquals(2, VoiceFrame.decode(decoded.copy(hopsLeft = 2).encode())!!.hopsLeft)
        assertNull(VoiceFrame.decode(presence.encode().also { it[it.lastIndex] = 2 }))

        val samples = ByteArray(VOICE_SAMPLES) { it.toByte() }
        val audio = VoiceFrame.decode(VoiceFrame(room, peer, 1, 3, samples).encode())!!
        assertNull(audio.presenceMuted)
        assertArrayEquals(samples, audio.samples)
    }

    @Test fun rosterOnlyIncludesRecentMembersFromTheSameRoom() {
        val roster = VoicePresence(room, local)
        val initial = VoiceFrame(room, peer, 0, 1, ByteArray(0), presenceMuted = true)
        assertFalse(roster.accept(initial.copy(room = UUID.randomUUID()), 0))
        assertFalse(roster.accept(initial.copy(stream = peer.copy(participant = local)), 0))
        assertTrue(roster.accept(initial, 10))
        assertEquals(listOf(VoiceMember(peer.participant, true)), roster.members(10))

        assertTrue(roster.accept(initial.copy(sequence = 1, presenceMuted = false), 2_010))
        assertFalse(roster.accept(initial, 3_010))
        assertEquals(listOf(VoiceMember(peer.participant, false)), roster.members(9_009))
        assertTrue(roster.members(9_010).isEmpty())
    }
}
