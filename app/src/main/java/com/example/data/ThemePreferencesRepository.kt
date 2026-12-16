package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kangen_appearance_prefs"
)

enum class AppThemeMode(val storageKey: String, val labelId: String) {
    SYSTEM("system", "Otomatis"),
    LIGHT("light", "Terang"),
    DARK("dark", "Gelap");

    companion object {
        fun fromKey(raw: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey == raw } ?: LIGHT
    }
}

enum class AppBackdropStyle(
    val storageKey: String,
    val titleId: String,
    val subtitleId: String
) {
    SURAT_SENJA("surat_senja", "Surat Senja", "Kontur & pesawat kertas"),
    PETA_GARIS("peta_garis", "Peta Garis", "Meridian & kompas"),
    TAMAN_EMBUN("taman_embun", "Taman Embun", "Botani & embun pagi"),
    LANGIT_RINDU("langit_rindu", "Langit Rindu", "Sabit & bintang tenang"),
    KERTAS_JURNAL("kertas_jurnal", "Kertas Jurnal", "Kisi & prangko klasik");

    companion object {
        fun fromKey(raw: String?): AppBackdropStyle =
            entries.firstOrNull { it.storageKey == raw } ?: SURAT_SENJA
    }
}

data class KangenAppearanceSettings(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val backdropStyle: AppBackdropStyle = AppBackdropStyle.SURAT_SENJA
)

class ThemePreferencesRepository(private val appContext: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BACKDROP_STYLE = stringPreferencesKey("backdrop_style")
    }

    val settingsFlow: Flow<KangenAppearanceSettings> = appContext.appearanceDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            KangenAppearanceSettings(
                themeMode = AppThemeMode.fromKey(prefs[Keys.THEME_MODE]),
                backdropStyle = AppBackdropStyle.fromKey(prefs[Keys.BACKDROP_STYLE])
            )
        }

    suspend fun setThemeMode(mode: AppThemeMode) {
        appContext.appearanceDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.storageKey
        }
    }

    suspend fun setBackdropStyle(style: AppBackdropStyle) {
        appContext.appearanceDataStore.edit { prefs ->
            prefs[Keys.BACKDROP_STYLE] = style.storageKey
        }
    }
}
