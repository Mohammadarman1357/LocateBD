package com.example.di

import android.content.Context
import com.example.R
import com.example.core.datastore.PreferencesManager
import com.example.core.network.NetworkMonitor
import com.example.data.local.LocateBdDatabase
import com.example.data.repository.AdminRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.LocationSharingRepository
import com.example.data.repository.LookupAndCallerRepository
import com.example.data.repository.NotificationRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    init {
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
    }

    val firestoreDatabaseId: String = appContext.getString(R.string.firestore_database_id)
    val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(firestoreDatabaseId)
    val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()

    val database: LocateBdDatabase = LocateBdDatabase.getInstance(appContext)
    val preferencesManager: PreferencesManager = PreferencesManager(appContext)
    val networkMonitor: NetworkMonitor = NetworkMonitor(appContext)

    val authRepository: AuthRepository = AuthRepository(firestore, firebaseAuth)
    val lookupAndCallerRepository: LookupAndCallerRepository = LookupAndCallerRepository(
        db = firestore,
        cachedLookupDao = database.cachedLookupDao(),
        cachedCallerDao = database.cachedCallerDao(),
        auth = firebaseAuth
    )
    val locationSharingRepository: LocationSharingRepository = LocationSharingRepository(
        db = firestore,
        auth = firebaseAuth
    )
    val notificationRepository: NotificationRepository = NotificationRepository(
        db = firestore,
        auth = firebaseAuth
    )
    val adminRepository: AdminRepository = AdminRepository(
        db = firestore,
        auth = firebaseAuth
    )
}
