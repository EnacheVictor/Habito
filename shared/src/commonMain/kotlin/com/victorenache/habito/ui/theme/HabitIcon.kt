package com.victorenache.habito.ui.theme

import com.victorenache.habito.domain.model.HabitIconKeys
import habito.shared.generated.resources.Res
import habito.shared.generated.resources.habit_apple
import habito.shared.generated.resources.habit_bed
import habito.shared.generated.resources.habit_bike
import habito.shared.generated.resources.habit_book
import habito.shared.generated.resources.habit_brain
import habito.shared.generated.resources.habit_broom
import habito.shared.generated.resources.habit_code
import habito.shared.generated.resources.habit_coffee_off
import habito.shared.generated.resources.habit_dog
import habito.shared.generated.resources.habit_droplet
import habito.shared.generated.resources.habit_dumbbell
import habito.shared.generated.resources.habit_flame
import habito.shared.generated.resources.habit_footprints
import habito.shared.generated.resources.habit_glass_water
import habito.shared.generated.resources.habit_heart
import habito.shared.generated.resources.habit_languages
import habito.shared.generated.resources.habit_leaf
import habito.shared.generated.resources.habit_moon
import habito.shared.generated.resources.habit_mountain
import habito.shared.generated.resources.habit_music
import habito.shared.generated.resources.habit_pen
import habito.shared.generated.resources.habit_phone_off
import habito.shared.generated.resources.habit_pill
import habito.shared.generated.resources.habit_salad
import habito.shared.generated.resources.habit_smile
import habito.shared.generated.resources.habit_sparkles
import habito.shared.generated.resources.habit_sun
import habito.shared.generated.resources.habit_target
import habito.shared.generated.resources.habit_timer
import habito.shared.generated.resources.habit_wallet
import org.jetbrains.compose.resources.DrawableResource

/**
 * Habit icon registry: the stable key stored in `Habit.icon` to its Lucide
 * line drawable. Keys are defined in [HabitIconKeys]; this adds the artwork.
 */
object HabitIcon {

    private val drawables: Map<String, DrawableResource> = mapOf(
        "target" to Res.drawable.habit_target,
        "book" to Res.drawable.habit_book,
        "pen" to Res.drawable.habit_pen,
        "languages" to Res.drawable.habit_languages,
        "code" to Res.drawable.habit_code,
        "brain" to Res.drawable.habit_brain,
        "dumbbell" to Res.drawable.habit_dumbbell,
        "footprints" to Res.drawable.habit_footprints,
        "bike" to Res.drawable.habit_bike,
        "mountain" to Res.drawable.habit_mountain,
        "flame" to Res.drawable.habit_flame,
        "timer" to Res.drawable.habit_timer,
        "droplet" to Res.drawable.habit_droplet,
        "glass_water" to Res.drawable.habit_glass_water,
        "apple" to Res.drawable.habit_apple,
        "salad" to Res.drawable.habit_salad,
        "pill" to Res.drawable.habit_pill,
        "heart" to Res.drawable.habit_heart,
        "moon" to Res.drawable.habit_moon,
        "bed" to Res.drawable.habit_bed,
        "sun" to Res.drawable.habit_sun,
        "leaf" to Res.drawable.habit_leaf,
        "smile" to Res.drawable.habit_smile,
        "sparkles" to Res.drawable.habit_sparkles,
        "music" to Res.drawable.habit_music,
        "dog" to Res.drawable.habit_dog,
        "broom" to Res.drawable.habit_broom,
        "wallet" to Res.drawable.habit_wallet,
        "phone_off" to Res.drawable.habit_phone_off,
        "coffee_off" to Res.drawable.habit_coffee_off
    )

    /** Every key, in picker order. */
    val keys: List<String> get() = HabitIconKeys.ALL

    /** The drawable for [key]; unknown keys get the default icon. */
    fun drawable(key: String): DrawableResource =
        drawables[key] ?: drawables.getValue(HabitIconKeys.DEFAULT)
}
