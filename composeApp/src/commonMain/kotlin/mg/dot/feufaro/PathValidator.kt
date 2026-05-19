package mg.dot.feufaro

interface PathValidator {
    fun isRestrictedPath(path: String): Boolean
}