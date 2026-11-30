package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.QuotationEntity
import com.example.data.local.entity.QuotationStatus
import com.example.ui.components.PriceDisplayText
import com.example.ui.components.QuotationStatusBadge
import com.example.ui.theme.VerifiedEmerald
import com.example.util.IndianCurrencyFormatter

@Composable
fun QuotationsScreen(
    quotations: List<QuotationEntity>,
    onPreviewPdf: (QuotationEntity) -> Unit,
    onRegeneratePdf: (QuotationEntity) -> Unit,
    onShareWhatsApp: (QuotationEntity) -> Unit,
    onShareOther: (QuotationEntity) -> Unit,
    onPrintPdf: (QuotationEntity) -> Unit,
    onEditQuotation: (QuotationEntity) -> Unit,
    onScheduleFollowUp: (QuotationEntity, Int) -> Unit,
    onDeleteQuotation: (QuotationEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var activeDetailQuotation by remember { mutableStateOf<QuotationEntity?>(null) }
    var customerHistoryTarget by remember { mutableStateOf<QuotationEntity?>(null) }
    var deleteConfirmTarget by remember { mutableStateOf<QuotationEntity?>(null) }

    val filtered = remember(quotations, searchQuery, selectedFilter) {
        quotations.filter { q ->
            val matchesFilter = when (selectedFilter) {
                "ALL" -> true
                "CLOSED" -> q.status == QuotationStatus.PURCHASED_ELSEWHERE.name || q.status == QuotationStatus.CANCELLED.name
                else -> q.status == selectedFilter
            }
            val query = searchQuery.trim()
            val matchesQuery = query.isEmpty() ||
                q.snapshotCustomerName.contains(query, ignoreCase = true) ||
                q.snapshotCustomerMobile.contains(query, ignoreCase = true) ||
                q.quotationNumber.contains(query, ignoreCase = true) ||
                q.snapshotManufacturer.contains(query, ignoreCase = true) ||
                q.snapshotModel.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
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
            Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Saved Quotations (${quotations.size})", style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search name, mobile, quote no, model...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quotations_search_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val chips = listOf(
                            "ALL" to "All",
                            QuotationStatus.SENT.name to "Quoted",
                            QuotationStatus.INTERESTED.name to "Interested",
                            QuotationStatus.PURCHASED.name to "Purchased",
                            "CLOSED" to "Closed"
                        )
                        chips.forEach { (key, label) ->
                            FilterChip(
                                selected = selectedFilter == key,
                                onClick = { selectedFilter = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (quotations.isEmpty()) "No quotations saved yet" else "No matching quotations",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "All created quotations are stored safely on your device and accessible offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { quotation ->
                        QuotationListCard(
                            quotation = quotation,
                            onClick = { activeDetailQuotation = quotation },
                            onPreviewClick = { onPreviewPdf(quotation) },
                            onShareClick = { onShareWhatsApp(quotation) }
                        )
                    }
                }
            }
        }
    }

    // Detail & Actions Dialog
    activeDetailQuotation?.let { q ->
        AlertDialog(
            onDismissRequest = { activeDetailQuotation = null },
            title = {
                Column {
                    Text(q.quotationNumber, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${q.snapshotCustomerName} • ${q.snapshotCustomerMobile}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${q.snapshotManufacturer} ${q.snapshotModel} (${q.snapshotVariant})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Colour: ${q.snapshotColour} • ${q.snapshotFuelType}", style = MaterialTheme.typography.bodySmall)
                            Text("Date: ${IndianCurrencyFormatter.formatDate(q.quotationDateMillis)}", style = MaterialTheme.typography.bodySmall)
                            PriceDisplayText(amountText = IndianCurrencyFormatter.formatInr(q.totalOnRoadPrice))
                        }
                    }

                    Button(
                        onClick = {
                            activeDetailQuotation = null
                            onPreviewPdf(q)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open A4 PDF Preview")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                activeDetailQuotation = null
                                onShareWhatsApp(q)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WhatsApp")
                        }
                        OutlinedButton(
                            onClick = {
                                activeDetailQuotation = null
                                onShareOther(q)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                activeDetailQuotation = null
                                onPrintPdf(q)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Print")
                        }
                        OutlinedButton(
                            onClick = {
                                activeDetailQuotation = null
                                onEditQuotation(q)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(
                            onClick = {
                                activeDetailQuotation = null
                                onRegeneratePdf(q)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Regenerate PDF")
                        }
                        TextButton(
                            onClick = {
                                activeDetailQuotation = null
                                customerHistoryTarget = q
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Customer History")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        TextButton(
                            onClick = {
                                activeDetailQuotation = null
                                onScheduleFollowUp(q, 3)
                            }
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Follow-up in 3d")
                        }
                        TextButton(
                            onClick = {
                                activeDetailQuotation = null
                                deleteConfirmTarget = q
                            }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeDetailQuotation = null }) { Text("Close") }
            }
        )
    }

    // Customer Quotation History Dialog
    customerHistoryTarget?.let { target ->
        val history = remember(quotations, target) {
            quotations.filter {
                (target.customerId != null && it.customerId == target.customerId) ||
                    (target.snapshotCustomerMobile.isNotBlank() && it.snapshotCustomerMobile == target.snapshotCustomerMobile)
            }
        }
        AlertDialog(
            onDismissRequest = { customerHistoryTarget = null },
            title = { Text("History: ${target.snapshotCustomerName}") },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(260.dp)
                ) {
                    items(history, key = { it.id }) { item ->
                        Surface(
                            onClick = {
                                customerHistoryTarget = null
                                onPreviewPdf(item)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(item.quotationNumber, style = MaterialTheme.typography.labelLarge)
                                    Text(IndianCurrencyFormatter.formatDate(item.quotationDateMillis), style = MaterialTheme.typography.bodySmall)
                                }
                                Text("${item.snapshotManufacturer} ${item.snapshotModel} (${item.snapshotColour})", style = MaterialTheme.typography.bodySmall)
                                PriceDisplayText(amountText = IndianCurrencyFormatter.formatInr(item.totalOnRoadPrice), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { customerHistoryTarget = null }) { Text("Done") } }
        )
    }

    // Delete Confirmation Dialog
    deleteConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmTarget = null },
            title = { Text("Delete Quotation?") },
            text = {
                Text("Are you sure you want to permanently delete quotation ${target.quotationNumber} for ${target.snapshotCustomerName}?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteQuotation(target)
                        deleteConfirmTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun QuotationListCard(
    quotation: QuotationEntity,
    onClick: () -> Unit,
    onPreviewClick: () -> Unit,
    onShareClick: () -> Unit
) {
    val swatch = runCatching { Color(android.graphics.Color.parseColor(quotation.snapshotColourHex)) }
        .getOrDefault(MaterialTheme.colorScheme.primary)
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quotation_card_${quotation.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = quotation.quotationNumber,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                QuotationStatusBadge(quotation.status)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = quotation.snapshotCustomerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (quotation.snapshotCustomerMobile.isNotBlank()) {
                        Text(
                            text = quotation.snapshotCustomerMobile,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(swatch)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${quotation.snapshotManufacturer} ${quotation.snapshotModel} • ${quotation.snapshotVariant} (${quotation.snapshotColour})",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    PriceDisplayText(amountText = IndianCurrencyFormatter.formatInr(quotation.totalOnRoadPrice))
                    Text(
                        text = IndianCurrencyFormatter.formatDate(quotation.quotationDateMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onPreviewClick) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF")
                }
                TextButton(onClick = onShareClick) {
                    Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp), tint = VerifiedEmerald)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WhatsApp", color = VerifiedEmerald)
                }
            }
        }
    }
}
