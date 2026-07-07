package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.BlockEntity
import com.example.data.NoteEntity
import com.example.data.NoteWithBlocks
import java.text.SimpleDateFormat
import android.provider.OpenableColumns
import android.widget.Toast
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteListScreen(
    viewModel: NoteViewModel,
    onNoteClick: (Int) -> Unit,
    onAddNoteClick: () -> Unit
) {
    val notes by viewModel.notesList.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val isGridLayout by viewModel.isGridLayout.collectAsState()
    val googleAccount by viewModel.googleAccount.collectAsState()
    val googleName by viewModel.googleName.collectAsState()
    val googleAvatar by viewModel.googleAvatar.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val themePreference by viewModel.themePreference.collectAsState()

    var showSyncDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val contentResolver = context.contentResolver
                val inputStream = contentResolver.openInputStream(uri)
                val content = inputStream?.bufferedReader()?.use { it.readText() } ?: ""
                
                var fileName = "imported_template.md"
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && cursor.moveToFirst()) {
                        fileName = cursor.getString(nameIndex)
                    }
                }
                viewModel.importTemplate(fileName, content)
                Toast.makeText(context, "Successfully imported template: $fileName", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to import file: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val pinnedNotes = remember(notes) { notes.filter { it.note.isPinned } }
    val regularNotes = remember(notes) { notes.filter { !it.note.isPinned } }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddNoteClick,
                containerColor = Color(0xFF6C5CE7),
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("fab_add_note")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Note")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Header with Profile Sync status & Theme toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "My Workspace",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    
                    // Cloud Sync Badge Button
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showSyncDialog = true }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.0.dp)
                                .background(
                                    if (googleAccount != null) Color(0xFF00B894) else Color(0xFFFD79A8),
                                    CircleShape
                                )
                        )
                        Text(
                            text = syncStatus,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                            textDecoration = TextDecoration.Underline
                        )
                    }
                }

                // Theme Toggle Icon
                IconButton(
                    onClick = { viewModel.toggleTheme() },
                    modifier = Modifier.testTag("theme_toggle_button")
                ) {
                    Icon(
                        imageVector = when (themePreference) {
                            true -> Icons.Default.DarkMode
                            false -> Icons.Default.LightMode
                            null -> Icons.Default.SettingsBrightness
                        },
                        contentDescription = "Toggle Theme"
                    )
                }

                IconButton(
                    onClick = { viewModel.toggleLayout() },
                    modifier = Modifier.testTag("toggle_layout_button")
                ) {
                    Icon(
                        imageVector = if (isGridLayout) Icons.AutoMirrored.Filled.List else Icons.Default.GridView,
                        contentDescription = "Toggle Layout"
                    )
                }

                // Profile Avatar / Google Login Button
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (googleAccount != null) Color(0xFF6C5CE7).copy(alpha = 0.1f) 
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .border(
                            width = 1.dp,
                            color = if (googleAccount != null) Color(0xFF6C5CE7).copy(alpha = 0.3f) else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable { showSyncDialog = true }
                        .testTag("profile_avatar_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (googleAccount != null) {
                        val avatarUrl = googleAvatar
                        if (!avatarUrl.isNullOrEmpty()) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = "Profile Picture",
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            val initials = (googleName ?: googleAccount ?: "G").take(1).uppercase()
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF6C5CE7)
                            )
                        }
                    } else {
                        Text(
                            text = "G",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF4285F4)
                        )
                    }
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Search workspace pages & styles...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("search_field"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF6C5CE7),
                    unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f)
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Categories horizontal bar (including Preset Templates)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { viewModel.setSelectedCategory(null) },
                        label = { Text("All Workspace") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF6C5CE7).copy(alpha = 0.15f),
                            selectedLabelColor = Color(0xFF6C5CE7)
                        )
                    )
                }
                items(viewModel.categories) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { viewModel.setSelectedCategory(category) },
                        label = {
                            Text(
                                when (category) {
                                    "Ideas" -> "💡 Ideas"
                                    "Personal" -> "🏠 Personal"
                                    "Work" -> "💼 Work"
                                    "Journal" -> "🧘 Journal"
                                    "Projects" -> "🚀 Projects"
                                    "Templates" -> "🎨 CSS Templates"
                                    else -> category
                                }
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF6C5CE7).copy(alpha = 0.15f),
                            selectedLabelColor = Color(0xFF6C5CE7)
                        )
                    )
                }
            }

            // If Templates category selected, show beautiful pre-styled Reusable Template Cards
            if (selectedCategory == "Templates") {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // Local Device Import Banner Card
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF6C5CE7).copy(alpha = 0.08f)),
                        border = BorderStroke(1.5.dp, Color(0xFF6C5CE7).copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, tint = Color(0xFF6C5CE7), modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Device Storage Import",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Import custom templates (.md, .mdx, .html, .css, .py) directly from your phone's storage. They will be auto-compiled and added to your template library.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                            Button(
                                onClick = { filePickerLauncher.launch("*/*") },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C5CE7)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("upload_template_button")
                            ) {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Upload Template File")
                            }
                        }
                    }

                    // Query custom saved templates
                    val customTemplates = notes.filter { it.note.isTemplate }
                    if (customTemplates.isNotEmpty()) {
                        Text(
                            text = "YOUR SAVED CUSTOM TEMPLATES",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF00B894),
                            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
                        )
                        customTemplates.forEach { template ->
                            CustomTemplateCard(
                                noteWithBlocks = template,
                                onApply = {
                                    viewModel.saveActiveNote { savedId ->
                                        onNoteClick(0)
                                    }
                                    viewModel.loadNoteForEditing(0)
                                    viewModel.updateActiveNoteTitle(template.note.title)
                                    viewModel.updateActiveNoteEmoji(template.note.emoji)
                                    viewModel.updateActiveNoteCategory("Work")
                                    viewModel.updateActiveNoteCss(template.note.customCss)
                                    viewModel.updateActiveNoteClasses(template.note.customClasses)
                                    viewModel.saveActiveNote { savedId ->
                                        onNoteClick(savedId)
                                    }
                                },
                                onDelete = {
                                    viewModel.deleteNoteById(template.note.id)
                                }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    Text(
                        text = "BUILT-IN SYSTEM PRESETS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF6C5CE7),
                        modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)
                    )
                    
                    viewModel.presetTemplates.forEach { template ->
                        TemplateLibraryCard(
                            preset = template,
                            onApply = {
                                viewModel.saveActiveNote { savedId ->
                                    // Load fresh template notes
                                    onNoteClick(0) 
                                }
                                // Workaround to immediately load preset in editor
                                viewModel.loadNoteForEditing(0)
                                viewModel.applyPresetTemplate(template)
                                viewModel.saveActiveNote { savedId ->
                                    onNoteClick(savedId)
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            } else if (notes.isEmpty()) {
                EmptyNotesState(onAddNote = onAddNoteClick)
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Pinned Notes
                    if (pinnedNotes.isNotEmpty()) {
                        item {
                            Text(
                                text = "PINNED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF6C5CE7),
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }

                        if (isGridLayout) {
                            item {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(pinnedNotes) { noteWithBlocks ->
                                        NoteGridCard(
                                            noteWithBlocks = noteWithBlocks,
                                            onClick = { onNoteClick(noteWithBlocks.note.id) },
                                            modifier = Modifier.width(160.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            items(pinnedNotes) { noteWithBlocks ->
                                NoteListRow(
                                    noteWithBlocks = noteWithBlocks,
                                    onClick = { onNoteClick(noteWithBlocks.note.id) }
                                )
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "PAGES & DATABASES",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                    }

                    // Regular Notes
                    if (isGridLayout) {
                        item {
                            val columns = 2
                            val chunkedNotes = regularNotes.chunked(columns)
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                for (row in chunkedNotes) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        for (note in row) {
                                            NoteGridCard(
                                                noteWithBlocks = note,
                                                onClick = { onNoteClick(note.note.id) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (row.size < columns) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(regularNotes) { noteWithBlocks ->
                            NoteListRow(
                                noteWithBlocks = noteWithBlocks,
                                onClick = { onNoteClick(noteWithBlocks.note.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Google Sync Setup Dialog
    if (showSyncDialog) {
        GoogleSyncDialog(
            googleAccount = googleAccount,
            googleName = googleName,
            googleAvatar = googleAvatar,
            isSyncing = isSyncing,
            onDismiss = { showSyncDialog = false },
            onSignIn = { email, name, avatar -> viewModel.signInWithGoogle(email, name, avatar) },
            onSignOut = { viewModel.signOutGoogle() }
        )
    }
}

@Composable
fun TemplateLibraryCard(
    preset: NoteTemplatePreset,
    onApply: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, Color(0xFF6C5CE7).copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(0xFF6C5CE7).copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = preset.emoji, fontSize = 22.sp)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Includes custom CSS & advanced layouts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "CSS Stylesheet Definition:",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6C5CE7)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .background(Color.Black.copy(alpha = 0.05f), RoundedCornerShape(6.dp))
                    .padding(8.dp)
            ) {
                Text(
                    text = preset.customCss,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onApply,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C5CE7)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(Icons.Default.Dashboard, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Use Template Preset")
            }
        }
    }
}

@Composable
fun GoogleSyncDialog(
    googleAccount: String?,
    googleName: String?,
    googleAvatar: String?,
    isSyncing: Boolean,
    onDismiss: () -> Unit,
    onSignIn: (String, String, String) -> Unit,
    onSignOut: () -> Unit
) {
    var emailInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var showCustomForm by remember { mutableStateOf(false) }

    val mockAccounts = remember {
        listOf(
            Triple("Ronak Khanna", "ronakkhanna45@gmail.com", "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150"),
            Triple("Creative Mind", "creative.mind@gmail.com", "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150"),
            Triple("Workspace Expert", "workspace.expert@gmail.com", "https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=150"),
            Triple("Developer Workspace", "developer.workspace@gmail.com", "https://images.unsplash.com/photo-1438761681033-6461ffad8d80?w=150")
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Secure Cloud Icon Header
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(Color(0xFF6C5CE7).copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (googleAccount != null) Icons.Default.CloudQueue else Icons.Default.CloudSync,
                        contentDescription = null,
                        tint = Color(0xFF6C5CE7),
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (googleAccount != null) "Cloud Sync Operational" else "Google Workspace Sync",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (googleAccount != null) "Your workspace layouts, blocks, and custom CSS styling templates are safely backed up in real-time."
                           else "Connect your Google Drive account to backup, sync, and import custom page templates across devices instantly.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )

                Spacer(modifier = Modifier.height(24.dp))

                if (isSyncing) {
                    // Syncing Indicator
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 16.dp)
                    ) {
                        CircularProgressIndicator(color = Color(0xFF6C5CE7), strokeWidth = 3.dp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Securing OAuth Portal & Replicating Database...",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6C5CE7),
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (googleAccount != null) {
                    // Success / Signed In Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        border = BorderStroke(1.dp, Color(0xFF00B894).copy(alpha = 0.2f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // User Profile Avatar
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF6C5CE7).copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                val avatarUrl = googleAvatar
                                if (!avatarUrl.isNullOrEmpty()) {
                                    AsyncImage(
                                        model = avatarUrl,
                                        contentDescription = "Avatar",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    val initials = (googleName ?: googleAccount).take(1).uppercase()
                                    Text(
                                        text = initials,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF6C5CE7)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = googleName ?: "Google User",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = googleAccount,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Sync Badge row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .background(Color(0xFF00B894).copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(Color(0xFF00B894), CircleShape)
                                )
                                Text(
                                    text = "Connected & Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF006B44)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            Spacer(modifier = Modifier.height(12.dp))

                            // Drive details / Metadata
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Backup Folder:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                                Text(
                                    text = "My Notion Drive Backup",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Encryption Protocol:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                                Text(
                                    text = "AES-256 secure",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Sync Now / Refresh Button
                    Button(
                        onClick = { onSignIn(googleAccount, googleName ?: "Google User", googleAvatar ?: "") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C5CE7)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sync All Pages Now", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Sign Out Button
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Disconnect Account")
                    }
                } else {
                    // Account Chooser / Login Screen
                    Text(
                        text = "CHOOSE GOOGLE ACCOUNT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF6C5CE7),
                        modifier = Modifier.align(Alignment.Start)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Predefined Google Accounts
                    mockAccounts.forEach { (name, email, avatar) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                .clickable { onSignIn(email, name, avatar) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF6C5CE7).copy(alpha = 0.1f))
                            ) {
                                AsyncImage(
                                    model = avatar,
                                    contentDescription = name,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Toggle Custom Form
                    TextButton(
                        onClick = { showCustomForm = !showCustomForm },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF6C5CE7))
                    ) {
                        Icon(
                            imageVector = if (showCustomForm) Icons.Default.RemoveCircleOutline else Icons.Default.AddCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showCustomForm) "Hide custom profile entry" else "Use custom Google email")
                    }

                    if (showCustomForm) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                placeholder = { Text("Enter your full name") },
                                label = { Text("Profile Name") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF6C5CE7), focusedLabelColor = Color(0xFF6C5CE7))
                            )

                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = { emailInput = it },
                                placeholder = { Text("Enter Google email (e.g. user@gmail.com)") },
                                label = { Text("Google Account Email") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF6C5CE7), focusedLabelColor = Color(0xFF6C5CE7))
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Custom Google Account login button (with authentic style)
                            Button(
                                onClick = {
                                    if (emailInput.contains("@")) {
                                        onSignIn(
                                            emailInput.trim(),
                                            if (nameInput.isNotBlank()) nameInput.trim() else "Google User",
                                            "" // blank avatar fallback
                                        )
                                    }
                                },
                                enabled = emailInput.contains("@"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C5CE7)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sign In Custom Profile", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Close Dialogue", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
fun NoteGridCard(
    noteWithBlocks: NoteWithBlocks,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val note = noteWithBlocks.note
    val bannerColor = remember(note.bannerColorHex) {
        try {
            Color(android.graphics.Color.parseColor(note.bannerColorHex))
        } catch (e: Exception) {
            Color(0xFF6C5CE7)
        }
    }

    Card(
        modifier = modifier
            .height(180.dp)
            .clickable(onClick = onClick)
            .testTag("note_card_${note.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(bannerColor)
            ) {
                if (note.isPinned) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .background(Color.Black.copy(alpha = 0.3f), CircleShape)
                            .padding(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pinned",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .offset(y = (-30).dp)
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), CircleShape)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = note.emoji, fontSize = 18.sp)
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 12.dp)
                ) {
                    Text(
                        text = note.title.ifBlank { "Untitled Note" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (note.title.isBlank()) MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f) else MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    val firstBlockText = remember(noteWithBlocks.blocks) {
                        noteWithBlocks.blocks.firstOrNull { it.content.isNotBlank() && it.type != "divider" }?.content ?: ""
                    }
                    Text(
                        text = firstBlockText.ifBlank { "Empty note..." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = note.category,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6C5CE7).copy(alpha = 0.8f),
                            modifier = Modifier
                                .background(Color(0xFF6C5CE7).copy(alpha = 0.08f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )

                        val sdf = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
                        Text(
                            text = sdf.format(Date(note.updatedAt)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NoteListRow(
    noteWithBlocks: NoteWithBlocks,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val note = noteWithBlocks.note
    val bannerColor = remember(note.bannerColorHex) {
        try {
            Color(android.graphics.Color.parseColor(note.bannerColorHex))
        } catch (e: Exception) {
            Color(0xFF6C5CE7)
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("note_row_${note.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(bannerColor.copy(alpha = 0.15f), CircleShape)
                    .border(2.dp, bannerColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = note.emoji, fontSize = 24.sp)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = note.title.ifBlank { "Untitled Note" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (note.title.isBlank()) MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f) else MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (note.isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pinned",
                            tint = Color(0xFF6C5CE7),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                val firstBlockText = remember(noteWithBlocks.blocks) {
                    noteWithBlocks.blocks.firstOrNull { it.content.isNotBlank() && it.type != "divider" }?.content ?: ""
                }
                Text(
                    text = firstBlockText.ifBlank { "No content" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = note.category,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF6C5CE7).copy(alpha = 0.8f),
                    modifier = Modifier
                        .background(Color(0xFF6C5CE7).copy(alpha = 0.08f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                val sdf = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
                Text(
                    text = sdf.format(Date(note.updatedAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f)
                )
            }
        }
    }
}

@Composable
fun EmptyNotesState(onAddNote: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(140.dp)) {
            val strokeWidth = 3.dp.toPx()
            val accentColor = Color(0xFF6C5CE7)
            val secondaryColor = Color(0xFFFD79A8)

            drawRoundRect(
                color = accentColor.copy(alpha = 0.15f),
                topLeft = androidx.compose.ui.geometry.Offset(20.dp.toPx(), 20.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(100.dp.toPx(), 110.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()),
            )

            drawRoundRect(
                color = accentColor,
                topLeft = androidx.compose.ui.geometry.Offset(10.dp.toPx(), 10.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(90.dp.toPx(), 100.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
            )

            drawLine(
                color = accentColor.copy(alpha = 0.6f),
                start = androidx.compose.ui.geometry.Offset(25.dp.toPx(), 30.dp.toPx()),
                end = androidx.compose.ui.geometry.Offset(60.dp.toPx(), 30.dp.toPx()),
                strokeWidth = strokeWidth
            )
            drawLine(
                color = accentColor.copy(alpha = 0.3f),
                start = androidx.compose.ui.geometry.Offset(25.dp.toPx(), 45.dp.toPx()),
                end = androidx.compose.ui.geometry.Offset(80.dp.toPx(), 45.dp.toPx()),
                strokeWidth = strokeWidth
            )
            drawLine(
                color = secondaryColor,
                start = androidx.compose.ui.geometry.Offset(25.dp.toPx(), 60.dp.toPx()),
                end = androidx.compose.ui.geometry.Offset(70.dp.toPx(), 60.dp.toPx()),
                strokeWidth = strokeWidth
            )
            drawLine(
                color = accentColor.copy(alpha = 0.3f),
                start = androidx.compose.ui.geometry.Offset(25.dp.toPx(), 75.dp.toPx()),
                end = androidx.compose.ui.geometry.Offset(75.dp.toPx(), 75.dp.toPx()),
                strokeWidth = strokeWidth
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Create Your Custom Workspace",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Draft thoughts, deploy rich tables, edit raw CSS stylesheets, and design reusable layouts.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 280.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onAddNote,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C5CE7)),
            modifier = Modifier.testTag("empty_state_create_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Create Note")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    viewModel: NoteViewModel,
    onBackClick: () -> Unit
) {
    val activeNote by viewModel.activeNote.collectAsState()
    val activeBlocks by viewModel.activeBlocks.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    var focusedBlockIndex by remember { mutableStateOf(-1) }

    var showEmojiPicker by remember { mutableStateOf(false) }
    var showCoverPicker by remember { mutableStateOf(false) }
    var showCssEditor by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf("editor") }

    // Intercept back actions to auto-save and then exit
    BackHandler {
        viewModel.saveActiveNote { onBackClick() }
    }

    val activeNoteSafe = activeNote
    if (activeNoteSafe == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Color(0xFF6C5CE7))
        }
        return
    }

    val currentBannerColor = remember(activeNoteSafe.bannerColorHex) {
        try {
            Color(android.graphics.Color.parseColor(activeNoteSafe.bannerColorHex))
        } catch (e: Exception) {
            Color(0xFF6C5CE7)
        }
    }

    // Parse CSS stylesheet definitions
    val parsedStyles = remember(activeNoteSafe.customCss) {
        CssEngine.parseCss(activeNoteSafe.customCss)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Saving Workspace...", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            Text(
                                text = "Design Workspace",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            viewModel.saveActiveNote { onBackClick() }
                        },
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back & Save")
                    }
                },
                actions = {
                    // Custom CSS trigger button
                    IconButton(
                        onClick = { showCssEditor = !showCssEditor },
                        modifier = Modifier.testTag("css_editor_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Css,
                            contentDescription = "Edit RAW CSS",
                            tint = if (showCssEditor) Color(0xFF6C5CE7) else MaterialTheme.colorScheme.onBackground
                        )
                    }

                    IconButton(
                        onClick = { viewModel.toggleActiveNotePin() },
                        modifier = Modifier.testTag("pin_note_button")
                    ) {
                        Icon(
                            imageVector = if (activeNoteSafe.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Pin Note",
                            tint = if (activeNoteSafe.isPinned) Color(0xFF6C5CE7) else MaterialTheme.colorScheme.onBackground
                        )
                    }

                    IconButton(
                        onClick = {
                            if (activeNoteSafe.id != 0) {
                                viewModel.deleteNoteById(activeNoteSafe.id) {
                                    onBackClick()
                                }
                            } else {
                                onBackClick()
                            }
                        },
                        modifier = Modifier.testTag("delete_note_button")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Note")
                    }
                }
            )
        },
        bottomBar = {
            // Notion-style block transformation & slash command bar
            AnimatedVisibility(
                visible = focusedBlockIndex != -1,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "BLOCK TYPE (SELECT / SCROLL):",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                            
                            // Custom class assigner input
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                val currentClass = activeBlocks.getOrNull(focusedBlockIndex)?.cssClass ?: ""
                                BasicTextField(
                                    value = currentClass,
                                    onValueChange = { viewModel.updateBlockCssClass(focusedBlockIndex, it) },
                                    textStyle = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        color = Color(0xFF6C5CE7)
                                    ),
                                    modifier = Modifier
                                        .width(90.dp)
                                        .background(Color.Black.copy(alpha = 0.05f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    decorationBox = { innerTextField ->
                                        if (currentClass.isEmpty()) {
                                            Text("css-class", style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray))
                                        }
                                        innerTextField()
                                    }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val blockTypes = listOf(
                                Triple("paragraph", "Text", Icons.Default.TextFields),
                                Triple("h1", "H1 Header", Icons.Default.Title),
                                Triple("h2", "H2 Subtitle", Icons.Default.Subtitles),
                                Triple("todo", "Todo Task", Icons.Default.CheckCircle),
                                Triple("bullet", "Bullet List", Icons.AutoMirrored.Filled.List),
                                Triple("toggle", "Toggle List", Icons.Default.UnfoldMore),
                                Triple("table", "Data Table", Icons.Default.GridOn),
                                Triple("divider", "Divider Line", Icons.Default.HorizontalRule),
                                Triple("image", "Image Block", Icons.Default.Image),
                                Triple("video", "Video Player", Icons.Default.VideoLibrary),
                                Triple("contact", "Contact Card", Icons.Default.ContactPage),
                                Triple("email", "Email Draft", Icons.Default.Email),
                                Triple("quote", "Quote Text", Icons.Default.FormatQuote),
                                Triple("code", "Code Box", Icons.Default.Code)
                            )

                            blockTypes.forEach { (type, label, icon) ->
                                InputChip(
                                    selected = activeBlocks.getOrNull(focusedBlockIndex)?.type == type,
                                    onClick = {
                                        viewModel.changeBlockType(focusedBlockIndex, type)
                                    },
                                    label = { Text(label) },
                                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            IconButton(
                                onClick = {
                                    viewModel.addBlock("paragraph", focusedBlockIndex)
                                    focusedBlockIndex++
                                },
                                colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0xFF6C5CE7).copy(alpha = 0.1f))
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add Block Below", tint = Color(0xFF6C5CE7))
                            }

                            IconButton(
                                onClick = {
                                    val toDelete = focusedBlockIndex
                                    focusedBlockIndex = -1
                                    viewModel.deleteBlock(toDelete)
                                    focusManager.clearFocus()
                                },
                                colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.1f))
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Block", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.background)
        ) {
            // RAW CSS stylesheet Editor UI
            AnimatedVisibility(visible = showCssEditor) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.5.dp, Color(0xFF6C5CE7))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Css, contentDescription = null, tint = Color(0xFF6C5CE7))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Custom RAW CSS Stylesheet",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(onClick = { showCssEditor = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close")
                            }
                        }
                        
                        Text(
                            text = "Write classes (e.g., .my-class { color: #ff0000; font-size: 20sp; font-weight: bold; }) and assign them to blocks below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        BasicTextField(
                            value = activeNoteSafe.customCss,
                            onValueChange = { viewModel.updateActiveNoteCss(it) },
                            textStyle = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            cursorBrush = SolidColor(Color(0xFF6C5CE7)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 240.dp)
                                .background(Color.Black.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                .padding(12.dp)
                                .testTag("css_raw_input"),
                            decorationBox = { innerTextField ->
                                if (activeNoteSafe.customCss.isEmpty()) {
                                    Text(
                                        text = "/* Paste or write CSS classes here */\n.heading-custom {\n  color: #6C5CE7;\n  font-size: 24sp;\n}",
                                        style = TextStyle(fontFamily = FontFamily.Monospace, color = Color.Gray, fontSize = 14.sp)
                                    )
                                }
                                innerTextField()
                            }
                        )
                    }
                }
            }

            // Visual Banner Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .background(currentBannerColor)
            ) {
                if (activeNoteSafe.bannerImageUrl.isNotEmpty()) {
                    coil.compose.AsyncImage(
                        model = activeNoteSafe.bannerImageUrl,
                        contentDescription = "Note Cover Banner",
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    viewModel.banners.forEach { colorHex ->
                        val itemColor = Color(android.graphics.Color.parseColor(colorHex))
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(itemColor)
                                .border(
                                    width = if (activeNoteSafe.bannerColorHex == colorHex && activeNoteSafe.bannerImageUrl.isEmpty()) 1.5.dp else 0.dp,
                                    color = Color.White,
                                    shape = CircleShape
                                )
                                .clickable {
                                    viewModel.updateActiveNoteBanner(colorHex)
                                }
                        )
                    }
                }

                // Glassmorphic Change Cover Button overlay
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .clickable { showCoverPicker = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Change Cover",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            // Interactive Emoji badge
            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .offset(y = (-36).dp)
                    .size(72.dp)
                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                    .border(3.dp, MaterialTheme.colorScheme.background, CircleShape)
                    .shadow(4.dp, CircleShape)
                    .clickable { showEmojiPicker = !showEmojiPicker },
                contentAlignment = Alignment.Center
            ) {
                Text(text = activeNoteSafe.emoji, fontSize = 36.sp)
            }

            // Quick Emoji Tray picker
            AnimatedVisibility(
                visible = showEmojiPicker,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .offset(y = (-30).dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Select Emoji Accent",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            viewModel.emojis.forEach { emoji ->
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(
                                            if (activeNoteSafe.emoji == emoji) Color(0xFF6C5CE7).copy(alpha = 0.2f) else Color.Transparent,
                                            CircleShape
                                        )
                                        .clickable {
                                            viewModel.updateActiveNoteEmoji(emoji)
                                            showEmojiPicker = false
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = emoji, fontSize = 20.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Unsplash & Curated Cover Image Picker Dialog
            if (showCoverPicker) {
                Dialog(onDismissRequest = { showCoverPicker = false }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                            .heightIn(max = 500.dp)
                            .testTag("cover_picker_dialog"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Choose Cover Image",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { showCoverPicker = false }) {
                                    Icon(Icons.Default.Close, contentDescription = "Close Picker")
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            val coverFileLauncher = rememberLauncherForActivityResult(
                                contract = ActivityResultContracts.GetContent(),
                                onResult = { uri ->
                                    if (uri != null) {
                                        viewModel.updateActiveNoteBannerImageUrl(uri.toString())
                                        showCoverPicker = false
                                    }
                                }
                            )

                            OutlinedButton(
                                onClick = { coverFileLauncher.launch("image/*") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upload_cover_button"),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.CloudUpload, contentDescription = null)
                                    Text("Upload Cover from Device Storage")
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            var coverSearchQuery by remember { mutableStateOf("") }
                            var searchResults by remember { mutableStateOf<List<String>>(emptyList()) }
                            var isLoadingResults by remember { mutableStateOf(false) }

                            // Initial load and dynamic searches
                            LaunchedEffect(coverSearchQuery) {
                                isLoadingResults = true
                                viewModel.searchUnsplashPhotos(coverSearchQuery) { urls ->
                                    searchResults = urls
                                    isLoadingResults = false
                                }
                            }

                            OutlinedTextField(
                                value = coverSearchQuery,
                                onValueChange = { coverSearchQuery = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cover_search_input"),
                                placeholder = { Text("Search Unsplash (e.g., concrete, landscape)...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                trailingIcon = {
                                    if (coverSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { coverSearchQuery = "" }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                                        }
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            if (isLoadingResults) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = Color(0xFF6C5CE7))
                                }
                            } else if (searchResults.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "No covers found. Try another term!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.Gray
                                    )
                                }
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentPadding = PaddingValues(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(searchResults) { imageUrl ->
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(80.dp)
                                                .clickable {
                                                    viewModel.updateActiveNoteBannerImageUrl(imageUrl)
                                                    showCoverPicker = false
                                                }
                                                .testTag("cover_image_item"),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                coil.compose.AsyncImage(
                                                    model = imageUrl,
                                                    contentDescription = "Cover option",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Title, Category and Styles Container
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .offset(y = (-20).dp)
            ) {
                // Category Chip selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Category:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        viewModel.categories.forEach { cat ->
                            val isSelected = activeNoteSafe.category == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) Color(0xFF6C5CE7) else Color(0xFF6C5CE7).copy(alpha = 0.05f))
                                    .clickable { viewModel.updateActiveNoteCategory(cat) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else Color(0xFF6C5CE7)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Title Input
                BasicTextField(
                    value = activeNoteSafe.title,
                    onValueChange = { viewModel.updateActiveNoteTitle(it) },
                    textStyle = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 32.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    cursorBrush = SolidColor(Color(0xFF6C5CE7)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input"),
                    decorationBox = { innerTextField ->
                        if (activeNoteSafe.title.isEmpty()) {
                            Text(
                                text = "Untitled Page Workspace",
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 32.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f)
                                )
                            )
                        }
                        innerTextField()
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Modern Tab selector for editor mode vs code sandbox
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeTab == "editor",
                        onClick = { activeTab = "editor" },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("📝 Standard Blocks") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF6C5CE7).copy(alpha = 0.15f),
                            selectedLabelColor = Color(0xFF6C5CE7)
                        )
                    )
                    FilterChip(
                        selected = activeTab == "playground",
                        onClick = { activeTab = "playground" },
                        leadingIcon = { Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("⚡ Sandbox Template Engine") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF00B894).copy(alpha = 0.15f),
                            selectedLabelColor = Color(0xFF00B894)
                        ),
                        modifier = Modifier.testTag("sandbox_mode_tab")
                    )
                }

                if (activeTab == "editor") {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(12.dp))

                    // Render Blocks modular checklist/layout
                    activeBlocks.forEachIndexed { index, block ->
                        // Resolve styling from custom CSS parser rules
                        val blockStyle = if (block.cssClass.isNotEmpty()) {
                            parsedStyles[block.cssClass]
                        } else null

                        BlockRow(
                            block = block,
                            index = index,
                            customStyle = blockStyle,
                            isFocused = focusedBlockIndex == index,
                            onFocusGained = { focusedBlockIndex = index },
                            onContentChange = { content ->
                                viewModel.updateBlockContent(index, content)
                            },
                            onAdditionalDataChange = { data ->
                                viewModel.updateBlockAdditionalData(index, data)
                            },
                            onCompletedChange = { completed ->
                                viewModel.updateBlockCompleted(index, completed)
                            },
                            onAddBlockBelow = {
                                viewModel.addBlock("paragraph", index)
                                focusedBlockIndex = index + 1
                            },
                            onDeleteBlock = {
                                viewModel.deleteBlock(index)
                                focusedBlockIndex = -1
                            },
                            onChangeBlockType = { type ->
                                viewModel.changeBlockType(index, type)
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Append block at bottom
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                            .clickable {
                                viewModel.addBlock("paragraph")
                                focusedBlockIndex = activeBlocks.size
                            }
                            .padding(12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF6C5CE7), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Add new modular element...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF6C5CE7).copy(alpha = 0.7f),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    // SANDBOX ENGINE PLAYGROUND
                    val currentMode = activeNoteSafe.customClasses.ifBlank { "mdx" }
                    val currentModeColor = when (currentMode) {
                        "streamlit" -> Color(0xFFFF4B4B)
                        "html" -> Color(0xFF3B82F6)
                        "mdx" -> Color(0xFF6C5CE7)
                        else -> Color(0xFF00B894)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Environment Picker Title
                    Text(
                        text = "1. SELECT TEMPLATE ENVIRONMENT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = currentModeColor,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("mdx", "MDX / Markdown", Icons.Default.Notes),
                            Triple("html", "HTML + Tailwind", Icons.Default.Html),
                            Triple("streamlit", "Streamlit Python", Icons.Default.PlayArrow)
                        ).forEach { (mode, label, icon) ->
                            val isModeSelected = currentMode == mode
                            FilterChip(
                                selected = isModeSelected,
                                onClick = { viewModel.updateActiveNoteClasses(mode) },
                                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = currentModeColor.copy(alpha = 0.15f),
                                    selectedLabelColor = currentModeColor
                                ),
                                modifier = Modifier.testTag("mode_chip_$mode")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Raw Sandbox Code Editor Title & Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "2. TEMPLATE SOURCE CODE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = currentModeColor
                        )

                        // Action Row
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // "Save as Reusable Template"
                            TextButton(
                                onClick = {
                                    // Save the actual state as a clean custom template note
                                    viewModel.saveActiveNoteAsTemplate(activeNoteSafe.title, activeNoteSafe.customCss, currentMode) {
                                        Toast.makeText(context, "Saved template '${activeNoteSafe.title}' to library!", Toast.LENGTH_LONG).show()
                                    }
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF00B894)),
                                modifier = Modifier.testTag("save_reusable_template_button")
                            ) {
                                Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save Template", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Code Editor Text Field
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.05f)),
                        border = BorderStroke(1.dp, currentModeColor.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "main.${when(currentMode){"streamlit"->"py";"html"->"html";else->"mdx"}}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = currentModeColor.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = "Live Sync",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF00B894),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            BasicTextField(
                                value = activeNoteSafe.customCss,
                                onValueChange = { viewModel.updateActiveNoteCss(it) },
                                textStyle = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(currentModeColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 140.dp, max = 280.dp)
                                    .testTag("sandbox_code_input"),
                                decorationBox = { inner ->
                                    if (activeNoteSafe.customCss.isEmpty()) {
                                        val hint = when (currentMode) {
                                            "streamlit" -> "# Streamlit Reactive Code\nst.title(\"My Applet\")\nst.text(\"Move slider to see value\")\nval x = st.slider(\"Density\", 1, 100, 50)\nst.success(\"Value chosen: \" + x)"
                                            "html" -> "<!-- Tailwind HTML Template -->\n<div class=\"p-6 bg-blue-500 rounded-lg text-white\">\n  <h1 class=\"text-2xl font-bold\">Tailwind Template</h1>\n  <p class=\"mt-2 opacity-90\">Beautiful reactive HTML</p>\n</div>"
                                            else -> "# MDX Template\n\n## Custom Section Header\nWelcome to your markdown page with beautiful responsive layouts.\n\n- Bullet item A\n- Bullet item B"
                                        }
                                        Text(hint, style = TextStyle(fontFamily = FontFamily.Monospace, color = Color.Gray, fontSize = 13.sp))
                                    }
                                    inner()
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // 👁️ Live Compilation Sandbox Preview Area
                    Text(
                        text = "3. EYE-SANDBOX LIVE COMPILED OUTPUT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = currentModeColor,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 32.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, currentModeColor)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            // Render template
                            when (currentMode) {
                                "streamlit" -> StreamlitRenderer(code = activeNoteSafe.customCss)
                                "html" -> TailwindHtmlRenderer(code = activeNoteSafe.customCss)
                                else -> MdxRenderer(code = activeNoteSafe.customCss)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BlockRow(
    block: BlockEntity,
    index: Int,
    customStyle: ComposeCssStyle?,
    isFocused: Boolean,
    onFocusGained: () -> Unit,
    onContentChange: (String) -> Unit,
    onAdditionalDataChange: (String) -> Unit,
    onCompletedChange: (Boolean) -> Unit,
    onAddBlockBelow: () -> Unit,
    onDeleteBlock: () -> Unit,
    onChangeBlockType: (String) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    // Toggle expansion state
    var isExpanded by remember { mutableStateOf(true) }

    // Combine base material with CSS customization styling rules
    val finalTextColor = customStyle?.color ?: MaterialTheme.colorScheme.onBackground
    val finalBgColor = customStyle?.backgroundColor ?: Color.Transparent
    val finalFontSize = customStyle?.fontSize ?: when (block.type) {
        "h1" -> 22.sp
        "h2" -> 19.sp
        "quote" -> 16.sp
        "code" -> 14.sp
        else -> 16.sp
    }
    val finalFontWeight = customStyle?.fontWeight ?: when (block.type) {
        "h1" -> FontWeight.Bold
        "h2" -> FontWeight.SemiBold
        else -> FontWeight.Normal
    }
    val finalFontStyle = customStyle?.fontStyle ?: when (block.type) {
        "quote" -> FontStyle.Italic
        else -> FontStyle.Normal
    }
    val finalFontFamily = customStyle?.fontFamily ?: when (block.type) {
        "code" -> FontFamily.Monospace
        else -> FontFamily.SansSerif
    }
    val finalPadding = customStyle?.padding ?: 0.dp
    val finalBorderRadius = customStyle?.borderRadius ?: 0.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { state ->
                if (state.isFocused) {
                    onFocusGained()
                }
            }
            .then(
                if (finalBgColor != Color.Transparent) {
                    Modifier
                        .background(finalBgColor, RoundedCornerShape(finalBorderRadius))
                        .padding(finalPadding)
                } else Modifier
            ),
        verticalAlignment = Alignment.Top
    ) {
        // Leading selector / slash command trigger button
        IconButton(
            onClick = {
                onFocusGained()
            },
            modifier = Modifier
                .size(28.dp)
                .padding(end = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.DragIndicator,
                contentDescription = "Format block",
                tint = if (isFocused) Color(0xFF6C5CE7) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f),
                modifier = Modifier.size(16.dp)
            )
        }

        // Action block indicator based on type
        Box(
            modifier = Modifier
                .width(28.dp)
                .padding(top = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            when (block.type) {
                "todo" -> {
                    Checkbox(
                        checked = block.isCompleted,
                        onCheckedChange = onCompletedChange,
                        colors = CheckboxDefaults.colors(checkedColor = Color(0xFF6C5CE7))
                    )
                }
                "bullet" -> {
                    Text(
                        text = "•",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF6C5CE7)
                    )
                }
                "toggle" -> {
                    IconButton(
                        onClick = { isExpanded = !isExpanded },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                            contentDescription = "Toggle",
                            tint = Color(0xFF6C5CE7)
                        )
                    }
                }
                "quote" -> {
                    Box(
                        modifier = Modifier
                            .height(24.dp)
                            .width(4.dp)
                            .background(customStyle?.borderColor ?: Color(0xFF6C5CE7))
                    )
                }
                "h1" -> {
                    Text(
                        text = "H1",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF6C5CE7).copy(alpha = 0.5f)
                    )
                }
                "h2" -> {
                    Text(
                        text = "H2",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF6C5CE7).copy(alpha = 0.5f)
                    )
                }
                "table" -> {
                    Icon(
                        imageVector = Icons.Default.GridOn,
                        contentDescription = null,
                        tint = Color(0xFF6C5CE7).copy(alpha = 0.5f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                "divider" -> {
                    Icon(
                        imageVector = Icons.Default.HorizontalRule,
                        contentDescription = null,
                        tint = Color(0xFF6C5CE7).copy(alpha = 0.5f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                "image" -> {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = null,
                        tint = Color(0xFF6C5CE7).copy(alpha = 0.5f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                "video" -> {
                    Icon(
                        imageVector = Icons.Default.VideoLibrary,
                        contentDescription = null,
                        tint = Color(0xFF6C5CE7).copy(alpha = 0.5f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                "contact" -> {
                    Icon(
                        imageVector = Icons.Default.ContactPage,
                        contentDescription = null,
                        tint = Color(0xFF6C5CE7).copy(alpha = 0.5f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                "email" -> {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        tint = Color(0xFF6C5CE7).copy(alpha = 0.5f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                else -> {
                    Spacer(modifier = Modifier.size(1.dp))
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Content field container
        Box(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (block.type == "code") {
                        Modifier
                            .background(Color.Black.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    } else Modifier
                )
        ) {
            when (block.type) {
                "divider" -> {
                    Box(modifier = Modifier.padding(vertical = 12.dp)) {
                        HorizontalDivider(
                            color = customStyle?.color ?: MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f),
                            thickness = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                
                "table" -> {
                    TableBlockEditor(
                        content = block.content,
                        additionalData = block.additionalData,
                        onContentChanged = onContentChange,
                        onDataChanged = onAdditionalDataChange
                    )
                }

                "toggle" -> {
                    Column {
                        BasicTextField(
                            value = block.content,
                            onValueChange = onContentChange,
                            textStyle = TextStyle(
                                fontFamily = finalFontFamily,
                                fontWeight = finalFontWeight,
                                fontSize = finalFontSize,
                                fontStyle = finalFontStyle,
                                color = finalTextColor
                            ),
                            cursorBrush = SolidColor(Color(0xFF6C5CE7)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                            decorationBox = { innerTextField ->
                                if (block.content.isEmpty()) {
                                    Text("Expandable Title...", style = TextStyle(color = Color.Gray, fontSize = finalFontSize))
                                }
                                innerTextField()
                            }
                        )
                        
                        AnimatedVisibility(visible = isExpanded) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, top = 4.dp, bottom = 4.dp)
                                    .background(Color.Black.copy(alpha = 0.03f), RoundedCornerShape(6.dp))
                                    .padding(8.dp)
                            ) {
                                BasicTextField(
                                    value = block.additionalData,
                                    onValueChange = onAdditionalDataChange,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)),
                                    modifier = Modifier.fillMaxWidth(),
                                    decorationBox = { inner ->
                                        if (block.additionalData.isEmpty()) {
                                            Text("Enter toggle details...", style = TextStyle(color = Color.Gray, fontSize = 14.sp))
                                        }
                                        inner()
                                    }
                                )
                            }
                        }
                    }
                }

                "image" -> {
                    ImageBlockEditor(
                        url = block.content,
                        caption = block.additionalData,
                        onUrlChanged = onContentChange,
                        onCaptionChanged = onAdditionalDataChange
                    )
                }

                "video" -> {
                    VideoBlockEditor(
                        url = block.content,
                        caption = block.additionalData,
                        onUrlChanged = onContentChange,
                        onCaptionChanged = onAdditionalDataChange
                    )
                }

                "contact" -> {
                    ContactBlockEditor(
                        content = block.content,
                        additionalData = block.additionalData,
                        onContentChanged = onContentChange,
                        onDataChanged = onAdditionalDataChange
                    )
                }

                "email" -> {
                    EmailDraftBlockEditor(
                        content = block.content,
                        additionalData = block.additionalData,
                        onContentChanged = onContentChange,
                        onDataChanged = onAdditionalDataChange
                    )
                }

                else -> {
                    // Standard inline text rendering
                    Column {
                        var showSlashMenu by remember { mutableStateOf(false) }
                        LaunchedEffect(block.content, isFocused) {
                            showSlashMenu = isFocused && block.content.endsWith("/")
                        }

                        Box(modifier = Modifier.fillMaxWidth()) {
                            BasicTextField(
                                value = block.content,
                                onValueChange = { newText ->
                                    onContentChange(newText)
                                },
                                textStyle = TextStyle(
                                    fontFamily = finalFontFamily,
                                    fontWeight = finalFontWeight,
                                    fontSize = finalFontSize,
                                    fontStyle = finalFontStyle,
                                    color = finalTextColor,
                                    textDecoration = if (block.type == "todo" && block.isCompleted) {
                                        TextDecoration.LineThrough
                                    } else TextDecoration.None
                                ),
                                cursorBrush = SolidColor(Color(0xFF6C5CE7)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { onAddBlockBelow() }),
                                decorationBox = { innerTextField ->
                                    if (block.content.isEmpty()) {
                                        val placeholder = when (block.type) {
                                            "h1" -> "Heading 1"
                                            "h2" -> "Heading 2"
                                            "todo" -> "Task list item"
                                            "bullet" -> "List point"
                                            "quote" -> "Quote expression..."
                                            "code" -> "Write clean compiler code..."
                                            else -> "Type content, or '/' for slash command element..."
                                        }
                                        Text(
                                            text = placeholder,
                                            style = TextStyle(
                                                fontFamily = finalFontFamily,
                                                fontSize = finalFontSize,
                                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f)
                                            )
                                        )
                                    }
                                    innerTextField()
                                }
                            )

                            DropdownMenu(
                                expanded = showSlashMenu,
                                onDismissRequest = { showSlashMenu = false }
                            ) {
                                val blockTypes = listOf(
                                    Triple("paragraph", "Text", Icons.Default.TextFields),
                                    Triple("h1", "H1 Header", Icons.Default.Title),
                                    Triple("h2", "H2 Subtitle", Icons.Default.Subtitles),
                                    Triple("todo", "Todo Task", Icons.Default.CheckCircle),
                                    Triple("bullet", "Bullet List", Icons.AutoMirrored.Filled.List),
                                    Triple("toggle", "Toggle List", Icons.Default.UnfoldMore),
                                    Triple("table", "Data Table", Icons.Default.GridOn),
                                    Triple("divider", "Divider Line", Icons.Default.HorizontalRule),
                                    Triple("image", "Image Block", Icons.Default.Image),
                                    Triple("video", "Video Player", Icons.Default.VideoLibrary),
                                    Triple("contact", "Contact Card", Icons.Default.ContactPage),
                                    Triple("email", "Email Draft", Icons.Default.Email),
                                    Triple("quote", "Quote Text", Icons.Default.FormatQuote),
                                    Triple("code", "Code Box", Icons.Default.Code)
                                )
                                blockTypes.forEach { (type, label, icon) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            onContentChange(block.content.removeSuffix("/"))
                                            onChangeBlockType(type)
                                            showSlashMenu = false
                                        },
                                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    )
                                }
                            }
                        }
                        
                        // Small trigger helper indicating slash commands when focused
                        if (isFocused && block.content.endsWith("/")) {
                            Text(
                                text = "💡 Tip: Select block type from popup menu or scroll bottom toolbar!",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6C5CE7),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// 1. DATA TABLE ELEMENT EDITOR
@Composable
fun TableBlockEditor(
    content: String,
    additionalData: String,
    onContentChanged: (String) -> Unit,
    onDataChanged: (String) -> Unit
) {
    // Parse dimensions, default 2x2
    val dimensions = additionalData.split("x")
    val rowsCount = dimensions.getOrNull(0)?.toIntOrNull() ?: 2
    val colsCount = dimensions.getOrNull(1)?.toIntOrNull() ?: 2

    // Parse data cells
    val lines = content.split("\n")
    val cellGrid = remember(content, rowsCount, colsCount) {
        val grid = MutableList(rowsCount) { MutableList(colsCount) { "" } }
        lines.forEachIndexed { r, line ->
            if (r < rowsCount) {
                val cells = line.split(",")
                cells.forEachIndexed { c, cell ->
                    if (c < colsCount) {
                        grid[r][c] = cell
                    }
                }
            }
        }
        grid
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📊 Interactive Style Table",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF6C5CE7)
                )

                // Row/Col adjusters
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = {
                            val newCols = (colsCount + 1).coerceAtMost(5)
                            onDataChanged("${rowsCount}x${newCols}")
                        },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.AddBox, contentDescription = "Add Col", modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = {
                            val newRows = (rowsCount + 1).coerceAtMost(10)
                            onDataChanged("${newRows}x${colsCount}")
                        },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Row", modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Render table grid
            for (r in 0 until rowsCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (c in 0 until colsCount) {
                        val value = cellGrid.getOrNull(r)?.getOrNull(c) ?: ""
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    if (r == 0) Color(0xFF6C5CE7).copy(alpha = 0.08f) else Color.Transparent,
                                    RoundedCornerShape(4.dp)
                                )
                                .border(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                .padding(6.dp)
                        ) {
                            BasicTextField(
                                value = value,
                                onValueChange = { cellVal ->
                                    cellGrid[r][c] = cellVal.replace("\n", " ").replace(",", " ")
                                    // Serialize grid back to content
                                    val serialized = cellGrid.joinToString("\n") { cols ->
                                        cols.joinToString(",")
                                    }
                                    onContentChanged(serialized)
                                },
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (r == 0) FontWeight.Bold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

// 2. IMAGE BLOCK ELEMENT EDITOR
@Composable
fun ImageBlockEditor(
    url: String,
    caption: String,
    onUrlChanged: (String) -> Unit,
    onCaptionChanged: (String) -> Unit
) {
    val sampleImage = "https://images.unsplash.com/photo-1517842645767-c639042777db?w=500"
    val actualUrl = url.ifBlank { sampleImage }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column {
            AsyncImage(
                model = actualUrl,
                contentDescription = caption,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentScale = ContentScale.Crop
            )

            Column(modifier = Modifier.padding(8.dp)) {
                // Enter custom Image URL link or Upload from Storage
                val fileLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent(),
                    onResult = { uri ->
                        if (uri != null) {
                            onUrlChanged(uri.toString())
                        }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = url,
                        onValueChange = onUrlChanged,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, color = Color(0xFF6C5CE7)),
                        modifier = Modifier
                            .weight(1f)
                            .background(Color.Black.copy(alpha = 0.05f), RoundedCornerShape(4.dp))
                            .padding(6.dp),
                        decorationBox = { inner ->
                            if (url.isEmpty()) {
                                Text("Paste Image/GIF URL or upload from storage...", style = TextStyle(color = Color.Gray, fontSize = 12.sp))
                            }
                            inner()
                        }
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = { fileLauncher.launch("image/*") },
                        modifier = Modifier.size(32.dp).testTag("image_block_upload_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = "Upload Image File",
                            tint = Color(0xFF6C5CE7),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                BasicTextField(
                    value = caption,
                    onValueChange = onCaptionChanged,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (caption.isEmpty()) {
                            Text("Write image caption...", style = TextStyle(color = Color.Gray, fontSize = 12.sp))
                        }
                        inner()
                    }
                )
            }
        }
    }
}

// 3. VIDEO BLOCK ELEMENT EDITOR WITH BUILD-IN MP4 COMPONENT EMULATION
@Composable
fun VideoBlockEditor(
    url: String,
    caption: String,
    onUrlChanged: (String) -> Unit,
    onCaptionChanged: (String) -> Unit
) {
    var isPlaying by remember { mutableStateOf(false) }
    var playbackProgress by remember { mutableStateOf(0.35f) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Black)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(Color(0xFF1E1E1E)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.PauseCircleFilled else Icons.Default.PlayCircleFilled,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(48.dp)
                            .clickable { isPlaying = !isPlaying }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isPlaying) "Streaming MP4 Video Assets..." else "Built-in Video Player System",
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                // Video controller bar bottom
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("1:04", color = Color.White, fontSize = 10.sp)
                    Slider(
                        value = playbackProgress,
                        onValueChange = { playbackProgress = it },
                        modifier = Modifier
                            .weight(1f)
                            .height(16.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF6C5CE7),
                            activeTrackColor = Color(0xFF6C5CE7)
                        )
                    )
                    Text("3:12", color = Color.White, fontSize = 10.sp)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(8.dp)
            ) {
                BasicTextField(
                    value = url,
                    onValueChange = onUrlChanged,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, color = Color(0xFF6C5CE7)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.05f), RoundedCornerShape(4.dp))
                        .padding(6.dp),
                    decorationBox = { inner ->
                        if (url.isEmpty()) {
                            Text("Paste MP4 Video File URL Link...", style = TextStyle(color = Color.Gray, fontSize = 12.sp))
                        }
                        inner()
                    }
                )

                Spacer(modifier = Modifier.height(4.dp))

                BasicTextField(
                    value = caption,
                    onValueChange = onCaptionChanged,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (caption.isEmpty()) {
                            Text("Video description caption...", style = TextStyle(color = Color.Gray, fontSize = 12.sp))
                        }
                        inner()
                    }
                )
            }
        }
    }
}

// 4. CONTACTS INTEGRATION CARD BLOCK (Names, Phone Numbers, Emails)
@Composable
fun ContactBlockEditor(
    content: String,
    additionalData: String,
    onContentChanged: (String) -> Unit,
    onDataChanged: (String) -> Unit
) {
    val context = LocalContext.current

    // Parse contact fields
    val details = additionalData.split("\n")
    val phone = details.getOrNull(0) ?: ""
    val email = details.getOrNull(1) ?: ""
    val address = details.getOrNull(2) ?: ""

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, Color(0xFF6C5CE7).copy(alpha = 0.15f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Circular contact initials avatar
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(0xFF6C5CE7), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val initial = content.take(1).uppercase()
                    Text(text = initial.ifBlank { "C" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }

                // Name TextField
                Column(modifier = Modifier.weight(1f)) {
                    BasicTextField(
                        value = content,
                        onValueChange = onContentChanged,
                        textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (content.isEmpty()) {
                                Text("Contact Full Name", style = TextStyle(color = Color.Gray, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                            }
                            inner()
                        }
                    )
                    Text("Workspace Contact Card", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6C5CE7))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Subfields inputs
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Phone
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.Gray)
                    Spacer(modifier = Modifier.width(8.dp))
                    BasicTextField(
                        value = phone,
                        onValueChange = { onDataChanged("$it\n$email\n$address") },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (phone.isEmpty()) {
                                Text("Phone number", style = TextStyle(color = Color.Gray, fontSize = 14.sp))
                            }
                            inner()
                        }
                    )
                    if (phone.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                context.startActivity(intent)
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = "Dial", tint = Color(0xFF00B894), modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Email
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.Gray)
                    Spacer(modifier = Modifier.width(8.dp))
                    BasicTextField(
                        value = email,
                        onValueChange = { onDataChanged("$phone\n$it\n$address") },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (email.isEmpty()) {
                                Text("Email address", style = TextStyle(color = Color.Gray, fontSize = 14.sp))
                            }
                            inner()
                        }
                    )
                    if (email.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email"))
                                context.startActivity(intent)
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Email, contentDescription = "Mail", tint = Color(0xFF0984E3), modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Address
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.Gray)
                    Spacer(modifier = Modifier.width(8.dp))
                    BasicTextField(
                        value = address,
                        onValueChange = { onDataChanged("$phone\n$email\n$it") },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (address.isEmpty()) {
                                Text("Physical address", style = TextStyle(color = Color.Gray, fontSize = 14.sp))
                            }
                            inner()
                        }
                    )
                }
            }
        }
    }
}

// 5. EMAIL INTEGRATION BLOCK (Draft & pre-load Android composers)
@Composable
fun EmailDraftBlockEditor(
    content: String,
    additionalData: String,
    onContentChanged: (String) -> Unit,
    onDataChanged: (String) -> Unit
) {
    val context = LocalContext.current

    // Parse email parameters
    val details = additionalData.split("\n")
    val recipient = details.getOrNull(0) ?: ""
    val body = details.drop(1).joinToString("\n")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, Color(0xFF0984E3).copy(alpha = 0.15f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Email, contentDescription = null, tint = Color(0xFF0984E3))
                Text(
                    text = "Email Communications integration",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0984E3)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // To field
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("To:", style = MaterialTheme.typography.bodySmall, color = Color.Gray, modifier = Modifier.width(32.dp))
                BasicTextField(
                    value = recipient,
                    onValueChange = { onDataChanged("$it\n$body") },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (recipient.isEmpty()) {
                            Text("recipient@company.com", style = TextStyle(color = Color.Gray, fontSize = 14.sp))
                        }
                        inner()
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Subject field (stored in Block content field)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sub:", style = MaterialTheme.typography.bodySmall, color = Color.Gray, modifier = Modifier.width(32.dp))
                BasicTextField(
                    value = content,
                    onValueChange = onContentChanged,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (content.isEmpty()) {
                            Text("Draft Email Subject", style = TextStyle(color = Color.Gray, fontSize = 14.sp))
                        }
                        inner()
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(8.dp))

            // Body field
            BasicTextField(
                value = body,
                onValueChange = { onDataChanged("$recipient\n$it") },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp),
                decorationBox = { inner ->
                    if (body.isEmpty()) {
                        Text("Write your draft message email content here...", style = TextStyle(color = Color.Gray, fontSize = 14.sp))
                    }
                    inner()
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:")
                        putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient))
                        putExtra(Intent.EXTRA_SUBJECT, content)
                        putExtra(Intent.EXTRA_TEXT, body)
                    }
                    try {
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        // Suppress error
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0984E3)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Android Mail App")
            }
        }
    }
}

@Composable
fun CustomTemplateCard(
    noteWithBlocks: NoteWithBlocks,
    onApply: () -> Unit,
    onDelete: () -> Unit
) {
    val note = noteWithBlocks.note
    val mode = note.customClasses.ifBlank { "mdx" }
    val modeLabel = when (mode) {
        "mdx" -> "MDX / Markdown"
        "html" -> "HTML + Tailwind"
        "streamlit" -> "Streamlit Python"
        else -> "Custom CSS"
    }
    val modeColor = when (mode) {
        "streamlit" -> Color(0xFFFF4B4B)
        "html" -> Color(0xFF3B82F6)
        "mdx" -> Color(0xFF6C5CE7)
        else -> Color(0xFF00B894)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, modeColor.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(modeColor.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = note.emoji.ifBlank { "📝" }, fontSize = 22.sp)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = note.title.ifBlank { "Unnamed Custom Template" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(modeColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = modeLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = modeColor
                            )
                        }
                        Text(
                            text = "User Saved Template",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Template",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Template Code Snippet:",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = modeColor
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .background(Color.Black.copy(alpha = 0.05f), RoundedCornerShape(6.dp))
                    .padding(8.dp)
            ) {
                Text(
                    text = note.customCss.ifBlank { "/* No code content defined */" },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onApply,
                colors = ButtonDefaults.buttonColors(containerColor = modeColor),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(Icons.Default.Dashboard, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Use Template Layout")
            }
        }
    }
}
