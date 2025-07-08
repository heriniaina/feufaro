package mg.dot.feufaro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val sharedViewModel: SharedViewModel = koinViewModel()
            App(sharedViewModel = sharedViewModel)
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}