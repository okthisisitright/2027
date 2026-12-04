package com.archive2027.data

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.archive2027.ArchiveApp
import com.archive2027.domain.Preferences
import com.archive2027.nexus.Acknowledgement
import com.archive2027.nexus.CollectibleGrant
import com.archive2027.nexus.CollectibleReceiver
import com.archive2027.nexus.Delivery
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val RELIS_AUTHORITY = "com.nexusbridge.relis.v1"

internal class RelisReceiver(private val context: Context, private val settings: Preferences) : CollectibleReceiver {
    override fun deliver(grant: CollectibleGrant): Delivery {
        val pin = certificatePin(settings.relisCertificate)
        val packageName = settings.relisPackage
        if (pin == null || packageName.isBlank()) return Delivery.Pending("Set the Relis package and signing fingerprint in Settings.")
        val manager = context.packageManager
        val provider = manager.resolveContentProvider(RELIS_AUTHORITY, 0)
            ?: return Delivery.Pending("Relis is unavailable on this device.")
        if (provider.packageName != packageName) return Delivery.Pending("The installed receiver package doesn’t match Settings.")

        @Suppress("DEPRECATION")
        val signers = try {
            manager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo?.apkContentsSigners
        } catch (_: PackageManager.NameNotFoundException) { null }
        val signer = signers?.singleOrNull()
        if (signer == null || !MessageDigest.isEqual(MessageDigest.getInstance("SHA-256").digest(signer.toByteArray()), pin)) {
            return Delivery.Pending("The installed Relis signing fingerprint doesn’t match Settings.")
        }
        return try {
            val client = context.contentResolver.acquireUnstableContentProviderClient(Uri.parse("content://$RELIS_AUTHORITY"))
                ?: return Delivery.Pending("Relis is unavailable on this device.")
            val reply = client.use {
                val body = JSONObject()
                    .put("version", CollectibleGrant.VERSION)
                    .put("type", CollectibleGrant.TYPE)
                    .put("id", grant.id.toString())
                    .put("source", CollectibleGrant.SOURCE)
                    .put("destination", CollectibleGrant.DESTINATION)
                    .put("occurredAt", grant.occurredAt.toString())
                    .put("reason", grant.reason.name)
                    .put("collectible", grant.collectible).toString()
                it.call(CollectibleGrant.PROVIDER_METHOD, null, Bundle().apply { putString(CollectibleGrant.PAYLOAD, body) })
            }
            val id = reply?.getString(CollectibleGrant.ACK_ID)?.let(UUID::fromString)
            val status = reply?.getString(CollectibleGrant.ACK_STATUS)?.let(Acknowledgement::valueOf)
            if (id == grant.id && status != null) Delivery.Acknowledged(id, status)
            else Delivery.Pending("Relis returned an incomplete receipt.")
        } catch (_: SecurityException) {
            Delivery.Pending("Relis denied the local transfer.")
        } catch (_: Exception) {
            Delivery.Pending("Relis did not confirm the transfer. It will be retried.")
        }
    }

    companion object {
        fun certificatePin(raw: String): ByteArray? {
            val normalized = raw.filterNot { it == ':' || it.isWhitespace() }
            if (!normalized.matches(Regex("[a-fA-F0-9]{64}"))) return null
            return normalized.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        }
    }
}

class TransferWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val store = (applicationContext as ArchiveApp).store
        store.load()
        val archive = store.state.value ?: return Result.success()
        val receiver = RelisReceiver(applicationContext, archive.preferences)
        archive.transfers.filterNot { it.confirmed }.forEach { transfer ->
            val result = withContext(Dispatchers.IO) { receiver.deliver(transfer.grant) }
            store.recordDelivery(transfer.grant, result)
        }
        return Result.success()
    }
}

object BridgeWork {
    fun enqueue(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork("nexus-send", ExistingWorkPolicy.APPEND_OR_REPLACE,
            OneTimeWorkRequestBuilder<TransferWorker>().build())
    }

    fun background(context: Context) {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("nexus-retry", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<TransferWorker>(6, TimeUnit.HOURS).build())
    }
}
