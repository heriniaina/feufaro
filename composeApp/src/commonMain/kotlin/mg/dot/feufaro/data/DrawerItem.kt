package mg.dot.feufaro.data

import feufaro.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class DrawerItem(
    val id: Int,
    val title: String,
    val contentTitle: String,
    val path: String
)

@Serializable
data class FeuIndex(
    val internalFeu: List<FeuItem>,
    val externalFeu: List<FeuItem> = emptyList(),
    val playlist: List<FeuItem> = emptyList()
)

@Serializable
data class FeuItem(
    val id: Int,
    val fileName: String,
    val title: String,
    val path: String
)

@OptIn(ExperimentalResourceApi::class)
suspend fun getDynamicDrawerItems(): List<DrawerItem> {
    return try {
        val bytes = Res.readBytes("files/feuList.json")
        val jsonString = bytes.decodeToString()

        val format = Json { ignoreUnknownKeys = true }
        val index = format.decodeFromString<FeuIndex>(jsonString)

        index.internalFeu.map { item ->
            DrawerItem(
                id = item.id,
                title = item.fileName.removeSuffix(".txt"),
                contentTitle = item.title,
                path = item.path
            )
        }
    } catch (e: Exception) {
        println("Erreur JSON : ${e.message}")
        emptyList()
    }
}

private fun extractTitle(content: String): String? {
    val regex = Regex("""\|t:([^|]+)""")
    return regex.find(content)?.groupValues?.get(1)?.trim()
}