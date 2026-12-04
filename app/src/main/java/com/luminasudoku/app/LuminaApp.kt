package com.luminasudoku.app

import android.app.Application
import com.google.android.gms.games.PlayGamesSdk
import com.google.firebase.FirebaseApp

class LuminaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        } catch (_: Exception) {
            // google-services missing / misconfigured
        }
        try {
            // Required for Play Games Services v2 sign-in
            PlayGamesSdk.initialize(this)
        } catch (_: Exception) {
            // Play Games optional if project not fully set up
        }
    }
}
