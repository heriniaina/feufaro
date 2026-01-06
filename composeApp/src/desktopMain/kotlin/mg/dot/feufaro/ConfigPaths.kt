package mg.dot.feufaro

actual fun getConfigDirectoryPath(): String {
    return System.getProperty("user.home")
}