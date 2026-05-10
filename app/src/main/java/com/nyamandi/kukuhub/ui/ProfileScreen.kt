package com.nyamandi.kukuhub.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.nyamandi.kukuhub.model.HealthLog
import com.nyamandi.kukuhub.model.Purchase
import com.nyamandi.kukuhub.model.SaleItem
import com.nyamandi.kukuhub.model.VaccinationRecord
import com.nyamandi.kukuhub.repository.CloudinaryRepository
import com.nyamandi.kukuhub.viewmodel.ProfileViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = viewModel(),
    onLogout: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    onNavigateToNearby: () -> Unit = {},
    onNavigateToSaleDetail: (String) -> Unit = {}
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val healthLogs by viewModel.healthLogs.collectAsStateWithLifecycle()
    val vaccinations by viewModel.vaccinations.collectAsStateWithLifecycle()
    val isEditing by viewModel.isEditing.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val purchases by viewModel.purchases.collectAsStateWithLifecycle()
    val saleItems by viewModel.saleItems.collectAsStateWithLifecycle()

    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    error?.let { LaunchedEffect(it) { viewModel.clearError() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Profile") },
                actions = {
                    IconButton(onClick = { viewModel.toggleEdit() }) {
                        Icon(
                            imageVector = if (isEditing) Icons.Default.Check else Icons.Default.Edit,
                            contentDescription = if (isEditing) "Save" else "Edit"
                        )
                    }
                    IconButton(onClick = { showMenu = !showMenu }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Logout") },
                            onClick = { showMenu = false; onLogout() },
                            leadingIcon = { Icon(Icons.Default.Logout, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Account", color = MaterialTheme.colorScheme.error) },
                            onClick = { showMenu = false; showDeleteDialog = true },
                            leadingIcon = {
                                Icon(Icons.Default.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            }
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            item {
                val context = LocalContext.current
                ProfileHeader(
                    photoUrl = profile.profilePhotoUrl,
                    name = profile.name,
                    email = profile.email,
                    isEditing = isEditing,
                    onUpdate = { field, value -> viewModel.updateField(field, value) },
                    onPhotoSelected = { uri -> viewModel.uploadProfilePhoto(context, uri) }
                )
            }


            item {
                FlockStatsCard(
                    age = profile.flockAgeDays,
                    count = profile.flockCount,
                    breed = profile.flockBreed,
                    isEditing = isEditing,
                    onUpdate = { field, value -> viewModel.updateField(field, value) }
                )
            }


            item {
                LocationCard(
                    county = profile.county,
                    location = profile.location,
                    nearestAgrovet = profile.nearestAgrovetName,
                    agrovetPhone = profile.nearestAgrovetPhone,
                    isEditing = isEditing,
                    onUpdate = { field, value -> viewModel.updateField(field, value) },
                    onViewMap = onNavigateToNearby
                )
            }


            item {
                val context = LocalContext.current
                HensShopSection(
                    saleItems = saleItems,
                    isEditing = isEditing,
                    currentUserId = viewModel.profile.value.uid,
                    onAdd = { name, price, desc, imageUrl ->
                        viewModel.addSaleItem(name, price, desc, imageUrl) 
                    },
                    onDelete = { itemId -> viewModel.deleteSaleItem(itemId) },
                    onBuy = { item ->
                        val phone = item.sellerPhone.ifEmpty { "254712345678" } // Fallback
                        val message = "Hello, I want to buy ${item.name} for KSh ${item.price} (Seller: ${item.sellerName}). Link: https://kukuhub.app/sale/${item.id}"
                        val url = "https://api.whatsapp.com/send?phone=$phone&text=${Uri.encode(message)}"
                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(url))
                        context.startActivity(intent)
                    },
                    onNavigateToSaleDetail = onNavigateToSaleDetail
                )
            }

            if (purchases.isNotEmpty()) {
                item {
                    PurchaseHistorySection(purchases = purchases)
                }
            }


            item {
                VaccinationSection(
                    vaccinations = vaccinations,
                    isEditing = isEditing,
                    onAddVaccination = { name, date, nextDate, by ->
                        viewModel.addVaccination(name, date, nextDate, by)
                    },
                    onDeleteVaccination = { viewModel.deleteVaccination(it) }
                )
            }


            item {
                HealthJournalSection(
                    logs = healthLogs,
                    isEditing = isEditing,
                    onAddLog = { note, symptoms, action ->
                        viewModel.addHealthLog(note, symptoms, action)
                    },
                    onDeleteLog = { viewModel.deleteHealthLog(it) }
                )
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }

        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("Delete Account") },
                text = { Text("Are you sure you want to permanently delete your account? This action cannot be undone.") },
                confirmButton = {
                    TextButton(
                        onClick = { 
                            showDeleteDialog = false
                            viewModel.deleteAccount(onDeleteAccount)
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text("Delete") }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
                }
            )
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
fun ProfileHeader(
    photoUrl: String,
    name: String,
    email: String,
    isEditing: Boolean,
    onUpdate: (String, String) -> Unit,
    onPhotoSelected: (Uri) -> Unit
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { onPhotoSelected(it) }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .clickable(enabled = isEditing) { picker.launch("image/*") },
            contentAlignment = Alignment.Center
        ) {
            if (photoUrl.isNotEmpty()) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "Profile photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.primaryContainer) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = name.take(1).uppercase(),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }


            if (isEditing) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f),
                    shape = CircleShape
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.CameraAlt,
                            contentDescription = "Change photo",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isEditing) {
            var localName by remember(name) { mutableStateOf(name) }
            OutlinedTextField(
                value = localName,
                onValueChange = { localName = it; onUpdate("name", it) },
                label = { Text("Full Name") },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text(text = name.ifEmpty { "Farmer Name" }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(text = email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun HensShopSection(
    saleItems: List<SaleItem>,
    isEditing: Boolean,
    currentUserId: String,
    onAdd: (String, Int, String, String) -> Unit,
    onDelete: (String) -> Unit,
    onBuy: (SaleItem) -> Unit,
    onNavigateToSaleDetail: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "🛒 Hens for Sale",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (isEditing) {
                TextButton(onClick = { showAddDialog = true }) {
                    Text("+ Add Item")
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        if (saleItems.isEmpty()) {
            Text(
                text = "No items for sale at the moment.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            saleItems.forEach { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onNavigateToSaleDetail(item.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.imageUrl.isNotEmpty()) {
                            AsyncImage(
                                model = item.imageUrl,
                                contentDescription = null,
                                modifier = Modifier.size(60.dp).clip(MaterialTheme.shapes.small),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(text = "🐓", style = MaterialTheme.typography.headlineMedium)
                        }
                        
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "KSh ${item.price} per bird",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (item.description.isNotEmpty()) {
                                Text(text = item.description, style = MaterialTheme.typography.labelSmall)
                            }
                            Text(text = "Seller: ${item.sellerName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        
                        Column(horizontalAlignment = Alignment.End) {
                            if (item.sellerUid != currentUserId) {
                                Button(
                                    onClick = { onBuy(item) },
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Buy", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (isEditing && item.sellerUid == currentUserId) {
                                TextButton(
                                    onClick = { onDelete(item.id) },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                                    Text("Delete", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
        var isUploading by remember { mutableStateOf(false) }
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { selectedImageUri = it }

        AlertDialog(
            onDismissRequest = { if (!isUploading) showAddDialog = false },
            title = { Text("Add Item for Sale") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (selectedImageUri != null) {
                        Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                            AsyncImage(
                                model = selectedImageUri,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize().clip(MaterialTheme.shapes.medium),
                                contentScale = ContentScale.Crop
                            )
                            if (isUploading) {
                                CircularProgressIndicator()
                            }
                        }
                    } else {
                        OutlinedButton(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Select Hen Photo")
                        }
                    }

                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item Name") }, enabled = !isUploading)
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("Price (KSh)") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = !isUploading
                    )
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, enabled = !isUploading)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        isUploading = true
                        val priceInt = price.toIntOrNull() ?: 0
                        
                        if (selectedImageUri != null) {
                            // Upload image first
                            scope.launch {
                                try {
                                    val repo = CloudinaryRepository(context)
                                    val res = repo.uploadImage(selectedImageUri!!)
                                    val url = res.getOrNull() ?: ""
                                    onAdd(name, priceInt, description, url)
                                    showAddDialog = false
                                } catch (e: Exception) {
                                    isUploading = false
                                }
                            }
                        } else {
                            onAdd(name, priceInt, description, "")
                            showAddDialog = false
                        }
                    },
                    enabled = name.isNotBlank() && price.isNotBlank() && !isUploading
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }, enabled = !isUploading) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun PurchaseHistorySection(purchases: List<Purchase>) {
    val sdf = remember { SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()) }

    Column {
        Text(
            text = "🧾 Purchase History",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        purchases.forEach { purchase ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Receipt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = purchase.itemName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = sdf.format(Date(purchase.timestamp)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Text(
                        text = "KSh ${purchase.price}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun FlockStatsCard(
    age: Int,
    count: Int,
    breed: String,
    isEditing: Boolean,
    onUpdate: (String, Any) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Flock Statistics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatItem(
                    label = "Age (Days)",
                    value = age,
                    isEditing = isEditing,
                    onValueChange = { onUpdate("flockAge", it) },
                    modifier = Modifier.weight(1f)
                )
                StatItem(
                    label = "Count",
                    value = count,
                    isEditing = isEditing,
                    onValueChange = { onUpdate("flockCount", it) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            EditableField("Breed", breed, "flockBreed", isEditing, onUpdate)
        }
    }
}

@Composable
fun StatItem(label: String, value: Int, isEditing: Boolean, onValueChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.labelSmall)
        if (isEditing) {
            var localValue by remember(value) { mutableStateOf(value.toString()) }
            OutlinedTextField(
                value = localValue,
                onValueChange = { localValue = it; onValueChange(it.toIntOrNull() ?: 0) },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        } else {
            Text(text = value.toString(), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
fun EditableField(label: String, value: String, fieldName: String, isEditing: Boolean, onValueChange: (String, String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = label, style = MaterialTheme.typography.labelSmall)
        if (isEditing) {
            var localValue by remember(value) { mutableStateOf(value) }
            OutlinedTextField(
                value = localValue,
                onValueChange = { localValue = it; onValueChange(fieldName, it) },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text(text = value.ifEmpty { "Not specified" }, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun LocationCard(
    county: String,
    location: String,
    nearestAgrovet: String,
    agrovetPhone: String,
    isEditing: Boolean,
    onUpdate: (String, String) -> Unit,
    onViewMap: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Location & Support", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (!isEditing) {
                    TextButton(onClick = onViewMap) {
                        Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Find Vets")
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (isEditing) {
                EditableField("County", county, "county", true, onUpdate)
                Spacer(modifier = Modifier.height(8.dp))
                EditableField("Town / Village", location, "location", true, onUpdate)
                Spacer(modifier = Modifier.height(8.dp))
                EditableField("Nearest Agrovet", nearestAgrovet, "nearestAgrovet", true, onUpdate)
                Spacer(modifier = Modifier.height(8.dp))
                EditableField("Agrovet Phone", agrovetPhone, "nearestAgrovetPhone", true, onUpdate)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(text = "County: ${county.ifEmpty { "Not set" }}", style = MaterialTheme.typography.bodyLarge)
                        if (location.isNotEmpty()) {
                            Text(text = location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(text = "Nearest Agrovet: ${nearestAgrovet.ifEmpty { "Not set" }}", style = MaterialTheme.typography.bodyLarge)
                        if (agrovetPhone.isNotEmpty()) {
                            Text(text = agrovetPhone, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VaccinationSection(
    vaccinations: List<VaccinationRecord>,
    isEditing: Boolean,
    onAddVaccination: (String, Long, Long?, String) -> Unit,
    onDeleteVaccination: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val sdf = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }

    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Vaccination Timeline", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (isEditing) {
                TextButton(onClick = { showDialog = true }) { Text("+ Add") }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (vaccinations.isEmpty()) {
            Text("No vaccination records found", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            vaccinations.forEach { record ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(record.vaccineName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Date: ${sdf.format(Date(record.dateAdministered))}", style = MaterialTheme.typography.bodySmall)
                            record.nextDueDate?.let {
                                Text("Next Due: ${sdf.format(Date(it))}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Text("By: ${record.administeredBy}", style = MaterialTheme.typography.labelSmall)
                        }
                        if (isEditing) {
                            IconButton(onClick = { onDeleteVaccination(record.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf("") }
        var by by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Add Vaccination") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Vaccine Name") })
                    OutlinedTextField(value = by, onValueChange = { by = it }, label = { Text("Administered By") })
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { if (name.isNotBlank()) { onAddVaccination(name, System.currentTimeMillis(), null, by); showDialog = false } },
                    enabled = name.isNotBlank()
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun HealthJournalSection(
    logs: List<HealthLog>,
    isEditing: Boolean,
    onAddLog: (String, String, String) -> Unit,
    onDeleteLog: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val sdf = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Health Journal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (isEditing) {
                TextButton(onClick = { showDialog = true }) { Text("+ Log") }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (logs.isEmpty()) {
            Text("No health logs yet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            logs.forEach { log ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sdf.format(Date(log.date)), style = MaterialTheme.typography.labelSmall)
                            Text("Symptoms: ${log.symptoms}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("Note: ${log.note}", style = MaterialTheme.typography.bodyMedium)
                            Text("Action: ${log.actionTaken}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        if (isEditing) {
                            IconButton(onClick = { onDeleteLog(log.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }

    if (showDialog) {
        var note by remember { mutableStateOf("") }
        var symptoms by remember { mutableStateOf("") }
        var action by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Log Health Event") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = symptoms, onValueChange = { symptoms = it }, label = { Text("Symptoms") })
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") })
                    OutlinedTextField(value = action, onValueChange = { action = it }, label = { Text("Action Taken") })
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { if (symptoms.isNotBlank()) { onAddLog(note, symptoms, action); showDialog = false } },
                    enabled = symptoms.isNotBlank()
                ) { Text("Log") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}