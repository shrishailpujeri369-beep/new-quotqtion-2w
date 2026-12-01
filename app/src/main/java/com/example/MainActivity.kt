package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.entity.QuotationEntity
import com.example.ui.components.PdfQuotationViewerDialog
import com.example.ui.components.SvanamStartupSplash
import com.example.ui.screens.CatalogueSetupScreen
import com.example.ui.screens.FollowUpsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NewQuotationScreen
import com.example.ui.screens.QuotationsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VehicleCatalogueScreen
import com.example.ui.theme.SvanamMotorsTheme
import com.example.ui.viewmodel.InitialSetupStage
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.QuotationBuilderViewModel
import com.example.ui.viewmodel.VehicleCatalogueViewModel
import com.example.util.IndianCurrencyFormatter
import com.example.util.ShareAndPrintHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

// Keep catalogue setup non-blocking: dealers can enter the app while sync retries in the background.
private const val BLOCK_INITIAL_CATALOGUE_SCREEN = false

private enum class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NEW_QUOTATION("new_quotation", "New Quote", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
    QUOTATIONS("quotations", "Quotations", Icons.Filled.Description, Icons.Outlined.Description),
    FOLLOW_UPS("follow_ups", "Follow-ups", Icons.Filled.NotificationsActive, Icons.Outlined.Notifications),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SvanamMotorsTheme {
                SvanamMotorsApp()
            }
        }
    }
}

