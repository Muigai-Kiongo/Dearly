package com.mkon.dearly.features.import_export.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportMappingScreen(
    onNavigateBack: () -> Unit,
    viewModel: ImportMappingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.onEvent(ImportMappingEvent.FileSelected(it)) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Import Tasks") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0A0A0A),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        containerColor = Color(0xFF0A0A0A),
        floatingActionButton = {
            if (state.csvUri != null) {
                FloatingActionButton(
                    onClick = { viewModel.onEvent(ImportMappingEvent.ExecuteImport) },
                    containerColor = Color(0xFFFFBF00), // MkonWarning Amber
                    contentColor = Color.Black
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = "Execute Import")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            if (state.csvUri == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Button(
                        onClick = { filePickerLauncher.launch(arrayOf("text/csv", "text/comma-separated-values")) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00F0FF))
                    ) {
                        Text("Select CSV File", color = Color.Black)
                    }
                }
            } else {
                Text(
                    "Map CSV Columns to App Fields",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(viewModel.appFields) { appField ->
                        MappingRow(
                            appField = appField,
                            headers = state.headers,
                            selectedHeader = state.mapping[appField],
                            onHeaderSelected = { header ->
                                viewModel.onEvent(ImportMappingEvent.ColumnMapped(appField, header))
                            }
                        )
                    }
                }
            }
        }

        if (state.isImporting) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF00F0FF))
            }
        }

        state.error?.let { error ->
            AlertDialog(
                onDismissRequest = { viewModel.onEvent(ImportMappingEvent.DismissError) },
                title = { Text("Import Error", color = Color(0xFFFF3333)) },
                text = { Text(error) },
                confirmButton = {
                    TextButton(onClick = { viewModel.onEvent(ImportMappingEvent.DismissError) }) {
                        Text("OK")
                    }
                }
            )
        }

        LaunchedEffect(state.importSuccess) {
            if (state.importSuccess) {
                onNavigateBack()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MappingRow(
    appField: String,
    headers: List<String>,
    selectedHeader: String?,
    onHeaderSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(appField, color = Color.White, modifier = Modifier.weight(1f))

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
                modifier = Modifier.weight(1f)
            ) {
                TextField(
                    value = selectedHeader ?: "Select Column",
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    colors = ExposedDropdownMenuDefaults.textFieldColors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.menuAnchor()
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    headers.forEach { header ->
                        DropdownMenuItem(
                            text = { Text(header) },
                            onClick = {
                                onHeaderSelected(header)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}