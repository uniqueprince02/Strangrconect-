package com.example.data.festival

import androidx.compose.ui.graphics.Color
import com.example.data.model.FestivalThemeConfig
import com.example.ui.theme.ActiveFestivalTheme
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneId

data class FestivalPreset(
    val id: String,
    val name: String,
    val bannerLabel: String,
    val kannadaTitle: String? = null,
    val primaryHex: String,
    val secondaryHex: String,
    val accentHex: String,
    val bgHex: String,
    val cardHex: String,
    val incomingBubbleHex: String,
    val outgoingBubbleHex: String,
    val defaultStartMonthDay: MonthDay? = null,
    val defaultEndMonthDay: MonthDay? = null,
    val requiresAdminFlag: Boolean = false
)

object FestivalCatalog {
    val allFestivals: List<FestivalPreset> = listOf(
        FestivalPreset(
            id = "independence_day",
            name = "Independence Day",
            bannerLabel = "Independence Day",
            primaryHex = "#FF7A00",
            secondaryHex = "#138808",
            accentHex = "#1D4ED8",
            bgHex = "#FFF8F0",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#EDF7ED",
            outgoingBubbleHex = "#E66A00",
            defaultStartMonthDay = MonthDay.of(8, 10),
            defaultEndMonthDay = MonthDay.of(8, 16)
        ),
        FestivalPreset(
            id = "republic_day",
            name = "Republic Day",
            bannerLabel = "Republic Day",
            primaryHex = "#E65100",
            secondaryHex = "#1B5E20",
            accentHex = "#1E40AF",
            bgHex = "#F8FAFC",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#EEF2FF",
            outgoingBubbleHex = "#1D4ED8",
            defaultStartMonthDay = MonthDay.of(1, 23),
            defaultEndMonthDay = MonthDay.of(1, 27)
        ),
        FestivalPreset(
            id = "kannada_rajyotsava",
            name = "Kannada Rajyotsava",
            bannerLabel = "Kannada Rajyotsava",
            kannadaTitle = "ಕನ್ನಡ ರಾಜ್ಯೋತ್ಸವ",
            primaryHex = "#D32F2F",
            secondaryHex = "#FBC02D",
            accentHex = "#B71C1C",
            bgHex = "#FFFDF2",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#FFF8D6",
            outgoingBubbleHex = "#C62828",
            defaultStartMonthDay = MonthDay.of(10, 28),
            defaultEndMonthDay = MonthDay.of(11, 2)
        ),
        FestivalPreset(
            id = "diwali",
            name = "Diwali",
            bannerLabel = "Happy Diwali",
            primaryHex = "#D97706",
            secondaryHex = "#F59E0B",
            accentHex = "#7C3AED",
            bgHex = "#FFF9EC",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#FEF3C7",
            outgoingBubbleHex = "#B45309"
        ),
        FestivalPreset(
            id = "holi",
            name = "Holi",
            bannerLabel = "Happy Holi",
            primaryHex = "#EC4899",
            secondaryHex = "#8B5CF6",
            accentHex = "#06B6D4",
            bgHex = "#FDF4FF",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#FCE7F3",
            outgoingBubbleHex = "#9333EA"
        ),
        FestivalPreset(
            id = "ganesh_chaturthi",
            name = "Ganesh Chaturthi",
            bannerLabel = "Ganesh Chaturthi",
            primaryHex = "#EA580C",
            secondaryHex = "#F43F5E",
            accentHex = "#FACC15",
            bgHex = "#FFF7ED",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#FFEDD5",
            outgoingBubbleHex = "#C2410C"
        ),
        FestivalPreset(
            id = "dasara",
            name = "Dasara / Mysuru Dasara",
            bannerLabel = "Mysuru Dasara",
            kannadaTitle = "ಮೈಸೂರು ದಸರಾ",
            primaryHex = "#6D28D9",
            secondaryHex = "#D97706",
            accentHex = "#DC2626",
            bgHex = "#FAF5FF",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#FEF3C7",
            outgoingBubbleHex = "#6D28D9"
        ),
        FestivalPreset(
            id = "onam",
            name = "Onam",
            bannerLabel = "Happy Onam",
            primaryHex = "#CA8A04",
            secondaryHex = "#16A34A",
            accentHex = "#EA580C",
            bgHex = "#FEFCE8",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#DCFCE7",
            outgoingBubbleHex = "#A16207"
        ),
        FestivalPreset(
            id = "ugadi",
            name = "Ugadi",
            bannerLabel = "Happy Ugadi",
            kannadaTitle = "ಯುಗಾದಿ ಹಬ್ಬದ ಶುಭಾಶಯಗಳು",
            primaryHex = "#16A34A",
            secondaryHex = "#EAB308",
            accentHex = "#EA580C",
            bgHex = "#F7FEE7",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#ECFCCB",
            outgoingBubbleHex = "#15803D"
        ),
        FestivalPreset(
            id = "sankranti",
            name = "Sankranti",
            bannerLabel = "Makar Sankranti",
            primaryHex = "#0284C7",
            secondaryHex = "#F59E0B",
            accentHex = "#EF4444",
            bgHex = "#F0F9FF",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#E0F2FE",
            outgoingBubbleHex = "#0369A1"
        ),
        FestivalPreset(
            id = "janmashtami",
            name = "Janmashtami",
            bannerLabel = "Krishna Janmashtami",
            primaryHex = "#1D4ED8",
            secondaryHex = "#14B8A6",
            accentHex = "#F59E0B",
            bgHex = "#EFF6FF",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#DBEAFE",
            outgoingBubbleHex = "#1E40AF"
        ),
        FestivalPreset(
            id = "navratri",
            name = "Navratri",
            bannerLabel = "Shubh Navratri",
            primaryHex = "#DB2777",
            secondaryHex = "#F59E0B",
            accentHex = "#7C3AED",
            bgHex = "#FFF1F2",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#FCE7F3",
            outgoingBubbleHex = "#BE185D"
        ),
        FestivalPreset(
            id = "eid",
            name = "Eid",
            bannerLabel = "Eid Mubarak",
            primaryHex = "#059669",
            secondaryHex = "#D97706",
            accentHex = "#10B981",
            bgHex = "#ECFDF5",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#D1FAE5",
            outgoingBubbleHex = "#047857"
        ),
        FestivalPreset(
            id = "pongal",
            name = "Pongal",
            bannerLabel = "Happy Pongal",
            primaryHex = "#B45309",
            secondaryHex = "#15803D",
            accentHex = "#FACC15",
            bgHex = "#FFFBEB",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#FEF3C7",
            outgoingBubbleHex = "#92400E"
        ),
        FestivalPreset(
            id = "vishu",
            name = "Vishu",
            bannerLabel = "Happy Vishu",
            primaryHex = "#EAB308",
            secondaryHex = "#16A34A",
            accentHex = "#CA8A04",
            bgHex = "#FEFCE8",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#FEF9C3",
            outgoingBubbleHex = "#A16207"
        ),
        FestivalPreset(
            id = "raksha_bandhan",
            name = "Raksha Bandhan",
            bannerLabel = "Raksha Bandhan",
            primaryHex = "#E11D48",
            secondaryHex = "#F59E0B",
            accentHex = "#8B5CF6",
            bgHex = "#FFF1F2",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#FFE4E6",
            outgoingBubbleHex = "#BE123C"
        ),
        FestivalPreset(
            id = "halloween",
            name = "Halloween",
            bannerLabel = "Spooky Season",
            primaryHex = "#7C3AED",
            secondaryHex = "#F97316",
            accentHex = "#A855F7",
            bgHex = "#F5F3FF",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#EDE9FE",
            outgoingBubbleHex = "#6D28D9",
            defaultStartMonthDay = MonthDay.of(10, 25),
            defaultEndMonthDay = MonthDay.of(11, 1)
        ),
        FestivalPreset(
            id = "christmas",
            name = "Christmas",
            bannerLabel = "Merry Christmas",
            primaryHex = "#15803D",
            secondaryHex = "#DC2626",
            accentHex = "#D97706",
            bgHex = "#F0FDF4",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#DCFCE7",
            outgoingBubbleHex = "#B91C1C",
            defaultStartMonthDay = MonthDay.of(12, 15),
            defaultEndMonthDay = MonthDay.of(12, 26)
        ),
        FestivalPreset(
            id = "new_year",
            name = "New Year",
            bannerLabel = "Happy New Year",
            primaryHex = "#6D28D9",
            secondaryHex = "#EAB308",
            accentHex = "#8B5CF6",
            bgHex = "#F5F3FF",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#EDE9FE",
            outgoingBubbleHex = "#5B21B6",
            defaultStartMonthDay = MonthDay.of(12, 30),
            defaultEndMonthDay = MonthDay.of(1, 2)
        ),
        FestivalPreset(
            id = "valentines_day",
            name = "Valentine's Day",
            bannerLabel = "Happy Valentine's Day",
            primaryHex = "#E11D48",
            secondaryHex = "#F472B6",
            accentHex = "#BE123C",
            bgHex = "#FFF1F2",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#FFE4E6",
            outgoingBubbleHex = "#E11D48"
        ),
        FestivalPreset(
            id = "easter",
            name = "Easter",
            bannerLabel = "Happy Easter",
            primaryHex = "#8B5CF6",
            secondaryHex = "#34D399",
            accentHex = "#F472B6",
            bgHex = "#FAF5FF",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#F3E8FF",
            outgoingBubbleHex = "#7C3AED"
        ),
        FestivalPreset(
            id = "thanksgiving",
            name = "Thanksgiving",
            bannerLabel = "Happy Thanksgiving",
            primaryHex = "#B45309",
            secondaryHex = "#D97706",
            accentHex = "#78350F",
            bgHex = "#FFFBEB",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#FEF3C7",
            outgoingBubbleHex = "#92400E"
        ),
        FestivalPreset(
            id = "pride",
            name = "Pride",
            bannerLabel = "Pride Celebration",
            primaryHex = "#8B5CF6",
            secondaryHex = "#EC4899",
            accentHex = "#06B6D4",
            bgHex = "#FAF5FF",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#F3E8FF",
            outgoingBubbleHex = "#7C3AED",
            requiresAdminFlag = true
        ),
        FestivalPreset(
            id = "mothers_day",
            name = "Mother's Day",
            bannerLabel = "Happy Mother's Day",
            primaryHex = "#DB2777",
            secondaryHex = "#A78BFA",
            accentHex = "#F472B6",
            bgHex = "#FDF2F8",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#FCE7F3",
            outgoingBubbleHex = "#BE185D"
        ),
        FestivalPreset(
            id = "fathers_day",
            name = "Father's Day",
            bannerLabel = "Happy Father's Day",
            primaryHex = "#1D4ED8",
            secondaryHex = "#64748B",
            accentHex = "#0EA5E9",
            bgHex = "#EFF6FF",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#DBEAFE",
            outgoingBubbleHex = "#1E40AF"
        ),
        FestivalPreset(
            id = "friendship_day",
            name = "Friendship Day",
            bannerLabel = "Happy Friendship Day",
            primaryHex = "#7768EE",
            secondaryHex = "#F59E0B",
            accentHex = "#EC4899",
            bgHex = "#F6F2FF",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#EDE9FE",
            outgoingBubbleHex = "#6D28D9"
        ),
        FestivalPreset(
            id = "teachers_day",
            name = "Teacher's Day",
            bannerLabel = "Happy Teacher's Day",
            primaryHex = "#4F46E5",
            secondaryHex = "#10B981",
            accentHex = "#F59E0B",
            bgHex = "#EEF2FF",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#E0E7FF",
            outgoingBubbleHex = "#4338CA"
        ),
        FestivalPreset(
            id = "childrens_day",
            name = "Children's Day",
            bannerLabel = "Happy Children's Day",
            primaryHex = "#0EA5E9",
            secondaryHex = "#F59E0B",
            accentHex = "#EC4899",
            bgHex = "#F0F9FF",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#E0F2FE",
            outgoingBubbleHex = "#0284C7"
        ),
        FestivalPreset(
            id = "womens_day",
            name = "Women's Day",
            bannerLabel = "International Women's Day",
            primaryHex = "#7E22CE",
            secondaryHex = "#EC4899",
            accentHex = "#A855F7",
            bgHex = "#FAF5FF",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#F3E8FF",
            outgoingBubbleHex = "#6B21A8"
        ),
        FestivalPreset(
            id = "birthday",
            name = "Birthday",
            bannerLabel = "Birthday Celebration",
            primaryHex = "#8B5CF6",
            secondaryHex = "#F43F5E",
            accentHex = "#F59E0B",
            bgHex = "#FDF4FF",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#FAE8FF",
            outgoingBubbleHex = "#7E22CE"
        ),
        FestivalPreset(
            id = "anniversary",
            name = "Anniversary",
            bannerLabel = "Happy Anniversary",
            primaryHex = "#7768EE",
            secondaryHex = "#D97706",
            accentHex = "#EC4899",
            bgHex = "#F5F3FF",
            cardHex = "#FFFFFF",
            incomingBubbleHex = "#EDE9FE",
            outgoingBubbleHex = "#5B21B6"
        )
    )

