package com.example.video_play

// ========================================
// 🎾 VIDEO PLAY - ÁRBITRO PRINCIPAL 🎾
// ========================================
// La cancha de juego del streaming de video
// Controla el flujo del partido con NavHost
// ========================================

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.video_play.ui.VideoBrowserScreen
import com.example.video_play.ui.VideoPlayerScreen
import com.example.video_play.ui.theme.Video_playTheme

class MainActivity : ComponentActivity() {
    // 🏆 Árbitro Principal de la Cancha
    // Coordina el flujo del partido (Navigation)
    // y establece el tema visual del juego
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Video_playTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    NavHost(
                        navController = navController,
                        startDestination = "browser",
                    ) {
                        // 📂 RONDA 1: Navegación de Directorios (El Rematador)
                        composable("browser") {
                            VideoBrowserScreen(
                                onPlayVideo = { url ->
                                    // 🎯 ¡GOL! Rematar hacia la pantalla del reproductor
                                    navController.navigate("player?url=${Uri.encode(url)}")
                                },
                            )
                        }
                        
                        // 📹 RONDA 2: Reproducción de Video (La Volea)
                        composable(
                            route = "player?url={url}",
                            arguments = listOf(
                                navArgument("url") { type = NavType.StringType },
                            ),
                        ) { entry ->
                            val encoded = entry.arguments?.getString("url").orEmpty()
                            val url = Uri.decode(encoded)
                            VideoPlayerScreen(
                                videoUrl = url,
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }
}
