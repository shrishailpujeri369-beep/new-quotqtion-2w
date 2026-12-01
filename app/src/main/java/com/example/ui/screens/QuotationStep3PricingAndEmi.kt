package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.components.PriceDisplayText
import com.example.ui.theme.ShowroomAmberBright
import com.example.ui.theme.ShowroomNavy
import com.example.ui.viewmodel.QuotationBuilderViewModel
import com.example.ui.viewmodel.QuotationDraftState
import com.example.util.IndianCurrencyFormatter

@Composable
fun QuotationStep3PricingAndEmi(
    draft: QuotationDraftState,
    viewModel: QuotationBuilderViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Vehicle Price Breakup (Separate Editable Heads)",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "Enter each charge under its own heading. Government charges may be fixed or percentage-based; insurance, HSRP and dealer items vary. Verify the actual amount for this vehicle and RTO before sharing.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Ex-Showroom Price (always included)
        OutlinedTextField(
            value = draft.exShowroomInput,
            onValueChange = { raw ->
                val clean = sanitizeNumberInput(raw)
                viewModel.updateDraft { it.copy(exShowroomInput = clean) }
            },
            label = { Text("Ex-Showroom Price *") },
            prefix = { Text("₹ ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("price_ex_showroom_input")
        )

        // Separate statutory pricing headings matching the Hubli reference quotation.
        OutlinedTextField(
            value = draft.roadTaxInput,
            onValueChange = { v -> viewModel.updateDraft { it.copy(roadTaxInput = sanitizeNumberInput(v)) } },
            label = { Text("Karnataka Lifetime Road Tax") },
            supportingText = { Text("Variable: based on applicable Karnataka tax rate, vehicle category and taxable value. Verify before entry; editable.") },
            prefix = { Text("₹ ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("price_road_tax_input")
        )
        OutlinedTextField(
            value = draft.registrationChargesInput,
            onValueChange = { v -> viewModel.updateDraft { it.copy(registrationChargesInput = sanitizeNumberInput(v)) } },
            label = { Text("Registration Fee") },
            supportingText = { Text("Government-prescribed fee; generally fixed by vehicle class. Confirm current RTO amount.") },
            prefix = { Text("₹ ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("price_registration_input")
        )
        OutlinedTextField(
            value = draft.hcrpChargesInput,
            onValueChange = { v -> viewModel.updateDraft { it.copy(hcrpChargesInput = sanitizeNumberInput(v)) } },
            label = { Text("HSRP / Number Plate Charges") },
            supportingText = { Text("Varies by authorised supplier/OEM and applicable fitment charges. Enter actual amount.") },
            prefix = { Text("₹ ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("price_hcrp_input")
        )
        OutlinedTextField(
            value = draft.hypothecationChargesInput,
            onValueChange = { v -> viewModel.updateDraft { it.copy(hypothecationChargesInput = sanitizeNumberInput(v)) } },
            label = { Text("Hypothecation Endorsement Fee") },
            supportingText = { Text("Only when financed. Government fee is prescribed; verify current amount and any separate lender charge.") },
            prefix = { Text("₹ ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("price_hypothecation_input")
        )

        // Show only for quotations created with the older combined RTO field.
        if (draft.rtoInput.isNotBlank()) {
            OptionalChargeRow(
                checked = draft.includeRto,
                onCheckedChange = { c -> viewModel.updateDraft { it.copy(includeRto = c) } },
                label = "Previously Saved RTO Charge",
                amountInput = draft.rtoInput,
                onAmountChange = { v -> viewModel.updateDraft { it.copy(rtoInput = sanitizeNumberInput(v)) } },
                testTag = "price_legacy_rto_input"
            )
        }

        // Insurance (Toggleable & Editable)
        OptionalChargeRow(
            checked = draft.includeInsurance,
            onCheckedChange = { c -> viewModel.updateDraft { it.copy(includeInsurance = c) } },
            label = "Insurance Premium",
            amountInput = draft.insuranceInput,
            onAmountChange = { v -> viewModel.updateDraft { it.copy(insuranceInput = sanitizeNumberInput(v)) } },
            testTag = "price_insurance_input"
        )

        // Accessories (Optional)
        OptionalChargeRow(
            checked = draft.includeAccessories,
            onCheckedChange = { c -> viewModel.updateDraft { it.copy(includeAccessories = c) } },
            label = "Accessories",
            amountInput = draft.accessoriesInput,
            onAmountChange = { v -> viewModel.updateDraft { it.copy(accessoriesInput = sanitizeNumberInput(v)) } },
            testTag = "price_accessories_input"
        )

        // Extended Warranty (Optional)
        OptionalChargeRow(
            checked = draft.includeExtendedWarranty,
            onCheckedChange = { c -> viewModel.updateDraft { it.copy(includeExtendedWarranty = c) } },
            label = "Extended Warranty",
            amountInput = draft.extendedWarrantyInput,
            onAmountChange = { v -> viewModel.updateDraft { it.copy(extendedWarrantyInput = sanitizeNumberInput(v)) } },
            testTag = "price_warranty_input"
        )

        // Other Charges (Optional with custom label)
        OptionalLabeledChargeRow(
            checked = draft.includeOtherCharges,
            onCheckedChange = { c -> viewModel.updateDraft { it.copy(includeOtherCharges = c) } },
            title = "Dealer / Documentation Charge (only if applicable)",
            customLabel = draft.otherChargesLabel,
            onCustomLabelChange = { lbl -> viewModel.updateDraft { it.copy(otherChargesLabel = lbl) } },
            amountInput = draft.otherChargesInput,
            onAmountChange = { v -> viewModel.updateDraft { it.copy(otherChargesInput = sanitizeNumberInput(v)) } }
        )

        // Additional Optional Charges
        OptionalLabeledChargeRow(
            checked = draft.includeAdditionalCharges,
            onCheckedChange = { c -> viewModel.updateDraft { it.copy(includeAdditionalCharges = c) } },
            title = "Karnataka Welfare Cess / Other Statutory Charge",
            customLabel = draft.additionalChargesLabel,
            onCustomLabelChange = { lbl -> viewModel.updateDraft { it.copy(additionalChargesLabel = lbl) } },
            amountInput = draft.additionalChargesInput,
            onAmountChange = { v -> viewModel.updateDraft { it.copy(additionalChargesInput = sanitizeNumberInput(v)) } }
        )

        // Discount
        OutlinedTextField(
            value = draft.discountInput,
            onValueChange = { v -> viewModel.updateDraft { it.copy(discountInput = sanitizeNumberInput(v)) } },
            label = { Text("Dealership Discount / Offer (Optional)") },
            prefix = { Text("- ₹ ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("price_discount_input")
        )

        // Provisional Estimate Toggle
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mark as Provisional Estimate", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Displays a note that RTO/Insurance are provisional until billing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = draft.isProvisionalEstimate,
                    onCheckedChange = { checked -> viewModel.updateDraft { it.copy(isProvisionalEstimate = checked) } }
                )
            }
        }

        // Live FINAL ON-ROAD QUOTATION AMOUNT Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ShowroomNavy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GRAND TOTAL",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFCBD5E1),
                        fontWeight = FontWeight.Bold
                    )
                    if (draft.discountValue > 0) {
                        Text(
                            text = "Includes discount of ${IndianCurrencyFormatter.formatInr(draft.discountValue)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF93C5FD)
                        )
                    }
                }
                PriceDisplayText(
                    amountText = IndianCurrencyFormatter.formatInr(draft.totalOnRoadPrice),
                    color = ShowroomAmberBright,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.testTag("final_on_road_amount_text")
                )
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        // Optional Finance / EMI Section
        Surface(
            shape = RoundedCornerShape(14.dp),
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
                        Text("Include Optional Finance / EMI", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Hide this completely if customer is paying full cash.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = draft.includeFinance,
                        onCheckedChange = { enabled ->
                            viewModel.updateDraft { d ->
                                val suggestedLoan = if (enabled && d.loanAmountInput.isBlank()) {
                                    (d.totalOnRoadPrice - d.downPaymentValue).coerceAtLeast(0.0).toLong().toString()
                                } else d.loanAmountInput
                                d.copy(includeFinance = enabled, loanAmountInput = suggestedLoan)
                            }
                        },
                        modifier = Modifier.testTag("include_finance_switch")
                    )
                }

                AnimatedVisibility(visible = draft.includeFinance) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 12.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = draft.downPaymentInput,
                                onValueChange = { v ->
                                    val clean = sanitizeNumberInput(v)
                                    viewModel.updateDraft { it.copy(downPaymentInput = clean) }
                                },
                                label = { Text("Down Payment") },
                                prefix = { Text("₹ ") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = draft.loanAmountInput,
                                onValueChange = { v ->
                                    val clean = sanitizeNumberInput(v)
                                    viewModel.updateDraft { it.copy(loanAmountInput = clean) }
                                },
                                label = { Text("Loan Amount") },
                                prefix = { Text("₹ ") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("emi_loan_amount_input")
                            )
                        }

                        OutlinedButton(
                            onClick = { viewModel.recalculateLoanAmountFromDownPayment() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Auto-fill Loan = On-Road Minus Down Payment")
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = draft.interestRateInput,
                                onValueChange = { v ->
                                    val clean = sanitizeNumberInput(v)
                                    viewModel.updateDraft { it.copy(interestRateInput = clean) }
                                },
                                label = { Text("Interest (% p.a.)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = draft.tenureMonthsInput,
                                onValueChange = { v ->
                                    val digits = v.filter { it.isDigit() }.take(3)
                                    viewModel.updateDraft { it.copy(tenureMonthsInput = digits) }
                                },
                                label = { Text("Finance Tenure (Months)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = draft.processingFeeInput,
                            onValueChange = { v ->
                                val clean = sanitizeNumberInput(v)
                                viewModel.updateDraft { it.copy(processingFeeInput = clean) }
                            },
                            label = { Text("Finance Processing Fee") },
                            prefix = { Text("₹ ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Indicative Monthly EMI",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    PriceDisplayText(
                                        amountText = "${IndianCurrencyFormatter.formatInr(draft.indicativeMonthlyEmi)} / mo",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.testTag("indicative_emi_text")
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Calculated using reducing-balance formula (${draft.interestRateValue}% p.a. for ${draft.tenureMonthsValue} months). Indicative only — not a confirmed lender offer.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionalChargeRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    amountInput: String,
    onAmountChange: (String) -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(modifier = Modifier.width(4.dp))
        OutlinedTextField(
            value = amountInput,
            onValueChange = onAmountChange,
            label = { Text(label) },
            prefix = { Text("₹ ") },
            enabled = checked,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .weight(1f)
                .testTag(testTag)
        )
    }
}

@Composable
private fun OptionalLabeledChargeRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    customLabel: String,
    onCustomLabelChange: (String) -> Unit,
    amountInput: String,
    onAmountChange: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
        AnimatedVisibility(visible = checked) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 4.dp)
            ) {
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = onCustomLabelChange,
                    label = { Text("Charge Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = onAmountChange,
                    label = { Text("Amount") },
                    prefix = { Text("₹ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun sanitizeNumberInput(raw: String): String {
    var dotSeen = false
    return buildString {
        for (c in raw) {
            if (c.isDigit()) append(c)
            else if (c == '.' && !dotSeen) {
                dotSeen = true
                append(c)
            }
        }
    }
}
