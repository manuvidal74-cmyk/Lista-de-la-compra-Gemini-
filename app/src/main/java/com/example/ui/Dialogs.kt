package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AISLE_SUGGESTIONS
import com.example.data.ShoppingItem
import com.example.data.Store
import com.example.data.StoreCategory
import com.example.data.StoreColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoreEditorDialog(
    initialStore: Store? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, category: StoreCategory, colorKey: StoreColor, note: String) -> Unit,
) {
    var name by remember(initialStore) { mutableStateOf(initialStore?.name.orEmpty()) }
    var category by remember(initialStore) {
        mutableStateOf(initialStore?.resolvedCategory ?: StoreCategory.SUPERMARKET)
    }
    var colorKey by remember(initialStore) {
        mutableStateOf(initialStore?.resolvedColor ?: StoreColor.EMERALD)
    }
    var note by remember(initialStore) { mutableStateOf(initialStore?.note.orEmpty()) }
    var showValidationError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialStore == null) {
                    stringResource(R.string.stores_add)
                } else {
                    stringResource(R.string.store_edit)
                },
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 60) {
                            name = it
                            showValidationError = false
                        }
                    },
                    label = { Text("Nombre del establecimiento") },
                    placeholder = { Text("Ej. Mercadona, Frutería Ana…") },
                    singleLine = true,
                    isError = showValidationError && name.trim().isEmpty(),
                    supportingText = {
                        if (showValidationError && name.trim().isEmpty()) {
                            Text("Introduce un nombre")
                        } else {
                            Text("${name.length}/60")
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("store_name_input"),
                )

                Text(
                    text = "Tipo de establecimiento",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StoreCategory.entries.forEach { entry ->
                        FilterChip(
                            selected = category == entry,
                            onClick = { category = entry },
                            label = { Text(entry.labelEs) },
                            leadingIcon = {
                                Icon(
                                    imageVector = entry.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            modifier = Modifier.testTag("store_category_${entry.name.lowercase()}"),
                        )
                    }
                }

                Text(
                    text = "Color identificativo",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StoreColor.entries.forEach { swatch ->
                        val selected = colorKey == swatch
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(swatch.color)
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            width = 3.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape,
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { colorKey = swatch }
                                .testTag("store_color_${swatch.name.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = swatch.labelEs,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 120) note = it },
                    label = { Text("Nota opcional") },
                    placeholder = { Text("Ej. Tarjeta cliente, horario, pasillos…") },
                    maxLines = 2,
                    supportingText = { Text("${note.length}/120") },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("store_note_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        showValidationError = true
                    } else {
                        onSave(trimmed, category, colorKey, note.trim())
                    }
                },
                modifier = Modifier.testTag("save_store_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_store_button"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemEditorDialog(
    initialItem: ShoppingItem? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, quantity: String, aisle: String, note: String) -> Unit,
    onSaveAndAddAnother: ((name: String, quantity: String, aisle: String, note: String) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val isEditingExisting = initialItem != null && initialItem.id.isNotBlank()
    var name by remember(initialItem) { mutableStateOf(initialItem?.name.orEmpty()) }
    var quantity by remember(initialItem) { mutableStateOf(initialItem?.quantity.orEmpty()) }
    var aisle by remember(initialItem) { mutableStateOf(initialItem?.aisle.orEmpty()) }
    var note by remember(initialItem) { mutableStateOf(initialItem?.note.orEmpty()) }
    var showError by remember { mutableStateOf(false) }
    var aisleMenuExpanded by remember { mutableStateOf(false) }
    var lastAddedName by remember { mutableStateOf<String?>(null) }

    val nameFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isEditingExisting) {
        if (!isEditingExisting) {
            nameFocusRequester.requestFocus()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditingExisting) "Editar producto" else "Añadir producto",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                lastAddedName?.let { added ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Añadido: $added",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            if (it.length <= 80) {
                                name = it
                                showError = false
                            }
                        },
                        label = { Text("Producto", maxLines = 1) },
                        placeholder = { Text("Ej. Leche") },
                        singleLine = true,
                        isError = showError && name.trim().isEmpty(),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next,
                        ),
                        modifier = Modifier
                            .weight(1.65f)
                            .focusRequester(nameFocusRequester)
                            .testTag("item_name_input"),
                    )

                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { if (it.length <= 30) quantity = it },
                        label = { Text("Cantidad", maxLines = 1) },
                        placeholder = { Text("2 uds") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val trimmed = name.trim()
                                if (trimmed.isEmpty()) showError = true
                                else onSave(trimmed, quantity.trim(), aisle.trim(), note.trim())
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("item_quantity_input"),
                    )
                }

                if (showError && name.trim().isEmpty()) {
                    Text(
                        text = "Introduce el nombre del producto",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = aisleMenuExpanded,
                    onExpandedChange = { aisleMenuExpanded = it },
                ) {
                    OutlinedTextField(
                        value = aisle,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        label = { Text("Sección o pasillo (opcional)") },
                        placeholder = { Text("Elegir sección") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = aisleMenuExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("item_aisle_dropdown"),
                    )

                    ExposedDropdownMenu(
                        expanded = aisleMenuExpanded,
                        onDismissRequest = { aisleMenuExpanded = false },
                    ) {
                        if (aisle.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Sin sección") },
                                onClick = {
                                    aisle = ""
                                    aisleMenuExpanded = false
                                },
                            )
                        }
                        AISLE_SUGGESTIONS.forEach { suggestion ->
                            DropdownMenuItem(
                                text = { Text(suggestion) },
                                trailingIcon = if (aisle == suggestion) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    aisle = suggestion
                                    aisleMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 120) note = it },
                    label = { Text("Nota (opcional)") },
                    placeholder = { Text("Marca, sin gluten…") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val trimmed = name.trim()
                            if (trimmed.isEmpty()) showError = true
                            else onSave(trimmed, quantity.trim(), aisle.trim(), note.trim())
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("item_note_input"),
                )

                if (!isEditingExisting && onSaveAndAddAnother != null) {
                    OutlinedButton(
                        onClick = {
                            val trimmed = name.trim()
                            if (trimmed.isEmpty()) {
                                showError = true
                            } else {
                                onSaveAndAddAnother(trimmed, quantity.trim(), aisle.trim(), note.trim())
                                lastAddedName = trimmed
                                name = ""
                                quantity = ""
                                aisle = ""
                                note = ""
                                showError = false
                                nameFocusRequester.requestFocus()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_and_add_another_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Guardar y añadir otro")
                    }
                }

                if (isEditingExisting && onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_item_dialog_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Eliminar producto")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        showError = true
                    } else {
                        onSave(trimmed, quantity.trim(), aisle.trim(), note.trim())
                    }
                },
                modifier = Modifier.testTag("save_item_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_item_button"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
fun AccountSyncDialog(
    displayName: String?,
    email: String?,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.account_dialog_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp),
                        )
                        Column {
                            if (!displayName.isNullOrBlank()) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            Text(
                                text = email ?: "Cuenta de Google vinculada",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.account_sync_info),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("account_close_button"),
            ) {
                Text("Entendido")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onSignOut,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
                modifier = Modifier.testTag("sign_out_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.account_sign_out))
            }
        },
    )
}
