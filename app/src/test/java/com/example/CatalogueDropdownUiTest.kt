package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.entity.DealerSettingsEntity
import com.example.data.local.entity.QuotationEntity
import com.example.data.local.entity.QuotationPhotoOption
import com.example.data.remote.CatalogueSyncManager
import com.example.data.remote.CatalogueSyncProgress
import com.example.data.repository.CatalogueStatusSnapshot
import com.example.data.repository.CatalogueSyncMode
import com.example.ui.screens.CatalogueSetupScreen
import com.example.ui.screens.NewQuotationScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VehicleCatalogueScreen
import com.example.ui.theme.SvanamMotorsTheme
import com.example.ui.viewmodel.InitialSetupStage
import com.example.ui.viewmodel.QuotationBuilderViewModel
import com.example.ui.viewmodel.VehicleCatalogueViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CatalogueDropdownUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: SvanamApplication

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        runBlocking {
            TestCatalogueFeedHelper.syncDatabaseWithRealRepoFeed(app.database)
            assertTrue(app.database.catalogueDao().getManufacturerCount() >= 25)
        }
    }

    private fun waitForCondition(timeoutMs: Long = 6000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!condition() && System.currentTimeMillis() < deadline) {
            composeRule.waitForIdle()
            Thread.sleep(30)
        }
        composeRule.waitForIdle()
        assertTrue("Condition timed out after ${timeoutMs}ms", condition())
    }

    @Test
    fun `quotation builder cascading searchable dropdowns filter models and clear child selections on parent change`() {
        val builderVm = QuotationBuilderViewModel(app)
        builderVm.startFreshQuotation()

        composeRule.setContent {
            SvanamMotorsTheme {
                NewQuotationScreen(
                    builderViewModel = builderVm,
                    existingCustomers = emptyList(),
                    onShowMessage = { _, _ -> },
                    onQuotationSaved = {}
                )
            }
        }

        waitForCondition { builderVm.manufacturers.value.isNotEmpty() }

        // Initially model, variant, and colour dropdowns are disabled until parent is selected
        composeRule.onNodeWithTag("manufacturer_dropdown").performScrollTo().assertIsEnabled()
        composeRule.onNodeWithTag("model_dropdown").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("variant_dropdown").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("colour_dropdown").performScrollTo().assertIsNotEnabled()

        // 1. Open Manufacturer dropdown, search "Honda", and select Honda
        composeRule.onNodeWithTag("manufacturer_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manufacturer_dropdown_search").performTextInput("Honda")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mfg_option_Honda").assertIsDisplayed().performClick()
        waitForCondition {
            builderVm.draft.value.manufacturerName == "Honda" &&
                builderVm.modelsForSelectedMfg.value.isNotEmpty()
        }
        // Confirm Royal Enfield models are NOT mixed into Honda models
        assertFalse(builderVm.modelsForSelectedMfg.value.any { it.name == "Classic 350" })

        composeRule.onNodeWithTag("model_dropdown").performScrollTo().assertIsEnabled()

        // 2. Open Model dropdown, search "Activa", verify filtering & select Activa 6G
        composeRule.onNodeWithTag("model_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("model_dropdown_search").assertIsDisplayed().performTextInput("Activa")
        waitForCondition {
            composeRule.onAllNodesWithTag("model_option_Activa 6G").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeRule.onAllNodesWithTag("model_option_Classic 350").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("model_option_Activa 6G").performClick()
        waitForCondition {
            builderVm.draft.value.modelName == "Activa 6G" &&
                builderVm.variantsForSelectedModel.value.isNotEmpty()
        }

        composeRule.onNodeWithTag("variant_dropdown").performScrollTo().assertIsEnabled()

        // 3. Open Variant dropdown and select first available variant
        composeRule.onNodeWithTag("variant_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("variant_dropdown_search").assertIsDisplayed()
        val firstVariant = builderVm.variantsForSelectedModel.value.first()
        composeRule.onNodeWithTag("variant_option_${firstVariant.name}").performClick()
        waitForCondition {
            builderVm.draft.value.variantName == firstVariant.name &&
                builderVm.coloursForSelectedVariant.value.isNotEmpty()
        }

        composeRule.onNodeWithTag("colour_dropdown").performScrollTo().assertIsEnabled()

        // 4. Open Colour dropdown and select first available colour
        composeRule.onNodeWithTag("colour_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("colour_dropdown_search").assertIsDisplayed()
        val firstColour = builderVm.coloursForSelectedVariant.value.first()
        composeRule.onNodeWithTag("colour_option_${firstColour.name}").performClick()
        waitForCondition { builderVm.draft.value.colourName == firstColour.name }

        // 5. Verify changing Manufacturer clears Model, Variant, and Colour selections
        composeRule.onNodeWithTag("manufacturer_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manufacturer_dropdown_search").performTextInput("TVS")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mfg_option_TVS").performClick()
        waitForCondition { builderVm.draft.value.manufacturerName == "TVS" }

        assertEquals("", builderVm.draft.value.modelName)
        assertEquals("", builderVm.draft.value.variantName)
        assertEquals("", builderVm.draft.value.colourName)
        composeRule.onNodeWithTag("variant_dropdown").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("colour_dropdown").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun `editing existing quotation preserves saved vehicle snapshot and custom pricing`() {
        val savedId = runBlocking {
            val qtnNumber = app.repository.generateUniqueQuotationNumber()
            val saved = app.repository.saveQuotationAndGeneratePdf(
                context = app,
                draftQuotation = QuotationEntity(
                    quotationNumber = qtnNumber,
                    snapshotCustomerName = "Kiran Deshpande",
                    snapshotCustomerMobile = "9876501234",
                    snapshotCustomerAddress = "Vijayapur",
                    snapshotManufacturer = "Honda",
                    snapshotModel = "Activa 6G",
                    snapshotVariant = "Standard",
                    snapshotColour = "Decent Blue",
                    snapshotColourHex = "#1E40AF",
                    snapshotVehicleType = "Scooter",
                    snapshotFuelType = "Petrol",
                    photoOption = QuotationPhotoOption.NONE.name,
                    exShowroomPrice = 79999.0,
                    includeRto = true,
                    rtoCharges = 8500.0,
                    includeInsurance = true,
                    insuranceCharges = 5400.0,
                    discountAmount = 1500.0,
                    totalOnRoadPrice = 92399.0
                ),
                scheduleFollowUpDays = null
            ).getOrThrow()
            saved.id
        }

        val builderVm = QuotationBuilderViewModel(app)
        builderVm.loadExistingQuotationForEdit(savedId)
        waitForCondition { builderVm.draft.value.editingQuotationId == savedId }

        // Move back to Step 0 to verify dropdowns preserve the historical quotation vehicle
        builderVm.setStep(0)

        composeRule.setContent {
            SvanamMotorsTheme {
                NewQuotationScreen(
                    builderViewModel = builderVm,
                    existingCustomers = emptyList(),
                    onShowMessage = { _, _ -> },
                    onQuotationSaved = {}
                )
            }
        }

        waitForCondition { builderVm.draft.value.manufacturerName == "Honda" }
        composeRule.onNodeWithText("Editing saved vehicle: Honda Activa 6G", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("model_dropdown").performScrollTo().assertIsEnabled()
        composeRule.onNodeWithTag("variant_dropdown").performScrollTo().assertIsEnabled()
        composeRule.onNodeWithTag("colour_dropdown").performScrollTo().assertIsEnabled()
        assertEquals("Honda", builderVm.draft.value.manufacturerName)
        assertEquals("Activa 6G", builderVm.draft.value.modelName)
        assertEquals(79999.0, builderVm.draft.value.exShowroomValue, 0.01)
        assertEquals(92399.0, builderVm.draft.value.totalOnRoadPrice, 0.01)
    }

    @Test
    fun `vehicle catalogue screen uses searchable dropdowns and shows online vs dealer entry origin badges`() {
        val catalogueVm = VehicleCatalogueViewModel(app)
        val status = CatalogueStatusSnapshot(
            mode = CatalogueSyncMode.ONLINE_FIRST_AUTO_SYNC,
            catalogueVersion = 2,
            latestRemoteVersion = 2,
            initialCatalogueDownloaded = true,
            manufacturerCount = 25,
            modelCount = 73,
            variantCount = 121,
            colourCount = 319,
            statusMessage = CatalogueSyncManager.MSG_ALREADY_UP_TO_DATE
        )

        composeRule.setContent {
            SvanamMotorsTheme {
                VehicleCatalogueScreen(
                    viewModel = catalogueVm,
                    catalogueStatus = status,
                    onBack = {},
                    onCatalogueChanged = {}
                )
            }
        }

        waitForCondition { catalogueVm.manufacturers.value.isNotEmpty() }

        // Open manufacturer dropdown and confirm Online origin badge is rendered for downloaded entries
        composeRule.onNodeWithTag("catalogue_manufacturer_dropdown").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catalogue_manufacturer_dropdown_search").performTextInput("Honda")
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Online").fetchSemanticsNodes().isNotEmpty())

        // Test empty-state message when searching for a nonexistent brand
        composeRule.onNodeWithTag("catalogue_manufacturer_dropdown_search").performTextInput("UnknownBrandXYZ")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No manufacturer matches \"HondaUnknownBrandXYZ\". You can add it manually below.")
            .assertIsDisplayed()

        // Add custom manufacturer directly from dropdown action
        composeRule.onNodeWithTag("catalogue_dialog_add_mfg_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("custom_mfg_name_input").performTextInput("Test Motors India")
        composeRule.onNodeWithTag("custom_mfg_confirm_button").performClick()
        waitForCondition {
            catalogueVm.uiState.value.selectedManufacturer?.name == "Test Motors India"
        }

        // Open manufacturer dropdown again and verify Dealer Entry badge appears for the manual brand
        composeRule.onNodeWithTag("catalogue_manufacturer_dropdown").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catalogue_manufacturer_dropdown_search").performTextInput("Test Motors")
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Dealer Entry").fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithTag("mfg_option_Test Motors India").performClick()
        composeRule.waitForIdle()

        // Open Add Model dialog and verify it displays a searchable Manufacturer dropdown
        composeRule.onNodeWithTag("catalogue_add_model_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_model_mfg_dropdown").assertIsDisplayed()
        composeRule.onNodeWithTag("custom_model_name_input").performTextInput("City Glide 125")
        composeRule.onNodeWithTag("custom_model_confirm_button").performClick()
        waitForCondition {
            catalogueVm.uiState.value.selectedModel?.name == "City Glide 125"
        }
        assertEquals("City Glide 125", catalogueVm.uiState.value.selectedModel?.name)
    }

    @Test
    fun `initial online setup screen shows error with retry and confirms local storage before entering app`() {
        var setupStage by mutableStateOf(InitialSetupStage.NEEDS_INITIAL_DOWNLOAD)
        var syncProgress by mutableStateOf(
            CatalogueSyncProgress(
                isRunning = false,
                isError = true,
                lastStatusMessage = CatalogueSyncManager.MSG_OFFLINE_INITIAL_SETUP
            )
        )
        var status by mutableStateOf(
            CatalogueStatusSnapshot(
                catalogueVersion = 0,
                initialCatalogueDownloaded = false,
                lastErrorMessage = CatalogueSyncManager.MSG_OFFLINE_INITIAL_SETUP
            )
        )
        var retryClicks = 0
        var continueClicks = 0

        composeRule.setContent {
            SvanamMotorsTheme {
                CatalogueSetupScreen(
                    setupStage = setupStage,
                    syncProgress = syncProgress,
                    catalogueStatus = status,
                    onRetryDownload = {
                        retryClicks++
                        syncProgress = CatalogueSyncProgress(isRunning = false, isError = false)
                        status = CatalogueStatusSnapshot(
                            catalogueVersion = 2,
                            latestRemoteVersion = 2,
                            initialCatalogueDownloaded = true,
                            manufacturerCount = 25,
                            modelCount = 73,
                            variantCount = 121,
                            colourCount = 319,
                            statusMessage = CatalogueSyncManager.MSG_ALREADY_UP_TO_DATE
                        )
                        setupStage = InitialSetupStage.DOWNLOAD_CONFIRMED
                    },
                    onCompleteSetup = { continueClicks++ }
                )
            }
        }

        // Initial offline failure must block access and offer Retry
        composeRule.onNodeWithTag("initial_setup_error_text").assertIsDisplayed()
        composeRule.onNodeWithTag("initial_setup_retry_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals(1, retryClicks)
        composeRule.onNodeWithText("Catalogue v2 Stored Locally").assertIsDisplayed()
        composeRule.onNodeWithText("25 Manufacturers • 73 Models", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("initial_setup_continue_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, continueClicks)
    }

    @Test
    fun `settings screen shows version metadata, exact up-to-date message, and retry on error`() {
        var checkClicks = 0
        var status by mutableStateOf(
            CatalogueStatusSnapshot(
                catalogueVersion = 2,
                latestRemoteVersion = 2,
                initialCatalogueDownloaded = true,
                lastCheckedMillis = 1_700_000_000_000L,
                lastSuccessfulUpdateMillis = 1_700_000_000_000L,
                manufacturerCount = 25,
                modelCount = 73,
                variantCount = 121,
                colourCount = 319,
                statusMessage = CatalogueSyncManager.MSG_ALREADY_UP_TO_DATE
            )
        )
        var syncProgress by mutableStateOf(CatalogueSyncProgress(isRunning = false, isError = false))

        composeRule.setContent {
            SvanamMotorsTheme {
                SettingsScreen(
                    settings = DealerSettingsEntity(showroomName = "SVANAM Motors"),
                    manufacturerCount = 25,
                    catalogueStatus = status,
                    syncProgress = syncProgress,
                    updateLogs = emptyList(),
                    isBackupBusy = false,
                    onSaveSettings = {},
                    onUpdateLogo = {},
                    onRemoveLogo = {},
                    onCheckForUpdates = { checkClicks++ },
                    onOpenVehicleCatalogue = {},
                    onExportBackup = {},
                    onRestoreBackup = { _, _ -> }
                )
            }
        }

        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("settings_check_updates_button"))
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_local_catalogue_version").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_remote_catalogue_version").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_last_checked_text").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_last_success_text").assertIsDisplayed()
        composeRule.onNodeWithText(CatalogueSyncManager.MSG_ALREADY_UP_TO_DATE).assertIsDisplayed()
        composeRule.onNodeWithTag("settings_check_updates_button").assertIsDisplayed().performClick()
        assertEquals(1, checkClicks)

        // Switch to offline error state and verify exact offline message + Retry button
        status = status.copy(
            lastErrorMessage = CatalogueSyncManager.MSG_OFFLINE_SAVED_AVAILABLE,
            statusMessage = CatalogueSyncManager.MSG_OFFLINE_SAVED_AVAILABLE
        )
        syncProgress = CatalogueSyncProgress(isRunning = false, isError = true)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(CatalogueSyncManager.MSG_OFFLINE_SAVED_AVAILABLE).assertIsDisplayed()
        composeRule.onNodeWithTag("settings_retry_update_button").assertIsDisplayed().performClick()
        assertEquals(2, checkClicks)
    }
}
