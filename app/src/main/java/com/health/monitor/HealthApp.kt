package com.health.monitor

import android.app.Application
import com.health.monitor.data.db.HealthDatabase
import com.health.monitor.data.repository.*

class HealthApp : Application() {
    lateinit var database: HealthDatabase
        private set

    lateinit var authRepository: AuthRepository
        private set
    lateinit var cycleRepository: CycleRepository
        private set
    lateinit var healthRepository: HealthRepository
        private set
    lateinit var pregnancyRepository: PregnancyRepository
        private set
    lateinit var communityRepository: CommunityRepository
        private set
    lateinit var suggestionRepository: SuggestionRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = HealthDatabase.getDatabase(this)

        authRepository = AuthRepository(database.userDao())
        cycleRepository = CycleRepository(database.cycleLogDao())
        healthRepository = HealthRepository(database.bodyMetricDao())
        pregnancyRepository = PregnancyRepository(
            database.pregnancyDao(),
            database.kickCountDao(),
            database.contractionDao(),
            database.appointmentDao(),
            database.pregnancySymptomDao()
        )
        communityRepository = CommunityRepository(
            database.communityArticleDao(),
            database.savedArticleDao()
        )
        suggestionRepository = SuggestionRepository(database.healthSuggestionDao())
    }
}
