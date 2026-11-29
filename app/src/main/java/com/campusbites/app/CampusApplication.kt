package com.campusbites.app

import android.app.Application
import androidx.room.Room
import com.campusbites.app.data.CampusDatabase
import com.campusbites.app.domain.CampusService
import com.campusbites.app.data.ImageStore

class CampusApplication: Application() {
    val database: CampusDatabase by lazy {
        Room.databaseBuilder(this,CampusDatabase::class.java,"campus-bites.db")
            .addCallback(com.campusbites.app.data.DatabaseInvariants).build()
    }
    val service by lazy { CampusService(database) }
    val images by lazy { ImageStore(this) }
}
