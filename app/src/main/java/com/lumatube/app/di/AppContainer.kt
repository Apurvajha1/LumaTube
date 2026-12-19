package com.lumatube.app.di

import android.content.Context
import com.lumatube.app.data.local.AccountStore
import com.lumatube.app.data.local.LumaTubeDatabase
import com.lumatube.app.data.local.SettingsDataStore
import com.lumatube.app.data.remote.DeArrowApi
import com.lumatube.app.data.remote.NewPipeYouTubeRepository
import com.lumatube.app.data.remote.OkHttpDownloader
import com.lumatube.app.data.remote.ReturnYouTubeDislikeApi
import com.lumatube.app.data.remote.SponsorBlockApi
import com.lumatube.app.data.remote.YouTubeAccountFeedApi
import com.lumatube.app.data.remote.YouTubeRepository
import com.lumatube.app.data.repository.AccountSyncManager
import com.lumatube.app.data.repository.BackupManager
import com.lumatube.app.data.repository.LibraryRepository
import com.lumatube.app.player.PlayerController
import kotlinx.serialization.json.Json
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Protocol
import org.schabi.newpipe.extractor.NewPipe
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {

    val json: Json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    val accountStore: AccountStore = AccountStore(context)

    init {
        NewPipe.init(OkHttpDownloader(okHttpClient) { accountStore.cachedCookie })
    }

    val database: LumaTubeDatabase = LumaTubeDatabase.getInstance(context)
    val settingsDataStore: SettingsDataStore = SettingsDataStore(context)
    val youTubeRepository: YouTubeRepository = NewPipeYouTubeRepository()
    val accountFeedApi: YouTubeAccountFeedApi = YouTubeAccountFeedApi(okHttpClient, accountStore, json)
    val sponsorBlockApi: SponsorBlockApi = SponsorBlockApi(okHttpClient, json)
    val returnYouTubeDislikeApi: ReturnYouTubeDislikeApi = ReturnYouTubeDislikeApi(okHttpClient, json)
    val deArrowApi: DeArrowApi = DeArrowApi(okHttpClient, json)
    val libraryRepository: LibraryRepository = LibraryRepository(database)
    val accountSyncManager: AccountSyncManager = AccountSyncManager(accountStore, accountFeedApi, libraryRepository)
    val backupManager: BackupManager = BackupManager(database, json)
    val playerController: PlayerController = PlayerController(
        context = context.applicationContext,
        okHttpClient = okHttpClient,
        youTubeRepository = youTubeRepository,
        sponsorBlockApi = sponsorBlockApi,
        libraryRepository = libraryRepository,
        settingsDataStore = settingsDataStore
    )
}
