package cn.sysu.kcb.domain

import java.time.LocalDate
import kotlin.math.abs

object SemesterPick {
    fun viewerCurrent(
        selectedSemester: String,
        localCurrent: String?,
        today: LocalDate = LocalDate.now(),
    ): String {
        selectedSemester.takeIf { it.isNotBlank() }?.let { return it }
        localCurrent?.takeIf { it.isNotBlank() }?.let { return it }
        return SemesterRange.guessCurrent(today)
    }

    fun pickAvailable(
        options: List<String>,
        preferred: String,
        fallbackPreferred: String? = null,
    ): String {
        if (options.isEmpty()) return ""
        if (preferred.isNotBlank() && preferred in options) return preferred
        if (!fallbackPreferred.isNullOrBlank() && fallbackPreferred in options) return fallbackPreferred
        val anchor = preferred.ifBlank { fallbackPreferred.orEmpty() }
        val prefOrd = SemesterRange.ordinal(anchor) ?: return options.first()
        return options.minWith(
            compareBy<String> { option ->
                abs((SemesterRange.ordinal(option) ?: prefOrd) - prefOrd)
            }.thenBy { option ->
                val ord = SemesterRange.ordinal(option) ?: prefOrd
                if (ord <= prefOrd) 0 else 1
            }.thenByDescending { option ->
                SemesterRange.ordinal(option) ?: Int.MIN_VALUE
            },
        )
    }
}
