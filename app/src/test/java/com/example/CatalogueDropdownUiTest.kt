package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.entity.QuotationEntity
import com.example.data.local.entity.QuotationPhotoOption
import com.example.data.repository.CatalogueStatusSnapshot
import com.example.data.repository.CatalogueSyncMode
import com.example.ui.screens.NewQuotationScreen
import com.example.ui.screens.VehicleCatalogueScreen
import com.example.ui.theme.SvanamMotorsTheme
import com.example.ui.viewmodel.QuotationBuilderViewModel
import com.example.ui.viewmodel.VehicleCatalogueViewModel
import kotlinx.coroutines.delay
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
            app.database.ensureSeeded()
            var attempts = 0
            while (app.database.catalogueDao().getManufacturerCount() == 0 && attempts < 20) {
                delay(100)
                attempts++
            }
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
    fun `vehicle catalogue screen uses searchable dropdowns for manufacturer and add model flow`() {
        val catalogueVm = VehicleCatalogueViewModel(app)
        val status = CatalogueStatusSnapshot(
            mode = CatalogueSyncMode.MANUAL_OFFLINE_ONLY,
            catalogueVersion = 1,
            manufacturerCount = 25,
            modelCount = 50,
            variantCount = 100,
            colourCount = 200,
            statusMessage = "Manual offline mode"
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

        // Test empty-state message when searching for a nonexistent brand
        composeRule.onNodeWithTag("catalogue_manufacturer_dropdown").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catalogue_manufacturer_dropdown_search").performTextInput("UnknownBrandXYZ")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No manufacturer matches \"UnknownBrandXYZ\". You can add it manually below.").assertIsDisplayed()

        // Add custom manufacturer directly from dropdown action
        composeRule.onNodeWithTag("catalogue_dialog_add_mfg_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("custom_mfg_name_input").performTextInput("Test Motors India")
        composeRule.onNodeWithTag("custom_mfg_confirm_button").performClick()
        waitForCondition {
            catalogueVm.uiState.value.selectedManufacturer?.name == "Test Motors India"
        }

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
}
