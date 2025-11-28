package mg.dot.feufaro

import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import java.awt.EventQueue

actual fun launchFilePicker(
    mimeTypes: Array<String>,
    onFileSelected: (path: String?) -> Unit
) {
    EventQueue.invokeLater {
        val fileChooser = JFileChooser()

        if (mimeTypes.isNotEmpty()) {
            val filter = FileNameExtensionFilter(
                "Fichiers texte",
                "txt"
            )
            fileChooser.fileFilter = filter
        }

        fileChooser.dialogTitle = "Sélectionnez votre fichier personnalisé"

        val result = fileChooser.showOpenDialog(null)

        if (result == JFileChooser.APPROVE_OPTION) {
            onFileSelected(fileChooser.selectedFile.absolutePath)
        } else {
            onFileSelected(null)
        }
    }
}