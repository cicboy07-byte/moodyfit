package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.FitnessGoal
import com.example.data.model.MealPlan
import com.example.data.model.PeriodLog
import com.example.data.model.SharedPostType
import com.example.data.repository.WellnessRepository
import com.example.data.repository.attemptAutoSignIn
import com.example.data.repository.signOutUser
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CycleScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FitnessScreen
import com.example.ui.screens.GoalEditorSheet
import com.example.ui.screens.MealEditorSheet
import com.example.ui.screens.MealsScreen
import com.example.ui.screens.PeriodLogEditorSheet
import com.example.ui.screens.ShareMilestoneSheet
import com.example.ui.screens.SocialScreen
import com.example.ui.screens.TargetsSettingsSheet
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LuminaTheme
import com.example.ui.viewmodel.WellnessViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            var isDarkTheme by remember { mutableStateOf(systemDark) }

            LuminaTheme(darkTheme = isDarkTheme) {
                AppContent(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = { isDarkTheme = !isDarkTheme }
                )
            }
        }
    }
}

private data class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val LuminaTabs = listOf(
    NavTab("Home", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    NavTab("Fitness", Icons.Rounded.FitnessCenter, Icons.Outlined.FitnessCenter),
    NavTab("Meals", Icons.Rounded.Restaurant, Icons.Outlined.Restaurant),
    NavTab("Cycle", Icons.Rounded.WaterDrop, Icons.Outlined.WaterDrop),
    NavTab("Social", Icons.Rounded.People, Icons.Outlined.PeopleOutline)
)

@Composable
fun AppContent(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedLuminaDashboard(
                currentUserId = uid,
                initialDisplayName = user.displayName ?: "Lumina Member",
                initialPhotoUrl = user.photoUrl?.toString(),
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onSignOut = {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedLuminaDashboard(
    currentUserId: String,
    initialDisplayName: String,
    initialPhotoUrl: String?,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit
) {
    val viewModel: WellnessViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                WellnessViewModel(
                    repository = WellnessRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName,
                    initialPhotoUrl = initialPhotoUrl
                )
            }
        }
    )

    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val goalsState by viewModel.fitnessGoals.collectAsStateWithLifecycle()
    val mealsState by viewModel.mealPlans.collectAsStateWithLifecycle()
    val periodLogsState by viewModel.periodLogs.collectAsStateWithLifecycle()
    val cycleSummary by viewModel.cycleSummary.collectAsStateWithLifecycle()
    val publicPostsState by viewModel.publicPosts.collectAsStateWithLifecycle()
    val myPostsState by viewModel.myPosts.collectAsStateWithLifecycle()
    val cheeredPostIds by viewModel.cheeredPostIds.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Sheet states
    var showGoalSheet by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<FitnessGoal?>(null) }

    var showMealSheet by remember { mutableStateOf(false) }
    var editingMeal by remember { mutableStateOf<MealPlan?>(null) }
    var defaultMealDay by remember { mutableStateOf("Today") }

    var showPeriodSheet by remember { mutableStateOf(false) }
    var editingPeriodLog by remember { mutableStateOf<PeriodLog?>(null) }

    var showShareSheet by remember { mutableStateOf(false) }
    var sharePresetType by remember { mutableStateOf(SharedPostType.FITNESS) }
    var sharePresetTitle by remember { mutableStateOf("") }
    var sharePresetMetric by remember { mutableStateOf("") }

    var showSettingsSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LiquidGlassBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (useNavigationRail) 16.dp else 90.dp)
                    )
                }
            ) { _ ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    if (useNavigationRail) {
                        LiquidGlassNavigationRail(
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it }
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        val contentBottomPadding = PaddingValues(bottom = if (useNavigationRail) 24.dp else 116.dp)
                        when (selectedTab) {
                            0 -> DashboardScreen(
                                profile = profile,
                                goalsState = goalsState,
                                mealsState = mealsState,
                                cycleSummary = cycleSummary,
                                publicPostsState = publicPostsState,
                                cheeredPostIds = cheeredPostIds,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleTheme,
                                onOpenSettings = { showSettingsSheet = true },
                                onNavigateTab = { selectedTab = it },
                                onQuickIncrementGoal = viewModel::incrementFitnessGoal,
                                onOpenAddGoal = {
                                    editingGoal = null
                                    showGoalSheet = true
                                },
                                onOpenAddMeal = {
                                    editingMeal = null
                                    defaultMealDay = "Today"
                                    showMealSheet = true
                                },
                                onOpenAddPeriod = {
                                    editingPeriodLog = null
                                    showPeriodSheet = true
                                },
                                onOpenShareMilestone = { type, title, metric ->
                                    sharePresetType = type
                                    sharePresetTitle = title
                                    sharePresetMetric = metric
                                    showShareSheet = true
                                },
                                onToggleCheer = viewModel::toggleCheer,
                                bottomContentPadding = contentBottomPadding
                            )
                            1 -> FitnessScreen(
                                goalsState = goalsState,
                                onOpenAddGoal = {
                                    editingGoal = null
                                    showGoalSheet = true
                                },
                                onEditGoal = {
                                    editingGoal = it
                                    showGoalSheet = true
                                },
                                onIncrementGoal = viewModel::incrementFitnessGoal,
                                onDeleteGoal = viewModel::deleteFitnessGoal,
                                onShareGoal = { type, title, metric ->
                                    sharePresetType = type
                                    sharePresetTitle = title
                                    sharePresetMetric = metric
                                    showShareSheet = true
                                },
                                bottomContentPadding = contentBottomPadding
                            )
                            2 -> MealsScreen(
                                profile = profile,
                                mealsState = mealsState,
                                onOpenAddMeal = { day ->
                                    editingMeal = null
                                    defaultMealDay = day
                                    showMealSheet = true
                                },
                                onEditMeal = {
                                    editingMeal = it
                                    showMealSheet = true
                                },
                                onToggleCompleted = viewModel::toggleMealCompleted,
                                onDeleteMeal = viewModel::deleteMealPlan,
                                onShareMeal = { type, title, metric ->
                                    sharePresetType = type
                                    sharePresetTitle = title
                                    sharePresetMetric = metric
                                    showShareSheet = true
                                },
                                bottomContentPadding = contentBottomPadding
                            )
                            3 -> CycleScreen(
                                cycleSummary = cycleSummary,
                                logsState = periodLogsState,
                                onOpenAddLog = {
                                    editingPeriodLog = null
                                    showPeriodSheet = true
                                },
                                onEditLog = {
                                    editingPeriodLog = it
                                    showPeriodSheet = true
                                },
                                onDeleteLog = viewModel::deletePeriodLog,
                                bottomContentPadding = contentBottomPadding
                            )
                            else -> SocialScreen(
                                currentUserId = currentUserId,
                                publicPostsState = publicPostsState,
                                myPostsState = myPostsState,
                                cheeredPostIds = cheeredPostIds,
                                onOpenShareComposer = {
                                    sharePresetType = SharedPostType.FITNESS
                                    sharePresetTitle = ""
                                    sharePresetMetric = ""
                                    showShareSheet = true
                                },
                                onToggleCheer = viewModel::toggleCheer,
                                onDeletePost = viewModel::deleteSharedPost,
                                bottomContentPadding = contentBottomPadding
                            )
                        }
                    }
                }
            }

            if (!useNavigationRail) {
                LiquidGlassBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }

    if (showGoalSheet) {
        GoalEditorSheet(
            editingGoal = editingGoal,
            onDismiss = { showGoalSheet = false },
            onSave = { title, cat, target, current, unit ->
                viewModel.saveFitnessGoal(editingGoal?.id, title, cat, target, current, unit)
                showGoalSheet = false
            }
        )
    }

    if (showMealSheet) {
        MealEditorSheet(
            editingMeal = editingMeal,
            defaultDayLabel = defaultMealDay,
            onDismiss = { showMealSheet = false },
            onSave = { title, slot, day, cal, prot, carbs, fats, notes ->
                viewModel.saveMealPlan(
                    editingId = editingMeal?.id,
                    title = title,
                    mealSlot = slot,
                    dayLabel = day,
                    calories = cal,
                    proteinGrams = prot,
                    carbsGrams = carbs,
                    fatsGrams = fats,
                    notes = notes,
                    completed = editingMeal?.completed ?: false
                )
                showMealSheet = false
            }
        )
    }

    if (showPeriodSheet) {
        PeriodLogEditorSheet(
            editingLog = editingPeriodLog,
            onDismiss = { showPeriodSheet = false },
            onSave = { start, end, flow, mood, symptoms, notes ->
                viewModel.savePeriodLog(editingPeriodLog?.id, start, end, flow, mood, symptoms, notes)
                showPeriodSheet = false
            }
        )
    }

    if (showShareSheet) {
        ShareMilestoneSheet(
            initialType = sharePresetType,
            initialTitle = sharePresetTitle,
            initialMetric = sharePresetMetric,
            onDismiss = { showShareSheet = false },
            onShare = { type, title, metric, caption, visibility ->
                viewModel.shareMilestone(type, title, metric, caption, visibility)
                showShareSheet = false
            }
        )
    }

    if (showSettingsSheet) {
        TargetsSettingsSheet(
            profile = profile,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            onDismiss = { showSettingsSheet = false },
            onSaveTargets = { name, cal, prot, cyc, per ->
                viewModel.updateUserTargets(name, cal, prot, cyc, per)
                showSettingsSheet = false
            },
            onSignOut = {
                showSettingsSheet = false
                onSignOut()
            }
        )
    }
}

