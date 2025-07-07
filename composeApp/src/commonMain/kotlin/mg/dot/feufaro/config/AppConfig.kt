package mg.dot.feufaro.config

import kotlinx.serialization.Serializable

@Serializable
data class AppConfig (
    val transposeto: String ,
    val transposeasif: String,
)