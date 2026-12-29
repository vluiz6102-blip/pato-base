package com.mediastudio.app
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import com.mediastudio.app.ui.MediaStudioApp
class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { MaterialTheme(colorScheme = darkColorScheme(primary=Color(0xFF8D7CFF), background=Color(0xFF090D18), surface=Color(0xFF151D2D))) { MediaStudioApp() } } }
}
