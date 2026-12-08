package callfilter

import java.time.LocalTime

enum class Decision { RING, SILENCE }

/** Окно тишины. Поддерживает переход через полночь (23:00 -> 08:00). */
data class QuietHours(
    val start: LocalTime = LocalTime.of(23, 0),
    val end: LocalTime = LocalTime.of(8, 0),
) {
    fun contains(t: LocalTime): Boolean = when {
        start == end -> true                  // 24 часа
        start < end -> t >= start && t < end  // в пределах суток
        else -> t >= start || t < end         // через полночь
    }
}

data class Settings(
    val enabled: Boolean = true,
    val quietHours: QuietHours = QuietHours(),
    /** Номера, чьи звонки звучат всегда (в любом формате, нормализуются при сравнении). */
    val allowedNumbers: Set<String> = emptySet(),
)

object PhoneNumbers {
    private const val SIGNIFICANT_DIGITS = 10

    /** Оставляет цифры и берёт последние 10: +7 999 123-45-67, 8 (999) 123-45-67 и 9991234567 совпадут. */
    fun normalize(raw: String?): String? {
        val digits = raw?.filter { it.isDigit() } ?: return null
        if (digits.isEmpty()) return null
        return digits.takeLast(SIGNIFICANT_DIGITS)
    }
}

object CallFilter {
    /**
     * Вне окна тишины или при выключенном режиме звонок звучит.
     * В окне тишины звучат только номера из списка; скрытые и неизвестные заглушаются.
     */
    fun decide(number: String?, now: LocalTime, settings: Settings): Decision {
        if (!settings.enabled) return Decision.RING
        if (!settings.quietHours.contains(now)) return Decision.RING
        val n = PhoneNumbers.normalize(number) ?: return Decision.SILENCE
        val allowed = settings.allowedNumbers.mapNotNull(PhoneNumbers::normalize).toSet()
        return if (n in allowed) Decision.RING else Decision.SILENCE
    }
}
