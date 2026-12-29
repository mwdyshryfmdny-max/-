package com.example.data

import android.content.Context
import com.example.data.local.AlMorakmeenDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.AdminRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.CommunityRepository
import com.example.data.repository.RoomRepository
import com.example.data.repository.TaskPointsRepository

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: AlMorakmeenDatabase = AlMorakmeenDatabase.getInstance(appContext)
    val prefs: PreferencesManager = PreferencesManager(appContext)
    val authRepository: AuthRepository = AuthRepository(database, prefs)
    val roomRepository: RoomRepository = RoomRepository(database)
    val taskPointsRepository: TaskPointsRepository = TaskPointsRepository(database)
    val communityRepository: CommunityRepository = CommunityRepository(database)
    val adminRepository: AdminRepository = AdminRepository(database)
}