@Composable
fun SvanamMotorsApp(
    mainViewModel: MainViewModel = viewModel(),
    builderViewModel: QuotationBuilderViewModel = viewModel(),
    catalogueViewModel: VehicleCatalogueViewModel = viewModel()
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    // Short non-blocking startup splash displaying SVANAM SOFTS
    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1050)
        showSplash = false
    }

    val dealerSettings by mainViewModel.dealerSettings.collectAsStateWithLifecycle()
    val totalCount by mainViewModel.totalQuotationCount.collectAsStateWithLifecycle()
    val monthCount by mainViewModel.monthQuotationCount.collectAsStateWithLifecycle()
    val pendingFollowUpCount by mainViewModel.pendingFollowUpCount.collectAsStateWithLifecycle()
    val recentQuotations by mainViewModel.recentQuotations.collectAsStateWithLifecycle()
    val allQuotations by mainViewModel.allQuotations.collectAsStateWithLifecycle()
    val pendingFollowUps by mainViewModel.pendingFollowUps.collectAsStateWithLifecycle()
    val allFollowUps by mainViewModel.allFollowUps.collectAsStateWithLifecycle()
    val activeCustomers by mainViewModel.activeCustomers.collectAsStateWithLifecycle()
    val manufacturers by builderViewModel.manufacturers.collectAsStateWithLifecycle()
    val updateLogs by mainViewModel.catalogueUpdateLogs.collectAsStateWithLifecycle()
    val catalogueStatus by mainViewModel.catalogueStatus.collectAsStateWithLifecycle()
    val syncProgress by mainViewModel.syncProgress.collectAsStateWithLifecycle()
    val setupStage by mainViewModel.setupStage.collectAsStateWithLifecycle()
    val isBackupBusy by mainViewModel.isBackupBusy.collectAsStateWithLifecycle()
    val bannerMessage by mainViewModel.bannerMessage.collectAsStateWithLifecycle()

    // Active PDF Preview State
    var previewTarget by remember { mutableStateOf<Pair<QuotationEntity, File>?>(null) }

    LaunchedEffect(bannerMessage) {
        bannerMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg.text)
            mainViewModel.clearBanner()
        }
    }

    fun navigateToTab(tab: MainTab) {
        if (tab == MainTab.NEW_QUOTATION && navController.currentDestination?.route != MainTab.NEW_QUOTATION.route) {
            builderViewModel.startFreshQuotation()
        }
        navController.navigate(tab.route) {
            popUpTo(MainTab.HOME.route) { saveState = false }
            launchSingleTop = true
        }
    }

    fun openPdfPreview(quotation: QuotationEntity) {
        scope.launch {
            val res = mainViewModel.ensurePdfExists(quotation)
            res.onSuccess { file ->
                previewTarget = quotation to file
            }.onFailure { err ->
                mainViewModel.showMessage(err.message ?: "Unable to prepare PDF.", isError = true)
            }
        }
    }

    fun shareQuotation(quotation: QuotationEntity, preferWhatsApp: Boolean) {
        scope.launch {
            val res = mainViewModel.ensurePdfExists(quotation)
            res.onSuccess { file ->
                val shareRes = ShareAndPrintHelper.sharePdf(
                    context = context,
                    pdfFile = file,
                    customerName = quotation.snapshotCustomerName,
                    quotationNumber = quotation.quotationNumber,
                    preferWhatsApp = preferWhatsApp
                )
                shareRes.onFailure { e ->
                    mainViewModel.showMessage(e.message ?: "No compatible app found to share PDF.", isError = true)
                }
            }.onFailure { err ->
                mainViewModel.showMessage(err.message ?: "Failed to prepare PDF for sharing.", isError = true)
            }
        }
    }

    fun printQuotation(quotation: QuotationEntity) {
        scope.launch {
            val res = mainViewModel.ensurePdfExists(quotation)
            res.onSuccess { file ->
                val printRes = ShareAndPrintHelper.printPdf(
                    activity = activity,
                    pdfFile = file,
                    jobName = "SVANAM_Quotation_${quotation.quotationNumber}"
                )
                printRes.onFailure { e ->
                    mainViewModel.showMessage(e.message ?: "Printing failed.", isError = true)
                }
            }.onFailure { err ->
                mainViewModel.showMessage(err.message ?: "Failed to prepare PDF for printing.", isError = true)
            }
        }
    }

    fun startEditQuotation(quotation: QuotationEntity) {
        builderViewModel.loadExistingQuotationForEdit(quotation.id)
        navController.navigate(MainTab.NEW_QUOTATION.route) {
            popUpTo(MainTab.HOME.route)
            launchSingleTop = true
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: MainTab.HOME.route

    Box(modifier = Modifier.fillMaxSize()) {
        if (BLOCK_INITIAL_CATALOGUE_SCREEN && setupStage != InitialSetupStage.READY) {
            Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { setupPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(setupPadding)
                ) {
                    CatalogueSetupScreen(
                        setupStage = setupStage,
                        syncProgress = syncProgress,
                        catalogueStatus = catalogueStatus,
                        onRetryDownload = { mainViewModel.startInitialCatalogueDownload() },
                        onCompleteSetup = { mainViewModel.completeInitialSetup() }
                    )
                }
            }
        } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface
                        )
                    }
                },
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Developer: www.svanamsofts.com",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { uriHandler.openUri("https://www.svanamsofts.com") }
                                .padding(vertical = 8.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!useNavRail) {
                            NavigationBar {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab) },
                                        modifier = Modifier.testTag("nav_${tab.route}"),
                                        icon = {
                                            val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                            if (tab == MainTab.FOLLOW_UPS && pendingFollowUpCount > 0) {
                                                BadgedBox(badge = { Badge { Text(pendingFollowUpCount.toString()) } }) {
                                                    Icon(icon, contentDescription = tab.label)
                                                }
                                            } else {
                                                Icon(icon, contentDescription = tab.label)
                                            }
                                        },
                                        label = {
                                            Text(text = tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    )
                                }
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
                    if (useNavRail) {
                        NavigationRail {
                            MainTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab) },
                                    modifier = Modifier.testTag("rail_${tab.route}"),
                                    icon = {
                                        val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                        if (tab == MainTab.FOLLOW_UPS && pendingFollowUpCount > 0) {
                                            BadgedBox(badge = { Badge { Text(pendingFollowUpCount.toString()) } }) {
                                                Icon(icon, contentDescription = tab.label)
                                            }
                                        } else {
                                            Icon(icon, contentDescription = tab.label)
                                        }
                                    },
                                    label = { Text(tab.label, maxLines = 1) }
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = MainTab.HOME.route,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(MainTab.HOME.route) {
                            HomeScreen(
                                dealerSettings = dealerSettings,
                                totalCount = totalCount,
                                monthCount = monthCount,
                                pendingFollowUpCount = pendingFollowUpCount,
                                recentQuotations = recentQuotations,
                                pendingFollowUps = pendingFollowUps,
                                onNewQuotationClick = { navigateToTab(MainTab.NEW_QUOTATION) },
                                onOpenQuotation = { openPdfPreview(it) },
                                onViewAllQuotations = { navigateToTab(MainTab.QUOTATIONS) },
                                onViewAllFollowUps = { navigateToTab(MainTab.FOLLOW_UPS) },
                                onCallFollowUp = { fu ->
                                    ShareAndPrintHelper.dialNumber(context, fu.customerMobile).onFailure {
                                        mainViewModel.showMessage(it.message ?: "Unable to open dialer.", true)
                                    }
                                },
                                onWhatsAppFollowUp = { fu ->
                                    val msg = "Namaste ${fu.customerName}, this is a gentle follow-up from ${dealerSettings.showroomName} regarding your ${fu.vehicleSummary} quotation (${IndianCurrencyFormatter.formatInr(fu.quotationAmount)}). Please let us know if you would like a test ride or updated details."
                                    ShareAndPrintHelper.openWhatsAppFollowUpMessage(context, fu.customerMobile, msg).onFailure {
                                        mainViewModel.showMessage(it.message ?: "WhatsApp unavailable.", true)
                                    }
                                }
                            )
                        }

                        composable(MainTab.NEW_QUOTATION.route) {
                            NewQuotationScreen(
                                builderViewModel = builderViewModel,
                                existingCustomers = activeCustomers,
                                onShowMessage = { text, isErr -> mainViewModel.showMessage(text, isErr) },
                                onQuotationSaved = { saved ->
                                    navigateToTab(MainTab.QUOTATIONS)
                                    openPdfPreview(saved)
                                }
                            )
                        }

                        composable(MainTab.QUOTATIONS.route) {
                            QuotationsScreen(
                                quotations = allQuotations,
                                onPreviewPdf = { openPdfPreview(it) },
                                onRegeneratePdf = { q ->
                                    mainViewModel.regenerateQuotationPdf(q) { res ->
                                        res.onSuccess { file ->
                                            mainViewModel.showMessage("PDF regenerated for ${q.quotationNumber}.")
                                            previewTarget = q to file
                                        }
                                    }
                                },
                                onShareWhatsApp = { shareQuotation(it, preferWhatsApp = true) },
                                onShareOther = { shareQuotation(it, preferWhatsApp = false) },
                                onPrintPdf = { printQuotation(it) },
                                onEditQuotation = { startEditQuotation(it) },
                                onScheduleFollowUp = { q, days -> mainViewModel.scheduleFollowUp(q, days) },
                                onDeleteQuotation = { mainViewModel.deleteQuotation(it.id) }
                            )
                        }

                        composable(MainTab.FOLLOW_UPS.route) {
                            FollowUpsScreen(
                                allFollowUps = allFollowUps,
                                onCallCustomer = { fu ->
                                    ShareAndPrintHelper.dialNumber(context, fu.customerMobile).onFailure {
                                        mainViewModel.showMessage(it.message ?: "Unable to open dialer.", true)
                                    }
                                },
                                onWhatsAppReminder = { fu ->
                                    val msg = "Namaste ${fu.customerName}, greeting from ${dealerSettings.showroomName}! Checking in on your ${fu.vehicleSummary} quotation (${IndianCurrencyFormatter.formatInr(fu.quotationAmount)}). Let us know if you have any questions."
                                    ShareAndPrintHelper.openWhatsAppFollowUpMessage(context, fu.customerMobile, msg).onFailure {
                                        mainViewModel.showMessage(it.message ?: "WhatsApp unavailable.", true)
                                    }
                                },
                                onUpdateStatus = { fu, status, rescheduleDays ->
                                    mainViewModel.updateFollowUpStatus(fu, status, rescheduleDays)
                                },
                                onCloseWithPrivacyChoice = { fu, status, keepAnonymized ->
                                    mainViewModel.closeRecordWithPrivacyChoice(fu, status, keepAnonymized)
                                }
                            )
                        }

                        composable(MainTab.SETTINGS.route) {
                            SettingsScreen(
                                settings = dealerSettings,
                                manufacturerCount = manufacturers.size,
                                catalogueStatus = catalogueStatus,
                                syncProgress = syncProgress,
                                updateLogs = updateLogs,
                                isBackupBusy = isBackupBusy,
                                onSaveSettings = { mainViewModel.saveDealerSettings(it) },
                                onUpdateLogo = { mainViewModel.updateDealerLogoFromUri(it) },
                                onRemoveLogo = { mainViewModel.removeDealerLogo() },
                                onCheckForUpdates = { mainViewModel.checkForCatalogueUpdatesManually() },
                                onOpenVehicleCatalogue = {
                                    navController.navigate("vehicle_catalogue") {
                                        launchSingleTop = true
                                    }
                                },
                                onExportBackup = { mainViewModel.exportBackup(it) },
                                onRestoreBackup = { uri, mode -> mainViewModel.restoreBackup(uri, mode) }
                            )
                        }

                        composable("vehicle_catalogue") {
                            VehicleCatalogueScreen(
                                viewModel = catalogueViewModel,
                                catalogueStatus = catalogueStatus,
                                onBack = { navController.popBackStack() },
                                onCatalogueChanged = { mainViewModel.refreshCatalogueStatus() }
                            )
                        }
                    }
                }
            }
        }
        }

        // In-App A4 PDF Viewer Dialog
        previewTarget?.let { (quotation, pdfFile) ->
            PdfQuotationViewerDialog(
                quotation = quotation,
                pdfFile = pdfFile,
                onDismiss = { previewTarget = null },
                onShareWhatsApp = { shareQuotation(quotation, preferWhatsApp = true) },
                onShareOther = { shareQuotation(quotation, preferWhatsApp = false) },
                onPrint = { printQuotation(quotation) },
                onEdit = {
                    previewTarget = null
                    startEditQuotation(quotation)
                }
            )
        }

        // Short Cinematic Startup Splash (tap anywhere to skip immediately)
        SvanamStartupSplash(
            visible = showSplash,
            onSkip = { showSplash = false }
        )
    }
}
