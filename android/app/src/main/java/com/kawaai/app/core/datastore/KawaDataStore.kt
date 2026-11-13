package com.kawaai.app.core.datastore

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore

/**
 * The single DataStore instance for the whole app. Never declare another
 * `preferencesDataStore("kawa_prefs")` delegate — two delegates for the same
 * file name crash at runtime.
 */
val Context.kawaDataStore by preferencesDataStore(name = "kawa_prefs")
