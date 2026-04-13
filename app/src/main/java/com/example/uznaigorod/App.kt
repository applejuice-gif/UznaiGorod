package com.example.uznaigorod

import android.app.Application

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        // OSMDroid не требует API-ключа
    }
}