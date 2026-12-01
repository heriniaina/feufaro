package mg.dot.feufaro

import SharedScreenModel
import android.Manifest
import android.app.ComponentCaller
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.app.ActivityCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mg.dot.feufaro.ui.LocalFullscreenController
import mg.dot.feufaro.viewmodel.SolfaScreenModel
import org.koin.android.ext.android.inject
import org.koin.androidx.compose.KoinAndroidContext

class MainActivity : ComponentActivity() {
    private val sharedScreenModel: SharedScreenModel by inject()
    private val solfaScreenModel: SolfaScreenModel by inject()
    private var lastBackTime = 0L
    override fun onCreate(savedInstanceState: Bundle?) {
        ActivityProvider.currentActivity = this

        val prefs = provideSettings()
        val rotationMode = prefs.getString("screen_rotation_mode", "LANDSCAPE")
        requestedOrientation = when (rotationMode) {
            "PORTRAIT" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            "AUTO" -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            else -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }

        /*ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
            1
        )*/
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        super.onCreate(savedInstanceState)
        setFilePickerActivity(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        intent?.let { handleDeepLinkIntent(it) }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (sharedScreenModel.sourceModeState.value) {
                    sharedScreenModel.toggleSourceMode()
                    return
                }

                val currentTime = System.currentTimeMillis()
                if (currentTime - lastBackTime < 2000) {
                    finish()
                } else {
                    lastBackTime = currentTime
                    Toast.makeText(
                        this@MainActivity,
                        "Appuyez à nouveau pour quitter",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        })

        AppContext.instance = applicationContext

        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                1
            )
        }

        setContent {
            val isFullScreenEnabled = sharedScreenModel.isFullScreen.value

            LaunchedEffect(isFullScreenEnabled) {
                updateSystemBarsVisibility(isFullScreenEnabled)
            }
            KoinAndroidContext {
                CompositionLocalProvider(
                    LocalFullscreenController provides  { isFullScreen ->
                        updateSystemBarsVisibility(isFullScreen)
                    }
                ) {
                    App()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (ActivityProvider.currentActivity == this) {
            ActivityProvider.currentActivity = null
        }
    }

    fun updateSystemBarsVisibility(isFullScreen: Boolean) {
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (isFullScreen) {
            windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
            windowInsetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        } else {
            windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
            windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT

            val isNightMode = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
            windowInsetsController.isAppearanceLightStatusBars = !isNightMode
            windowInsetsController.isAppearanceLightNavigationBars = !isNightMode
        }
    }
    /*@Suppress("OVERRIDE_DEPRECATION")
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }*/
    override fun onNewIntent(intent: Intent, caller: ComponentCaller) {
        super.onNewIntent(intent, caller)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent) {
        val data = intent.data ?: return
        lifecycleScope.launch(Dispatchers.IO) {
            DeepLinkHandler.processDeeplinkData(
                uriString = data.toString(),
                sharedScreenModel = sharedScreenModel,
                solfaScreenModel = solfaScreenModel
            )
        }
    }
    private fun hideSystemBar() {
        // Pour les versions d'Android plus récentes (API 30+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)

            // Cacher les barres système
            windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())

            // Définir le comportement des barres système pour le mode immersif
            // BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE: Les barres apparaissent temporairement
            // après un balayage et disparaissent ensuite. C'est le comportement le plus courant
            // pour le mode immersif.
            windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            // Pour les versions d'Android plus anciennes (API < 30)
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                    android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY // Rend le mode immersif "collant"
                            or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN // Cache la barre d'état
                            or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION // Cache la barre de navigation
                            or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    )
            // Utiliser FLAG_LAYOUT_NO_LIMITS pour s'assurer que le contenu s'étend derrière la barre de navigation si elle réapparaît temporairement
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}