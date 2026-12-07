package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dataset
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.AnalysisMethodId
import com.example.ui.ResearchViewModel
import com.example.ui.i18n.StringsCatalog
import com.example.ui.screens.AccuracyScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AnalysisDetailScreen
import com.example.ui.screens.AnalysisScreen
import com.example.ui.screens.DataScreen
import com.example.ui.screens.DocumentationScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SimulationAndChartsScreen
import com.example.ui.theme.ResearchFlashTheme

object Routes {
    const val HOME = "home"
    const val DATA = "data"
    const val ANALYSIS = "analysis"
    const val ACCURACY = "accuracy"
    const val SETTINGS = "settings"
    const val METHOD_DETAIL = "method_detail/{methodId}"
    const val SIMULATION = "simulation"
    const val CHARTS = "charts"
    const val AI_ASSISTANT = "ai_assistant"
    const val DOCUMENTATION = "documentation"

    fun methodDetail(id: AnalysisMethodId): String = "method_detail/${id.id}"
}

private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: ResearchViewModel = viewModel()
            ResearchFlashAppRoot(viewModel = viewModel)
        }
    }
}

@Composable
fun ResearchFlashAppRoot(viewModel: ResearchViewModel) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val spins by viewModel.spins.collectAsStateWithLifecycle()
    val accuracyTests by viewModel.accuracyTests.collectAsStateWithLifecycle()
    val analysisConfig by viewModel.analysisConfig.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiLoading.collectAsStateWithLifecycle()

    val strings = remember(settings.language) { StringsCatalog.forLanguage(settings.language) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val tabs = remember(strings) {
        listOf(
            TopTab(Routes.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home),
            TopTab(Routes.DATA, strings.navData, Icons.Filled.Dataset, Icons.Outlined.Dataset),
            TopTab(Routes.ANALYSIS, strings.navAnalysis, Icons.Filled.Analytics, Icons.Outlined.Analytics),
            TopTab(Routes.ACCURACY, strings.navAccuracy, Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
            TopTab(Routes.SETTINGS, strings.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings)
        )
    }

    val topLevelRoutes = remember { setOf(Routes.HOME, Routes.DATA, Routes.ANALYSIS, Routes.ACCURACY, Routes.SETTINGS) }
    val showNavigation = currentRoute in topLevelRoutes

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    ResearchFlashTheme(themeMode = settings.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 720.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showNavigation && !useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showNavigation && useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("nav_rail_${tab.route}")
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                snapshot = snapshot,
                                strings = strings,
                                aiEnabled = settings.aiEnabled && settings.aiConsentGranted,
                                onQuickAddSpin = { viewModel.addSingleSpin(it) },
                                onOpenMethodDetail = { navController.navigate(Routes.methodDetail(it)) },
                                onNavigateToTab = { navigateToTab(it) },
                                onOpenSimulationLab = { navController.navigate(Routes.SIMULATION) },
                                onOpenChartsReports = { navController.navigate(Routes.CHARTS) },
                                onOpenAiAssistant = { navController.navigate(Routes.AI_ASSISTANT) },
                                onOpenDocumentation = { navController.navigate(Routes.DOCUMENTATION) },
                                onLogCandidateTest = { candidates ->
                                    viewModel.recordPreSpinTest("composite_9", candidates)
                                    navigateToTab(Routes.ACCURACY)
                                }
                            )
                        }

                        composable(Routes.DATA) {
                            DataScreen(
                                spins = spins,
                                strings = strings,
                                onAddSingle = { viewModel.addSingleSpin(it) },
                                onAddBulk = { viewModel.addBulkSpins(it) },
                                onEditSpin = { entity, newVal -> viewModel.editSpin(entity, newVal) },
                                onDeleteSpin = { viewModel.deleteSpin(it) },
                                onUndoLast = { viewModel.undoLastSpin() },
                                onClearAll = { viewModel.clearAllSpins() },
                                onImportCsv = { viewModel.importCsvText(it) },
                                onBuildCsv = { viewModel.buildSpinsCsv() },
                                onBuildBackupJson = { viewModel.buildFullBackupJson() },
                                onRestoreBackupJson = { viewModel.restoreFullBackupJson(it) },
                                onWritePdf = { viewModel.writePdfReport(it) },
                                onNotify = { viewModel.notifyMessage(it) }
                            )
                        }

                        composable(Routes.ANALYSIS) {
                            AnalysisScreen(
                                snapshot = snapshot,
                                strings = strings,
                                onOpenMethodDetail = { navController.navigate(Routes.methodDetail(it)) },
                                onOpenChartsReports = { navController.navigate(Routes.CHARTS) },
                                onOpenSimulationLab = { navController.navigate(Routes.SIMULATION) }
                            )
                        }

                        composable(
                            route = Routes.METHOD_DETAIL,
                            arguments = listOf(navArgument("methodId") { type = NavType.StringType })
                        ) { entry ->
                            val rawId = entry.arguments?.getString("methodId") ?: AnalysisMethodId.FREQUENCY.id
                            val methodId = AnalysisMethodId.fromId(rawId)
                            val detail = snapshot.methodDetails[methodId]
                            if (detail != null) {
                                AnalysisDetailScreen(
                                    detail = detail,
                                    onBack = { navController.popBackStack() },
                                    onExportMethodCsv = { viewModel.buildMethodCsv(methodId) },
                                    onLogMethodTest = { mId, nums ->
                                        viewModel.recordPreSpinTest(mId, nums)
                                        navigateToTab(Routes.ACCURACY)
                                    },
                                    onNotify = { viewModel.notifyMessage(it) }
                                )
                            }
                        }

                        composable(Routes.ACCURACY) {
                            AccuracyScreen(
                                snapshot = snapshot,
                                tests = accuracyTests,
                                strings = strings,
                                onRecordPreSpinTest = { mId, nums -> viewModel.recordPreSpinTest(mId, nums) },
                                onResolveTest = { id, outcome, append -> viewModel.resolveAccuracyTest(id, outcome, append) },
                                onDeleteTest = { viewModel.deleteAccuracyTest(it) }
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                analysisConfig = analysisConfig,
                                strings = strings,
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSetLanguage = { viewModel.setLanguage(it) },
                                onUpdateAnalysisConfig = { viewModel.updateAnalysisConfig(it) },
                                onUpdateAiConfig = { en, con, ep, mod, key ->
                                    viewModel.updateAiConfig(en, con, ep, mod, key)
                                },
                                onOpenAiAssistant = { navController.navigate(Routes.AI_ASSISTANT) },
                                onOpenDocumentation = { navController.navigate(Routes.DOCUMENTATION) }
                            )
                        }

                        composable(Routes.SIMULATION) {
                            SimulationAndChartsScreen(
                                snapshot = snapshot,
                                strings = strings,
                                initialTab = 0,
                                onBack = { navController.popBackStack() },
                                onRunSimulation = { viewModel.runSimulation(it) },
                                onResetSimulation = { viewModel.resetSimulation() },
                                onBuildSimulationCsv = { viewModel.buildSimulationCsv() },
                                onWritePdf = { viewModel.writePdfReport(it) },
                                onNotify = { viewModel.notifyMessage(it) }
                            )
                        }

                        composable(Routes.CHARTS) {
                            SimulationAndChartsScreen(
                                snapshot = snapshot,
                                strings = strings,
                                initialTab = 1,
                                onBack = { navController.popBackStack() },
                                onRunSimulation = { viewModel.runSimulation(it) },
                                onResetSimulation = { viewModel.resetSimulation() },
                                onBuildSimulationCsv = { viewModel.buildSimulationCsv() },
                                onWritePdf = { viewModel.writePdfReport(it) },
                                onNotify = { viewModel.notifyMessage(it) }
                            )
                        }

                        composable(Routes.AI_ASSISTANT) {
                            AiAssistantScreen(
                                messages = aiMessages,
                                isLoading = aiLoading,
                                settings = settings,
                                strings = strings,
                                onBack = { navController.popBackStack() },
                                onAsk = { q, remote -> viewModel.askAiAssistant(q, remote) },
                                onClear = { viewModel.clearAiChat() }
                            )
                        }

                        composable(Routes.DOCUMENTATION) {
                            DocumentationScreen(onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
