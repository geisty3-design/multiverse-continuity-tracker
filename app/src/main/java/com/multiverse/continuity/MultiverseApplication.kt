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
import com.multiverse.continuity.domain.placement.CompositeTimelinePlacementResolver
import com.multiverse.continuity.domain.placement.GeminiTimelinePlacementResolver
import com.multiverse.continuity.domain.placement.HeuristicTimelinePlacementResolver
import com.multiverse.continuity.sync.SyncScheduler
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

class AppContainer(context: Application) {
    private val networkJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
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
            json = networkJson
        ),
        heuristicResolver = HeuristicTimelinePlacementResolver()
    )

    val repository: MultiverseRepository = MultiverseRepository(
        mediaCatalogDao = database.mediaCatalogDao(),
        userWatchStateDao = database.userWatchStateDao(),
        seedCatalogLoader = seedCatalogLoader,
        settingsDataStore = settingsDataStore,
        tmdbApiService = tmdbApiService,
        remoteManifestApiService = remoteManifestApiService,
        placementResolver = placementResolver,
        onHomeWidgetRefreshRequested = {
            com.multiverse.continuity.widget.MultiverseUpNextWidgetProvider.refreshAllWidgets(context)
        }
    )

    val backupManager: WatchStateBackupManager = WatchStateBackupManager(
        context = context,
        mediaCatalogDao = database.mediaCatalogDao(),
        userWatchStateDao = database.userWatchStateDao()
    )
}

class MultiverseApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.repository.ensureSeedCatalogLoaded()
        }
        SyncScheduler.schedulePeriodicBackgroundSync(this)
    }
}
