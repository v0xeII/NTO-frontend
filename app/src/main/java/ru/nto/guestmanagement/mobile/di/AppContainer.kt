package ru.nto.guestmanagement.mobile.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.ktor.client.HttpClient
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.defaultRequest
import ru.nto.guestmanagement.mobile.Constants
import ru.nto.guestmanagement.mobile.data.SessionStorage
import ru.nto.guestmanagement.mobile.data.SystemTimeProvider
import ru.nto.guestmanagement.mobile.data.TimeProvider

class AppContainer(
    engine: HttpClientEngine,
    dataStore: DataStore<Preferences>,
    val timeProvider: TimeProvider,
) {
    val httpClient: HttpClient = HttpClient(engine) {
        expectSuccess = false
        defaultRequest {
            url(Constants.HOST)
        }
    }

    val session: SessionStorage = SessionStorage(dataStore)

    companion object {
        private val stores = ConcurrentHashMap<String, DataStore<Preferences>>()

        fun create(context: Context): AppContainer {
            val file = DataStorePaths.file(context, DataStorePaths.SESSION_FILE)
            val dataStore = stores.getOrPut(file.absolutePath) {
                PreferenceDataStoreFactory.create(scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)) { file }
            }
            return AppContainer(CIO.create(), dataStore, SystemTimeProvider)
        }
    }
}

interface ContainerProvider {
    val container: AppContainer
}
