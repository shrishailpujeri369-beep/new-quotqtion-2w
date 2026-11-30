package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AvailabilityStatus
import com.example.data.local.entity.ManufacturerEntity
import com.example.data.local.entity.VehicleColourEntity
import com.example.data.local.entity.VehicleModelEntity
import com.example.data.local.entity.VehicleVariantEntity
import com.example.ui.components.VehicleVisualCard
import com.example.ui.theme.ShowroomAmber
import com.example.ui.theme.ShowroomAmberContainer
import com.example.ui.viewmodel.FuelFilter
import com.example.ui.viewmodel.QuotationBuilderViewModel
import com.example.ui.viewmodel.QuotationDraftState
import com.example.util.IndianCurrencyFormatter

@OptIn(ExperimentalLayoutApi::class)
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

    val vehiclePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { viewModel.attachLocalVehiclePhotoFromUri(it) } }
    )

    val filteredManufacturers = remember(manufacturers, draft.fuelFilter, draft.manufacturerSearch) {
        manufacturers.filter { mfg ->
            val matchesFuel = when (draft.fuelFilter) {
                FuelFilter.ALL -> true
                FuelFilter.PETROL -> mfg.hasPetrol
                FuelFilter.ELECTRIC -> mfg.hasElectric
            }
            val matchesQuery = draft.manufacturerSearch.isBlank() ||
                mfg.name.contains(draft.manufacturerSearch, ignoreCase = true)
            matchesFuel && matchesQuery
        }
    }

    val availableModels = remember(models) {
        models.filter { it.availabilityStatus == AvailabilityStatus.AVAILABLE.name }
    }
    val nonAvailableModels = remember(models) {
        models.filter { it.availabilityStatus != AvailabilityStatus.AVAILABLE.name }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Vehicle Preview Card (always honest: shows local photo if attached, else schematic + colour)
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

        // 1. Manufacturer Selection
        SectionHeaderWithAdd(
            title = "1. Select Manufacturer",
            selectedLabel = draft.manufacturerName,
            addButtonTag = "add_custom_mfg_button",
            onAddClick = { showAddMfgDialog = true }
        )

        OutlinedTextField(
            value = draft.manufacturerSearch,
            onValueChange = viewModel::setManufacturerSearch,
            placeholder = { Text("Search Hero, Honda, TVS, Ather, Ola...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (draft.manufacturerSearch.isNotEmpty()) {
                    IconButton(onClick = { viewModel.setManufacturerSearch("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("manufacturer_search_input")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FuelFilter.entries.forEach { filter ->
                FilterChip(
                    selected = draft.fuelFilter == filter,
                    onClick = { viewModel.setFuelFilter(filter) },
                    label = { Text(filter.label) }
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            filteredManufacturers.forEach { mfg ->
                val isSelected = draft.selectedManufacturer?.id == mfg.id ||
                    (draft.selectedManufacturer == null && draft.manufacturerName.equals(mfg.name, ignoreCase = true))
                SelectableChipCard(
                    label = mfg.name,
                    sublabel = buildString {
                        if (mfg.hasPetrol) append("Petrol")
                        if (mfg.hasPetrol && mfg.hasElectric) append(" / ")
                        if (mfg.hasElectric) append("EV")
                    },
                    isSelected = isSelected,
                    onClick = { viewModel.selectManufacturer(mfg) },
                    testTag = "mfg_chip_${mfg.name}"
                )
            }
        }

        // 2. Model Selection
        if (draft.selectedManufacturer != null) {
            SectionHeaderWithAdd(
                title = "2. Select Model (${draft.manufacturerName})",
                selectedLabel = draft.modelName,
                addButtonTag = "add_custom_model_button",
                onAddClick = { showAddModelDialog = true }
            )

            if (availableModels.isEmpty()) {
                Text(
                    text = "No currently available models listed. Tap '+ Add Custom' to add a model.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    availableModels.forEach { model ->
                        val isSelected = draft.selectedModel?.id == model.id
                        SelectableChipCard(
                            label = model.name,
                            sublabel = "${model.vehicleType} • ${model.fuelType}",
                            isSelected = isSelected,
                            onClick = { viewModel.selectModel(model) },
                            testTag = "model_chip_${model.name}"
                        )
                    }
                }
            }

            if (nonAvailableModels.isNotEmpty()) {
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
                                text = "Upcoming / Discontinued Reference (Not Available for Sale)",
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
        }

        // 3. Variant Selection
        if (draft.selectedModel != null) {
            SectionHeaderWithAdd(
                title = "3. Select Variant (${draft.modelName})",
                selectedLabel = draft.variantName,
                addButtonTag = "add_custom_variant_button",
                onAddClick = { showAddVariantDialog = true }
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                variants.forEach { variant ->
                    val isSelected = draft.selectedVariant?.id == variant.id
                    Surface(
                        onClick = { viewModel.selectVariant(variant) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("variant_card_${variant.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = variant.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (variant.specSummary.isNotBlank()) {
                                    Text(
                                        text = variant.specSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (variant.referenceExShowroomInr > 0) {
                                Text(
                                    text = "Ref ${IndianCurrencyFormatter.formatInr(variant.referenceExShowroomInr)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Colour Selection
        if (draft.selectedVariant != null) {
            SectionHeaderWithAdd(
                title = "4. Select Colour",
                selectedLabel = draft.colourName,
                addButtonTag = "add_custom_colour_button",
                onAddClick = { showAddColourDialog = true }
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                colours.forEach { colour ->
                    val isSelected = draft.selectedColour?.id == colour.id
                    val swatch = runCatching { Color(android.graphics.Color.parseColor(colour.hexCode)) }
                        .getOrDefault(Color.Gray)
                    Surface(
                        onClick = { viewModel.selectColour(colour) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.testTag("colour_chip_${colour.name}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = colour.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Custom Add Dialogs
    if (showAddMfgDialog) {
        AddCustomManufacturerDialog(
            onDismiss = { showAddMfgDialog = false },
            onConfirm = { name, petrol, ev, site ->
                viewModel.addCustomManufacturer(name, petrol, ev, site)
                showAddMfgDialog = false
            }
        )
    }
    if (showAddModelDialog) {
        AddCustomModelDialog(
            onDismiss = { showAddModelDialog = false },
            onConfirm = { name, vType, fuel ->
                viewModel.addCustomModel(name, vType, fuel)
                showAddModelDialog = false
            }
        )
    }
    if (showAddVariantDialog) {
        AddCustomVariantDialog(
            onDismiss = { showAddVariantDialog = false },
            onConfirm = { name, price, spec ->
                viewModel.addCustomVariant(name, price, spec)
                showAddVariantDialog = false
            }
        )
    }
    if (showAddColourDialog) {
        AddCustomColourDialog(
            onDismiss = { showAddColourDialog = false },
            onConfirm = { name, hex ->
                viewModel.addCustomColour(name, hex)
                showAddColourDialog = false
            }
        )
    }
}

@Composable
private fun SectionHeaderWithAdd(
    title: String,
    selectedLabel: String,
    addButtonTag: String,
    onAddClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            if (selectedLabel.isNotBlank()) {
                Text(
                    text = "Selected: $selectedLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        TextButton(onClick = onAddClick, modifier = Modifier.testTag(addButtonTag)) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Custom")
        }
    }
}

@Composable
private fun SelectableChipCard(
    label: String,
    sublabel: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
            if (sublabel.isNotBlank()) {
                Text(
                    text = sublabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AddCustomManufacturerDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Boolean, Boolean, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var hasPetrol by remember { mutableStateOf(true) }
    var hasElectric by remember { mutableStateOf(false) }
    var website by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Manufacturer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Manufacturer Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hasPetrol, onCheckedChange = { hasPetrol = it })
                    Text("Petrol")
                    Spacer(modifier = Modifier.width(12.dp))
                    Checkbox(checked = hasElectric, onCheckedChange = { hasElectric = it })
                    Text("Electric")
                }
                OutlinedTextField(
                    value = website,
                    onValueChange = { website = it },
                    label = { Text("Official Website (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, hasPetrol, hasElectric, website) },
                enabled = name.isNotBlank() && (hasPetrol || hasElectric)
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddCustomModelDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var vehicleType by remember { mutableStateOf("Motorcycle") }
    var fuelType by remember { mutableStateOf("Petrol") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Model") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Model Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Vehicle Type", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Motorcycle", "Scooter", "EV Scooter").forEach { t ->
                        FilterChip(selected = vehicleType == t, onClick = { vehicleType = t }, label = { Text(t) })
                    }
                }
                Text("Fuel Type", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Petrol", "Electric", "CNG / Petrol").forEach { f ->
                        FilterChip(selected = fuelType == f, onClick = { fuelType = f }, label = { Text(f) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(name, vehicleType, fuelType) }, enabled = name.isNotBlank()) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddCustomVariantDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Double, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var spec by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Variant") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Variant Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Reference Ex-Showroom (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = spec,
                    onValueChange = { spec = it },
                    label = { Text("Engine / Battery Spec (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, price.toDoubleOrNull() ?: 0.0, spec) },
                enabled = name.isNotBlank()
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddCustomColourDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf("#111827") }
    val presetSwatches = listOf("#111827", "#F8FAFC", "#DC2626", "#1D4ED8", "#4B5563", "#15803D", "#EA580C", "#EAB308")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Colour") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Colour Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Select Swatch", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presetSwatches.forEach { hex ->
                        val color = Color(android.graphics.Color.parseColor(hex))
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selectedHex == hex) 3.dp else 1.dp,
                                    color = if (selectedHex == hex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { selectedHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(name, selectedHex) }, enabled = name.isNotBlank()) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
