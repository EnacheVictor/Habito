package com.victorenache.habito.ui.theme

import com.victorenache.habito.domain.model.HabitIconKeys
import kotlin.test.Test
import kotlin.test.assertEquals

class HabitIconTest {

    @Test
    fun `every key has its own drawable`() {
        // An unmapped key would fall back to the default and repeat its drawable.
        val drawables = HabitIcon.keys.map { HabitIcon.drawable(it) }.toSet()
        assertEquals(HabitIconKeys.ALL.size, drawables.size)
        assertEquals(30, HabitIconKeys.ALL.distinct().size)
    }

    @Test
    fun `old emoji map to the closest key`() {
        assertEquals("book", HabitIconKeys.fromStored("📖"))
        assertEquals("dumbbell", HabitIconKeys.fromStored("💪"))
        assertEquals("droplet", HabitIconKeys.fromStored("💧"))
        assertEquals("pill", HabitIconKeys.fromStored("💊"))
        // With and without the variation selector.
        assertEquals("pen", HabitIconKeys.fromStored("✍️"))
        assertEquals("sun", HabitIconKeys.fromStored("☀"))
        assertEquals("bed", HabitIconKeys.fromStored("🛏️"))
    }

    @Test
    fun `keys pass through and anything else falls back to target`() {
        assertEquals("coffee_off", HabitIconKeys.fromStored("coffee_off"))
        assertEquals("target", HabitIconKeys.fromStored("✅"))
        assertEquals("target", HabitIconKeys.fromStored(""))
    }
}
