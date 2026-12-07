package com.victorenache.habito.domain.model

/**
 * The stable keys stored in [Habit.icon]. The UI maps each key to a drawable
 * (`ui/theme/HabitIcon.kt`). Never rename a key: it is persisted.
 */
object HabitIconKeys {

    const val DEFAULT = "target"

    /** In picker order. */
    val ALL: List<String> = listOf(
        "target", "book", "pen", "languages", "code", "brain",
        "dumbbell", "footprints", "bike", "mountain", "flame", "timer",
        "droplet", "glass_water", "apple", "salad", "pill", "heart",
        "moon", "bed", "sun", "leaf", "smile", "sparkles",
        "music", "dog", "broom", "wallet", "phone_off", "coffee_off"
    )

    /**
     * Habits created before icons were keys stored an emoji. Maps each emoji
     * the old picker offered to the closest key; anything else falls back to [DEFAULT].
     */
    fun fromStored(value: String): String {
        if (value in ALL) return value
        // Some emoji carry a variation selector (U+FE0F), e.g. "✍️" or "☀️".
        return LEGACY_EMOJI[value.replace("️", "")] ?: DEFAULT
    }

    private val LEGACY_EMOJI = mapOf(
        "🏃" to "footprints",
        "💪" to "dumbbell",
        "🧘" to "leaf",
        "💧" to "droplet",
        "📖" to "book",
        "✍" to "pen",
        "🎧" to "music",
        "🌱" to "leaf",
        "🛏" to "bed",
        "🥗" to "salad",
        "🧹" to "broom",
        "💊" to "pill",
        "☀" to "sun",
        "🎯" to "target",
        "🧠" to "brain",
        "💬" to "languages"
    )
}
