package mg.dot.feufaro


interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

expect fun getPathValidator(): PathValidator