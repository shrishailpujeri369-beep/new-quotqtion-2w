package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.QuotationPhotoOption
import com.example.ui.components.PriceDisplayText
import com.example.ui.theme.ShowroomAmberBright
import com.example.ui.viewmodel.QuotationBuilderViewModel
import com.example.ui.viewmodel.QuotationDraftState
import com.example.util.IndianCurrencyFormatter

@Composable
fun QuotationStep4ReviewAndSave(
    draft: QuotationDraftState,
    viewModel: QuotationBuilderViewModel,
    onSaveAndGeneratePdf: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Review Quotation Before Saving", style = MaterialTheme.typography.titleMedium)

        // Summary Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Quotation #${draft.quotationNumber}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = IndianCurrencyFormatter.formatDate(draft.quotationDateMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider()

                Text("Customer", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "${draft.customerName} • ${draft.customerMobile}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (draft.customerAddress.isNotBlank()) {
                    Text(draft.customerAddress, style = MaterialTheme.typography.bodySmall)
                }

                HorizontalDivider()

                Text("Vehicle", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "${draft.manufacturerName} ${draft.modelName} — ${draft.variantName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Colour: ${draft.colourName} • ${draft.vehicleType} (${draft.fuelType})",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Photo Option: ${draft.photoOption.label}" +
                        if (draft.photoOption == QuotationPhotoOption.VEHICLE_AND_BUYER) {
                            if (draft.buyerPhotoPermissionGranted) " (Permission Confirmed)" else " (Permission Not Granted — Excluded)"
                        } else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                SummaryPriceLine("Ex-Showroom Price", draft.exShowroomValue)
                if (draft.includeRto) SummaryPriceLine("Registration / RTO", draft.rtoValue)
                if (draft.includeInsurance) SummaryPriceLine("Insurance", draft.insuranceValue)
                if (draft.includeAccessories && draft.accessoriesValue > 0) SummaryPriceLine("Accessories", draft.accessoriesValue)
                if (draft.includeExtendedWarranty && draft.extendedWarrantyValue > 0) SummaryPriceLine("Extended Warranty", draft.extendedWarrantyValue)
                if (draft.includeOtherCharges && draft.otherChargesValue > 0) SummaryPriceLine(draft.otherChargesLabel, draft.otherChargesValue)
                if (draft.includeAdditionalCharges && draft.additionalChargesValue > 0) SummaryPriceLine(draft.additionalChargesLabel, draft.additionalChargesValue)
                if (draft.discountValue > 0) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Discount", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                        Text("- ${IndianCurrencyFormatter.formatInr(draft.discountValue)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FINAL ON-ROAD AMOUNT",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    PriceDisplayText(
                        amountText = IndianCurrencyFormatter.formatInr(draft.totalOnRoadPrice),
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                if (draft.includeFinance) {
                    Text(
                        text = "Indicative EMI: ${IndianCurrencyFormatter.formatInr(draft.indicativeMonthlyEmi)}/mo for ${draft.tenureMonthsValue} months @ ${draft.interestRateValue}% p.a.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Validity & Terms
        OutlinedTextField(
            value = draft.validityDays.toString(),
            onValueChange = { raw ->
                val days = raw.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 90) ?: 0
                viewModel.updateDraft { it.copy(validityDays = days) }
            },
            label = { Text("Quotation Validity (Days)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = draft.termsText,
            onValueChange = { v -> viewModel.updateDraft { it.copy(termsText = v) } },
            label = { Text("Quotation Terms & Conditions (Editable)") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth()
        )

        // Follow-up Reminder Toggle (Only for new quotations; existing follow-ups managed in Follow-ups tab)
        if (draft.editingQuotationId == 0L) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Schedule Follow-up Reminder", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Default suggested follow-up is 3–4 days after quotation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = draft.scheduleFollowUp,
                            onCheckedChange = { c -> viewModel.updateDraft { it.copy(scheduleFollowUp = c) } }
                        )
                    }
                    if (draft.scheduleFollowUp) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = draft.followUpDays.toString(),
                            onValueChange = { raw ->
                                val d = raw.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 30) ?: 3
                                viewModel.updateDraft { it.copy(followUpDays = d) }
                            },
                            label = { Text("Follow up after (days)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        Button(
            onClick = onSaveAndGeneratePdf,
            enabled = !draft.isSaving,
            colors = ButtonDefaults.buttonColors(
                containerColor = ShowroomAmberBright,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("generate_save_quotation_button")
        ) {
            if (draft.isSaving) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Generating PDF...")
            } else {
                Text(
                    text = if (draft.editingQuotationId == 0L) "Save & Generate Quotation PDF" else "Update & Regenerate PDF",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SummaryPriceLine(label: String, amount: Double) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(IndianCurrencyFormatter.formatInr(amount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}
