package com.example.service.caller

import android.Manifest
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.LocateBDApplication
import com.example.R
import com.example.domain.model.RiskLevel
import com.example.domain.phone.BangladeshPhoneIntelligence
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Policy-compliant Android CallScreeningService.
 * Only inspects the incoming number supplied by Android Telecom when the user
 * voluntarily sets LocateBD as their Call Screening app via RoleManager.
 * Does NOT request READ_CALL_LOG or READ_CONTACTS.
 */
class LocateBdCallScreeningService : CallScreeningService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onScreenCall(callDetails: Call.Details) {
        val rawNumber = callDetails.handle?.schemeSpecificPart.orEmpty()
        // Always allow call through by default without blocking unexpectedly
        respondToCall(callDetails, CallResponse.Builder().build())

        if (rawNumber.isBlank()) return
        val app = application as? LocateBDApplication ?: return

        scope.launch {
            val prefs = app.container.preferencesManager.preferences.first()
            if (!prefs.callScreeningEnabled) return@launch

            val analysis = BangladeshPhoneIntelligence.analyze(rawNumber)
            if (!analysis.isValid) return@launch

            val cachedCaller = app.container.database.cachedCallerDao()
                .getCaller(analysis.normalizedE164)

            val title = when {
                cachedCaller?.isVerifiedBusiness == true ->
                    "Verified: ${cachedCaller.callerLabel}"
                cachedCaller != null && cachedCaller.riskLevel == RiskLevel.HIGH_RISK.name ->
                    "High Risk Spam Alert: ${analysis.formattedNational}"
                cachedCaller != null && cachedCaller.riskLevel == RiskLevel.MODERATE_RISK.name ->
                    "Moderate Risk Caller: ${cachedCaller.callerLabel}"
                else ->
                    "LocateBD Number Info: ${analysis.formattedNational}"
            }

            val body = if (cachedCaller != null) {
                "${analysis.originalOperator} prefix • ${cachedCaller.reportCount} community report(s) (cached)"
            } else {
                "Original prefix: ${analysis.originalOperator} (MNP supported — current carrier unverified)"
            }

            postCallerInsightNotification(title, body)
        }
    }

    private fun postCallerInsightNotification(title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val manager = getSystemService(NotificationManager::class.java)
        val notification = NotificationCompat.Builder(this, LocateBDApplication.CHANNEL_CALLER_ID)
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .build()
        manager.notify(3201, notification)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
