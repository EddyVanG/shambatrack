package com.example.agriapp.ui.screens.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agriapp.core.constants.CropConstants
import com.example.agriapp.core.extensions.toDisplayDate
import com.example.agriapp.ui.components.AppCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskScreen(
    prefilledUserCropId: String?,
    onDone: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val crops by viewModel.userCrops.collectAsStateWithLifecycle()

    var showDatePicker by remember { mutableStateOf(false) }
    var cropDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(prefilledUserCropId) {
        viewModel.resetForm(prefilledUserCropId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Schedule Task") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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

            AppCard {
                OutlinedTextField(
                    value = form.taskName,
                    onValueChange = viewModel::onNameChanged,
                    label = { Text("Task name") },
                    placeholder = { Text("e.g., Apply fertilizer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            AppCard {
                OutlinedTextField(
                    value = form.description,
                    onValueChange = viewModel::onDescriptionChanged,
                    label = { Text("Description (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            AppCard {
                Column {
                    Text("Crop", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    ExposedDropdownMenuBox(
                        expanded = cropDropdownExpanded,
                        onExpandedChange = { cropDropdownExpanded = !cropDropdownExpanded }
                    ) {
                        val selectedName = crops
                            .find { it.id == form.userCropId }
                            ?.let { "${it.displayName} (${CropConstants.displayName(it.cropId)})" }
                            ?: "Select crop"

                        OutlinedTextField(
                            value = selectedName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Crop") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(
                                    expanded = cropDropdownExpanded
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = cropDropdownExpanded,
                            onDismissRequest = { cropDropdownExpanded = false }
                        ) {
                            crops.forEach { uc ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "${uc.displayName} — " +
                                                    CropConstants.displayName(uc.cropId)
                                        )
                                    },
                                    onClick = {
                                        viewModel.onCropSelected(uc.id)
                                        cropDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            AppCard {
                OutlinedTextField(
                    value = form.dueDate.toDisplayDate(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Due date") },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(
                                Icons.Default.CalendarToday,
                                contentDescription = "Pick date"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (form.error != null) {
                Text(
                    form.error ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Button(
                onClick = { viewModel.save(onSuccess = { onDone() }) },
                enabled = !form.isSaving,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (form.isSaving) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.height(20.dp)
                    )
                } else {
                    Text("Schedule Task")
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = form.dueDate
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let(viewModel::onDateChanged)
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}