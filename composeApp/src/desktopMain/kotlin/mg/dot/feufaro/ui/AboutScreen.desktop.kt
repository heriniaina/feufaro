package mg.dot.feufaro.ui

import java.awt.Desktop
import java.net.URI

actual fun openWebUrl(url: String) {
    Thread {
        try {
            val os = System.getProperty("os.name")?.lowercase() ?: ""
            when {
                os.contains("win") -> {
                    try {
                        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                            Desktop.getDesktop().browse(URI(url))
                        } else {
                            ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start()
                        }
                    } catch (_: Exception) {
                        ProcessBuilder("cmd.exe", "/c", "start", "", url).start()
                    }
                }
                else -> {
                    val candidates = listOf(
                        arrayOf("/usr/bin/xdg-open", url),
                        arrayOf("/usr/bin/gio", "open", url),
                        arrayOf("/usr/bin/kioclient6", "exec", url),
                        arrayOf("/usr/bin/kioclient5", "exec", url),
                        arrayOf("/usr/bin/x-www-browser", url),
                        arrayOf("/usr/bin/firefox", url)
                    )

                    var success = false
                    for (cmd in candidates) {
                        try {
                            val process = ProcessBuilder(*cmd).start()
                            if (process.isAlive || process.waitFor() == 0) {
                                success = true
                                break
                            }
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
