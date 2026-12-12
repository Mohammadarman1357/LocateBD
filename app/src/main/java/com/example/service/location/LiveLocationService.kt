package com.example.service.location

import android.Manifest
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.LocateBDApplication
import com.example.MainActivity
import com.example.R
import com.example.domain.model.NotificationCategory
import com.example.domain.model.SessionStatus
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground location service started ONLY after explicit recipient consent and
 * granted runtime location permissions. Immediately stops on user revocation or expiration.
 */
class LiveLocationService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var fusedClient: FusedLocationProviderClient
    private var locationCallback: LocationCallback? = null
    private var fallbackLocationListener: LocationListener? = null
    private var expiryWatchJob: Job? = null

    private var activeSessionId: String? = null
    private var expiresAtMillis: Long = 0L
    private var viewerName: String = "Trusted Contact"

    override fun onCreate() {
        super.onCreate()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                val sid = intent.getStringExtra(EXTRA_SESSION_ID) ?: activeSessionId
                stopSharingAndCleanup(sid, SessionStatus.STOPPED)
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val sessionId = intent.getStringExtra(EXTRA_SESSION_ID)
                val expiry = intent.getLongExtra(EXTRA_EXPIRES_AT_MILLIS, 0L)
                viewerName = intent.getStringExtra(EXTRA_VIEWER_NAME) ?: "Trusted Contact"
                if (sessionId.isNullOrBlank() || expiry <= System.currentTimeMillis()) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                if (!hasLocationPermission()) {
                    Log.w(TAG, "Refusing to start LiveLocationService without location permission")
                    stopSelf()
                    return START_NOT_STICKY
                }

                activeSessionId = sessionId
                expiresAtMillis = expiry
                _activeSharingSessionId.value = sessionId

                val notification = buildNotification(viewerName)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                startLocationUpdates(sessionId)
                startExpiryWatcher(sessionId, expiry)
            }
        }
        return START_NOT_STICKY
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @Suppress("MissingPermission")
    private fun startLocationUpdates(sessionId: String) {
        stopLocationUpdates()
        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 10_000L)
            .setMinUpdateIntervalMillis(5_000L)
            .setMinUpdateDistanceMeters(5f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                onLocationAcquired(sessionId, loc)
            }
        }
        locationCallback = callback

        try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
            fusedClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) onLocationAcquired(sessionId, loc)
            }
        } catch (e: Exception) {
            Log.w(TAG, "FusedLocationProvider unavailable, falling back to LocationManager", e)
            startLocationManagerFallback(sessionId)
        }
    }

    @Suppress("MissingPermission")
    private fun startLocationManagerFallback(sessionId: String) {
        val lm = getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val listener = LocationListener { loc -> onLocationAcquired(sessionId, loc) }
        fallbackLocationListener = listener
        try {
            val provider = when {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> null
            }
            if (provider != null) {
                lm.requestLocationUpdates(provider, 10_000L, 5f, listener, Looper.getMainLooper())
            }
        } catch (e: Exception) {
            Log.e(TAG, "LocationManager fallback failed", e)
        }
    }

    private fun onLocationAcquired(sessionId: String, location: Location) {
        if (System.currentTimeMillis() >= expiresAtMillis) {
            stopSharingAndCleanup(sessionId, SessionStatus.EXPIRED)
            return
        }
        val app = application as? LocateBDApplication ?: return
        serviceScope.launch {
            val result = app.container.locationSharingRepository.pushLiveLocation(
                sessionId = sessionId,
                latitude = location.latitude,
                longitude = location.longitude,
                accuracyMeters = location.accuracy.toDouble()
            )
            if (result.isFailure) {
                val msg = result.exceptionOrNull()?.message.orEmpty()
                if (msg.contains("no longer active", ignoreCase = true) ||
                    msg.contains("expired", ignoreCase = true)
                ) {
                    stopLocationUpdates()
                    _activeSharingSessionId.value = null
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
    }

    private fun startExpiryWatcher(sessionId: String, expiryMillis: Long) {
        expiryWatchJob?.cancel()
        expiryWatchJob = serviceScope.launch {
            while (isActive) {
                val remaining = expiryMillis - System.currentTimeMillis()
                if (remaining <= 0L) {
                    stopSharingAndCleanup(sessionId, SessionStatus.EXPIRED)
                    break
                }
                delay(minOf(remaining, 15_000L))
            }
        }
    }

    private fun stopSharingAndCleanup(sessionId: String?, status: SessionStatus) {
        stopLocationUpdates()
        expiryWatchJob?.cancel()
        _activeSharingSessionId.value = null
        val app = application as? LocateBDApplication
        if (!sessionId.isNullOrBlank() && app != null) {
            serviceScope.launch {
                app.container.locationSharingRepository.stopOrRevokeSession(sessionId, status)
                app.container.notificationRepository.logNotification(
                    title = if (status == SessionStatus.EXPIRED) "Location session expired" else "Location sharing stopped",
                    body = "Your consent-based location session with $viewerName has ended.",
                    category = if (status == SessionStatus.EXPIRED) NotificationCategory.SESSION_EXPIRED else NotificationCategory.SHARING_STOPPED,
                    relatedId = sessionId
                )
            }
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopLocationUpdates() {
        locationCallback?.let { fusedClient.removeLocationUpdates(it) }
        locationCallback = null
        fallbackLocationListener?.let { listener ->
            val lm = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            lm?.removeUpdates(listener)
        }
        fallbackLocationListener = null
    }

    private fun buildNotification(viewer: String) =
        NotificationCompat.Builder(this, LocateBDApplication.CHANNEL_LIVE_LOCATION)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Sharing live GPS with $viewer (tap Stop to revoke)")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    100,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stop Sharing",
                PendingIntent.getService(
                    this,
                    101,
                    Intent(this, LiveLocationService::class.java).apply {
                        action = ACTION_STOP
                        putExtra(EXTRA_SESSION_ID, activeSessionId)
                    },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .build()

    override fun onDestroy() {
        stopLocationUpdates()
        expiryWatchJob?.cancel()
        _activeSharingSessionId.value = null
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "LiveLocationService"
        private const val NOTIFICATION_ID = 4102
        const val ACTION_START = "com.example.locatebd.ACTION_START_SHARING"
        const val ACTION_STOP = "com.example.locatebd.ACTION_STOP_SHARING"
        const val EXTRA_SESSION_ID = "extra_session_id"
        const val EXTRA_EXPIRES_AT_MILLIS = "extra_expires_at"
        const val EXTRA_VIEWER_NAME = "extra_viewer_name"

        private val _activeSharingSessionId = MutableStateFlow<String?>(null)
        val activeSharingSessionId: StateFlow<String?> = _activeSharingSessionId.asStateFlow()

        fun startSharing(
            context: Context,
            sessionId: String,
            expiresAtMillis: Long,
            viewerName: String
        ) {
            val intent = Intent(context, LiveLocationService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SESSION_ID, sessionId)
                putExtra(EXTRA_EXPIRES_AT_MILLIS, expiresAtMillis)
                putExtra(EXTRA_VIEWER_NAME, viewerName)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopSharing(context: Context, sessionId: String? = null) {
            val intent = Intent(context, LiveLocationService::class.java).apply {
                action = ACTION_STOP
                putExtra(EXTRA_SESSION_ID, sessionId)
            }
            context.startService(intent)
        }
    }
}
