package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.NoteDatabase
import com.example.data.NoteRepository
import com.example.ui.NoteEditorScreen
import com.example.ui.NoteListScreen
import com.example.ui.NoteViewModel
import com.example.ui.NoteViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize local Room database & Repository
        val database = NoteDatabase.getDatabase(this)
        val repository = NoteRepository(database.noteDao())
        
        enableEdgeToEdge()
        
        setContent {
            val viewModel: NoteViewModel = viewModel(
                factory = NoteViewModelFactory(applicationContext, repository)
            )
            
            val themePreference by viewModel.themePreference.collectAsState()
            val darkTheme = when (themePreference) {
                true -> true
                false -> false
                null -> isSystemInDarkTheme()
            }

            MyApplicationTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val navController = rememberNavController()

                    NavHost(
                        navController = navController,
                        startDestination = "workspace"
                    ) {
                        composable("workspace") {
                            NoteListScreen(
                                viewModel = viewModel,
                                onNoteClick = { noteId ->
                                    navController.navigate("editor/$noteId")
                                },
                                onAddNoteClick = {
                                    navController.navigate("editor/0")
                                }
                            )
                        }
                        
                        composable(
                            route = "editor/{noteId}",
                            arguments = listOf(
                                navArgument("noteId") { type = NavType.IntType }
                            )
                        ) { backStackEntry ->
                            val noteId = backStackEntry.arguments?.getInt("noteId") ?: 0
                            
                            // Initialize active note state inside ViewModel upon entry
                            LaunchedEffect(noteId) {
                                viewModel.loadNoteForEditing(noteId)
                            }
                            
                            NoteEditorScreen(
                                viewModel = viewModel,
                                onBackClick = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
