package mg.dot.feufaro

import java.io.IOException // Java.io.IOException est généralement partagée sur JVM/Android

// Définissez une expect interface. Elle spécifie le contrat de votre repository.
// Utilisez 'expect interface' car l'implémentation (actual) variera selon la plateforme.
expect interface FileRepository {
    // Lecture de fichier ligne par ligne
    suspend fun readFileLines(filePath: String): List<String>

    // Lecture de fichier entier en tant que String
    suspend fun readFileContent(filePath: String): String
}