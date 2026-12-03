package dev.omalauncher

import dev.omalauncher.linux.CORE_PACKAGES
import dev.omalauncher.system.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class SharedValuesTest {
    private val root = File("..").canonicalFile

    private fun text(path: String) = File(root, path).readText()

    private fun shellValue(
        path: String,
        name: String,
    ): String = Regex("""(?m)^$name=(\S+)""").find(text(path))?.groupValues?.get(1) ?: error("$path has no $name=")

    @Test
    fun vtNumbersItsInfoAndResultsAsTheKotlin() {
        val c = text("app/src/main/cpp/vt.c")
        val kotlin =
            Regex("""const val ((?:INFO|RESULT)_[A-Z_]+) = (\d+)""").findAll(text("app/src/main/kotlin/dev/omalauncher/terminal/Vt.kt"))
                .associate { it.groupValues[1] to it.groupValues[2].toInt() }
        for (prefix in listOf("INFO_", "RESULT_")) {
            val names = Regex("""enum \{\s*(${prefix}[^}]*)\}""").find(c)!!.groupValues[1].split(',').map { it.trim() }.filter { it.isNotEmpty() }
            val inC = names.withIndex().associate { (i, name) -> name to i }.filterKeys { it in kotlin }
            assertEquals("vt.c's $prefix* enum and Vt.kt's constants", kotlin.filterKeys { it.startsWith(prefix) }, inC)
        }
    }

    @Test
    fun everyLanguageOfferedHasItsStrings() {
        val folders = File(root, "app/src/main/res").list()!!.filter { Regex("values-[a-z]{2}").matches(it) }.map { it.removePrefix("values-") }.toSet()
        val offered = AppLanguage.supported.filter { it != "en" }.map { if (it == "id") "in" else it }.toSet()
        assertEquals("AppLanguage.supported and the res/values-* folders", folders, offered)
    }

    @Test
    fun licencesNameThePinnedVersions() {
        val licences = text("app/src/main/kotlin/dev/omalauncher/ui/settings/LicensesScreen.kt")
        val commit = shellValue("scripts/fetch-ghostty-vt.sh", "GHOSTTY_COMMIT")
        val tag = shellValue("scripts/fetch-ghostty-vt.sh", "GHOSTTY_TAG")
        val shmem = shellValue("scripts/fetch-proot.sh", "SHMEM")
        for (pinned in listOf("ghostty/tree/$commit", "Release $tag.", "libandroid-shmem/tree/v$shmem")) {
            assertEquals("LicensesScreen.kt names what the fetch scripts pin: $pinned", true, licences.contains(pinned))
        }
    }

    @Test
    fun changedPackagesGetANewStepId() {
        val id = Regex(""""(packages-\d+)"""").find(text("app/src/main/kotlin/dev/omalauncher/linux/Bootstrap.kt"))!!.groupValues[1]
        val hash = MessageDigest.getInstance("SHA-256").digest(CORE_PACKAGES.joinToString("\n").toByteArray()).joinToString("") { "%02x".format(it) }.take(16)
        assertEquals(
            "Bootstrap's PACKAGES changed. Existing installs only get them through a new step id: rename the packages " +
                "step (\"packages-N\" in Bootstrap.steps) to the next number, then put the new id and this hash here.",
            PACKAGES_STEP,
            id to hash,
        )
    }

    @Test
    fun nativeTestsBuildTheCAsTheAppDoes() {
        val cmake = text("app/src/main/cpp/CMakeLists.txt")
        val hostNative = text("app/src/test/kotlin/dev/omalauncher/HostNative.kt")
        for (target in listOf("scene3d", "pixels")) {
            assertEquals("CMakeLists.txt builds $target without fused multiply-adds", true, Regex("""target_compile_options\($target [^)]*-ffp-contract=off""").containsMatchIn(cmake))
        }
        assertEquals("HostNative builds without fused multiply-adds, as CMakeLists.txt does", true, hostNative.contains("\"-ffp-contract=off\""))
    }

    @Test
    fun syncScriptsUsagePrintsItsUsageLines() {
        val lines = text("app/src/main/assets/omalauncher-sync.sh").lines()
        val (from, to) = Regex("""usage\(\) \{ sed -n '(\d+),(\d+)p'""").find(lines.joinToString("\n"))!!.destructured
        val start = lines.indexOfFirst { it.startsWith("#   omalauncher-sync connect") } + 1
        val end = (start until lines.size).first { !lines[it].startsWith("#") }
        assertEquals("omalauncher-sync.sh's usage() prints lines $from-$to: set them to where its usage block is", start to end, from.toInt() to to.toInt())
    }

    private companion object {
        val PACKAGES_STEP = "packages-2" to "32d4464d9d77b779"
    }
}
