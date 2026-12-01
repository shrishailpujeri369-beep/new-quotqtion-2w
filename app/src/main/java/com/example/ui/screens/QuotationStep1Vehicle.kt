package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AvailabilityStatus
import com.example.data.local.entity.ManufacturerEntity
import com.example.data.local.entity.VehicleColourEntity
import com.example.data.local.entity.VehicleModelEntity
import com.example.data.local.entity.VehicleVariantEntity
import com.example.ui.components.AddCustomColourDialog
import com.example.ui.components.AddCustomManufacturerDialog
import com.example.ui.components.AddCustomModelDialog
import com.example.ui.components.AddCustomVariantDialog
import com.example.ui.components.ColourDropdown
import com.example.ui.components.ManufacturerDropdown
import com.example.ui.components.ModelDropdown
import com.example.ui.components.VariantDropdown
import com.example.ui.components.VehicleVisualCard
import com.example.ui.theme.ShowroomAmber
import com.example.ui.theme.ShowroomAmberContainer
import com.example.ui.viewmodel.QuotationBuilderViewModel
import com.example.ui.viewmodel.QuotationDraftState

@Composable
fun QuotationStep1Vehicle(
    draft: QuotationDraftState,
    manufacturers: List<ManufacturerEntity>,
    models: List<VehicleModelEntity>,
    variants: List<VehicleVariantEntity>,
    colours: List<VehicleColourEntity>,
    viewModel: QuotationBuilderViewModel
) {
    var showAddMfgDialog by remember { mutableStateOf(false) }
    var showAddModelDialog by remember { mutableStateOf(false) }
    var showAddVariantDialog by remember { mutableStateOf(false) }
    var showAddColourDialog by remember { mutableStateOf(false) }
    var dialogError by remember { mutableStateOf<String?>(null) }

    val vehiclePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { viewModel.attachLocalVehiclePhotoFromUri(it) } }
    )

    val mfgLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { viewModel.attachLocalManufacturerLogoFromUri(it) } }
    )

    val nonAvailableModels = remember(models) {
        models.filter { it.availabilityStatus != AvailabilityStatus.AVAILABLE.name }
    }

    val hasManufacturerSelection = draft.selectedManufacturer != null || draft.manufacturerName.isNotBlank()
    val hasModelSelection = draft.selectedModel != null || draft.modelName.isNotBlank()
    val hasVariantSelection = draft.selectedVariant != null || draft.variantName.isNotBlank()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Online catalogue + Manual entry",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "If any manufacturer, model, variant or colour is missing, tap Add Missing and enter it manually. Your entry is saved on this phone and you can continue the sale. Internet and catalogue updates are never required to create a quotation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        if (draft.editingQuotationId != 0L && draft.manufacturerName.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Editing saved vehicle: ${draft.manufacturerName} ${draft.modelName} (${draft.variantName}, ${draft.colourName}). Change any dropdown below only if updating the quoted vehicle.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Vehicle Preview Card (shows attached photo or honest two-wheeler schematic + colour)
        if (draft.manufacturerName.isNotBlank() || draft.modelName.isNotBlank()) {
            VehicleVisualCard(
                manufacturer = draft.manufacturerName,
                model = draft.modelName,
                colourName = draft.colourName,
                colourHex = draft.colourHex,
                vehicleType = draft.vehicleType,
                fuelType = draft.fuelType,
                localImagePath = draft.vehicleImagePath,
                imageUrl = draft.vehicleImageUrl,
                onAttachPhotoClick = if (draft.selectedModel != null || draft.selectedColour != null) {
                    {
                        vehiclePhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                } else null
            )
        }

        // 1. Searchable Manufacturer Dropdown
        ManufacturerDropdown(
            label = "1. Manufacturer *",
            manufacturers = manufacturers,
            selectedManufacturer = draft.selectedManufacturer,
            fallbackSelectedName = draft.manufacturerName,
            onSelectManufacturer = viewModel::selectManufacturer,
            onAddManufacturerClick = {
                dialogError = null
                showAddMfgDialog = true
            }
        )

        if (draft.selectedManufacturer != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = {
                        mfgLogoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.testTag("attach_mfg_logo_button")
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (draft.selectedManufacturer.localLogoPath.isNotBlank()) {
                            "Update ${draft.selectedManufacturer.name} Logo"
                        } else {
                            "Attach ${draft.selectedManufacturer.name} Logo"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        // 2. Searchable Model Dropdown (filtered strictly by selected Manufacturer, active models only)
        ModelDropdown(
            label = "2. Model *",
            models = models,
            selectedModel = draft.selectedModel,
            fallbackSelectedName = draft.modelName,
            manufacturerSelected = hasManufacturerSelection,
            onlyActiveModels = true,
            onSelectModel = viewModel::selectModel,
            onAddModelClick = if (draft.selectedManufacturer != null) {
                {
                    dialogError = null
                    showAddModelDialog = true
                }
            } else null
        )

        // Informative non-selectable reference if manufacturer also has Upcoming/Discontinued models
        if (draft.selectedManufacturer != null && nonAvailableModels.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ShowroomAmberContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = ShowroomAmber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Upcoming / Discontinued Reference (Not Available for Quoting)",
                            style = MaterialTheme.typography.labelMedium,
                            color = ShowroomAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    nonAvailableModels.forEach { m ->
                        Text(
                            text = "• ${m.name} — ${m.availabilityStatus}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3. Searchable Variant Dropdown (filtered strictly by selected Model)
        VariantDropdown(
            label = "3. Variant *",
            variants = variants,
            selectedVariant = draft.selectedVariant,
            fallbackSelectedName = draft.variantName,
            modelSelected = hasModelSelection,
            onSelectVariant = viewModel::selectVariant,
            onAddVariantClick = if (draft.selectedModel != null) {
                {
                    dialogError = null
                    showAddVariantDialog = true
                }
            } else null
        )

        // 4. Searchable Colour Dropdown (filtered strictly by selected Variant)
        ColourDropdown(
            label = "4. Colour *",
            colours = colours,
            selectedColour = draft.selectedColour,
            fallbackSelectedName = draft.colourName,
            fallbackColourHex = draft.colourHex,
            variantSelected = hasVariantSelection,
            onSelectColour = viewModel::selectColour,
            onAddColourClick = if (draft.selectedVariant != null) {
                {
                    dialogError = null
                    showAddColourDialog = true
                }
            } else null
        )
    }

    // Duplicate-safe Manual Addition Dialogs
    if (showAddMfgDialog) {
        AddCustomManufacturerDialog(
            errorMessage = dialogError,
            onDismiss = {
                dialogError = null
                showAddMfgDialog = false
            },
            onConfirm = { name, petrol, ev, site ->
                viewModel.addCustomManufacturer(name, petrol, ev, site) { res ->
                    res.onSuccess {
                        dialogError = null
                        showAddMfgDialog = false
                    }.onFailure { err ->
                        dialogError = err.message
                    }
                }
            }
        )
    }
    if (showAddModelDialog) {
        AddCustomModelDialog(
            initialManufacturer = draft.selectedManufacturer,
            allowManufacturerChange = false,
            errorMessage = dialogError,
            onDismiss = {
                dialogError = null
                showAddModelDialog = false
            },
            onConfirm = { _, name, vType, fuel ->
                viewModel.addCustomModel(name, vType, fuel) { res ->
                    res.onSuccess {
                        dialogError = null
                        showAddModelDialog = false
                    }.onFailure { err ->
                        dialogError = err.message
                    }
                }
            }
        )
    }
    if (showAddVariantDialog) {
        AddCustomVariantDialog(
            errorMessage = dialogError,
            onDismiss = {
                dialogError = null
                showAddVariantDialog = false
            },
            onConfirm = { name, price, spec ->
                viewModel.addCustomVariant(name, price, spec) { res ->
                    res.onSuccess {
                        dialogError = null
                        showAddVariantDialog = false
                    }.onFailure { err ->
                        dialogError = err.message
                    }
                }
            }
        )
    }
    if (showAddColourDialog) {
        AddCustomColourDialog(
            errorMessage = dialogError,
            onDismiss = {
                dialogError = null
                showAddColourDialog = false
            },
            onConfirm = { name, hex ->
                viewModel.addCustomColour(name, hex) { res ->
                    res.onSuccess {
                        dialogError = null
                        showAddColourDialog = false
                    }.onFailure { err ->
                        dialogError = err.message
                    }
                }
            }
        )
    }
}
