package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.AvailabilityStatus
import com.example.data.repository.CatalogueStatusSnapshot
import com.example.ui.components.AddCustomColourDialog
import com.example.ui.components.AddCustomManufacturerDialog
import com.example.ui.components.AddCustomModelDialog
import com.example.ui.components.AddCustomVariantDialog
import com.example.ui.components.ColourDropdown
import com.example.ui.components.ManufacturerDropdown
import com.example.ui.components.ManufacturerLogoBadge
import com.example.ui.components.ModelDropdown
import com.example.ui.components.SourceOriginBadge
import com.example.ui.components.VariantDropdown
import com.example.ui.components.VehicleVisualCard
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldContainer
import com.example.ui.viewmodel.VehicleCatalogueViewModel

@Composable
fun VehicleCatalogueScreen(
    viewModel: VehicleCatalogueViewModel,
    catalogueStatus: CatalogueStatusSnapshot,
    onBack: () -> Unit,
    onCatalogueChanged: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val manufacturers by viewModel.manufacturers.collectAsStateWithLifecycle()
    val models by viewModel.modelsForSelectedMfg.collectAsStateWithLifecycle()
    val variants by viewModel.variantsForSelectedModel.collectAsStateWithLifecycle()
    val colours by viewModel.coloursForSelectedVariant.collectAsStateWithLifecycle()

    var showAddMfgDialog by remember { mutableStateOf(false) }
    var showAddModelDialog by remember { mutableStateOf(false) }
    var showAddVariantDialog by remember { mutableStateOf(false) }
    var showAddColourDialog by remember { mutableStateOf(false) }
    var dialogError by remember { mutableStateOf<String?>(null) }

    val mfgLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { viewModel.attachManufacturerLogo(it) } }
    )
    val modelPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { viewModel.attachModelPhoto(it) } }
    )

    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Surface(
                tonalElevation = 2.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("catalogue_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Vehicle Catalogue",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Online Sync v${catalogueStatus.catalogueVersion} • ${manufacturers.size} Brands Stored Locally",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = VerifiedEmeraldContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = VerifiedEmerald, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Synced",
                                style = MaterialTheme.typography.labelSmall,
                                color = VerifiedEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                uiState.statusMessage?.let { msg ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (uiState.isError) MaterialTheme.colorScheme.errorContainer else VerifiedEmeraldContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                color = if (uiState.isError) MaterialTheme.colorScheme.onErrorContainer else VerifiedEmerald,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // Quick manual catalogue additions (Add Model uses searchable Manufacturer dropdown)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                dialogError = null
                                showAddMfgDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("catalogue_add_mfg_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Manufacturer", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                dialogError = null
                                showAddModelDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("catalogue_add_model_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Model", maxLines = 1)
                        }
                    }
                }

                // Cascading Searchable Catalogue Selector Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Browse & Manage Local Catalogue",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            ManufacturerDropdown(
                                label = "Manufacturer",
                                manufacturers = manufacturers,
                                selectedManufacturer = uiState.selectedManufacturer,
                                onSelectManufacturer = viewModel::selectManufacturer,
                                onAddManufacturerClick = {
                                    dialogError = null
                                    showAddMfgDialog = true
                                },
                                fieldTestTag = "catalogue_manufacturer_dropdown",
                                searchTestTag = "catalogue_manufacturer_dropdown_search",
                                addButtonTestTag = "catalogue_dialog_add_mfg_button"
                            )

                            ModelDropdown(
                                label = "Model (Required for Variant & Colour)",
                                models = models,
                                selectedModel = uiState.selectedModel,
                                manufacturerSelected = uiState.selectedManufacturer != null,
                                onlyActiveModels = false,
                                onSelectModel = viewModel::selectModel,
                                onAddModelClick = {
                                    dialogError = null
                                    showAddModelDialog = true
                                },
                                fieldTestTag = "catalogue_model_dropdown",
                                searchTestTag = "catalogue_model_dropdown_search",
                                addButtonTestTag = "catalogue_dialog_add_model_button"
                            )

                            VariantDropdown(
                                label = "Variant",
                                variants = variants,
                                selectedVariant = uiState.selectedVariant,
                                modelSelected = uiState.selectedModel != null,
                                onSelectVariant = viewModel::selectVariant,
                                onAddVariantClick = if (uiState.selectedModel != null) {
                                    {
                                        dialogError = null
                                        showAddVariantDialog = true
                                    }
                                } else null,
                                fieldTestTag = "catalogue_variant_dropdown",
                                searchTestTag = "catalogue_variant_dropdown_search",
                                addButtonTestTag = "catalogue_dialog_add_variant_button"
                            )

                            ColourDropdown(
                                label = "Colour",
                                colours = colours,
                                selectedColour = uiState.selectedColour,
                                variantSelected = uiState.selectedVariant != null,
                                onSelectColour = viewModel::selectColour,
                                onAddColourClick = if (uiState.selectedVariant != null) {
                                    {
                                        dialogError = null
                                        showAddColourDialog = true
                                    }
                                } else null,
                                fieldTestTag = "catalogue_colour_dropdown",
                                searchTestTag = "catalogue_colour_dropdown_search",
                                addButtonTestTag = "catalogue_dialog_add_colour_button"
                            )
                        }
                    }
                }

                // Selected Manufacturer Metadata & Logo Card
                uiState.selectedManufacturer?.let { mfg ->
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ManufacturerLogoBadge(
                                        manufacturerName = mfg.name,
                                        localLogoPath = mfg.localLogoPath,
                                        logoUrl = mfg.logoUrl,
                                        sizeDp = 44
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(mfg.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            SourceOriginBadge(isCustom = mfg.isCustom)
                                        }
                                        Text(
                                            text = "ID: ${mfg.stableId} • Catalogue v${mfg.catalogueVersion}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            mfgLogoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        }
                                    ) {
                                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Logo")
                                    }
                                }
                                HorizontalDivider()
                                Text("Source URL: ${mfg.sourceUrl.ifBlank { mfg.officialWebsite.ifBlank { "Dealer custom entry" } }}", style = MaterialTheme.typography.bodySmall)
                                Text("Logo Usage: ${mfg.logoLicenseInfo} • Verified: ${mfg.lastVerifiedDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // Selected Model Details, Photo & Availability Status Card
                uiState.selectedModel?.let { model ->
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = buildString {
                                            append(model.name)
                                            model.launchYear?.let { append(" ($it)") }
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    SourceOriginBadge(isCustom = model.isCustom)
                                }
                                VehicleVisualCard(
                                    manufacturer = uiState.selectedManufacturer?.name.orEmpty(),
                                    model = model.name,
                                    colourName = uiState.selectedColour?.name.orEmpty(),
                                    colourHex = uiState.selectedColour?.hexCode ?: "#1F2937",
                                    vehicleType = model.vehicleType,
                                    fuelType = model.fuelType,
                                    localImagePath = model.localImagePath,
                                    imageUrl = model.imageUrl,
                                    onAttachPhotoClick = {
                                        modelPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                )
                                Text("Availability Status", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AvailabilityStatus.entries.forEach { st ->
                                        FilterChip(
                                            selected = model.availabilityStatus == st.name,
                                            onClick = { viewModel.updateModelAvailability(model, st) },
                                            label = { Text(st.name.lowercase().replaceFirstChar { it.uppercase() }) }
                                        )
                                    }
                                }
                                HorizontalDivider()
                                Text("Model ID: ${model.stableId} • Catalogue v${model.catalogueVersion}", style = MaterialTheme.typography.bodySmall)
                                Text("Source URL: ${model.sourceUrl.ifBlank { model.officialProductUrl.ifBlank { "Dealer custom entry" } }}", style = MaterialTheme.typography.bodySmall)
                                Text("Image Source: ${model.imageSource} (${model.imageLicenseInfo}) • Verified: ${model.lastVerifiedDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMfgDialog) {
        AddCustomManufacturerDialog(
            errorMessage = dialogError,
            onDismiss = {
                dialogError = null
                showAddMfgDialog = false
            },
            onConfirm = { name, petrol, ev, site ->
                viewModel.addManufacturer(name, petrol, ev, site) { res ->
                    res.onSuccess {
                        dialogError = null
                        showAddMfgDialog = false
                        onCatalogueChanged()
                    }.onFailure { err ->
                        dialogError = err.message
                    }
                }
            }
        )
    }

    if (showAddModelDialog) {
        AddCustomModelDialog(
            manufacturers = manufacturers,
            initialManufacturer = uiState.selectedManufacturer,
            allowManufacturerChange = true,
            errorMessage = dialogError,
            onDismiss = {
                dialogError = null
                showAddModelDialog = false
            },
            onConfirm = { chosenMfg, name, vType, fuel ->
                val parent = chosenMfg
                if (parent == null) {
                    dialogError = "Please select a manufacturer from the dropdown."
                    return@AddCustomModelDialog
                }
                viewModel.addModel(parent, name, vType, fuel) { res ->
                    res.onSuccess {
                        dialogError = null
                        showAddModelDialog = false
                        onCatalogueChanged()
                    }.onFailure { err ->
                        dialogError = err.message
                    }
                }
            }
        )
    }

    if (showAddVariantDialog) {
        val model = uiState.selectedModel
        if (model != null) {
            AddCustomVariantDialog(
                errorMessage = dialogError,
                onDismiss = {
                    dialogError = null
                    showAddVariantDialog = false
                },
                onConfirm = { name, price, spec ->
                    viewModel.addVariant(model, name, price, spec) { res ->
                        res.onSuccess {
                            dialogError = null
                            showAddVariantDialog = false
                            onCatalogueChanged()
                        }.onFailure { err ->
                            dialogError = err.message
                        }
                    }
                }
            )
        }
    }

    if (showAddColourDialog) {
        val variant = uiState.selectedVariant
        if (variant != null) {
            AddCustomColourDialog(
                errorMessage = dialogError,
                onDismiss = {
                    dialogError = null
                    showAddColourDialog = false
                },
                onConfirm = { name, hex ->
                    viewModel.addColour(variant, name, hex) { res ->
                        res.onSuccess {
                            dialogError = null
                            showAddColourDialog = false
                            onCatalogueChanged()
                        }.onFailure { err ->
                            dialogError = err.message
                        }
                    }
                }
            )
        }
    }
}
