package io.github.abhijithreji.playr.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.github.abhijithreji.playr.data.PreferenceStore
import io.github.abhijithreji.playr.data.SafMediaScanner
import io.github.abhijithreji.playr.data.TmdbClient
import io.github.abhijithreji.playr.data.db.PlayrDatabase
import io.github.abhijithreji.playr.data.repository.LibraryRepository
import io.github.abhijithreji.playr.data.repository.PlaybackRepository
import io.github.abhijithreji.playr.ui.viewmodel.LibraryViewModel

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: PlayrDatabase = PlayrDatabase.getInstance(appContext)
    val preferenceStore: PreferenceStore = PreferenceStore(appContext)
    val scanner: SafMediaScanner = SafMediaScanner(appContext.contentResolver)
    val tmdbClient: TmdbClient = TmdbClient()

    val libraryRepository: LibraryRepository = LibraryRepository(
        scanner = scanner,
        tmdbClient = tmdbClient,
        overrideDao = database.titleOverrideDao(),
        metadataDao = database.titleMetadataDao(),
        preferenceStore = preferenceStore
    )

    val playbackRepository: PlaybackRepository = PlaybackRepository(
        progressDao = database.watchProgressDao()
    )

    val libraryViewModelFactory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(LibraryViewModel::class.java)) {
                return LibraryViewModel(
                    appContext = appContext,
                    database = database,
                    preferenceStore = preferenceStore,
                    libraryRepository = libraryRepository,
                    playbackRepository = playbackRepository
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