@Composable
private fun LiquidGlassBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val fillBrush = Brush.verticalGradient(listOf(glass.fillTop, glass.fillBottom))
    val borderBrush = Brush.linearGradient(listOf(glass.borderTop, glass.borderBottom))

    Row(
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(fillBrush, RoundedCornerShape(32.dp))
            .border(1.2.dp, borderBrush, RoundedCornerShape(32.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LuminaTabs.forEachIndexed { index, tab ->
            val selected = index == selectedTab
            val tint = when (index) {
                3 -> glass.accentRose
                2 -> glass.accentMint
                4 -> glass.accentViolet
                else -> glass.accentAqua
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .then(
                        if (selected) Modifier.background(tint.copy(alpha = if (glass.isDark) 0.25f else 0.16f), CircleShape)
                        else Modifier
                    )
                    .clickable { onSelectTab(index) }
                    .padding(vertical = 6.dp)
                    .testTag("nav_tab_${tab.label.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                    tint = if (selected) tint else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) tint else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LiquidGlassNavigationRail(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val glass = LocalGlassTokens.current
    NavigationRail(
        containerColor = glass.fillBottom,
        modifier = Modifier
            .fillMaxHeight()
            .padding(vertical = 12.dp, horizontal = 8.dp)
            .clip(RoundedCornerShape(28.dp))
            .border(1.dp, glass.borderTop, RoundedCornerShape(28.dp))
    ) {
        Spacer(modifier = Modifier.weight(1f))
        LuminaTabs.forEachIndexed { index, tab ->
            val selected = index == selectedTab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(index) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label
                    )
                },
                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) }
            )
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}
