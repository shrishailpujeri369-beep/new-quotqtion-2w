package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.FollowUpEntity
import com.example.data.local.entity.FollowUpStatus
import com.example.ui.components.PriceDisplayText
import com.example.ui.theme.ShowroomAmber
import com.example.ui.theme.ShowroomAmberContainer
import com.example.ui.theme.VerifiedEmerald
import com.example.util.IndianCurrencyFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FollowUpsScreen(
    allFollowUps: List<FollowUpEntity>,
    onCallCustomer: (FollowUpEntity) -> Unit,
    onWhatsAppReminder: (FollowUpEntity) -> Unit,
    onUpdateStatus: (FollowUpEntity, FollowUpStatus, Int?) -> Unit,
    onCloseWithPrivacyChoice: (FollowUpEntity, FollowUpStatus, Boolean) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var rescheduleTarget by remember { mutableStateOf<FollowUpEntity?>(null) }
    var closeRecordTarget by remember { mutableStateOf<Pair<FollowUpEntity, FollowUpStatus>?>(null) }

    val pendingList = remember(allFollowUps) {
        allFollowUps.filter { it.status == FollowUpStatus.PENDING.name }
    }
    val completedList = remember(allFollowUps) {
        allFollowUps.filter { it.status != FollowUpStatus.PENDING.name }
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
                Column {
                    Text(
                        text = "Customer Follow-ups",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Pending (${pendingList.size})") }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("Completed (${completedList.size})") }
                        )
                    }
                }
            }

            val displayed = if (selectedTab == 0) pendingList else completedList
            if (displayed.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.NotificationsNone,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (selectedTab == 0) "No pending follow-ups" else "No completed follow-ups yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "You can schedule a 3–4 day follow-up automatically when creating a quotation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(displayed, key = { it.id }) { item ->
                        val isOverdue = item.status == FollowUpStatus.PENDING.name &&
                            item.scheduledDateMillis < System.currentTimeMillis()
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (isOverdue) ShowroomAmber else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("followup_card_${item.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.customerName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (item.customerMobile.isNotBlank()) {
                                            Text(
                                                text = item.customerMobile,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (item.quotationAmount > 0) {
                                        PriceDisplayText(amountText = IndianCurrencyFormatter.formatInr(item.quotationAmount))
                                    }
                                }

                                Text(
                                    text = item.vehicleSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isOverdue) ShowroomAmberContainer else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = if (item.status == FollowUpStatus.PENDING.name) {
                                            val dueText = IndianCurrencyFormatter.formatDate(item.scheduledDateMillis)
                                            if (isOverdue) "Follow-up Due ($dueText)" else "Scheduled: $dueText"
                                        } else {
                                            "Outcome: ${runCatching { FollowUpStatus.valueOf(item.status).label }.getOrDefault(item.status)}"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isOverdue) ShowroomAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }

                                if (item.customerMobile.isNotBlank() && item.status == FollowUpStatus.PENDING.name) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onCallCustomer(item) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Call")
                                        }
                                        Button(
                                            onClick = { onWhatsAppReminder(item) },
                                            colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("WhatsApp")
                                        }
                                    }
                                }

                                if (item.status == FollowUpStatus.PENDING.name) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilterChip(
                                            selected = false,
                                            onClick = { onUpdateStatus(item, FollowUpStatus.INTERESTED, null) },
                                            label = { Text("Interested") }
                                        )
                                        FilterChip(
                                            selected = false,
                                            onClick = { onUpdateStatus(item, FollowUpStatus.PURCHASED, null) },
                                            leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("Purchased") }
                                        )
                                        FilterChip(
                                            selected = false,
                                            onClick = { rescheduleTarget = item },
                                            leadingIcon = { Icon(Icons.Default.EventRepeat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("Reschedule") }
                                        )
                                        FilterChip(
                                            selected = false,
                                            onClick = { closeRecordTarget = item to FollowUpStatus.PURCHASED_ELSEWHERE },
                                            label = { Text("Purchased Elsewhere") }
                                        )
                                        FilterChip(
                                            selected = false,
                                            onClick = { closeRecordTarget = item to FollowUpStatus.CANCELLED },
                                            label = { Text("Cancelled") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Reschedule Dialog
    rescheduleTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { rescheduleTarget = null },
            title = { Text("Schedule Another Follow-up") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose when to follow up with ${target.customerName}:")
                    listOf(2, 3, 5, 7, 14).forEach { days ->
                        OutlinedButton(
                            onClick = {
                                onUpdateStatus(target, FollowUpStatus.PENDING, days)
                                rescheduleTarget = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("In $days days")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { rescheduleTarget = null }) { Text("Cancel") } }
        )
    }

    // Close Record & Personal Data Choice Dialog
    closeRecordTarget?.let { (target, finalStatus) ->
        AlertDialog(
            onDismissRequest = { closeRecordTarget = null },
            icon = { Icon(Icons.Default.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Close Record (${finalStatus.label})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose how to handle ${target.customerName}'s personal details:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "• Close Record Only: Marks the enquiry as ${finalStatus.label} and keeps the quotation and customer details in your local archive.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Close & Remove Personal Data (Keep Totals): Wipes customer name, mobile, address, and any buyer photo from active phone records, while retaining anonymized quotation price history.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Delete Completely: Permanently removes both the follow-up and quotation record from this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onUpdateStatus(target, finalStatus, null)
                            closeRecordTarget = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close Record (Keep Full History)")
                    }
                    OutlinedButton(
                        onClick = {
                            onCloseWithPrivacyChoice(target, finalStatus, true)
                            closeRecordTarget = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close & Remove Personal Data")
                    }
                    TextButton(
                        onClick = {
                            onCloseWithPrivacyChoice(target, finalStatus, false)
                            closeRecordTarget = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Delete Record & Personal Data Completely", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(
                        onClick = { closeRecordTarget = null },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Cancel")
                    }
                }
            }
        )
    }
}
