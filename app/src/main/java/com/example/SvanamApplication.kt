package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.repository.SvanamRepository

class SvanamApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: SvanamRepository by lazy { SvanamRepository(database) }
}
