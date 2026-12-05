package com.example.data.local

import android.content.Context

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "neuro_challenge_prefs",
        Context.MODE_PRIVATE
    )

    fun hasSeenTutorial(gameId: String): Boolean =
        prefs.getBoolean("tutorial_seen_$gameId", false)

    fun markTutorialSeen(gameId: String) {
        prefs.edit().putBoolean("tutorial_seen_$gameId", true).apply()
    }

    fun clearTutorials() {
        val editor = prefs.edit()
        prefs.all.keys
            .filter { it.startsWith("tutorial_seen_") }
            .forEach { editor.remove(it) }
        editor.apply()
    }
}
