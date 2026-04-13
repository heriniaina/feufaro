package mg.dot.feufaro.pdf

import kotlinx.coroutines.CoroutineScope
import mg.dot.feufaro.FileRepository
import mg.dot.feufaro.data.GridTUOData

expect fun rememberPdfExportAction(
    scope: CoroutineScope,
    fileRepository: FileRepository,
    gridData: GridTUOData,
    songTitle: String,
    measure: String,
    stanza: Int,
    nbStanza: Int,
    songKey: String,
    songAut: String,
    songComp: String,
    songRythm: String
): (PrintSettings) -> Unit