// Qualifiers for injecting coroutine dispatchers (Default, IO) instead of hard-coding
// Dispatchers.IO, so tests can replace them with a test dispatcher.

package com.aimers.waqt.core.common

import javax.inject.Qualifier

/** Coroutine dispatchers injected by qualifier so tests can swap in a test dispatcher. */
enum class WaqtDispatcher { Default, IO }

@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class Dispatcher(
    val dispatcher: WaqtDispatcher,
)
