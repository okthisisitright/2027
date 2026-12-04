package com.archive2027.nexus

import java.time.Instant
import java.util.UUID

enum class GrantReason { DAILY, WEEKLY, MILESTONE, SHOP }

data class CollectibleGrant(
    val id: UUID,
    val occurredAt: Instant,
    val reason: GrantReason,
    val collectible: String = RELIS_STARTER_PACK
) {
    companion object {
        const val VERSION = 1
        const val TYPE = "collectible.sealed.granted"
        const val SOURCE = "2027"
        const val DESTINATION = "relis"
        const val RELIS_STARTER_PACK = "relis.sealed.standard"
        const val PROVIDER_METHOD = "accept_nexus_event"
        const val PAYLOAD = "nexus.payload"
        const val ACK_ID = "nexus.ack.id"
        const val ACK_STATUS = "nexus.ack.status"
    }
}

enum class Acknowledgement { STORED, ALREADY_STORED }

sealed interface Delivery {
    data class Acknowledged(val id: UUID, val status: Acknowledgement) : Delivery
    data class Pending(val reason: String) : Delivery
}

fun interface CollectibleReceiver {
    fun deliver(grant: CollectibleGrant): Delivery
}

fun Delivery.confirms(grant: CollectibleGrant): Boolean =
    this is Delivery.Acknowledged && id == grant.id