    fun findById(id: String): FestivalPreset? = allFestivals.firstOrNull { it.id == id }

    fun parseColorOrNull(hex: String): Color? {
        val cleaned = hex.trim().removePrefix("#")
        if (cleaned.length != 6 && cleaned.length != 8) return null
        return try {
            val value = cleaned.toLong(16)
            val argb = if (cleaned.length == 6) (0xFF000000L or value) else value
            Color(argb.toInt())
        } catch (_: Exception) {
            null
        }
    }

    fun resolveActiveFestival(
        config: FestivalThemeConfig?,
        previewFestivalId: String? = null
    ): ActiveFestivalTheme? {
        if (!previewFestivalId.isNullOrBlank()) {
            val preset = findById(previewFestivalId) ?: return null
            return preset.toActiveTheme(config)
        }
        if (config == null || !config.enabled) return null

        val zone = try {
            ZoneId.of(config.timezone.ifBlank { "Asia/Kolkata" })
        } catch (_: Exception) {
            ZoneId.of("Asia/Kolkata")
        }
        val today = LocalDate.now(zone)

        val chosenPreset: FestivalPreset? = if (config.mode == "manual") {
            val selected = findById(config.selectedFestivalId)
            if (selected != null && (!selected.requiresAdminFlag || config.prideEnabled)) {
                val startOk = config.scheduleStartIso.isBlank() || parseLocalDate(config.scheduleStartIso)?.let { !today.isBefore(it) } ?: true
                val endOk = config.scheduleEndIso.isBlank() || parseLocalDate(config.scheduleEndIso)?.let { !today.isAfter(it) } ?: true
                if (startOk && endOk) selected else null
            } else null
        } else {
            // Automatic schedule mode in Asia/Kolkata handling year boundaries
            val monthDayNow = MonthDay.from(today)
            allFestivals.firstOrNull { preset ->
                if (preset.requiresAdminFlag && !config.prideEnabled) return@firstOrNull false
                val start = preset.defaultStartMonthDay ?: return@firstOrNull false
                val end = preset.defaultEndMonthDay ?: return@firstOrNull false
                isMonthDayInRange(monthDayNow, start, end)
            }
        }

        return chosenPreset?.toActiveTheme(config)
    }

