package com.example.chessgame

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chessgame.data.game.LocalGameRepository
import com.example.chessgame.ui.game.GameScreen
import com.example.chessgame.ui.game.GameViewModel
import com.example.chessgame.ui.theme.ChessGameTheme
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val factory = viewModelFactory {
            initializer {
                GameViewModel(LocalGameRepository(File(noBackupFilesDir, "game.bin")))
            }
        }
        val gameViewModel = ViewModelProvider(this, factory)[GameViewModel::class.java]
        setContent {
            ChessGameTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    GameScreen(gameViewModel, Modifier.padding(innerPadding))
                }
            }
        }
    }
}