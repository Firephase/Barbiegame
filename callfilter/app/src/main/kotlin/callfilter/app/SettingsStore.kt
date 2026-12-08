package callfilter.app

import android.content.Context
import callfilter.QuietHours
import callfilter.Settings
import java.time.LocalTime

/** Контакт из списка «со звуком». */
data class AllowedContact(val number: String, val name: String)

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("callfilter", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(v) = prefs.edit().putBoolean(KEY_ENABLED, v).apply()

    var start: LocalTime
        get() = LocalTime.ofSecondOfDay(prefs.getInt(KEY_START, 23 * 3600).toLong())
        set(v) = prefs.edit().putInt(KEY_START, v.toSecondOfDay()).apply()

    var end: LocalTime
        get() = LocalTime.ofSecondOfDay(prefs.getInt(KEY_END, 8 * 3600).toLong())
        set(v) = prefs.edit().putInt(KEY_END, v.toSecondOfDay()).apply()

    var contacts: List<AllowedContact>
        get() = (prefs.getStringSet(KEY_CONTACTS, emptySet()) ?: emptySet())
            .mapNotNull { e -> e.split(SEP, limit = 2).takeIf { it.size == 2 }?.let { AllowedContact(it[0], it[1]) } }
            .sortedBy { it.name.lowercase() }
        set(v) = prefs.edit().putStringSet(KEY_CONTACTS, v.map { "${it.number}$SEP${it.name}" }.toSet()).apply()

    fun toEngineSettings() = Settings(
        enabled = enabled,
        quietHours = QuietHours(start, end),
        allowedNumbers = contacts.map { it.number }.toSet(),
    )

    private companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_START = "start"
        const val KEY_END = "end"
        const val KEY_CONTACTS = "contacts"
        const val SEP = '\u0001'
    }
}
