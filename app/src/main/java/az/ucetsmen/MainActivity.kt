package az.ucetsmen

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import az.ucetsmen.data.Repo
import az.ucetsmen.notify.ShiftNotifier
import az.ucetsmen.ui.AppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        Repo.init(this)
        setContent { AppRoot() }
    }

    override fun onResume() {
        super.onResume()
        // Re-post the pinned notification in case the system or the user removed it.
        if (Repo.data.current != null) ShiftNotifier.show(this)
    }
}
