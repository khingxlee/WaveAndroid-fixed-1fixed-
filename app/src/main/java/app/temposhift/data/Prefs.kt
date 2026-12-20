package app.temposhift.data

import android.content.Context

/** Small settings store. */
class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("tempo_prefs", Context.MODE_PRIVATE)

    var rememberPerSong: Boolean
        get() = sp.getBoolean("remember_per_song", true)
        set(v) { sp.edit().putBoolean("remember_per_song", v).apply() }

    var batteryAsked: Boolean
        get() = sp.getBoolean("battery_asked", false)
        set(v) { sp.edit().putBoolean("battery_asked", v).apply() }

    var minDurationSec: Int
        get() = sp.getInt("min_duration_sec", 15)
        set(v) { sp.edit().putInt("min_duration_sec", v).apply() }

    var accentIndex: Int
        get() = sp.getInt("accent_index", 0)
        set(v) { sp.edit().putInt("accent_index", v).apply() }

    var amoled: Boolean
        get() = sp.getBoolean("amoled", false)
        set(v) { sp.edit().putBoolean("amoled", v).apply() }

    var eqEnabled: Boolean
        get() = sp.getBoolean("eq_enabled", false)
        set(v) { sp.edit().putBoolean("eq_enabled", v).apply() }

    var eqLevels: String
        get() = sp.getString("eq_levels", "") ?: ""
        set(v) { sp.edit().putString("eq_levels", v).apply() }

    var eqBass: Int
        get() = sp.getInt("eq_bass", 0)
        set(v) { sp.edit().putInt("eq_bass", v).apply() }

    var eqLoud: Int
        get() = sp.getInt("eq_loud", 0)
        set(v) { sp.edit().putInt("eq_loud", v).apply() }

    var lyricsCenter: Boolean
        get() = sp.getBoolean("lyrics_center", false)
        set(v) { sp.edit().putBoolean("lyrics_center", v).apply() }

    var sortMode: Int
        get() = sp.getInt("sort_mode", 0)
        set(v) { sp.edit().putInt("sort_mode", v).apply() }

    var themeMode: Int            // 0 dark, 1 light, 2 follow the system
        get() = sp.getInt("theme_mode", 0)
        set(v) { sp.edit().putInt("theme_mode", v).apply() }

    var keepScreenOn: Boolean     // keep the screen awake while the lyrics are open
        get() = sp.getBoolean("keep_screen_on", false)
        set(v) { sp.edit().putBoolean("keep_screen_on", v).apply() }

    var darkGreen: Boolean
        get() = sp.getBoolean("dark_green", false)
        set(v) { sp.edit().putBoolean("dark_green", v).apply() }

    var accentDarkIdx: Int
        get() = sp.getInt("accent_dark_idx", 2)
        set(v) { sp.edit().putInt("accent_dark_idx", v).apply() }

    var accentLightIdx: Int
        get() = sp.getInt("accent_light_idx", 3)
        set(v) { sp.edit().putInt("accent_light_idx", v).apply() }

    var seekSeconds: Int
        get() = sp.getInt("seek_seconds", 10)
        set(v) { sp.edit().putInt("seek_seconds", v).apply() }

    var waveAnimated: Boolean
        get() = sp.getBoolean("wave_animated", false)
        set(v) { sp.edit().putBoolean("wave_animated", v).apply() }

    var effects: Int              // visual effects: 0 automatic, 1 full, 2 reduced (no live blur)
        get() = sp.getInt("effects_mode", 0)
        set(v) { sp.edit().putInt("effects_mode", v).apply() }

    var lyricsStyle: Int          // 0 default (blurred), 1 colour sweep
        get() = sp.getInt("lyrics_style", 0)
        set(v) { sp.edit().putInt("lyrics_style", v).apply() }

    var lyricsLevel: Int          // lyrics size: 0 small, 1 medium, 2 large (default)
        get() = sp.getInt("lyrics_level", 2)
        set(v) { sp.edit().putInt("lyrics_level", v).apply() }

    /** "on,strength%" for each effect: underwater, muffle, reverb, echo, 8D. */
    var fxState: String
        get() = sp.getString("fx_state", "0,60;0,60;0,60;0,60;0,60") ?: "0,60;0,60;0,60;0,60;0,60"
        set(v) { sp.edit().putString("fx_state", v).apply() }
}
