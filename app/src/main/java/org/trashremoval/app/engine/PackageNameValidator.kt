package org.trashremoval.app.engine

object PackageNameValidator {
    private const val MAX_LENGTH = 255
    private val PACKAGE_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")

    fun isValid(packageName: String): Boolean {
        if (packageName.length > MAX_LENGTH) return false
        return PACKAGE_REGEX.matches(packageName)
    }
}
