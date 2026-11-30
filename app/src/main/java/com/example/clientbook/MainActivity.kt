package com.example.clientbook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.clientbook.data.model.Client
import com.example.clientbook.ui.edit.ClientEditScreen
import com.example.clientbook.ui.list.ClientListScreen
import com.example.clientbook.ui.list.ClientListViewModel
import com.example.clientbook.ui.theme.ClientBookTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ClientBookTheme {
                ClientBookApp()
            }
        }
    }
}

@Composable
fun ClientBookApp(
    viewModel: ClientListViewModel = viewModel()
) {
    var isEditing by remember { mutableStateOf(false) }
    var selectedClient by remember { mutableStateOf<Client?>(null) }

    if (isEditing) {
        BackHandler {
            isEditing = false
            selectedClient = null
        }
        ClientEditScreen(
            existingClient = selectedClient,
            onBack = {
                isEditing = false
                selectedClient = null
            },
            onSave = { id, nama, kontak, jenisUsaha, nomorLapak ->
                viewModel.saveClient(id, nama, kontak, jenisUsaha, nomorLapak)
                isEditing = false
                selectedClient = null
            },
            onDelete = { client ->
                viewModel.deleteClient(client)
                isEditing = false
                selectedClient = null
            },
            checkLapakConflicts = { nomorLapak, excludeClientId ->
                viewModel.findLapakConflicts(nomorLapak, excludeClientId)
            }
        )
    } else {
        ClientListScreen(
            viewModel = viewModel,
            onAddClient = {
                selectedClient = null
                isEditing = true
            },
            onEditClient = { client ->
                selectedClient = client
                isEditing = true
            }
        )
    }
}
