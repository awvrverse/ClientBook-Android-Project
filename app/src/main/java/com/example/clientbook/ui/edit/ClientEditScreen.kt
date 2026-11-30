package com.example.clientbook.ui.edit

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.clientbook.data.BusinessCategories
import com.example.clientbook.data.LapakNumber
import com.example.clientbook.data.db.LapakOwner
import com.example.clientbook.data.model.Client

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientEditScreen(
    existingClient: Client?,
    onBack: () -> Unit,
    onSave: (id: String?, nama: String, kontak: String?, jenisUsaha: String?, nomorLapak: List<String>) -> Unit,
    onDelete: ((Client) -> Unit)? = null,
    /** Cek nomor lapak yang sudah dipakai client lain (client yang sedang diedit otomatis dikecualikan). */
    checkLapakConflicts: suspend (nomorLapak: List<String>, excludeClientId: String?) -> List<LapakOwner> =
        { _, _ -> emptyList() }
) {
    var nama by remember { mutableStateOf(existingClient?.nama ?: "") }
    var kontak by remember { mutableStateOf(existingClient?.kontak ?: "") }
    var jenisUsaha by remember { mutableStateOf(existingClient?.jenisUsaha ?: "") }
    val lapakList = remember {
        mutableStateListOf<String>().apply {
            val initial = existingClient?.nomorLapak.orEmpty()
            if (initial.isEmpty()) add("") else addAll(initial)
        }
    }
    var namaError by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val presetJenisUsaha = BusinessCategories.ALL
    // Mode manual: true kalau user memilih "Tulis Manual" atau data lama bukan kategori bawaan
    var manualMode by remember { mutableStateOf(BusinessCategories.isCustom(existingClient?.jenisUsaha)) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    // index lapak -> pesan bentrok (dobel di form ini / sudah dipakai client lain)
    val lapakConflicts = remember { mutableStateMapOf<Int, String>() }
    var showConflictDialog by remember { mutableStateOf(false) }

    // Validasi otomatis setiap kali daftar lapak berubah
    LaunchedEffect(lapakList.toList(), existingClient?.id) {
        val current = lapakList.toList()
        val owners = runCatching { checkLapakConflicts(current, existingClient?.id) }
            .getOrDefault(emptyList())
        val terpakai = owners.associateBy { LapakNumber.normalize(it.nomor) }
        val sudahTerlihat = mutableSetOf<String>()
        val hasil = mutableMapOf<Int, String>()
        current.forEachIndexed { index, raw ->
            val kunci = LapakNumber.normalize(raw)
            if (kunci.isNotEmpty()) {
                if (!sudahTerlihat.add(kunci)) {
                    hasil[index] = "Nomor lapak dobel di form ini"
                } else {
                    terpakai[kunci]?.let { owner ->
                        hasil[index] = "Sudah dipakai: ${owner.namaClient}"
                    }
                }
            }
        }
        lapakConflicts.clear()
        lapakConflicts.putAll(hasil)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existingClient == null) "Tambah Client" else "Edit Client") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (existingClient != null && onDelete != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Hapus Client",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = nama,
                onValueChange = {
                    nama = it
                    if (it.isNotBlank()) namaError = false
                },
                label = { Text("Nama Client *") },
                placeholder = { Text("Contoh: Budi Santoso") },
                isError = namaError,
                supportingText = if (namaError) {
                    { Text("Nama client wajib diisi") }
                } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = kontak,
                onValueChange = { kontak = it },
                label = { Text("Kontak / No. HP / WA (Opsional)") },
                placeholder = { Text("Contoh: 081234567890") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = dropdownExpanded,
                onExpandedChange = { dropdownExpanded = !dropdownExpanded }
            ) {
                OutlinedTextField(
                    value = jenisUsaha,
                    onValueChange = { if (manualMode) jenisUsaha = it },
                    readOnly = !manualMode,
                    label = {
                        Text(if (manualMode) "Jenis Usaha (tulis manual)" else "Jenis Usaha (Opsional)")
                    },
                    placeholder = {
                        Text(
                            if (manualMode) "Contoh: Mainan Anak"
                            else "Pilih jenis usaha"
                        )
                    },
                    trailingIcon = {
                        if (manualMode) {
                            IconButton(onClick = {
                                jenisUsaha = ""
                                manualMode = false
                            }) {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = "Kembali ke daftar kategori"
                                )
                            }
                        } else {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .menuAnchor(
                            if (manualMode) MenuAnchorType.PrimaryEditable
                            else MenuAnchorType.PrimaryNotEditable
                        )
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false }
                ) {
                    presetJenisUsaha.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                jenisUsaha = option
                                manualMode = false
                                dropdownExpanded = false
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(BusinessCategories.MANUAL_LABEL)
                            }
                        },
                        onClick = {
                            jenisUsaha = ""
                            manualMode = true
                            dropdownExpanded = false
                        }
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Nomor Lapak / Los",
                    style = MaterialTheme.typography.titleMedium
                )
                FilledTonalButton(
                    onClick = { lapakList.add("") },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah Lapak")
                    Spacer(Modifier.width(4.dp))
                    Text("Tambah Lapak")
                }
            }

            lapakList.forEachIndexed { index, value ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { lapakList[index] = it },
                        label = { Text("Lapak #${index + 1}") },
                        placeholder = { Text("Misal: A-12, Los 3") },
                        isError = lapakConflicts.containsKey(index),
                        supportingText = if (lapakConflicts.containsKey(index)) {
                            { Text("⚠ ${lapakConflicts.getValue(index)}") }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.weight(1f)
                    )
                    if (lapakList.size > 1) {
                        IconButton(
                            onClick = { lapakList.removeAt(index) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.RemoveCircleOutline,
                                contentDescription = "Hapus Lapak #${index + 1}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    if (nama.isBlank()) {
                        namaError = true
                    } else if (lapakConflicts.isNotEmpty()) {
                        showConflictDialog = true
                    } else {
                        onSave(
                            existingClient?.id,
                            nama,
                            kontak,
                            jenisUsaha,
                            lapakList.toList()
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Simpan Data Client")
            }
        }
    }

    if (showConflictDialog) {
        AlertDialog(
            onDismissRequest = { showConflictDialog = false },
            icon = { Icon(Icons.Default.Warning, contentDescription = null) },
            title = { Text("Nomor Lapak Bentrok") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Data belum disimpan. Perbaiki nomor lapak berikut:")
                    lapakConflicts.toSortedMap().forEach { (index, pesan) ->
                        Text(
                            text = "- Lapak #${index + 1} (${lapakList.getOrNull(index).orEmpty()}): $pesan",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showConflictDialog = false }) {
                    Text("Mengerti")
                }
            }
        )
    }
    if (showDeleteConfirm && existingClient != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Client?") },
            text = { Text("Yakin ingin menghapus \"${existingClient.nama}\" beserta semua data lapaknya?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingClient)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
