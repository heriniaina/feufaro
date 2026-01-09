package mg.dot.feufaro

expect fun launchFilePicker(
    mimeTypes: Array<String>,
    initialDirectory: String?,
    onFileSelected: (path: String?) -> Unit
): Unit