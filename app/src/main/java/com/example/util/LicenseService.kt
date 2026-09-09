package com.example.util

import com.example.repository.LicenseRepository
import com.example.repository.LicenseRepositoryImpl
import com.example.repository.LicenseValidationResult

object LicenseService {
    private val repository: LicenseRepository = LicenseRepositoryImpl.getInstance()

    sealed class VerificationResult {
        object Success : VerificationResult()
        class Error(val message: String) : VerificationResult()
    }

    /**
     * Checks the license key on Firebase Realtime Database using the repository layer.
     */
    suspend fun verifyLicenseKey(secretKey: String, deviceHwid: String): VerificationResult {
        return when (val result = repository.verifyAndActivateLicense(secretKey, deviceHwid)) {
            is LicenseValidationResult.Success -> VerificationResult.Success
            is LicenseValidationResult.Revoked -> VerificationResult.Error(result.message)
            is LicenseValidationResult.UsedOnOtherDevice -> VerificationResult.Error(result.message)
            is LicenseValidationResult.NotFound -> VerificationResult.Error(result.message)
            is LicenseValidationResult.Error -> VerificationResult.Error(result.message)
        }
    }
}

