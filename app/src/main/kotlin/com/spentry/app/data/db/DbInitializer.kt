package com.spentry.app.data.db

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DbInitializer @Inject constructor(
    private val seeder: DbSeeder,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun init() {
        scope.launch { seeder.seedIfEmpty() }
    }
}
