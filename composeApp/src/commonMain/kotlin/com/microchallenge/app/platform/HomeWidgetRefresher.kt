package com.microchallenge.app.platform

/** Redraws the home-screen widget (Android). The widget reads saved progress itself. */
fun interface HomeWidgetRefresher {
    fun refresh()

    companion object {
        val None = HomeWidgetRefresher { }
    }
}
