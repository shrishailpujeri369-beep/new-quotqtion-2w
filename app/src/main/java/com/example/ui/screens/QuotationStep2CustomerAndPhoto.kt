package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.QuotationPhotoOption
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldContainer
import com.example.ui.viewmodel.QuotationBuilderViewModel
import com.example.ui.viewmodel.QuotationDraftState
import com.example.util.IndianCurrencyFormatter
import com.example.util.LocalMediaStorage
import java.io.File

@Composable
fun QuotationStep2CustomerAndPhoto(
    draft: QuotationDraftState,
    existingCustomers: List<CustomerEntity>,
    viewModel: QuotationBuilderViewModel,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showCustomerPicker by remember { mutableStateOf(false) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val buyerPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null && draft.buyerPhotoPermissionGranted) {
                viewModel.attachBuyerPhotoFromUri(uri)
            }
        }
    )

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            val file = pendingCameraFile
            pendingCameraFile = null
            if (success && file != null) {
                viewModel.attachBuyerPhotoFromTempFile(file)
            } else {
                file?.delete()
            }
        }
    )

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted && draft.buyerPhotoPermissionGranted) {
                val (uri, file) = LocalMediaStorage.createTempCameraUri(context)
                pendingCameraFile = file
                takePictureLauncher.launch(uri)
            } else {
                onShowMessage("Camera permission denied. You can still choose a photo via Gallery or continue without a buyer photo.")
            }
        }
    )

    fun launchCameraAfterPermissionCheck() {
        if (!draft.buyerPhotoPermissionGranted) return
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            val (uri, file) = LocalMediaStorage.createTempCameraUri(context)
            pendingCameraFile = file
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Customer Details", style = MaterialTheme.typography.titleMedium)
            if (existingCustomers.isNotEmpty()) {
                TextButton(onClick = { showCustomerPicker = true }) {
                    Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Existing Customer")
                }
            }
        }

        OutlinedTextField(
            value = draft.customerName,
            onValueChange = { val v = it; viewModel.updateDraft { d -> d.copy(customerName = v) } },
            label = { Text("Customer Name *") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("customer_name_input")
        )

        OutlinedTextField(
            value = draft.customerMobile,
            onValueChange = { input ->
                val digits = input.filter { it.isDigit() }.take(10)
                viewModel.updateDraft { d -> d.copy(customerMobile = digits) }
            },
            label = { Text("Mobile Number (10 digits) *") },
            prefix = { Text("+91 ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            isError = draft.customerMobile.isNotEmpty() && !IndianCurrencyFormatter.isValidIndianMobile(draft.customerMobile),
            supportingText = {
                if (draft.customerMobile.isNotEmpty() && !IndianCurrencyFormatter.isValidIndianMobile(draft.customerMobile)) {
                    Text("Enter a valid 10-digit Indian mobile number")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("customer_mobile_input")
        )

        OutlinedTextField(
            value = draft.customerAddress,
            onValueChange = { val v = it; viewModel.updateDraft { d -> d.copy(customerAddress = v) } },
            label = { Text("Address / Village / City (Optional)") },
            maxLines = 2,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("customer_address_input")
        )

        OutlinedTextField(
            value = draft.salespersonName,
            onValueChange = { val v = it; viewModel.updateDraft { d -> d.copy(salespersonName = v) } },
            label = { Text("Salesperson Name (Optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("salesperson_name_input")
        )

        Text(
            text = "Quotation Date: ${IndianCurrencyFormatter.formatDate(draft.quotationDateMillis)}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Photograph Options (Optional & Privacy-First)
        Text("Quotation Photograph Option", style = MaterialTheme.typography.titleMedium)

        PhotoOptionRow(
            selected = draft.photoOption == QuotationPhotoOption.NONE,
            title = "No Photograph (Text-only quotation)",
            subtitle = "Generates a clean quotation without vehicle or buyer photos",
            icon = { Icon(Icons.Default.HideImage, contentDescription = null) },
            onClick = { viewModel.updateDraft { it.copy(photoOption = QuotationPhotoOption.NONE) } },
            testTag = "photo_option_none"
        )

        PhotoOptionRow(
            selected = draft.photoOption == QuotationPhotoOption.VEHICLE_ONLY,
            title = "Option A: Vehicle Photograph Only",
            subtitle = "Shows the selected ${draft.manufacturerName} ${draft.modelName} photo (if attached)",
            icon = { Icon(Icons.Default.TwoWheeler, contentDescription = null) },
            onClick = { viewModel.updateDraft { it.copy(photoOption = QuotationPhotoOption.VEHICLE_ONLY) } },
            testTag = "photo_option_vehicle"
        )

        PhotoOptionRow(
            selected = draft.photoOption == QuotationPhotoOption.VEHICLE_AND_BUYER,
            title = "Option B: Vehicle + Buyer Photograph",
            subtitle = "Voluntary — requires buyer's explicit permission before taking/selecting photo",
            icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
            onClick = { viewModel.updateDraft { it.copy(photoOption = QuotationPhotoOption.VEHICLE_AND_BUYER) } },
            testTag = "photo_option_buyer"
        )

        // Explicit Buyer Permission Gate
        if (draft.photoOption == QuotationPhotoOption.VEHICLE_AND_BUYER) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (draft.buyerPhotoPermissionGranted) VerifiedEmeraldContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(
                    1.dp,
                    if (draft.buyerPhotoPermissionGranted) VerifiedEmerald else MaterialTheme.colorScheme.secondary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PrivacyTip,
                            contentDescription = null,
                            tint = if (draft.buyerPhotoPermissionGranted) VerifiedEmerald else MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Buyer Permission Confirmation",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Ask the buyer before taking or using their photograph. Photos stay strictly on this phone and are never uploaded.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = draft.buyerPhotoPermissionGranted,
                            onCheckedChange = { granted -> viewModel.setBuyerPhotoPermission(granted) },
                            modifier = Modifier.testTag("buyer_permission_checkbox")
                        )
                        Text(
                            text = "Buyer has given explicit permission to include their photograph.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (draft.buyerPhotoPermissionGranted) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { launchCameraAfterPermissionCheck() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("buyer_take_photo_button")
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Camera")
                            }
                            OutlinedButton(
                                onClick = {
                                    buyerPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("buyer_pick_photo_button")
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Gallery")
                            }
                        }

                        if (draft.buyerPhotoPath.isNotBlank() && File(draft.buyerPhotoPath).exists()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AsyncImage(
                                    model = File(draft.buyerPhotoPath),
                                    contentDescription = "Buyer Photograph Preview",
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Buyer photo attached", style = MaterialTheme.typography.titleSmall)
                                    Text("Stored locally only", style = MaterialTheme.typography.bodySmall)
                                }
                                TextButton(
                                    onClick = { viewModel.removeBuyerPhoto() },
                                    modifier = Modifier.testTag("remove_buyer_photo_button")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Remove", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Confirm permission above to unlock Camera/Gallery, or choose Option A / No Photograph if buyer declines.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showCustomerPicker) {
        AlertDialog(
            onDismissRequest = { showCustomerPicker = false },
            title = { Text("Select Existing Customer") },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(280.dp)
                ) {
                    items(existingCustomers, key = { it.id }) { customer ->
                        Surface(
                            onClick = {
                                viewModel.applyCustomer(customer)
                                showCustomerPicker = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(customer.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(customer.mobile, style = MaterialTheme.typography.bodySmall)
                                if (customer.address.isNotBlank()) {
                                    Text(customer.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomerPicker = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun PhotoOptionRow(
    selected: Boolean,
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Spacer(modifier = Modifier.width(6.dp))
            icon()
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
