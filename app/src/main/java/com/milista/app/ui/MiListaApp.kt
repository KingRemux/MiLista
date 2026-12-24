package com.milista.app.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.milista.app.ui.components.CustomBackgroundLayer
import com.milista.app.ui.screens.HistoryScreen
import com.milista.app.ui.screens.HomeScreen
import com.milista.app.ui.screens.NoteDetailScreen
import com.milista.app.ui.screens.NotesFolderScreen
import com.milista.app.ui.screens.SettingsScreen
import com.milista.app.ui.viewmodel.MiListaViewModel
import kotlinx.coroutines.flow.collectLatest

private object Routes {
    const val HOME = "home"
    const val NOTES = "notes"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val NOTE_DETAIL = "note_detail/{noteId}"

    fun noteDetail(noteId: Long) = "note_detail/$noteId"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavTab(Routes.HOME, "Inicio", Icons.Rounded.Home),
    BottomNavTab(Routes.NOTES, "Notas", Icons.Rounded.FolderOpen),
    BottomNavTab(Routes.HISTORY, "Historial", Icons.Rounded.BarChart),
    BottomNavTab(Routes.SETTINGS, "Diseño", Icons.Rounded.Tune)
)

/**
 * Contenedor principal con fondo personalizable, navegación fluida con Motion Graphics
 * y barra inferior flotante minimalista.
 */
@Composable
fun MiListaApp(viewModel: MiListaViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsState()
    val activeItems by viewModel.activeItems.collectAsState()
    val activeTotal by viewModel.activeTotal.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val customFonts by viewModel.customFonts.collectAsState()
    val selectedPeriod by viewModel.selectedPeriod.collectAsState()
    val historyBars by viewModel.historyBars.collectAsState()
    val miniDailyBars by viewModel.miniDailyBars.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    val navigateToTab: (String) -> Unit = { route ->
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(Routes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Fondo personalizado global (imagen PNG/JPG, GIF animado o video en bucle)
        CustomBackgroundLayer(settings = settings)

        // Contenido de navegación con transiciones suaves
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                enterTransition = {
                    fadeIn(animationSpec = tween(240)) + slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(260)
                    ) { it / 14 }
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(180)) + slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(220)
                    ) { it / 18 }
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(220)) + slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(250)
                    ) { it / 14 }
                },
                popExitTransition = {
                    fadeOut(animationSpec = tween(180)) + slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(220)
                    ) { it / 18 }
                }
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        settings = settings,
                        items = activeItems,
                        total = activeTotal,
                        miniDailyBars = miniDailyBars,
                        noteCount = notes.size,
                        onAddItem = viewModel::addActiveItem,
                        onUpdateItem = viewModel::updateActiveItem,
                        onDeleteItem = viewModel::deleteActiveItem,
                        onClearList = viewModel::clearActiveList,
                        onSaveAsNote = { title, clearAfter ->
                            viewModel.saveActiveListAsNote(title, clearAfter)
                        },
                        onUpdateAppTitle = viewModel::updateAppTitle,
                        onOpenFolder = { navigateToTab(Routes.NOTES) },
                        onOpenHistory = { navigateToTab(Routes.HISTORY) },
                        onOpenSettings = { navigateToTab(Routes.SETTINGS) },
                        createTempCameraFile = viewModel::createTempCameraFile,
                        onMessage = { msg -> viewModel.showToast(msg) }
                    )
                }

                composable(Routes.NOTES) {
                    NotesFolderScreen(
                        notes = notes,
                        onOpenNote = { noteId ->
                            navController.navigate(Routes.noteDetail(noteId))
                        },
                        onDeleteNote = { noteId -> viewModel.deleteNote(noteId) }
                    )
                }

                composable(
                    route = Routes.NOTE_DETAIL,
                    arguments = listOf(navArgument("noteId") { type = NavType.LongType })
                ) { entry ->
                    val noteId = entry.arguments?.getLong("noteId") ?: return@composable
                    NoteDetailScreen(
                        noteId = noteId,
                        loadNote = viewModel::loadNote,
                        saveImageForNote = viewModel::saveNoteItemImage,
                        onSaveChanges = { id, newTitle, createdAt, updatedItems ->
                            viewModel.saveNoteChanges(id, newTitle, createdAt, updatedItems)
                        },
                        onDeleteNote = { id ->
                            viewModel.deleteNote(id) {
                                navController.popBackStack()
                            }
                        },
                        onBack = { navController.popBackStack() },
                        createTempCameraFile = viewModel::createTempCameraFile,
                        onMessage = { msg -> viewModel.showToast(msg) }
                    )
                }

                composable(Routes.HISTORY) {
                    HistoryScreen(
                        selectedPeriod = selectedPeriod,
                        bars = historyBars,
                        activeListTotal = activeTotal,
                        totalNotesCount = notes.size,
                        onSelectPeriod = viewModel::selectHistoryPeriod
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        settings = settings,
                        customFonts = customFonts,
                        onUpdateAppTitle = viewModel::updateAppTitle,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetAccentColor = viewModel::setAccentColor,
                        onSetTextScale = viewModel::setTextScale,
                        onSelectFont = viewModel::selectFont,
                        onImportFont = viewModel::importCustomFont,
                        onDeleteFont = viewModel::deleteCustomFont,
                        onPickBackground = viewModel::setCustomBackground,
                        onClearBackground = viewModel::clearBackground,
                        onSetBackgroundOpacity = viewModel::setBackgroundOpacity,
                        onSetBackgroundBlur = viewModel::setBackgroundBlur,
                        onSetVideoMuted = viewModel::setBackgroundVideoMuted,
                        onToggleHomeSection = viewModel::toggleHomeSectionVisibility,
                        onMoveSectionUp = viewModel::moveHomeSectionUp,
                        onMoveSectionDown = viewModel::moveHomeSectionDown,
                        onResetHomeLayout = viewModel::resetHomeLayout
                    )
                }
            }
        }

        // Snackbar flotante sobre la barra inferior
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (showBottomBar) 92.dp else 20.dp, start = 18.dp, end = 18.dp)
        )

        // Barra de navegación flotante minimalista con entrada/salida suave
        AnimatedVisibility(
            visible = showBottomBar,
            enter = fadeIn(tween(220)) + slideInVertically { it },
            exit = fadeOut(tween(180)) + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            FloatingBottomBar(
                currentRoute = currentRoute,
                onSelect = navigateToTab
            )
        }
    }
}

/**
 * Helper para mostrar mensajes rápidos desde callbacks síncronos (por ejemplo permisos).
 */
private fun MiListaViewModel.showToast(message: String) {
    android.widget.Toast.makeText(getApplication(), message, android.widget.Toast.LENGTH_SHORT).show()
}

@Composable
private fun FloatingBottomBar(
    currentRoute: String,
    onSelect: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = Color.Black.copy(alpha = 0.12f),
                spotColor = Color.Black.copy(alpha = 0.14f)
            ),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            bottomTabs.forEach { tab ->
                val selected = currentRoute == tab.route
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.12f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "tabIconScale"
                )
                val pillColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else Color.Transparent,
                    animationSpec = tween(220),
                    label = "tabPill"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(200),
                    label = "tabColor"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(pillColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(tab.route) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = contentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
