package org.trashremoval.app.detector

import kotlinx.serialization.json.Json
import org.trashremoval.app.engine.PackageNameValidator

object BloatDatabase {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    fun parseAndValidate(rawJson: String): List<BloatDbEntry> {
        val parsed = json.decodeFromString<BloatDbFile>(rawJson)
        return parsed.entries.filter { entry ->
            isSafeEntry(entry)
        }
    }

    internal fun isSafeEntry(entry: BloatDbEntry): Boolean {
        val trimmed = entry.pattern.trim()
        if (trimmed.isEmpty()) return false
        return when (entry.matchType) {
            MatchType.EXACT -> {
                PackageNameValidator.isValid(trimmed) && !CoreOsAllowlist.isProtected(trimmed)
            }
            MatchType.PREFIX -> {
                val sample = "${trimmed}sample"
                trimmed.endsWith(".") &&
                    PackageNameValidator.isValid(sample) &&
                    !CoreOsAllowlist.isProtected(trimmed.removeSuffix("."))
            }
        }
    }
}
