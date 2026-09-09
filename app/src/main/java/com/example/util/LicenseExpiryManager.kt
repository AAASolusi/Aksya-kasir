package com.example.util

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Background timer and service manager that periodically verifies license expiration
 * every 24 hours. If the current date exceeds the expiry date, triggers an expiration
 * event to navigate users back to the login screen.
 */
object LicenseExpiryManager {
    private const val TAG = "LicenseExpiryManager"
    const val CHECK_INTERVAL_MS = 24 * 60 * 60 * 1000L // 24 hours

    private val managerScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var periodicJob: Job? = null

    private val _licenseExpiredEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val licenseExpiredEvents: SharedFlow<String> = _licenseExpiredEvents.asSharedFlow()

    private val listeners = mutableListOf<(String) -> Unit>()

    /**
     * Registers a callback listener to receive notifications when a license expires.
     */
    fun addExpiryListener(listener: (String) -> Unit) {
        synchronized(listeners) {
            if (!listeners.contains(listener)) {
                listeners.add(listener)
            }
        }
    }

    /**
     * Unregisters an existing expiry listener.
     */
    fun removeExpiryListener(listener: (String) -> Unit) {
        synchronized(listeners) {
            listeners.remove(listener)
        }
    }

    /**
     * Starts the periodic background checker loop that evaluates expiry every 24 hours.
     */
    fun startPeriodicChecker(context: Context, intervalMs: Long = CHECK_INTERVAL_MS) {
        val appContext = context.applicationContext
        periodicJob?.cancel()
        periodicJob = managerScope.launch {
            Log.d(TAG, "Starting periodic license expiration checker (interval: ${intervalMs / 1000}s)")
            while (isActive) {
                // Perform check
                checkAndEnforceExpiry(appContext)

                // Wait 24 hours before next evaluation
                delay(intervalMs)
            }
        }
    }

    /**
     * Stops the periodic background checker.
     */
    fun stopPeriodicChecker() {
        periodicJob?.cancel()
        periodicJob = null
    }

    /**
     * Checks license status immediately and triggers expiration actions if expired.
     * Returns true if license is still valid, false if expired or revoked.
     */
    fun checkAndEnforceExpiry(context: Context): Boolean {
        val isLicensed = LicenseManager.isLicensed(context)
        if (!isLicensed) {
            val expiryDate = LicenseManager.getSavedLicenseExpiry(context) ?: "Expired"
            Log.w(TAG, "License expired or revoked! Expiry date: $expiryDate. Triggering navigation to login.")
            
            // Broadcast expiration event
            _licenseExpiredEvents.tryEmit(expiryDate)
            val currentListeners = synchronized(listeners) { listeners.toList() }
            currentListeners.forEach { listener ->
                try {
                    listener(expiryDate)
                } catch (e: Exception) {
                    Log.e(TAG, "Error notifying expiry listener", e)
                }
            }
            return false
        }
        return true
    }
}
