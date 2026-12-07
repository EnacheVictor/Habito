package com.victorenache.habito.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath

/** File name for the preferences DataStore on every platform. */
const val SETTINGS_FILE_NAME = "habito.preferences_pb"

/** Each platform passes the absolute path of [SETTINGS_FILE_NAME] in its own storage. */
fun createSettingsDataStore(absolutePath: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { absolutePath.toPath() })
