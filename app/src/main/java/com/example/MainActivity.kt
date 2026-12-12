package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOutWithCleanup
import com.example.data.BirthdayRepository
import com.example.data.BirthdayUiModel
import com.example.data.MiladiDatabase
import com.example.ui.MiladiViewModel
import com.example.ui.components.GlassNavDestination
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassFloatingDock
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.BirthdayDetailSheet
import com.example.ui.screens.BirthdayEditorSheet
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.UpcomingScreen
import com.example.ui.theme.GlassThemeMode
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.MiladiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

private const val ROUTE_UPCOMING = "upcoming"
private const val ROUTE_CALENDAR = "calendar"
private const val ROUTE_BACKUP = "backup"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        MiladiTheme(glassMode = GlassThemeMode.MIDNIGHT) {
            AuthScreen(onAuthSuccess = { /* AuthStateListener drives navigation */ })
        }
    } else {
        key(user.uid) {
            MiladiAuthenticatedApp(user = user)
        }
    }
}

@Composable
private fun MiladiAuthenticatedApp(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val deviceLabel = remember {
        val brand = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val combined = listOf(brand, model).filter { it.isNotBlank() }.distinct().joinToString(" ")
        combined.ifBlank { "Android" }.take(100)
    }

    val viewModel: MiladiViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                val dao = MiladiDatabase.getInstance(app).birthdayDao()
                MiladiViewModel(
                    repository = BirthdayRepository(dao = dao, db = firestore),
                    currentUserId = user.uid,
                    deviceName = deviceLabel
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val glassThemeMode by viewModel.glassThemeState.collectAsStateWithLifecycle()

    var selectedRoute by remember { mutableStateOf(ROUTE_UPCOMING) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingBirthday by remember { mutableStateOf<BirthdayUiModel?>(null) }
    var editorInitialMonth by remember { mutableStateOf<Int?>(null) }
    var inspectingBirthdayId by remember { mutableStateOf<String?>(null) }

    val inspectingBirthday = remember(uiState.allBirthdays, inspectingBirthdayId) {
        uiState.allBirthdays.firstOrNull { it.id == inspectingBirthdayId }
    }

    // Handle back press on secondary destinations
    BackHandler(enabled = selectedRoute != ROUTE_UPCOMING) {
        selectedRoute = ROUTE_UPCOMING
    }

    // Auto-dismiss transient glass toast banner
    LaunchedEffect(uiState.feedbackMessage?.id) {
        if (uiState.feedbackMessage != null) {
            delay(3600L)
            viewModel.clearFeedback()
        }
    }

    val shareBirthdayWish: (BirthdayUiModel) -> Unit = { birthday ->
        val message = context.getString(R.string.detail_share_template, birthday.name)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.detail_share_wish)))
    }

    val runCloudBackup: () -> Unit = {
        viewModel.triggerCloudBackup(
            successTemplate = { count -> context.getString(R.string.backup_success_toast, count) },
            errorTemplate = { err -> context.getString(R.string.backup_error_toast, err) }
        )
    }

    val runCloudRestore: () -> Unit = {
        viewModel.triggerCloudRestore(
            successTemplate = { count -> context.getString(R.string.backup_restore_success_toast, count) },
            emptyMessage = context.getString(R.string.backup_restore_empty_toast),
            errorTemplate = { err -> context.getString(R.string.backup_error_toast, err) }
        )
    }

    val destinations = listOf(
        GlassNavDestination(
            route = ROUTE_UPCOMING,
            label = stringResource(R.string.nav_upcoming),
            selectedIcon = Icons.Rounded.Cake,
            unselectedIcon = Icons.Outlined.Cake,
            testTag = "nav_upcoming"
        ),
        GlassNavDestination(
            route = ROUTE_CALENDAR,
            label = stringResource(R.string.nav_calendar),
            selectedIcon = Icons.Rounded.CalendarMonth,
            unselectedIcon = Icons.Outlined.CalendarMonth,
            testTag = "nav_calendar"
        ),
        GlassNavDestination(
            route = ROUTE_BACKUP,
            label = stringResource(R.string.nav_backup),
            selectedIcon = Icons.Rounded.CloudUpload,
            unselectedIcon = Icons.Outlined.CloudUpload,
            testTag = "nav_backup",
            showBadgeDot = uiState.hasPendingLocalChanges
        )
    )

    MiladiTheme(glassMode = glassThemeMode) {
        val palette = LocalLiquidGlassPalette.current

        LiquidGlassBackdrop {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isExpanded = maxWidth >= 840.dp
                val bottomPad = if (isExpanded) PaddingValues(bottom = 24.dp) else PaddingValues(bottom = 96.dp)

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isExpanded) {
                        NavigationRail(
                            containerColor = palette.dockFill,
                            contentColor = palette.textPrimary,
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            destinations.forEach { dest ->
                                val selected = dest.route == selectedRoute
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { selectedRoute = dest.route },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = Color.White,
                                        indicatorColor = palette.dockIndicator,
                                        unselectedIconColor = palette.textMuted,
                                        unselectedTextColor = palette.textMuted
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (selectedRoute) {
                            ROUTE_UPCOMING -> UpcomingScreen(
                                uiState = uiState,
                                bottomPadding = bottomPad,
                                onSearchChange = viewModel::setSearchQuery,
                                onRelationshipSelect = viewModel::setRelationshipFilter,
                                onBirthdayClick = { inspectingBirthdayId = it.id },
                                onShareWish = shareBirthdayWish,
                                onAddClick = {
                                    editingBirthday = null
                                    editorInitialMonth = null
                                    showEditorSheet = true
                                },
                                onQuickBackupClick = runCloudBackup,
                                onQuickRestoreClick = runCloudRestore
                            )

                            ROUTE_CALENDAR -> CalendarScreen(
                                uiState = uiState,
                                bottomPadding = bottomPad,
                                onMonthSelect = viewModel::setSelectedMonth,
                                onBirthdayClick = { inspectingBirthdayId = it.id },
                                onAddInMonth = { m ->
                                    editingBirthday = null
                                    editorInitialMonth = m
                                    showEditorSheet = true
                                }
                            )

                            ROUTE_BACKUP -> BackupScreen(
                                user = user,
                                uiState = uiState,
                                bottomPadding = bottomPad,
                                onBackupNow = runCloudBackup,
                                onRestoreFromCloud = runCloudRestore,
                                onSelectGlassTheme = viewModel::setGlassTheme,
                                onSignOut = {
                                    signOutWithCleanup(
                                        credentialManager = credentialManager,
                                        scope = scope
                                    )
                                }
                            )
                        }

                        // Floating Liquid Glass Add FAB (on Upcoming & Calendar screens)
                        if (selectedRoute != ROUTE_BACKUP) {
                            LiquidGlassAddFab(
                                onClick = {
                                    editingBirthday = null
                                    editorInitialMonth = if (selectedRoute == ROUTE_CALENDAR) {
                                        uiState.selectedMonth
                                    } else {
                                        null
                                    }
                                    showEditorSheet = true
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(
                                        end = 22.dp,
                                        bottom = if (isExpanded) 24.dp else 94.dp
                                    )
                            )
                        }

                        // Floating Liquid Glass Bottom Dock on Compact/Medium screens
                        if (!isExpanded) {
                            LiquidGlassFloatingDock(
                                destinations = destinations,
                                selectedRoute = selectedRoute,
                                onSelect = { selectedRoute = it },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }

                        // Floating Glass Toast Notification Banner
                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.feedbackMessage != null,
                            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            uiState.feedbackMessage?.let { msg ->
                                val tint = if (msg.isError) MaterialTheme.colorScheme.error else palette.success
                                LiquidGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 22.dp,
                                    accentTint = tint,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                    onClick = viewModel::clearFeedback
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Start
                                    ) {
                                        Icon(
                                            imageVector = if (msg.isError) {
                                                Icons.Rounded.ErrorOutline
                                            } else {
                                                Icons.Rounded.CheckCircle
                                            },
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Add / Edit Birthday Glass Sheet
        if (showEditorSheet) {
            BirthdayEditorSheet(
                editingBirthday = editingBirthday,
                initialMonth = editorInitialMonth,
                onDismiss = {
                    showEditorSheet = false
                    editingBirthday = null
                },
                onSave = { existingId, name, day, month, year, rel, colorHex, notes, reminderDays ->
                    viewModel.saveBirthday(
                        existingId = existingId,
                        name = name,
                        birthDay = day,
                        birthMonth = month,
                        birthYear = year,
                        relationship = rel,
                        colorHex = colorHex,
                        notes = notes,
                        reminderDaysBefore = reminderDays,
                        onComplete = {
                            showEditorSheet = false
                            editingBirthday = null
                        }
                    )
                }
            )
        }

        // Birthday Detail Glass Sheet
        inspectingBirthday?.let { detail ->
            BirthdayDetailSheet(
                birthday = detail,
                onDismiss = { inspectingBirthdayId = null },
                onEdit = {
                    inspectingBirthdayId = null
                    editingBirthday = detail
                    editorInitialMonth = detail.birthMonth
                    showEditorSheet = true
                },
                onDelete = {
                    val idToDelete = detail.id
                    inspectingBirthdayId = null
                    viewModel.deleteBirthday(idToDelete)
                },
                onShareWish = { shareBirthdayWish(detail) }
            )
        }
    }
}

@Composable
private fun LiquidGlassAddFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    Box(
        modifier = modifier
            .size(60.dp)
            .shadow(
                elevation = 18.dp,
                shape = CircleShape,
                ambientColor = palette.accentPrimary.copy(alpha = 0.55f),
                spotColor = palette.accentSecondary.copy(alpha = 0.55f)
            )
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        palette.accentPrimary,
                        palette.orbPrimary
                    )
                )
            )
            .border(
                BorderStroke(
                    1.4.dp,
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.90f),
                            palette.accentPrimary.copy(alpha = 0.45f)
                        )
                    )
                ),
                CircleShape
            )
            .clickable(onClick = onClick)
            .testTag("fab_add_birthday"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.home_add_birthday_cd),
            tint = Color.White,
            modifier = Modifier.size(30.dp)
        )
    }
}
