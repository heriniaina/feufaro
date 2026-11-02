package mg.dot.feufaro.ui

import java.awt.Desktop
import java.net.URI

actual fun openWebUrl(url: String) {
    Thread {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                try {
                    Desktop.getDesktop().browse(URI(url))
                    return@Thread
                } catch (e: Exception) {
                    println("AWT Desktop browse a échoué, tentative de fallback : ${e.message}")
                }
            }


            val os = System.getProperty("os.name")?.lowercase() ?: ""
            when {
                os.contains("win") -> {
                    try {
                        ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start()
                    } catch (_: Exception) {
                        ProcessBuilder("cmd.exe", "/c", "start", "", url).start()
                    }
                }
                os.contains("mac") -> {
                    ProcessBuilder("open", url).start()
                }
                else -> {
                    val candidates = listOf(
                        arrayOf("xdg-open", url),
                        arrayOf("/usr/bin/xdg-open", url),
                        arrayOf("gio", "open", url),
                        arrayOf("/usr/bin/gio", "open", url),
                        arrayOf("kioclient6", "exec", url),
                        arrayOf("kioclient5", "exec", url),
                        arrayOf("x-www-browser", url),
                        arrayOf("firefox", url)
                    )

                    var success = false
                    for (cmd in candidates) {
                        try {
                            ProcessBuilder(*cmd).start()
                            success = true
                            break
                        } catch (_: Exception) {
                        }
                    }

                    if (!success && Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                        Desktop.getDesktop().browse(URI(url))
                    }
                }
            }
        } catch (e: Exception) {
            println("Erreur ouverture URL : ${e.message}")
        }
    }.start()
}
