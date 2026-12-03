package dev.archagents.linux

import dev.archagents.ui.settings.filterLinuxApps
import org.junit.Assert.assertEquals
import org.junit.Test

class LinuxAppListFilterTest {
    @Test
    fun filtersAppsCaseInsensitivelyByNameAndId() {
        val apps =
            listOf(
                LinuxApp("org.mozilla.firefox", "Firefox", "firefox", null, terminal = false),
                LinuxApp("gimp", "GNU Image Manipulation Program", "gimp", null, terminal = false),
                LinuxApp("foot", "Terminal", "foot", null, terminal = false),
            )
        assertEquals(3, filterLinuxApps(apps, "").size)
        assertEquals(listOf("org.mozilla.firefox"), filterLinuxApps(apps, "fire").map { it.id })
        assertEquals(listOf("gimp"), filterLinuxApps(apps, "GIMP").map { it.id })
        assertEquals(emptyList<String>(), filterLinuxApps(apps, "blender").map { it.id })
    }
}
