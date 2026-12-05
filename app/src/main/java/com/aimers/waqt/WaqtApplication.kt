// Application class. @HiltAndroidApp makes it the root of Hilt's dependency graph, so
// every @AndroidEntryPoint and @HiltViewModel in the app can receive injected objects.

package com.aimers.waqt

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class WaqtApplication : Application()
