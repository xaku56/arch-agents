package dev.archagents.linux

import dev.archagents.ui.settings.filterLinuxApps
import org.junit.Assert.assertEquals
import org.junit.Test

class LinuxAppListFilterTest {
    @Test
    fun filtersAppsCaseInsensitivelyByNameAndId() {
        val apps =
            listOf(
                LinuxApp(name = "Firefox", exec = "firefox", terminal = false, id = "org.mozilla.firefox", wmClass = null),
                LinuxApp(name = "GNU Image Manipulation Program", exec = "gimp", terminal = false, id = "gimp", wmClass = null),
                LinuxApp(name = "Terminal", exec = "foot", terminal = false, id = "foot", wmClass = null),
            )
        assertEquals(3, filterLinuxApps(apps, "").size)
        assertEquals(listOf("org.mozilla.firefox"), filterLinuxApps(apps, "fire").map { it.id })
        assertEquals(listOf("gimp"), filterLinuxApps(apps, "GIMP").map { it.id })
        assertEquals(emptyList<String>(), filterLinuxApps(apps, "blender").map { it.id })
    }
}
