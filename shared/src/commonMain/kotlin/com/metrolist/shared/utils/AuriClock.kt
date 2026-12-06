package com.metrolist.shared.utils

import kotlin.time.Clock

object AuriClock {
    fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()
}
