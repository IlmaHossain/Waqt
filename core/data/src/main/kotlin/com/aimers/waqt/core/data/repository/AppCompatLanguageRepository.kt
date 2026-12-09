// Per-app UI language via AppCompat (FR-LANG-01, FR-LANG-04). The platform stores the choice
// (LocaleManager on Android 13+, AppCompat's own storage below that) and recreates the
// activity, so the app never keeps a second copy that could drift out of sync.

package com.aimers.waqt.core.data.repository

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.repository.AppLanguageRepository
import java.util.Locale
import javax.inject.Inject

class AppCompatLanguageRepository
    @Inject
    constructor() : AppLanguageRepository {
        override fun currentLanguage(): AppLanguage {
            val locales = AppCompatDelegate.getApplicationLocales()
            val language = if (locales.isEmpty) Locale.getDefault().language else locales[0]?.language
            return if (language == BANGLA_TAG) AppLanguage.BANGLA else AppLanguage.ENGLISH
        }

        override fun setLanguage(language: AppLanguage) {
            val tag =
                when (language) {
                    AppLanguage.ENGLISH -> ENGLISH_TAG
                    AppLanguage.BANGLA -> BANGLA_TAG
                }
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
        }

        private companion object {
            const val ENGLISH_TAG = "en"
            const val BANGLA_TAG = "bn"
        }
    }
