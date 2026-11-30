package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.remote.CatalogueSyncProgress
import com.example.data.repository.CatalogueStatusSnapshot
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldContainer
import com.example.ui.viewmodel.InitialSetupStage

@Composable
fun CatalogueSetupScreen(
    setupStage: InitialSetupStage,
    syncProgress: CatalogueSyncProgress,
    catalogueStatus: CatalogueStatusSnapshot,
    onRetryDownload: () -> Unit,
    onCompleteSetup: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = when (setupStage) {
                        InitialSetupStage.DOWNLOAD_CONFIRMED -> VerifiedEmeraldContainer
                        InitialSetupStage.NEEDS_INITIAL_DOWNLOAD -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                setupStage == InitialSetupStage.DOWNLOAD_CONFIRMED -> Icons.Default.Verified
                                syncProgress.isError -> Icons.Default.CloudOff
                                syncProgress.isRunning -> Icons.Default.CloudDownload
                                else -> Icons.Default.TwoWheeler
                            },
                            contentDescription = "SVANAM Catalogue Setup",
                            tint = if (setupStage == InitialSetupStage.DOWNLOAD_CONFIRMED) {
                                VerifiedEmerald
                            } else if (syncProgress.isError) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Text(
                    text = "SVANAM Motors",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Initial Online Catalogue Setup",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "SVANAM Motors downloads the verified Indian two-wheeler manufacturer, model, variant, and colour catalogue over HTTPS and saves it locally on your phone so quoting works fast even offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                when (setupStage) {
                    InitialSetupStage.CHECKING -> {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = "Checking local showroom database...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    InitialSetupStage.NEEDS_INITIAL_DOWNLOAD -> {
                        if (syncProgress.isRunning) {
                            val progress = syncProgress.progressFraction
                            if (progress != null) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .testTag("initial_setup_progress_bar")
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .testTag("initial_setup_progress_bar")
                                )
                            }
                            Text(
                                text = syncProgress.stageLabel.ifBlank { "Downloading vehicle catalogue..." },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (syncProgress.bytesDownloaded > 0L) {
                                val kbRead = syncProgress.bytesDownloaded / 1024
                                val kbTotal = if (syncProgress.totalBytes > 0L) " / ${syncProgress.totalBytes / 1024} KB" else ""
                                Text(
                                    text = "$kbRead KB downloaded$kbTotal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            val errText = catalogueStatus.lastErrorMessage
                                .ifBlank { syncProgress.lastStatusMessage }
                                .ifBlank { "Unable to download the online vehicle catalogue. Please check your internet connection and retry." }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errText,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier
                                        .padding(14.dp)
                                        .testTag("initial_setup_error_text")
                                )
                            }

                            Button(
                                onClick = onRetryDownload,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("initial_setup_retry_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Retry Catalogue Download")
                            }
                        }
                    }

                    InitialSetupStage.DOWNLOAD_CONFIRMED -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VerifiedEmeraldContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Catalogue v${catalogueStatus.catalogueVersion} Stored Locally",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = VerifiedEmerald
                                )
                                Text(
                                    text = "${catalogueStatus.manufacturerCount} Manufacturers • ${catalogueStatus.modelCount} Models • ${catalogueStatus.variantCount} Variants • ${catalogueStatus.colourCount} Colours saved on this phone.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VerifiedEmerald
                                )
                                Text(
                                    text = "Automatic background checks are scheduled every 15 days. You can create quotations offline anytime.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = onCompleteSetup,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("initial_setup_continue_button")
                        ) {
                            Text("Continue to Showroom")
                        }
                    }

                    InitialSetupStage.READY -> Unit
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SVANAM SOFTS • Vijayapur, Karnataka • No Login Required",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
