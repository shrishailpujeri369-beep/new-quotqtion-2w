package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SvanamApplication
import com.example.data.local.entity.AvailabilityStatus
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ManufacturerEntity
import com.example.data.local.entity.QuotationEntity
import com.example.data.local.entity.QuotationLayoutStyle
import com.example.data.local.entity.QuotationPhotoOption
import com.example.data.local.entity.QuotationStatus
import com.example.data.local.entity.VehicleColourEntity
import com.example.data.local.entity.VehicleModelEntity
import com.example.data.local.entity.VehicleVariantEntity
import com.example.util.EmiCalculator
import com.example.util.IndianCurrencyFormatter
import com.example.util.LocalMediaStorage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class FuelFilter(val label: String) {
    ALL("All"),
    PETROL("Petrol"),
    ELECTRIC("Electric")
}

data class QuotationDraftState(
    val editingQuotationId: Long = 0L,
    val quotationNumber: String = "",
    val currentStep: Int = 0, // 0: Vehicle, 1: Customer & Photos, 2: Pricing & EMI, 3: Review & Save
    val fuelFilter: FuelFilter = FuelFilter.ALL,
    val manufacturerSearch: String = "",

    // Selected Catalogue items (nullable if editing an older/custom snapshot)
    val selectedManufacturer: ManufacturerEntity? = null,
    val selectedModel: VehicleModelEntity? = null,
    val selectedVariant: VehicleVariantEntity? = null,
    val selectedColour: VehicleColourEntity? = null,

    // Snapshotted vehicle labels (always kept in sync on selection or preserved on edit)
    val manufacturerName: String = "",
    val modelName: String = "",
    val variantName: String = "",
    val colourName: String = "",
    val colourHex: String = "#1F2937",
    val vehicleType: String = "Motorcycle",
    val fuelType: String = "Petrol",
    val specSummary: String = "",
    val vehicleImagePath: String = "",
    val vehicleImageUrl: String = "",

    // Customer details
    val customerName: String = "",
    val customerMobile: String = "",
    val customerAddress: String = "",
    val salespersonName: String = "",
    val quotationDateMillis: Long = System.currentTimeMillis(),
    val validityDays: Int = 7,

    // Photo Option & Privacy Permission
    val photoOption: QuotationPhotoOption = QuotationPhotoOption.NONE,
    val buyerPhotoPath: String = "",
    val buyerPhotoPermissionGranted: Boolean = false,
    val buyerPhotoPermissionTimestamp: Long? = null,

    // Editable Pricing (stored as string inputs for smooth typing)
    val exShowroomInput: String = "",
    val roadTaxInput: String = "",
    val registrationChargesInput: String = "",
    val hcrpChargesInput: String = "",
    val hypothecationChargesInput: String = "",
    val includeRto: Boolean = true,
    val rtoInput: String = "",
    val includeInsurance: Boolean = true,
    val insuranceInput: String = "",
    val includeAccessories: Boolean = false,
    val accessoriesInput: String = "",
    val includeExtendedWarranty: Boolean = false,
    val extendedWarrantyInput: String = "",
    val includeOtherCharges: Boolean = false,
    val otherChargesLabel: String = "Handling / Documentation (if applicable)",
    val otherChargesInput: String = "",
    val includeAdditionalCharges: Boolean = false,
    val additionalChargesLabel: String = "Karnataka Welfare Cess (verify applicability and amount)",
    val additionalChargesInput: String = "",
    val discountInput: String = "",
    val isProvisionalEstimate: Boolean = true,

    // Optional Finance / EMI
    val includeFinance: Boolean = false,
    val downPaymentInput: String = "",
    val loanAmountInput: String = "",
    val interestRateInput: String = "9.5",
    val tenureMonthsInput: String = "36",
    val processingFeeInput: String = "",

    // Terms & Follow-up
    val termsText: String = "",
    val layoutStyle: QuotationLayoutStyle = QuotationLayoutStyle.CLASSIC,
    val scheduleFollowUp: Boolean = true,
    val followUpDays: Int = 3,

    // Saving & Error flags
    val isSaving: Boolean = false,
    val validationError: String? = null
) {
    val exShowroomValue: Double get() = IndianCurrencyFormatter.parseAmount(exShowroomInput)
    val roadTaxValue: Double get() = IndianCurrencyFormatter.parseAmount(roadTaxInput)
    val registrationChargesValue: Double get() = IndianCurrencyFormatter.parseAmount(registrationChargesInput)
    val hcrpChargesValue: Double get() = IndianCurrencyFormatter.parseAmount(hcrpChargesInput)
    val hypothecationChargesValue: Double get() = IndianCurrencyFormatter.parseAmount(hypothecationChargesInput)
    val rtoValue: Double get() = if (includeRto) IndianCurrencyFormatter.parseAmount(rtoInput) else 0.0
    val insuranceValue: Double get() = if (includeInsurance) IndianCurrencyFormatter.parseAmount(insuranceInput) else 0.0
    val accessoriesValue: Double get() = if (includeAccessories) IndianCurrencyFormatter.parseAmount(accessoriesInput) else 0.0
    val extendedWarrantyValue: Double get() = if (includeExtendedWarranty) IndianCurrencyFormatter.parseAmount(extendedWarrantyInput) else 0.0
    val otherChargesValue: Double get() = if (includeOtherCharges) IndianCurrencyFormatter.parseAmount(otherChargesInput) else 0.0
    val additionalChargesValue: Double get() = if (includeAdditionalCharges) IndianCurrencyFormatter.parseAmount(additionalChargesInput) else 0.0
    val discountValue: Double get() = IndianCurrencyFormatter.parseAmount(discountInput)

    val grossTotal: Double
        get() = exShowroomValue + roadTaxValue + registrationChargesValue + hcrpChargesValue +
            hypothecationChargesValue + rtoValue + insuranceValue + accessoriesValue +
            extendedWarrantyValue + otherChargesValue + additionalChargesValue

    val totalOnRoadPrice: Double
        get() = (grossTotal - discountValue).coerceAtLeast(0.0)

    val downPaymentValue: Double get() = IndianCurrencyFormatter.parseAmount(downPaymentInput)
    val loanAmountValue: Double get() = IndianCurrencyFormatter.parseAmount(loanAmountInput)
    val interestRateValue: Double get() = interestRateInput.toDoubleOrNull()?.coerceIn(0.0, 48.0) ?: 0.0
    val tenureMonthsValue: Int get() = tenureMonthsInput.toIntOrNull()?.coerceIn(1, 120) ?: 0
    val processingFeeValue: Double get() = IndianCurrencyFormatter.parseAmount(processingFeeInput)

    val indicativeMonthlyEmi: Double
        get() = if (!includeFinance) 0.0 else {
            EmiCalculator.calculateReducingBalanceEmi(
                loanAmount = loanAmountValue,
                annualInterestRatePercent = interestRateValue,
                tenureMonths = tenureMonthsValue
            ).monthlyEmi
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class QuotationBuilderViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SvanamApplication
    private val repository = app.repository

    private val _draft = MutableStateFlow(QuotationDraftState())
    val draft: StateFlow<QuotationDraftState> = _draft.asStateFlow()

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

    fun startFreshQuotation() {
        viewModelScope.launch {
            val settings = repository.getSettingsOnce()
            val qtnNo = repository.generateUniqueQuotationNumber()
            selectedMfgId.value = null
            selectedModelId.value = null
            selectedVariantId.value = null
            _draft.value = QuotationDraftState(
                quotationNumber = qtnNo,
                quotationDateMillis = System.currentTimeMillis(),
                validityDays = settings.defaultValidityDays,
                includeFinance = settings.defaultShowFinance,
                termsText = settings.defaultTerms,
                layoutStyle = runCatching { QuotationLayoutStyle.valueOf(settings.defaultLayout) }
                    .getOrDefault(QuotationLayoutStyle.CLASSIC),
                followUpDays = settings.defaultFollowUpDays.coerceIn(1, 30)
            )
        }
    }

    fun loadExistingQuotationForEdit(quotationId: Long) {
        viewModelScope.launch {
            val q = repository.getQuotationById(quotationId) ?: return@launch
            // Attempt non-destructive resolution of parent entities so dropdowns remain populated
            // while NEVER altering saved quotation snapshots or price values.
            val allMfgs = repository.observeManufacturers().first()
            val matchedMfg = allMfgs.firstOrNull { it.name.equals(q.snapshotManufacturer, ignoreCase = true) }
            val matchedModel = if (matchedMfg != null) {
                repository.observeModels(matchedMfg.id).first()
                    .firstOrNull { it.name.equals(q.snapshotModel, ignoreCase = true) }
            } else null
            val matchedVariant = if (matchedModel != null) {
                repository.observeVariants(matchedModel.id).first()
                    .firstOrNull { it.name.equals(q.snapshotVariant, ignoreCase = true) }
            } else null
            val matchedColour = if (matchedVariant != null) {
                repository.observeColours(matchedVariant.id).first()
                    .firstOrNull { it.name.equals(q.snapshotColour, ignoreCase = true) }
            } else null

            selectedMfgId.value = matchedMfg?.id
            selectedModelId.value = matchedModel?.id
            selectedVariantId.value = matchedVariant?.id

            val validDays = q.validityDateMillis?.let {
                ((it - q.quotationDateMillis) / 86_400_000L).toInt().coerceAtLeast(1)
            } ?: 7
            _draft.value = QuotationDraftState(
                editingQuotationId = q.id,
                quotationNumber = q.quotationNumber,
                currentStep = 2,
                selectedManufacturer = matchedMfg,
                selectedModel = matchedModel,
                selectedVariant = matchedVariant,
                selectedColour = matchedColour,
                manufacturerName = q.snapshotManufacturer,
                modelName = q.snapshotModel,
                variantName = q.snapshotVariant,
                colourName = q.snapshotColour,
                colourHex = q.snapshotColourHex,
                vehicleType = q.snapshotVehicleType,
                fuelType = q.snapshotFuelType,
                specSummary = q.snapshotSpecSummary,
                vehicleImagePath = q.snapshotVehicleImagePath,
                vehicleImageUrl = q.snapshotVehicleImageUrl,
                customerName = q.snapshotCustomerName,
                customerMobile = q.snapshotCustomerMobile,
                customerAddress = q.snapshotCustomerAddress,
                salespersonName = q.salespersonName,
                quotationDateMillis = q.quotationDateMillis,
                validityDays = validDays,
                photoOption = runCatching { QuotationPhotoOption.valueOf(q.photoOption) }
                    .getOrDefault(QuotationPhotoOption.NONE),
                buyerPhotoPath = q.buyerPhotoPath,
                buyerPhotoPermissionGranted = q.buyerPhotoPermissionGranted,
                buyerPhotoPermissionTimestamp = q.buyerPhotoPermissionTimestamp,
                exShowroomInput = formatEditableNumber(q.exShowroomPrice),
                roadTaxInput = formatEditableNumber(q.roadTax),
                registrationChargesInput = formatEditableNumber(q.registrationCharges),
                hcrpChargesInput = formatEditableNumber(q.hcrpCharges),
                hypothecationChargesInput = formatEditableNumber(q.hypothecationCharges),
                includeRto = q.includeRto,
                rtoInput = formatEditableNumber(q.rtoCharges),
                includeInsurance = q.includeInsurance,
                insuranceInput = formatEditableNumber(q.insuranceCharges),
                includeAccessories = q.includeAccessories,
                accessoriesInput = formatEditableNumber(q.accessoriesCharges),
                includeExtendedWarranty = q.includeExtendedWarranty,
                extendedWarrantyInput = formatEditableNumber(q.extendedWarrantyCharges),
                includeOtherCharges = q.includeOtherCharges,
                otherChargesLabel = q.otherChargesLabel,
                otherChargesInput = formatEditableNumber(q.otherCharges),
                includeAdditionalCharges = q.includeAdditionalCharges,
                additionalChargesLabel = q.additionalChargesLabel,
                additionalChargesInput = formatEditableNumber(q.additionalCharges),
                discountInput = formatEditableNumber(q.discountAmount),
                isProvisionalEstimate = q.isProvisionalEstimate,
                includeFinance = q.includeFinance,
                downPaymentInput = formatEditableNumber(q.downPayment),
                loanAmountInput = formatEditableNumber(q.loanAmount),
                interestRateInput = if (q.interestRateAnnual > 0) q.interestRateAnnual.toString() else "9.5",
                tenureMonthsInput = if (q.tenureMonths > 0) q.tenureMonths.toString() else "36",
                processingFeeInput = formatEditableNumber(q.processingFee),
                termsText = q.termsText,
                layoutStyle = runCatching { QuotationLayoutStyle.valueOf(q.layoutStyle) }
                    .getOrDefault(QuotationLayoutStyle.CLASSIC)
            )
        }
    }

    private fun formatEditableNumber(value: Double): String {
        if (value <= 0.0) return ""
        val longVal = value.toLong()
        return if (value == longVal.toDouble()) longVal.toString() else value.toString()
    }

    fun setFuelFilter(filter: FuelFilter) {
        _draft.update { it.copy(fuelFilter = filter) }
    }

    fun setManufacturerSearch(query: String) {
        _draft.update { it.copy(manufacturerSearch = query) }
    }

    fun setStep(step: Int) {
        _draft.update { it.copy(currentStep = step.coerceIn(0, 3), validationError = null) }
    }

    fun selectManufacturer(mfg: ManufacturerEntity) {
        val changed = _draft.value.selectedManufacturer?.id != mfg.id ||
            !_draft.value.manufacturerName.equals(mfg.name, ignoreCase = true)
        selectedMfgId.value = mfg.id
        if (changed) {
            selectedModelId.value = null
            selectedVariantId.value = null
            _draft.update {
                it.copy(
                    selectedManufacturer = mfg,
                    selectedModel = null,
                    selectedVariant = null,
                    selectedColour = null,
                    manufacturerName = mfg.name,
                    modelName = "",
                    variantName = "",
                    colourName = "",
                    colourHex = "#1F2937",
                    specSummary = "",
                    vehicleImagePath = "",
                    vehicleImageUrl = "",
                    validationError = null
                )
            }
        } else {
            _draft.update { it.copy(selectedManufacturer = mfg, manufacturerName = mfg.name, validationError = null) }
        }
    }

    fun selectModel(model: VehicleModelEntity) {
        if (model.availabilityStatus == AvailabilityStatus.DISCONTINUED.name ||
            model.availabilityStatus == AvailabilityStatus.UPCOMING.name
        ) {
            _draft.update {
                it.copy(
                    validationError = "${model.name} is marked ${model.availabilityStatus.lowercase()}. Only currently available models can be quoted."
                )
            }
            return
        }
        val changed = _draft.value.selectedModel?.id != model.id ||
            !_draft.value.modelName.equals(model.name, ignoreCase = true)
        selectedModelId.value = model.id
        if (changed) {
            selectedVariantId.value = null
            _draft.update {
                it.copy(
                    selectedModel = model,
                    selectedVariant = null,
                    selectedColour = null,
                    modelName = model.name,
                    variantName = "",
                    colourName = "",
                    colourHex = "#1F2937",
                    specSummary = "",
                    vehicleType = model.vehicleType,
                    fuelType = model.fuelType,
                    vehicleImagePath = model.localImagePath,
                    vehicleImageUrl = model.imageUrl,
                    validationError = null
                )
            }
        } else {
            _draft.update {
                it.copy(
                    selectedModel = model,
                    modelName = model.name,
                    vehicleType = model.vehicleType,
                    fuelType = model.fuelType,
                    validationError = null
                )
            }
        }
    }

    fun selectVariant(variant: VehicleVariantEntity) {
        val changed = _draft.value.selectedVariant?.id != variant.id ||
            !_draft.value.variantName.equals(variant.name, ignoreCase = true)
        selectedVariantId.value = variant.id
        _draft.update {
            it.copy(
                selectedVariant = variant,
                selectedColour = if (changed) null else it.selectedColour,
                variantName = variant.name,
                colourName = if (changed) "" else it.colourName,
                colourHex = if (changed) "#1F2937" else it.colourHex,
                specSummary = variant.specSummary,
                exShowroomInput = if (changed && variant.referenceExShowroomInr > 0) {
                    variant.referenceExShowroomInr.toLong().toString()
                } else it.exShowroomInput,
                validationError = null
            )
        }
    }

    fun selectColour(colour: VehicleColourEntity) {
        val modelPath = _draft.value.selectedModel?.localImagePath.orEmpty()
        val modelUrl = _draft.value.selectedModel?.imageUrl.orEmpty()
        _draft.update {
            it.copy(
                selectedColour = colour,
                colourName = colour.name,
                colourHex = colour.hexCode,
                vehicleImagePath = colour.localImagePath.ifBlank { modelPath },
                vehicleImageUrl = colour.imageUrl.ifBlank { modelUrl },
                validationError = null
            )
        }
    }

    fun attachLocalManufacturerLogoFromUri(uri: Uri) {
        val mfg = _draft.value.selectedManufacturer ?: return
        viewModelScope.launch {
            val savedPath = LocalMediaStorage.saveOptimizedImageFromUri(app, uri, "mfg_logo", 512) ?: return@launch
            repository.updateManufacturerLocalLogo(mfg, savedPath)
            _draft.update { it.copy(selectedManufacturer = mfg.copy(localLogoPath = savedPath)) }
        }
    }

    fun attachLocalVehiclePhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = LocalMediaStorage.saveOptimizedImageFromUri(app, uri, "veh") ?: return@launch
            val current = _draft.value
            val colour = current.selectedColour
            val model = current.selectedModel
            if (colour != null) {
                repository.updateColourLocalPhoto(colour, savedPath)
                _draft.update { it.copy(selectedColour = colour.copy(localImagePath = savedPath), vehicleImagePath = savedPath) }
            } else if (model != null) {
                repository.updateModelLocalPhoto(model, savedPath)
                _draft.update { it.copy(selectedModel = model.copy(localImagePath = savedPath), vehicleImagePath = savedPath) }
            } else {
                _draft.update { it.copy(vehicleImagePath = savedPath) }
            }
        }
    }

    fun applyCustomer(customer: CustomerEntity) {
        _draft.update {
            it.copy(
                customerName = customer.name,
                customerMobile = customer.mobile,
                customerAddress = customer.address,
                validationError = null
            )
        }
    }

    fun updateDraft(transform: (QuotationDraftState) -> QuotationDraftState) {
        _draft.update { transform(it).copy(validationError = null) }
    }

    fun setBuyerPhotoPermission(granted: Boolean) {
        _draft.update {
            if (granted) {
                it.copy(
                    buyerPhotoPermissionGranted = true,
                    buyerPhotoPermissionTimestamp = System.currentTimeMillis(),
                    validationError = null
                )
            } else {
                LocalMediaStorage.deleteLocalFileIfInternal(app, it.buyerPhotoPath)
                it.copy(
                    buyerPhotoPermissionGranted = false,
                    buyerPhotoPermissionTimestamp = null,
                    buyerPhotoPath = "",
                    validationError = null
                )
            }
        }
    }

    fun attachBuyerPhotoFromUri(uri: Uri) {
        if (!_draft.value.buyerPhotoPermissionGranted) return
        viewModelScope.launch {
            val savedPath = LocalMediaStorage.saveOptimizedImageFromUri(app, uri, "buyer")
            if (savedPath != null) {
                _draft.update { it.copy(buyerPhotoPath = savedPath, validationError = null) }
            }
        }
    }

    fun attachBuyerPhotoFromTempFile(file: File) {
        if (!_draft.value.buyerPhotoPermissionGranted) {
            file.delete()
            return
        }
        viewModelScope.launch {
            val savedPath = LocalMediaStorage.saveOptimizedImageFromFile(app, file, "buyer")
            file.delete()
            if (savedPath != null) {
                _draft.update { it.copy(buyerPhotoPath = savedPath, validationError = null) }
            }
        }
    }

    fun removeBuyerPhoto() {
        val currentPath = _draft.value.buyerPhotoPath
        LocalMediaStorage.deleteLocalFileIfInternal(app, currentPath)
        _draft.update { it.copy(buyerPhotoPath = "") }
    }

    fun recalculateLoanAmountFromDownPayment() {
        val state = _draft.value
        val loan = (state.totalOnRoadPrice - state.downPaymentValue).coerceAtLeast(0.0)
        _draft.update {
            it.copy(loanAmountInput = if (loan > 0) loan.toLong().toString() else "0")
        }
    }

    // Duplicate-safe manual catalogue additions inside Quotation Builder
    fun addCustomManufacturer(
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
            }.onFailure { err ->
                _draft.update { it.copy(validationError = err.message) }
            }
            onResult(result)
        }
    }

    fun addCustomModel(
        name: String,
        vehicleType: String,
        fuelType: String,
        onResult: (Result<VehicleModelEntity>) -> Unit = {}
    ) {
        val mfg = _draft.value.selectedManufacturer
        if (mfg == null) {
            val err = IllegalStateException("Please select a manufacturer first.")
            _draft.update { it.copy(validationError = err.message) }
            onResult(Result.failure(err))
            return
        }
        viewModelScope.launch {
            val result = repository.addCustomModel(mfg.id, name, vehicleType, fuelType)
            result.onSuccess { added ->
                selectModel(added)
            }.onFailure { err ->
                _draft.update { it.copy(validationError = err.message) }
            }
            onResult(result)
        }
    }

    fun addCustomVariant(
        name: String,
        exShowroom: Double,
        spec: String,
        onResult: (Result<VehicleVariantEntity>) -> Unit = {}
    ) {
        val model = _draft.value.selectedModel
        if (model == null) {
            val err = IllegalStateException("Please select a model first.")
            _draft.update { it.copy(validationError = err.message) }
            onResult(Result.failure(err))
            return
        }
        viewModelScope.launch {
            val result = repository.addCustomVariant(model.id, name, exShowroom, spec)
            result.onSuccess { added ->
                selectVariant(added)
            }.onFailure { err ->
                _draft.update { it.copy(validationError = err.message) }
            }
            onResult(result)
        }
    }

    fun addCustomColour(
        name: String,
        hexCode: String,
        onResult: (Result<VehicleColourEntity>) -> Unit = {}
    ) {
        val variant = _draft.value.selectedVariant
        if (variant == null) {
            val err = IllegalStateException("Please select a variant first.")
            _draft.update { it.copy(validationError = err.message) }
            onResult(Result.failure(err))
            return
        }
        viewModelScope.launch {
            val result = repository.addCustomColour(variant.id, name, hexCode)
            result.onSuccess { added ->
                selectColour(added)
            }.onFailure { err ->
                _draft.update { it.copy(validationError = err.message) }
            }
            onResult(result)
        }
    }

    fun validateStep(step: Int): String? {
        val d = _draft.value
        return when (step) {
            0 -> {
                if (d.manufacturerName.isBlank() || d.modelName.isBlank() || d.variantName.isBlank() || d.colourName.isBlank()) {
                    "Please select Manufacturer, Model, Variant, and Colour."
                } else null
            }
            1 -> {
                when {
                    d.customerName.isBlank() -> "Please enter customer name."
                    d.customerMobile.isBlank() || !IndianCurrencyFormatter.isValidIndianMobile(d.customerMobile) ->
                        "Please enter a valid 10-digit Indian mobile number."
                    else -> null
                }
            }
            2 -> {
                when {
                    d.exShowroomValue <= 0.0 -> "Please enter a valid Ex-Showroom price."
                    d.discountValue > d.grossTotal -> "Discount cannot exceed total charges."
                    d.includeFinance && d.loanAmountValue <= 0.0 -> "Please enter a valid loan amount or turn off Finance."
                    else -> null
                }
            }
            else -> null
        }
    }

    fun saveAndGeneratePdf(onResult: (Result<QuotationEntity>) -> Unit) {
        val state = _draft.value
        if (state.isSaving) return

        val error = validateStep(0) ?: validateStep(1) ?: validateStep(2)
        if (error != null) {
            _draft.update { it.copy(validationError = error) }
            onResult(Result.failure(IllegalArgumentException(error)))
            return
        }

        _draft.update { it.copy(isSaving = true, validationError = null) }
        viewModelScope.launch {
            try {
                val effectivePhotoOption = when {
                    state.photoOption == QuotationPhotoOption.VEHICLE_AND_BUYER &&
                        (!state.buyerPhotoPermissionGranted || state.buyerPhotoPath.isBlank()) -> {
                        if (state.vehicleImagePath.isNotBlank()) QuotationPhotoOption.VEHICLE_ONLY else QuotationPhotoOption.NONE
                    }
                    else -> state.photoOption
                }

                val validityMillis = if (state.validityDays > 0) {
                    state.quotationDateMillis + state.validityDays * 86_400_000L
                } else null

                val entity = QuotationEntity(
                    id = state.editingQuotationId,
                    quotationNumber = state.quotationNumber.ifBlank { repository.generateUniqueQuotationNumber() },
                    snapshotCustomerName = state.customerName.trim(),
                    snapshotCustomerMobile = IndianCurrencyFormatter.normalizeIndianMobile(state.customerMobile),
                    snapshotCustomerAddress = state.customerAddress.trim(),
                    salespersonName = state.salespersonName.trim(),
                    quotationDateMillis = state.quotationDateMillis,
                    validityDateMillis = validityMillis,
                    snapshotManufacturer = state.manufacturerName,
                    snapshotModel = state.modelName,
                    snapshotVariant = state.variantName,
                    snapshotColour = state.colourName,
                    snapshotColourHex = state.colourHex,
                    snapshotVehicleType = state.vehicleType,
                    snapshotFuelType = state.fuelType,
                    snapshotSpecSummary = state.specSummary,
                    snapshotVehicleImagePath = state.vehicleImagePath,
                    snapshotVehicleImageUrl = state.vehicleImageUrl,
                    photoOption = effectivePhotoOption.name,
                    buyerPhotoPath = if (effectivePhotoOption == QuotationPhotoOption.VEHICLE_AND_BUYER) state.buyerPhotoPath else "",
                    buyerPhotoPermissionGranted = effectivePhotoOption == QuotationPhotoOption.VEHICLE_AND_BUYER && state.buyerPhotoPermissionGranted,
                    buyerPhotoPermissionTimestamp = if (effectivePhotoOption == QuotationPhotoOption.VEHICLE_AND_BUYER) state.buyerPhotoPermissionTimestamp else null,
                    exShowroomPrice = state.exShowroomValue,
                    roadTax = state.roadTaxValue,
                    registrationCharges = state.registrationChargesValue,
                    hcrpCharges = state.hcrpChargesValue,
                    hypothecationCharges = state.hypothecationChargesValue,
                    includeRto = state.includeRto,
                    rtoCharges = state.rtoValue,
                    includeInsurance = state.includeInsurance,
                    insuranceCharges = state.insuranceValue,
                    includeAccessories = state.includeAccessories,
                    accessoriesCharges = state.accessoriesValue,
                    includeExtendedWarranty = state.includeExtendedWarranty,
                    extendedWarrantyCharges = state.extendedWarrantyValue,
                    includeOtherCharges = state.includeOtherCharges,
                    otherChargesLabel = state.otherChargesLabel,
                    otherCharges = state.otherChargesValue,
                    includeAdditionalCharges = state.includeAdditionalCharges,
                    additionalChargesLabel = state.additionalChargesLabel,
                    additionalCharges = state.additionalChargesValue,
                    discountAmount = state.discountValue,
                    totalOnRoadPrice = state.totalOnRoadPrice,
                    isProvisionalEstimate = state.isProvisionalEstimate,
                    includeFinance = state.includeFinance,
                    downPayment = state.downPaymentValue,
                    loanAmount = state.loanAmountValue,
                    interestRateAnnual = state.interestRateValue,
                    tenureMonths = state.tenureMonthsValue,
                    processingFee = state.processingFeeValue,
                    calculatedMonthlyEmi = state.indicativeMonthlyEmi,
                    termsText = state.termsText,
                    layoutStyle = state.layoutStyle.name,
                    status = QuotationStatus.SENT.name
                )

                val followUpDays = if (state.scheduleFollowUp && state.editingQuotationId == 0L) state.followUpDays else null
                val result = repository.saveQuotationAndGeneratePdf(app, entity, followUpDays)
                _draft.update { it.copy(isSaving = false) }
                onResult(result)
            } catch (e: Exception) {
                _draft.update { it.copy(isSaving = false, validationError = e.message) }
                onResult(Result.failure(e))
            }
        }
    }
}
