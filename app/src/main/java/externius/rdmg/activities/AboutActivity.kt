package externius.rdmg.activities

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import externius.rdmg.ui.screens.AboutScreen
import externius.rdmg.ui.theme.DungeonMapTheme

class AboutActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            DungeonMapTheme {
                AboutScreen(
                    onBackClick = { finish() },
                )
            }
        }
    }
}
