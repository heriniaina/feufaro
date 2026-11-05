package mg.dot.feufaro.solfa


object SolfaLabels {
    private val LABELS: Map<String, String> = mapOf(
         "d" to "DÔ",
        "di" to "DI",
         "r" to "RÉ",
        "ri" to "RI",
         "m" to "MI",
         "f" to "FA",
        "fi" to "FI",
         "s" to "SÔ",
        "si" to "SI",
         "l" to "LA",
        "ta" to "TA",
         "t" to "TI",
    )
    fun toLabels(text: String): String {
        return LABELS.entries
            .sortedByDescending { it.key.length }
            .fold(text) { result, (key, value) ->
                result.replace(key, value)
            }
    }

    fun extraChars(text: String, endExclusive: Int): Int {
        val prefix = text.take(endExclusive.coerceAtLeast(0))

        return LABELS.keys.sumOf { key ->
            prefix.windowed(key.length).count { it == key } * (key.length - 1)
        }
    }
}