package com.lukman.katakati

import android.app.Application
import android.content.Context
import com.lukman.katakati.audio.SoundManager
import com.lukman.katakati.data.GameRepository
import com.lukman.katakati.data.SettingsRepository
import com.lukman.katakati.data.db.AppDatabase
import com.lukman.katakati.net.OnlineSession
import com.lukman.katakati.online.OnlineRepository

/** Simple manual dependency container shared by the whole app. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: AppDatabase = AppDatabase.create(context)
    val settings: SettingsRepository = SettingsRepository(context)
    val gameRepository: GameRepository = GameRepository(database)
    val sound: SoundManager = SoundManager(context, settings)

    /** Online account, friends and invites (internet play). */
    val online: OnlineRepository = OnlineRepository(context)

    /** The hotspot / Wi-Fi or internet game currently hosted or joined (null when none). */
    var onlineSession: OnlineSession? = null

    fun startOnlineSession(session: OnlineSession) {
        onlineSession?.close()
        onlineSession = session
        online.setPlaying(session.onlineUid != null)
    }

    fun endOnlineSession() {
        onlineSession?.close()
        onlineSession = null
        online.setPlaying(false)
    }
}

class KatakatiApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
