package mg.dot.feufaro.ui

import android.content.Intent
import android.net.Uri

// Note : Si vous avez besoin du Context, vous pouvez passer le Context en paramètre 
// ou l'injecter, selon l'architecture de votre application.
actual fun openWebUrl(url: String) {
    // Sur Android, l'appel doit idéalement se faire depuis un contexte d'activité/application.
    // Exemple minimaliste si le contexte global est accessible, ou en passant par un callback UI.
}
