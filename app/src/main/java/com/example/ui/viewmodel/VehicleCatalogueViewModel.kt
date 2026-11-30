package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SvanamApplication
import com.example.data.local.entity.AvailabilityStatus
import com.example.data.local.entity.ManufacturerEntity
import com.example.data.local.entity.VehicleColourEntity
import com.example.data.local.entity.VehicleModelEntity
import com.example.data.local.entity.VehicleVariantEntity
import com.example.util.LocalMediaStorage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VehicleCatalogueUiState(
    val selectedManufacturer: ManufacturerEntity? = null,
    val selectedModel: VehicleModelEntity? = null,
    val selectedVariant: VehicleVariantEntity? = null,
    val selectedColour: VehicleColourEntity? = null,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class VehicleCatalogueViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SvanamApplication
    private val repository = app.repository

    private val _uiState = MutableStateFlow(VehicleCatalogueUiState())
    val uiState: StateFlow<VehicleCatalogueUiState> = _uiState.asStateFlow()

    val manufacturers: StateFlow<List<ManufacturerEntity>> = repository.observeManufacturers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val selectedMfgId = MutableStateFlow<Long?>(null)
    val modelsForSelectedMfg: StateFlow<List<VehicleModelEntity>> = selectedMfgId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeModels(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val selectedModelId = MutableStateFlow<Long?>(null)
    val variantsForSelectedModel: StateFlow<List<VehicleVariantEntity>> = selectedModelId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeVariants(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val selectedVariantId = MutableStateFlow<Long?>(null)
    val coloursForSelectedVariant: StateFlow<List<VehicleColourEntity>> = selectedVariantId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeColours(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null, isError = false) }
    }

    fun selectManufacturer(mfg: ManufacturerEntity) {
        val changed = _uiState.value.selectedManufacturer?.id != mfg.id
        selectedMfgId.value = mfg.id
        if (changed) {
            selectedModelId.value = null
            selectedVariantId.value = null
            _uiState.update {
                it.copy(
                    selectedManufacturer = mfg,
                    selectedModel = null,
                    selectedVariant = null,
                    selectedColour = null,
                    statusMessage = null,
                    isError = false
                )
            }
        } else {
            _uiState.update { it.copy(selectedManufacturer = mfg) }
        }
    }

    fun selectModel(model: VehicleModelEntity) {
        val changed = _uiState.value.selectedModel?.id != model.id
        selectedModelId.value = model.id
        if (changed) {
            selectedVariantId.value = null
            _uiState.update {
                it.copy(
                    selectedModel = model,
                    selectedVariant = null,
                    selectedColour = null,
                    statusMessage = null,
                    isError = false
                )
            }
        } else {
            _uiState.update { it.copy(selectedModel = model) }
        }
    }

    fun selectVariant(variant: VehicleVariantEntity) {
        val changed = _uiState.value.selectedVariant?.id != variant.id
        selectedVariantId.value = variant.id
        _uiState.update {
            it.copy(
                selectedVariant = variant,
                selectedColour = if (changed) null else it.selectedColour,
                statusMessage = null,
                isError = false
            )
        }
    }

    fun selectColour(colour: VehicleColourEntity) {
        _uiState.update { it.copy(selectedColour = colour, statusMessage = null, isError = false) }
    }

    fun addManufacturer(
        name: String,
        hasPetrol: Boolean,
        hasElectric: Boolean,
        website: String,
        onResult: (Result<ManufacturerEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.addCustomManufacturer(name, hasPetrol, hasElectric, website)
            result.onSuccess { added ->
                selectManufacturer(added)
                _uiState.update { it.copy(statusMessage = "Added manufacturer '${added.name}'.", isError = false) }
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = err.message, isError = true) }
            }
            onResult(result)
        }
    }

    fun addModel(
        manufacturer: ManufacturerEntity,
        name: String,
        vehicleType: String,
        fuelType: String,
        onResult: (Result<VehicleModelEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.addCustomModel(manufacturer.id, name, vehicleType, fuelType)
            result.onSuccess { added ->
                if (_uiState.value.selectedManufacturer?.id != manufacturer.id) {
                    selectManufacturer(manufacturer)
                }
                selectModel(added)
                _uiState.update { it.copy(statusMessage = "Added model '${added.name}' under ${manufacturer.name}.", isError = false) }
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = err.message, isError = true) }
            }
            onResult(result)
        }
    }

    fun addVariant(
        model: VehicleModelEntity,
        name: String,
        exShowroomInr: Double,
        specSummary: String,
        onResult: (Result<VehicleVariantEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.addCustomVariant(model.id, name, exShowroomInr, specSummary)
            result.onSuccess { added ->
                selectVariant(added)
                _uiState.update { it.copy(statusMessage = "Added variant '${added.name}'.", isError = false) }
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = err.message, isError = true) }
            }
            onResult(result)
        }
    }

    fun addColour(
        variant: VehicleVariantEntity,
        name: String,
        hexCode: String,
        onResult: (Result<VehicleColourEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.addCustomColour(variant.id, name, hexCode)
            result.onSuccess { added ->
                selectColour(added)
                _uiState.update { it.copy(statusMessage = "Added colour '${added.name}'.", isError = false) }
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = err.message, isError = true) }
            }
            onResult(result)
        }
    }

    fun updateModelAvailability(model: VehicleModelEntity, status: AvailabilityStatus) {
        viewModelScope.launch {
            repository.updateModelAvailability(model, status)
            _uiState.update {
                it.copy(
                    selectedModel = model.copy(availabilityStatus = status.name),
                    statusMessage = "${model.name} marked ${status.name.lowercase().replaceFirstChar { c -> c.uppercase() }}.",
                    isError = false
                )
            }
        }
    }

    fun attachManufacturerLogo(uri: Uri) {
        val mfg = _uiState.value.selectedManufacturer ?: return
        viewModelScope.launch {
            val path = LocalMediaStorage.saveOptimizedImageFromUri(app, uri, "mfg_logo", 512) ?: return@launch
            repository.updateManufacturerLocalLogo(mfg, path)
            _uiState.update {
                it.copy(
                    selectedManufacturer = mfg.copy(localLogoPath = path, logoLicenseInfo = "Dealer-Provided Logo"),
                    statusMessage = "Updated logo for ${mfg.name}.",
                    isError = false
                )
            }
        }
    }

    fun attachModelPhoto(uri: Uri) {
        val model = _uiState.value.selectedModel ?: return
        viewModelScope.launch {
            val path = LocalMediaStorage.saveOptimizedImageFromUri(app, uri, "veh") ?: return@launch
            repository.updateModelLocalPhoto(model, path)
            _uiState.update {
                it.copy(
                    selectedModel = model.copy(localImagePath = path, imageSource = "Dealer-Provided Photograph"),
                    statusMessage = "Updated photograph for ${model.name}.",
                    isError = false
                )
            }
        }
    }
}
