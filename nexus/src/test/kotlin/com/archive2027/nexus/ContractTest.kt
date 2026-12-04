package com.archive2027.nexus

import java.time.Instant
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class ContractTest {
    @Test fun acknowledgesOnlyTheMatchingEvent() {
        val event = CollectibleGrant(UUID.randomUUID(), Instant.EPOCH, GrantReason.MILESTONE)
        assertTrue(Delivery.Acknowledged(event.id, Acknowledgement.ALREADY_STORED).confirms(event))
        assertFalse(Delivery.Acknowledged(UUID.randomUUID(), Acknowledgement.STORED).confirms(event))
        assertFalse(Delivery.Pending("unavailable").confirms(event))
        assertEquals("relis.sealed.standard", event.collectible)
    }
}
