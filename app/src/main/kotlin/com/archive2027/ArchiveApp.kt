package com.archive2027

import android.app.Application
import com.archive2027.data.ArchiveStore
import com.archive2027.data.PhotoLibrary

class ArchiveApp : Application() {
    val store by lazy { ArchiveStore(this) }
    val photos by lazy { PhotoLibrary(this) }
}
