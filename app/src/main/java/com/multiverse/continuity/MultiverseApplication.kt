package com.multiverse.continuity

import android.app.Application
import com.multiverse.continuity.data.local.MultiverseDatabase
import com.multiverse.continuity.data.preferences.AppSettingsDataStore
import com.multiverse.continuity.data.remote.gemini.GeminiInteractionsApiService
import com.multiverse.continuity.data.remote.manifest.RemoteManifestApiService
import com.multiverse.continuity.data.remote.tmdb.TmdbApiService
import com.multiverse.continuity.data.repository.MultiverseRepository
import com.multiverse.continuity.data.repository.SeedCatalogLoader
import com.multiverse.continuity.data.repository.WatchStateBackupManager
import com.multiverse.continuity.domain.lore.WatcherContinuityEngine
import com.multiverse.continuity.domain.placement.CompositeTimelinePlacementResolver
import com.multiverse.continuity.domain.placement.GeminiTimelinePlacementResolver
import com.multiverse.continuity.domain.placement.HeuristicTimelinePlacementResolver
import com.multiverse.continuity.sync.PremiereAlertWorker
import com.multiverse.continuity.sync.SyncScheduler
import com.multiverse.continuity.wear.WearSyncBridge
import com.multiverse.continuity.widget.MultiverseUpNextWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(
    context: Application,
    private val backgroundScope: CoroutineScope
) {
    private val networkJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonContentType = "application/json".toMediaType()

    val database: MultiverseDatabase = MultiverseDatabase.getInstance(context)
    val settingsDataStore: AppSettingsDataStore = AppSettingsDataStore(context)
    val seedCatalogLoader: SeedCatalogLoader = SeedCatalogLoader(context, networkJson)

    val tmdbApiService: TmdbApiService = Retrofit.Builder()
        .baseUrl(TmdbApiService.BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(networkJson.asConverterFactory(jsonContentType))
        .build()
        .create(TmdbApiService::class.java)

    val geminiApiService: GeminiInteractionsApiService = Retrofit.Builder()
        .baseUrl(GeminiInteractionsApiService.BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(networkJson.asConverterFactory(jsonContentType))
        .build()
        .create(GeminiInteractionsApiService::class.java)

    val remoteManifestApiService: RemoteManifestApiService = Retrofit.Builder()
        .baseUrl("https://raw.githubusercontent.com/")
        .client(okHttpClient)
        .addConverterFactory(networkJson.asConverterFactory(jsonContentType))
        .build()
        .create(RemoteManifestApiService::class.java)

    val placementResolver: CompositeTimelinePlacementResolver = CompositeTimelinePlacementResolver(
        geminiResolver = GeminiTimelinePlacementResolver(
            geminiApi = geminiApiService,
            apiKeyProvider = { settingsDataStore.getSnapshot().geminiApiKey },
            json = networkJson,
            onDeviceNanoEnabledProvider = { settingsDataStore.getSnapshot().onDeviceGeminiNanoEnabled },
            appContext = context
        ),
        heuristicResolver = HeuristicTimelinePlacementResolver()
    )

    val watcherEngine: WatcherContinuityEngine = WatcherContinuityEngine(
        geminiApi = geminiApiService,
        apiKeyProvider = { settingsDataStore.getSnapshot().geminiApiKey },
        json = networkJson,
        onDeviceNanoEnabledProvider = { settingsDataStore.getSnapshot().onDeviceGeminiNanoEnabled },
        appContext = context
    )

    val backupManager: WatchStateBackupManager = WatchStateBackupManager(
        context = context,
        mediaCatalogDao = database.mediaCatalogDao(),
        userWatchStateDao = database.userWatchStateDao(),
        customWatchlistDao = database.customWatchlistDao(),
        vaultAndLoreDao = database.vaultAndLoreDao(),
        settingsDataStore = settingsDataStore
    )

    val repository: MultiverseRepository = MultiverseRepository(
        mediaCatalogDao = database.mediaCatalogDao(),
        userWatchStateDao = database.userWatchStateDao(),
        customWatchlistDao = database.customWatchlistDao(),
        episodeDetailDao = database.episodeDetailDao(),
        vaultAndLoreDao = database.vaultAndLoreDao(),
        searchFtsDao = database.searchFtsDao(),
        seedCatalogLoader = seedCatalogLoader,
        settingsDataStore = settingsDataStore,
        tmdbApiService = tmdbApiService,
        remoteManifestApiService = remoteManifestApiService,
        placementResolver = placementResolver,
        onHomeWidgetRefreshRequested = {
            MultiverseUpNextWidgetProvider.refreshAllWidgets(context)
            backgroundScope.launch {
                WearSyncBridge.pushSnapshotToWatch(context)
            }
        },
        onWatchStateMutated = { mutatedTmdbId ->
            backgroundScope.launch {
                backupManager.autoScrobbleSingleEntryIfEnabled(mutatedTmdbId)
            }
        }
    )
}

class MultiverseApplication : Application(), coil.ImageLoaderFactory {
    private val appExceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, _ ->
        // Never allow background hydration or Wearable sync exceptions to crash the foreground process
    }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + appExceptionHandler)

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this, appScope)
        appScope.launch {
            runCatching { container.repository.ensureSeedCatalogLoaded() }
            runCatching { WearSyncBridge.pushSnapshotToWatch(this@MultiverseApplication) }
            runCatching {
                com.multiverse.continuity.data.remote.ZeroKeyPosterHydrator.hydrateMissingPostersInBackground(
                    mediaCatalogDao = container.database.mediaCatalogDao(),
                    okHttpClient = container.okHttpClient,
                    episodeDetailDao = container.database.episodeDetailDao()
                )
            }
        }
        runCatching { SyncScheduler.schedulePeriodicBackgroundSync(this) }
        runCatching { PremiereAlertWorker.scheduleDailyPremiereAlerts(this) }
        runCatching { com.multiverse.continuity.sync.RollingBackupWorker.scheduleWeeklyRollingBackup(this) }
    }

    override fun newImageLoader(): coil.ImageLoader {
        return runCatching {
            coil.ImageLoader.Builder(this)
                .okHttpClient {
                    if (::container.isInitialized) container.okHttpClient else OkHttpClient()
                }
                .memoryCache {
                    coil.memory.MemoryCache.Builder(this)
                        .maxSizePercent(0.25)
                        .build()
                }
                .diskCache {
                    coil.disk.DiskCache.Builder()
                        .directory(cacheDir.resolve("disney_plus_media_cache"))
                        .maxSizeBytes(250L * 1024L * 1024L) // 250 MB persistent offline photo LRU cache
                        .build()
                }
                .respectCacheHeaders(false)
                .crossfade(220)
                .build()
        }.getOrElse {
            coil.ImageLoader(this)
        }
    }
}
