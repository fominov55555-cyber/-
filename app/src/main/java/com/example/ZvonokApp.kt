package com.example

import android.app.Application
import com.example.data.ScheduleRepository

class ZvonokApp : Application() {
    lateinit var repository: ScheduleRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = ScheduleRepository(this)
    }
}