    private fun isMonthDayInRange(current: MonthDay, start: MonthDay, end: MonthDay): Boolean {
        return if (!start.isAfter(end)) {
            !current.isBefore(start) && !current.isAfter(end)
        } else {
            // Spans year boundary (e.g., Dec 30 to Jan 2)
            !current.isBefore(start) || !current.isAfter(end)
        }
    }

    private fun parseLocalDate(iso: String): LocalDate? = try {
        LocalDate.parse(iso.trim())
    } catch (_: Exception) {
        null
    }

    private fun FestivalPreset.toActiveTheme(config: FestivalThemeConfig?): ActiveFestivalTheme {
        val primary = config?.customPrimaryHex?.let { parseColorOrNull(it) }
            ?: parseColorOrNull(primaryHex) ?: Color(0xFF7768EE)
        val secondary = config?.customSecondaryHex?.let { parseColorOrNull(it) }
            ?: parseColorOrNull(secondaryHex) ?: Color(0xFFBC9FF3)
        val accent = config?.customAccentHex?.let { parseColorOrNull(it) }
            ?: parseColorOrNull(accentHex) ?: primary
        val bg = config?.customBgHex?.let { parseColorOrNull(it) } ?: parseColorOrNull(bgHex)
        val card = config?.customCardHex?.let { parseColorOrNull(it) } ?: parseColorOrNull(cardHex)
        val incoming = config?.customIncomingBubbleHex?.let { parseColorOrNull(it) }
            ?: parseColorOrNull(incomingBubbleHex)
        val outgoing = config?.customOutgoingBubbleHex?.let { parseColorOrNull(it) }
            ?: parseColorOrNull(outgoingBubbleHex)

        return ActiveFestivalTheme(
            festivalId = id,
            displayName = name,
            bannerLabel = bannerLabel,
            kannadaTitle = kannadaTitle,
            primaryColor = primary,
            secondaryColor = secondary,
            accentColor = accent,
            bgColor = bg,
            cardColor = card,
            incomingBubbleColor = incoming,
            outgoingBubbleColor = outgoing,
            animationIntensity = config?.animationIntensity ?: "medium",
            decorationDensity = config?.decorationDensity ?: "balanced"
        )
    }
}
