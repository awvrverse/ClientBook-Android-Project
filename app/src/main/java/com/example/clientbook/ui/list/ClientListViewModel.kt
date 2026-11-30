package com.example.clientbook.ui.list

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.clientbook.data.backup.JsonExporter
import com.example.clientbook.data.backup.JsonImporter
import com.example.clientbook.data.backup.ZipHelper
import com.example.clientbook.data.LapakNumber
import com.example.clientbook.data.db.AppDatabase
import com.example.clientbook.data.db.LapakOwner
import com.example.clientbook.data.model.Client
import com.example.clientbook.data.repo.ClientRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SnackbarEvent(
    val message: String,
    val fileUri: Uri? = null,
    val mimeType: String? = null
)

data class ClientListUiState(
    val searchQuery: String = "",
    val clients: List<Client> = emptyList(),
    val isLoading: Boolean = false,
    val pendingImportClients: List<Client>? = null
)

class ClientListViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ClientRepository
    private val jsonExporter = JsonExporter(application)
    private val jsonImporter = JsonImporter(application)
    private val zipHelper = ZipHelper(application, jsonExporter)

    private val _searchQuery = MutableStateFlow("")
    private val _isLoading = MutableStateFlow(false)
    private val _pendingImport = MutableStateFlow<List<Client>?>(null)

    private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>()
    val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

    init {
        val dao = AppDatabase.getInstance(application).clientDao()
        repository = ClientRepository(dao)
    }

    val uiState: StateFlow<ClientListUiState> = combine(
        _searchQuery,
        repository.clientsFlow,
        _isLoading,
        _pendingImport
    ) { query, allClients, loading, pending ->
        val filtered = if (query.isBlank()) {
            allClients
        } else {
            val q = query.trim().lowercase()
            allClients.filter { client ->
                client.nama.lowercase().contains(q) ||
                        client.nomorLapak.any { it.lowercase().contains(q) } ||
                        (client.jenisUsaha?.lowercase()?.contains(q) == true)
            }
        }
        ClientListUiState(
            searchQuery = query,
            clients = filtered,
            isLoading = loading,
            pendingImportClients = pending
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ClientListUiState(isLoading = true)
    )

    fun onSearchQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun saveClient(
        id: String?,
        nama: String,
        kontak: String?,
        jenisUsaha: String?,
        nomorLapak: List<String>
    ) {
        viewModelScope.launch {
            val bentrok = findLapakConflicts(nomorLapak, id)
            if (bentrok.isNotEmpty()) {
                _snackbarEvents.emit(
                    SnackbarEvent("Nomor lapak ${bentrok.first().nomor} sudah dipakai client lain.")
                )
                return@launch
            }
            repository.saveClient(id, nama, kontak, jenisUsaha, nomorLapak)
            _snackbarEvents.emit(SnackbarEvent("Data client \"$nama\" berhasil disimpan."))
        }
    }

    /**
     * Cek nomor lapak yang sudah dipakai client LAIN.
     * [excludeClientId] = id client yang sedang diedit (supaya tidak dianggap bentrok dengan dirinya sendiri).
     * Perbandingan memakai [LapakNumber.normalize] (uppercase + spasi dirapikan).
     */
    suspend fun findLapakConflicts(
        nomorLapak: List<String>,
        excludeClientId: String? = null
    ): List<LapakOwner> {
        val kandidat = nomorLapak
            .map { LapakNumber.normalize(it) }
            .filter { it.isNotEmpty() }
            .toSet()
        if (kandidat.isEmpty()) return emptyList()
        return repository.getAllLapakOwners().filter { owner ->
            owner.clientId != excludeClientId && LapakNumber.normalize(owner.nomor) in kandidat
        }
    }

    fun deleteClient(client: Client) {
        viewModelScope.launch {
            repository.deleteClient(client.id)
            _snackbarEvents.emit(SnackbarEvent("Client \"${client.nama}\" dihapus."))
        }
    }

    fun exportJson() {
        viewModelScope.launch {
            _isLoading.value = true
            val snapshot = repository.getAllSnapshot()
            if (snapshot.isEmpty()) {
                _isLoading.value = false
                _snackbarEvents.emit(SnackbarEvent("Belum ada data client untuk di-export."))
                return@launch
            }
            jsonExporter.exportToDownloads(snapshot)
                .onSuccess { uri ->
                    _snackbarEvents.emit(
                        SnackbarEvent(
                            message = "JSON tersimpan di Downloads/ClientBook",
                            fileUri = uri,
                            mimeType = "application/json"
                        )
                    )
                }
                .onFailure { e ->
                    _snackbarEvents.emit(SnackbarEvent("Gagal export JSON: ${e.message}"))
                }
            _isLoading.value = false
        }
    }

    fun exportZip() {
        viewModelScope.launch {
            _isLoading.value = true
            val snapshot = repository.getAllSnapshot()
            if (snapshot.isEmpty()) {
                _isLoading.value = false
                _snackbarEvents.emit(SnackbarEvent("Belum ada data client untuk diunduh."))
                return@launch
            }
            zipHelper.exportZipToDownloads(snapshot)
                .onSuccess { uri ->
                    _snackbarEvents.emit(
                        SnackbarEvent(
                            message = "ZIP tersimpan di Downloads/ClientBook",
                            fileUri = uri,
                            mimeType = "application/zip"
                        )
                    )
                }
                .onFailure { e ->
                    _snackbarEvents.emit(SnackbarEvent("Gagal membuat ZIP: ${e.message}"))
                }
            _isLoading.value = false
        }
    }

    fun onImportFileSelected(uri: Uri) {
        viewModelScope.launch {
            _isLoading.value = true
            jsonImporter.parseAndValidate(uri)
                .onSuccess { parsedClients ->
                    _pendingImport.value = parsedClients
                }
                .onFailure { e ->
                    _snackbarEvents.emit(SnackbarEvent("Import gagal: ${e.message}"))
                }
            _isLoading.value = false
        }
    }

    fun dismissImportDialog() {
        _pendingImport.value = null
    }

    fun confirmImport(replaceAll: Boolean) {
        val items = _pendingImport.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            _pendingImport.value = null
            if (replaceAll) {
                repository.importReplaceAll(items)
                _snackbarEvents.emit(SnackbarEvent("Berhasil mengganti dengan ${items.size} data client."))
            } else {
                repository.importMerge(items)
                _snackbarEvents.emit(SnackbarEvent("Berhasil menggabungkan ${items.size} data client."))
            }
            _isLoading.value = false
        }
    }
}
