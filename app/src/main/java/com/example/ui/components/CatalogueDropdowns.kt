package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ElectricScooter
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.local.entity.AvailabilityStatus
import com.example.data.local.entity.ManufacturerEntity
import com.example.data.local.entity.VehicleColourEntity
import com.example.data.local.entity.VehicleModelEntity
import com.example.data.local.entity.VehicleVariantEntity
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.ElectricTealContainer
import com.example.ui.theme.ShowroomAmber
import com.example.ui.theme.ShowroomAmberContainer
import com.example.ui.viewmodel.FuelFilter
import com.example.util.IndianCurrencyFormatter
import java.io.File
import java.util.Locale

@Composable
fun CatalogueDropdownField(
    label: String,
    selectedText: String,
    placeholder: String,
    subtitle: String = "",
    enabled: Boolean = true,
    disabledHint: String = "",
    testTag: String,
    leadingContent: @Composable (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            onClick = { if (enabled) onClick() },
            enabled = enabled,
            shape = RoundedCornerShape(14.dp),
            color = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(
                width = if (selectedText.isNotBlank() && enabled) 1.5.dp else 1.dp,
                color = if (selectedText.isNotBlank() && enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .alpha(if (enabled) 1f else 0.72f)
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leadingContent != null) {
                    leadingContent()
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedText.ifBlank {
                            if (!enabled && disabledHint.isNotBlank()) disabledHint else placeholder
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selectedText.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selectedText.isNotBlank()) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Open $label dropdown",
                    tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SourceOriginBadge(isCustom: Boolean) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isCustom) {
            ShowroomAmberContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        }
    ) {
        Text(
            text = if (isCustom) "Dealer Entry" else "Online",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isCustom) {
                ShowroomAmber
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun ManufacturerLogoBadge(
    manufacturerName: String,
    localLogoPath: String = "",
    logoUrl: String = "",
    sizeDp: Int = 36
) {
    val hasLocal = localLogoPath.isNotBlank() && File(localLogoPath).exists()
    val hasUrl = logoUrl.isNotBlank()
    val initials = remember(manufacturerName) {
        manufacturerName.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "2W" }
    }

    if (hasLocal) {
        AsyncImage(
            model = File(localLogoPath),
            contentDescription = "$manufacturerName logo",
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Fit
        )
    } else if (hasUrl) {
        AsyncImage(
            model = logoUrl,
            contentDescription = "$manufacturerName logo",
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Fit
        )
    } else {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(sizeDp.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
fun ModelThumbnailBadge(
    modelName: String,
    vehicleType: String,
    localImagePath: String = "",
    imageUrl: String = "",
    sizeDp: Int = 40
) {
    val hasLocal = localImagePath.isNotBlank() && File(localImagePath).exists()
    val hasUrl = imageUrl.isNotBlank()

    if (hasLocal) {
        AsyncImage(
            model = File(localImagePath),
            contentDescription = "$modelName photo",
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Crop
        )
    } else if (hasUrl) {
        AsyncImage(
            model = imageUrl,
            contentDescription = "$modelName photo",
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Crop
        )
    } else {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(sizeDp.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (vehicleType.contains("Scooter", ignoreCase = true)) {
                        Icons.Default.ElectricScooter
                    } else {
                        Icons.Default.TwoWheeler
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size((sizeDp * 0.56f).dp)
                )
            }
        }
    }
}

@Composable
fun ManufacturerDropdown(
    label: String = "1. Manufacturer *",
    manufacturers: List<ManufacturerEntity>,
    selectedManufacturer: ManufacturerEntity?,
    fallbackSelectedName: String = "",
    onSelectManufacturer: (ManufacturerEntity) -> Unit,
    onAddManufacturerClick: (() -> Unit)? = null,
    fieldTestTag: String = "manufacturer_dropdown",
    searchTestTag: String = "manufacturer_dropdown_search",
    addButtonTestTag: String = "add_custom_mfg_button"
) {
    var expanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var fuelFilter by remember { mutableStateOf(FuelFilter.ALL) }

    val displayName = selectedManufacturer?.name ?: fallbackSelectedName
    val displaySub = selectedManufacturer?.let { mfg ->
        buildString {
            if (mfg.hasPetrol) append("Petrol")
            if (mfg.hasPetrol && mfg.hasElectric) append(" / ")
            if (mfg.hasElectric) append("Electric")
            if (mfg.country.isNotBlank()) append(" • ${mfg.country}")
        }
    }.orEmpty()

    CatalogueDropdownField(
        label = label,
        selectedText = displayName,
        placeholder = "Select Manufacturer (Hero, Honda, TVS, Ather...)",
        subtitle = displaySub,
        enabled = true,
        testTag = fieldTestTag,
        leadingContent = {
            if (displayName.isNotBlank()) {
                ManufacturerLogoBadge(
                    manufacturerName = displayName,
                    localLogoPath = selectedManufacturer?.localLogoPath.orEmpty(),
                    logoUrl = selectedManufacturer?.logoUrl.orEmpty()
                )
            } else {
                Icon(
                    imageVector = Icons.Default.TwoWheeler,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        onClick = {
            query = ""
            expanded = true
        }
    )

    if (expanded) {
        val filtered = remember(manufacturers, query, fuelFilter) {
            manufacturers.filter { mfg ->
                val matchesFuel = when (fuelFilter) {
                    FuelFilter.ALL -> true
                    FuelFilter.PETROL -> mfg.hasPetrol
                    FuelFilter.ELECTRIC -> mfg.hasElectric
                }
                val matchesQuery = query.isBlank() || mfg.name.contains(query.trim(), ignoreCase = true)
                matchesFuel && matchesQuery
            }
        }

        SearchableDropdownDialog(
            title = "Select Manufacturer",
            searchQuery = query,
            onSearchQueryChange = { query = it },
            searchPlaceholder = "Search brand (Hero, Honda, Bajaj, Ather...)",
            searchTestTag = searchTestTag,
            addActionLabel = if (onAddManufacturerClick != null) "Add Missing Manufacturer" else null,
            addButtonTestTag = addButtonTestTag,
            onAddActionClick = {
                expanded = false
                onAddManufacturerClick?.invoke()
            },
            onDismiss = { expanded = false },
            filterContent = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FuelFilter.entries.forEach { f ->
                        FilterChip(
                            selected = fuelFilter == f,
                            onClick = { fuelFilter = f },
                            label = { Text(f.label) }
                        )
                    }
                }
            },
            isEmpty = filtered.isEmpty(),
            emptyMessage = if (query.isNotBlank()) {
                "No manufacturer matches \"${query.trim()}\". You can add it manually below."
            } else {
                "No manufacturers listed for this filter yet."
            }
        ) {
            items(filtered, key = { it.id }) { mfg ->
                val isSelected = selectedManufacturer?.id == mfg.id ||
                    (selectedManufacturer == null && fallbackSelectedName.equals(mfg.name, ignoreCase = true))
                Surface(
                    onClick = {
                        onSelectManufacturer(mfg)
                        expanded = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("mfg_option_${mfg.name}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ManufacturerLogoBadge(
                            manufacturerName = mfg.name,
                            localLogoPath = mfg.localLogoPath,
                            logoUrl = mfg.logoUrl,
                            sizeDp = 38
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = mfg.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                SourceOriginBadge(isCustom = mfg.isCustom)
                            }
                            val fuelLabel = buildString {
                                if (mfg.hasPetrol) append("Petrol")
                                if (mfg.hasPetrol && mfg.hasElectric) append(" / ")
                                if (mfg.hasElectric) append("Electric")
                            }
                            if (fuelLabel.isNotBlank()) {
                                Text(
                                    text = fuelLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ModelDropdown(
    label: String = "2. Model *",
    models: List<VehicleModelEntity>,
    selectedModel: VehicleModelEntity?,
    fallbackSelectedName: String = "",
    manufacturerSelected: Boolean,
    onlyActiveModels: Boolean = true,
    onSelectModel: (VehicleModelEntity) -> Unit,
    onAddModelClick: (() -> Unit)? = null,
    fieldTestTag: String = "model_dropdown",
    searchTestTag: String = "model_dropdown_search",
    addButtonTestTag: String = "add_custom_model_button"
) {
    var expanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val availableModels = remember(models, onlyActiveModels) {
        if (onlyActiveModels) {
            models.filter { it.availabilityStatus == AvailabilityStatus.AVAILABLE.name }
        } else {
            models
        }
    }

    val displayName = selectedModel?.name ?: fallbackSelectedName
    val displaySub = selectedModel?.let { m ->
        "${m.vehicleType} • ${m.fuelType}" +
            if (m.availabilityStatus != AvailabilityStatus.AVAILABLE.name) " • ${m.availabilityStatus}" else ""
    }.orEmpty()

    CatalogueDropdownField(
        label = label,
        selectedText = displayName,
        placeholder = "Select Model",
        subtitle = displaySub,
        enabled = manufacturerSelected,
        disabledHint = "Select a manufacturer first",
        testTag = fieldTestTag,
        leadingContent = {
            if (displayName.isNotBlank()) {
                ModelThumbnailBadge(
                    modelName = displayName,
                    vehicleType = selectedModel?.vehicleType.orEmpty(),
                    localImagePath = selectedModel?.localImagePath.orEmpty(),
                    imageUrl = selectedModel?.imageUrl.orEmpty()
                )
            } else {
                Icon(
                    imageVector = Icons.Default.TwoWheeler,
                    contentDescription = null,
                    tint = if (manufacturerSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        onClick = {
            query = ""
            expanded = true
        }
    )

    if (expanded) {
        val filtered = remember(availableModels, query) {
            availableModels.filter { m ->
                query.isBlank() || m.name.contains(query.trim(), ignoreCase = true)
            }
        }

        SearchableDropdownDialog(
            title = "Select Model",
            searchQuery = query,
            onSearchQueryChange = { query = it },
            searchPlaceholder = "Search model name...",
            searchTestTag = searchTestTag,
            addActionLabel = if (onAddModelClick != null) "Add Missing Model" else null,
            addButtonTestTag = addButtonTestTag,
            onAddActionClick = {
                expanded = false
                onAddModelClick?.invoke()
            },
            onDismiss = { expanded = false },
            isEmpty = filtered.isEmpty(),
            emptyMessage = when {
                query.isNotBlank() -> "No models match \"${query.trim()}\". Add this model manually if needed."
                onlyActiveModels -> "No currently available models found for this manufacturer. Add a missing model manually."
                else -> "No models found for this manufacturer yet. Add a model to get started."
            }
        ) {
            items(filtered, key = { it.id }) { model ->
                val isSelected = selectedModel?.id == model.id ||
                    (selectedModel == null && fallbackSelectedName.equals(model.name, ignoreCase = true))
                val isEv = model.fuelType.contains("Electric", ignoreCase = true)
                Surface(
                    onClick = {
                        onSelectModel(model)
                        expanded = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .testTag("model_option_${model.name}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ModelThumbnailBadge(
                            modelName = model.name,
                            vehicleType = model.vehicleType,
                            localImagePath = model.localImagePath,
                            imageUrl = model.imageUrl,
                            sizeDp = 42
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = model.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                SourceOriginBadge(isCustom = model.isCustom)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val typeWithYear = buildString {
                                    append(model.vehicleType)
                                    model.launchYear?.let { append(" • $it") }
                                }
                                Text(
                                    text = typeWithYear,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isEv) ElectricTealContainer else ShowroomAmberContainer
                                ) {
                                    Text(
                                        text = model.fuelType,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isEv) ElectricTeal else ShowroomAmber,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                if (model.availabilityStatus != AvailabilityStatus.AVAILABLE.name) {
                                    Text(
                                        text = model.availabilityStatus,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ShowroomAmber
                                    )
                                }
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VariantDropdown(
    label: String = "3. Variant *",
    variants: List<VehicleVariantEntity>,
    selectedVariant: VehicleVariantEntity?,
    fallbackSelectedName: String = "",
    modelSelected: Boolean,
    onSelectVariant: (VehicleVariantEntity) -> Unit,
    onAddVariantClick: (() -> Unit)? = null,
    fieldTestTag: String = "variant_dropdown",
    searchTestTag: String = "variant_dropdown_search",
    addButtonTestTag: String = "add_custom_variant_button"
) {
    var expanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val displayName = selectedVariant?.name ?: fallbackSelectedName
    val displaySub = selectedVariant?.let { v ->
        buildString {
            if (v.specSummary.isNotBlank()) append(v.specSummary)
            if (v.referenceExShowroomInr > 0) {
                if (isNotEmpty()) append(" • ")
                append("Ref ${IndianCurrencyFormatter.formatInr(v.referenceExShowroomInr)}")
            }
        }
    }.orEmpty()

    CatalogueDropdownField(
        label = label,
        selectedText = displayName,
        placeholder = "Select Variant",
        subtitle = displaySub,
        enabled = modelSelected,
        disabledHint = "Select a model first",
        testTag = fieldTestTag,
        leadingContent = {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = if (modelSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = {
            query = ""
            expanded = true
        }
    )

    if (expanded) {
        val filtered = remember(variants, query) {
            variants.filter { v ->
                query.isBlank() ||
                    v.name.contains(query.trim(), ignoreCase = true) ||
                    v.specSummary.contains(query.trim(), ignoreCase = true)
            }
        }

        SearchableDropdownDialog(
            title = "Select Variant",
            searchQuery = query,
            onSearchQueryChange = { query = it },
            searchPlaceholder = "Search variant...",
            searchTestTag = searchTestTag,
            addActionLabel = if (onAddVariantClick != null) "Add Missing Variant" else null,
            addButtonTestTag = addButtonTestTag,
            onAddActionClick = {
                expanded = false
                onAddVariantClick?.invoke()
            },
            onDismiss = { expanded = false },
            isEmpty = filtered.isEmpty(),
            emptyMessage = if (query.isNotBlank()) {
                "No variants match \"${query.trim()}\"."
            } else {
                "No variants listed for this model yet. Add a variant manually."
            }
        ) {
            items(filtered, key = { it.id }) { variant ->
                val isSelected = selectedVariant?.id == variant.id ||
                    (selectedVariant == null && fallbackSelectedName.equals(variant.name, ignoreCase = true))
                Surface(
                    onClick = {
                        onSelectVariant(variant)
                        expanded = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("variant_option_${variant.name}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = variant.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                SourceOriginBadge(isCustom = variant.isCustom)
                            }
                            if (variant.specSummary.isNotBlank()) {
                                Text(
                                    text = variant.specSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (variant.referenceExShowroomInr > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Ref ${IndianCurrencyFormatter.formatInr(variant.referenceExShowroomInr)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ColourDropdown(
    label: String = "4. Colour *",
    colours: List<VehicleColourEntity>,
    selectedColour: VehicleColourEntity?,
    fallbackSelectedName: String = "",
    fallbackColourHex: String = "#1F2937",
    variantSelected: Boolean,
    onSelectColour: (VehicleColourEntity) -> Unit,
    onAddColourClick: (() -> Unit)? = null,
    fieldTestTag: String = "colour_dropdown",
    searchTestTag: String = "colour_dropdown_search",
    addButtonTestTag: String = "add_custom_colour_button"
) {
    var expanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val displayName = selectedColour?.name ?: fallbackSelectedName
    val activeHex = selectedColour?.hexCode ?: fallbackColourHex
    val swatchColor = remember(activeHex) {
        runCatching { Color(android.graphics.Color.parseColor(activeHex)) }.getOrDefault(Color.Gray)
    }

    CatalogueDropdownField(
        label = label,
        selectedText = displayName,
        placeholder = "Select Colour",
        enabled = variantSelected,
        disabledHint = "Select a variant first",
        testTag = fieldTestTag,
        leadingContent = {
            if (displayName.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    tint = if (variantSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        onClick = {
            query = ""
            expanded = true
        }
    )

    if (expanded) {
        val filtered = remember(colours, query) {
            colours.filter { c ->
                query.isBlank() || c.name.contains(query.trim(), ignoreCase = true)
            }
        }

        SearchableDropdownDialog(
            title = "Select Colour",
            searchQuery = query,
            onSearchQueryChange = { query = it },
            searchPlaceholder = "Search colour name...",
            searchTestTag = searchTestTag,
            addActionLabel = if (onAddColourClick != null) "Add Missing Colour" else null,
            addButtonTestTag = addButtonTestTag,
            onAddActionClick = {
                expanded = false
                onAddColourClick?.invoke()
            },
            onDismiss = { expanded = false },
            isEmpty = filtered.isEmpty(),
            emptyMessage = if (query.isNotBlank()) {
                "No colours match \"${query.trim()}\"."
            } else {
                "No colours listed for this variant yet. Add a colour manually."
            }
        ) {
            items(filtered, key = { it.id }) { colour ->
                val isSelected = selectedColour?.id == colour.id ||
                    (selectedColour == null && fallbackSelectedName.equals(colour.name, ignoreCase = true))
                val swatch = runCatching { Color(android.graphics.Color.parseColor(colour.hexCode)) }
                    .getOrDefault(Color.Gray)
                Surface(
                    onClick = {
                        onSelectColour(colour)
                        expanded = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("colour_option_${colour.name}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = colour.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        SourceOriginBadge(isCustom = colour.isCustom)
                        Spacer(modifier = Modifier.width(6.dp))
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchableDropdownDialog(
    title: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchPlaceholder: String,
    searchTestTag: String,
    addActionLabel: String?,
    addButtonTestTag: String,
    onAddActionClick: () -> Unit,
    onDismiss: () -> Unit,
    filterContent: (@Composable () -> Unit)? = null,
    isEmpty: Boolean,
    emptyMessage: String,
    itemsContent: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .heightIn(max = 560.dp)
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
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text(searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(searchTestTag)
                )

                if (filterContent != null) {
                    filterContent()
                }

                if (addActionLabel != null) {
                    OutlinedButton(
                        onClick = onAddActionClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag(addButtonTestTag)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(addActionLabel)
                    }
                }

                HorizontalDivider()

                if (isEmpty) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TwoWheeler,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = emptyMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        itemsContent()
                    }
                }
            }
        }
    }
}

@Composable
fun AddCustomManufacturerDialog(
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, hasPetrol: Boolean, hasElectric: Boolean, website: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var hasPetrol by remember { mutableStateOf(true) }
    var hasElectric by remember { mutableStateOf(false) }
    var website by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Manufacturer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Manufacturer Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_mfg_name_input")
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
                enabled = name.isNotBlank() && (hasPetrol || hasElectric),
                modifier = Modifier.testTag("custom_mfg_confirm_button")
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddCustomModelDialog(
    manufacturers: List<ManufacturerEntity> = emptyList(),
    initialManufacturer: ManufacturerEntity? = null,
    allowManufacturerChange: Boolean = false,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (manufacturer: ManufacturerEntity?, name: String, vehicleType: String, fuelType: String) -> Unit
) {
    var chosenMfg by remember(initialManufacturer) { mutableStateOf(initialManufacturer) }
    var name by remember { mutableStateOf("") }
    var vehicleType by remember { mutableStateOf("Motorcycle") }
    var fuelType by remember { mutableStateOf("Petrol") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Model") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (allowManufacturerChange) {
                    ManufacturerDropdown(
                        label = "Manufacturer *",
                        manufacturers = manufacturers,
                        selectedManufacturer = chosenMfg,
                        onSelectManufacturer = { chosenMfg = it },
                        fieldTestTag = "add_model_mfg_dropdown",
                        searchTestTag = "add_model_mfg_dropdown_search"
                    )
                } else if (chosenMfg != null) {
                    Text(
                        text = "Manufacturer: ${chosenMfg!!.name}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Model Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_model_name_input")
                )
                Text("Vehicle Type", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Motorcycle", "Scooter", "EV Scooter").forEach { t ->
                        FilterChip(
                            selected = vehicleType == t,
                            onClick = { vehicleType = t },
                            label = { Text(t, maxLines = 1) }
                        )
                    }
                }
                Text("Fuel Type", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Petrol", "Electric", "CNG / Petrol").forEach { f ->
                        FilterChip(
                            selected = fuelType == f,
                            onClick = { fuelType = f },
                            label = { Text(f, maxLines = 1) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(chosenMfg, name, vehicleType, fuelType) },
                enabled = name.isNotBlank() && (!allowManufacturerChange || chosenMfg != null),
                modifier = Modifier.testTag("custom_model_confirm_button")
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddCustomVariantDialog(
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, exShowroomInr: Double, spec: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var spec by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Variant") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Variant Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_variant_name_input")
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
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("custom_variant_confirm_button")
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddCustomColourDialog(
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, hexCode: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf("#111827") }
    val presetSwatches = listOf("#111827", "#F8FAFC", "#DC2626", "#1D4ED8", "#4B5563", "#15803D", "#EA580C", "#EAB308")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Colour") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Colour Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_colour_name_input")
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
            Button(
                onClick = { onConfirm(name, selectedHex) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("custom_colour_confirm_button")
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
