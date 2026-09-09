package com.example

import android.app.Application
import com.example.license.LicenseSDK

class KasirApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        LicenseSDK.init(this)
    }
}



