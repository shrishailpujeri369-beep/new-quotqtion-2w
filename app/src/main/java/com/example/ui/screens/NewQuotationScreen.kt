package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.QuotationEntity
import com.example.ui.components.PriceDisplayText
import com.example.ui.viewmodel.QuotationBuilderViewModel
import com.example.util.IndianCurrencyFormatter

@Composable
fun NewQuotationScreen(
    builderViewModel: QuotationBuilderViewModel,
    existingCustomers: List<CustomerEntity>,
    onShowMessage: (String, Boolean) -> Unit,
    onQuotationSaved: (QuotationEntity) -> Unit
) {
    val draft by builderViewModel.draft.collectAsStateWithLifecycle()
    val manufacturers by builderViewModel.manufacturers.collectAsStateWithLifecycle()
    val models by builderViewModel.modelsForSelectedMfg.collectAsStateWithLifecycle()
    val variants by builderViewModel.variantsForSelectedModel.collectAsStateWithLifecycle()
    val colours by builderViewModel.coloursForSelectedVariant.collectAsStateWithLifecycle()

    val stepTitles = listOf("1. Vehicle", "2. Customer", "3. Pricing", "4. Review")

    BackHandler(enabled = draft.currentStep > 0) {
        builderViewModel.setStep(draft.currentStep - 1)
    }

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
            // Top Step Indicator Bar
            Surface(
                tonalElevation = 2.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (draft.editingQuotationId == 0L) "New Price Quotation" else "Edit Quotation ${draft.quotationNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (draft.totalOnRoadPrice > 0.0) {
                            PriceDisplayText(
                                amountText = IndianCurrencyFormatter.formatInr(draft.totalOnRoadPrice),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        stepTitles.forEachIndexed { index, title ->
                            val isActive = draft.currentStep == index
                            val isPast = index < draft.currentStep
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isActive -> MaterialTheme.colorScheme.primary
                                    isPast -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        if (index <= draft.currentStep || builderViewModel.validateStep(draft.currentStep) == null) {
                                            builderViewModel.setStep(index)
                                        }
                                    }
                                    .testTag("step_tab_$index")
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isActive -> MaterialTheme.colorScheme.onPrimary
                                        isPast -> MaterialTheme.colorScheme.onPrimaryContainer
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Step Validation Error Banner
            draft.validationError?.let { err ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Scrollable Step Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                when (draft.currentStep) {
                    0 -> QuotationStep1Vehicle(
                        draft = draft,
                        manufacturers = manufacturers,
                        models = models,
                        variants = variants,
                        colours = colours,
                        viewModel = builderViewModel
                    )
                    1 -> QuotationStep2CustomerAndPhoto(
                        draft = draft,
                        existingCustomers = existingCustomers,
                        viewModel = builderViewModel,
                        onShowMessage = { msg -> onShowMessage(msg, false) }
                    )
                    2 -> QuotationStep3PricingAndEmi(
                        draft = draft,
                        viewModel = builderViewModel
                    )
                    3 -> QuotationStep4ReviewAndSave(
                        draft = draft,
                        viewModel = builderViewModel,
                        onSaveAndGeneratePdf = {
                            builderViewModel.saveAndGeneratePdf { result ->
                                result.onSuccess { saved ->
                                    onShowMessage("Quotation ${saved.quotationNumber} saved & PDF ready.", false)
                                    onQuotationSaved(saved)
                                }.onFailure { err ->
                                    onShowMessage(err.message ?: "Failed to save quotation.", true)
                                }
                            }
                        }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Bottom Step Navigation Bar
            if (draft.currentStep < 3) {
                Surface(
                    tonalElevation = 3.dp,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (draft.currentStep > 0) {
                            OutlinedButton(
                                onClick = { builderViewModel.setStep(draft.currentStep - 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("step_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Back")
                            }
                        }
                        Button(
                            onClick = {
                                val error = builderViewModel.validateStep(draft.currentStep)
                                if (error != null) {
                                    builderViewModel.updateDraft { it.copy(validationError = error) }
                                } else {
                                    builderViewModel.setStep(draft.currentStep + 1)
                                }
                            },
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .testTag("step_next_button")
                        ) {
                            Text("Next Step")
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }
            } else {
                Surface(
                    tonalElevation = 2.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { builderViewModel.setStep(2) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Back to Pricing")
                        }
                    }
                }
            }
        }
    }
}
