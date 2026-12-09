package com.example.agriapp.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.agriapp.data.local.entity.CropEntity
import com.example.agriapp.data.local.entity.UserCropEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasterCropDropdown(
    crops: List<CropEntity>,
    selectedCropId: String?,
    onCropSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Select Crop"
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = crops.find { it.id == selectedCropId }?.name ?: "Choose a crop"

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            shape = MaterialTheme.shapes.small,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            crops.forEach { crop ->
                DropdownMenuItem(
                    text = { Text(crop.name) },
                    onClick = {
                        onCropSelected(crop.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserCropDropdown(
    crops: List<UserCropEntity>,
    masterCropsById: Map<String, CropEntity>,
    selectedUserCropId: String?,
    onCropSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Select Your Plot"
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedCrop = crops.find { it.id == selectedUserCropId }
    val selectedText = if (selectedCrop != null) {
        val masterName = masterCropsById[selectedCrop.cropId]?.name.orEmpty()
        if (masterName.isNotBlank()) "${selectedCrop.displayName} ($masterName)" else selectedCrop.displayName
    } else {
        "Choose a crop plot"
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            shape = MaterialTheme.shapes.small,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            crops.forEach { crop ->
                val masterName = masterCropsById[crop.cropId]?.name.orEmpty()
                val displayText = if (masterName.isNotBlank()) "${crop.displayName} ($masterName)" else crop.displayName
                DropdownMenuItem(
                    text = { Text(displayText) },
                    onClick = {
                        onCropSelected(crop.id)
                        expanded = false
                    }
                )
            }
        }
    }
}
