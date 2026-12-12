package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.di.AppContainer

class LocateBDApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            val locationChannel = NotificationChannel(
                CHANNEL_LIVE_LOCATION,
                getString(R.string.channel_live_location_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.channel_live_location_desc)
                setShowBadge(false)
            }

            val callerChannel = NotificationChannel(
                CHANNEL_CALLER_ID,
                getString(R.string.channel_caller_id_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.channel_caller_id_desc)
            }

            manager.createNotificationChannel(locationChannel)
            manager.createNotificationChannel(callerChannel)
        }
    }

    companion object {
        const val CHANNEL_LIVE_LOCATION = "locatebd_live_location"
        const val CHANNEL_CALLER_ID = "locatebd_caller_id"
    }
}
