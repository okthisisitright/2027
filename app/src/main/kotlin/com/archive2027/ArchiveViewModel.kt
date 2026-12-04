package com.archive2027

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.archive2027.data.Reminders
import com.archive2027.data.ArchiveBackup
import com.archive2027.data.BridgeWork
import com.archive2027.domain.Preferences
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ArchiveViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ArchiveApp
    val store = app.store
    val photos = app.photos
    val state = store.state
    private val notice = MutableStateFlow<String?>(null)
    val message = notice.asStateFlow()
    private val busy = MutableStateFlow(false)
    val saving = busy.asStateFlow()

    init {
        reload()
        BridgeWork.background(app)
    }

    fun reload() = perform { store.load() }

    fun perform(task: suspend () -> Unit) {
        if (busy.value) return
        busy.value = true
        viewModelScope.launch {
            try {
                val before = store.state.value?.transfers?.size ?: 0
                task()
                val archive = store.state.value
                if (archive != null && archive.transfers.size > before && archive.preferences.relisPackage.isNotBlank()) {
                    BridgeWork.enqueue(app)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                notice.value = failure.message?.takeIf { failure is IllegalStateException && it.length < 125 }
                    ?: "2027 couldn’t finish that change. Try again."
            } finally {
                busy.value = false
            }
        }
    }

    fun saveStamp(date: LocalDate, existing: String?, picked: Uri?, text: String, favorite: Boolean, done: () -> Unit) =
        perform {
            withContext(NonCancellable) {
                val photo = picked?.let { photos.save(it) } ?: existing
                val old = store.saveStamp(date, photo, text, favorite && photo != null)
                if (old != null && old != photo && store.state.value?.days?.values?.none { it.photo == old } == true) {
                    photos.delete(old)
                }
                if (picked != null) runCatching {
                    app.contentResolver.releasePersistableUriPermission(picked, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            done()
        }

    fun savePreferences(preferences: Preferences, done: () -> Unit) = perform {
        store.preferences(preferences)
        Reminders.schedule(app, preferences)
        if (preferences.relisPackage.isNotBlank()) BridgeWork.enqueue(app)
        done()
    }

    fun exportBackup(uri: Uri) = perform {
        ArchiveBackup(app, store).exportTo(uri)
        show("Archive backup saved.")
    }

    fun restoreBackup(uri: Uri) = perform {
        withContext(NonCancellable) {
            ArchiveBackup(app, store).restoreFrom(uri)
            store.state.value?.preferences?.let { Reminders.schedule(app, it) }
        }
        show("Archive restored.")
    }

    fun show(text: String) { notice.value = text }
    fun clearMessage() { notice.value = null }
}
