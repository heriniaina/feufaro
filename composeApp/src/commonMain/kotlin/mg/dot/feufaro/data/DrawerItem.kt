package mg.dot.feufaro.data

data class DrawerItem(
    val id: Int,
    val title: String,
    val path: String
)

expect fun getDrawerItems(): List<DrawerItem>