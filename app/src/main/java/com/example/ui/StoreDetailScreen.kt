package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ShoppingItem
import com.example.data.StoreCategory
import com.example.data.StoreColor

@Composable
fun StoreDetailScreen(
    summary: StoreWithSummary,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onUpdateStore: (name: String, category: StoreCategory, colorKey: StoreColor, note: String) -> Unit,
    onDeleteStore: () -> Unit,
    onAddItem: (name: String, quantity: String, aisle: String, note: String) -> Unit,
    onToggleItemChecked: (ShoppingItem) -> Unit,
    onUpdateItem: (itemId: String, name: String, quantity: String, aisle: String, note: String, checked: Boolean) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClearChecked: (List<ShoppingItem>) -> Unit,
    onUncheckAll: (List<ShoppingItem>) -> Unit,
) {
    BackHandler(onBack = onBack)

    val store = summary.store
    val accentColor = store.resolvedColor.color
    val haptics = LocalHapticFeedback.current

    var quickName by remember { mutableStateOf("") }
    var showAddDetailsDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var showEditStoreDialog by remember { mutableStateOf(false) }
    var showDeleteStoreConfirm by remember { mutableStateOf(false) }
    var showCheckedSection by remember { mutableStateOf(true) }
    var menuExpanded by remember { mutableStateOf(false) }

    val pendingItems = remember(summary.items) { summary.items.filter { !it.checked } }
    val checkedItems = remember(summary.items) { summary.items.filter { it.checked } }

    fun submitQuickAdd() {
        val trimmed = quickName.trim()
        if (trimmed.isNotEmpty()) {
            onAddItem(trimmed, "", "", "")
            quickName = ""
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding(),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDetailsDialog = true },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_add_item),
                    )
                },
                text = { Text(stringResource(R.string.items_add_fab)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_item_fab"),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
            ) {
                // Top Bar
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 1.dp,
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accentColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = store.resolvedCategory.icon,
                                    contentDescription = store.resolvedCategory.labelEs,
                                    tint = accentColor,
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = store.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = when {
                                        summary.totalCount == 0 -> store.resolvedCategory.labelEs
                                        pendingItems.isEmpty() -> "¡Compra completada!"
                                        pendingItems.size == 1 -> "1 producto por comprar"
                                        else -> "${pendingItems.size} productos por comprar"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            IconButton(
                                onClick = { showEditStoreDialog = true },
                                modifier = Modifier.testTag("edit_store_top_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.store_edit),
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { menuExpanded = true },
                                    modifier = Modifier.testTag("detail_menu_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.cd_more_options),
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                ) {
                                    if (checkedItems.isNotEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.items_uncheck_all)) },
                                            leadingIcon = { Icon(Icons.Rounded.Replay, contentDescription = null) },
                                            onClick = {
                                                menuExpanded = false
                                                onUncheckAll(checkedItems)
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.items_clear_checked)) },
                                            leadingIcon = { Icon(Icons.Rounded.CleaningServices, contentDescription = null) },
                                            onClick = {
                                                menuExpanded = false
                                                onClearChecked(checkedItems)
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.store_edit)) },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                        onClick = {
                                            menuExpanded = false
                                            showEditStoreDialog = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.store_delete)) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            showDeleteStoreConfirm = true
                                        },
                                    )
                                }
                            }
                        }

                        if (summary.totalCount > 0) {
                            val progress = checkedItems.size.toFloat() / summary.totalCount.toFloat()
                            LinearProgressIndicator(
                                progress = { progress },
                                color = accentColor,
                                trackColor = accentColor.copy(alpha = 0.14f),
                                strokeCap = StrokeCap.Butt,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp),
                            )
                        }
                    }
                }

                // Quick-Add Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = quickName,
                        onValueChange = { if (it.length <= 80) quickName = it },
                        placeholder = { Text(stringResource(R.string.items_quick_add_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitQuickAdd() }),
                        trailingIcon = {
                            IconButton(
                                onClick = { showAddDetailsDialog = true },
                                modifier = Modifier.testTag("add_item_details_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = stringResource(R.string.items_add_details),
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_input"),
                    )

                    FilledIconButton(
                        onClick = { submitQuickAdd() },
                        enabled = quickName.trim().isNotEmpty(),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = accentColor,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("quick_add_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_item),
                        )
                    }
                }

                // List Content
                if (summary.items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 28.dp, end = 28.dp, top = 24.dp, bottom = 96.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingCartCheckout,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.items_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.items_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 104.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (pendingItems.isNotEmpty()) {
                            item(key = "header_pending") {
                                Text(
                                    text = "${stringResource(R.string.items_pending_section)} (${pendingItems.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = accentColor,
                                    modifier = Modifier.padding(vertical = 4.dp),
                                )
                            }
                            items(
                                items = pendingItems,
                                key = { it.id },
                            ) { item ->
                                ShoppingItemRow(
                                    item = item,
                                    accentColor = accentColor,
                                    onToggle = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleItemChecked(item)
                                    },
                                    onEdit = { editingItem = item },
                                    onDelete = { onDeleteItem(item.id) },
                                )
                            }
                        }

                        if (checkedItems.isNotEmpty()) {
                            item(key = "header_checked") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp, bottom = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showCheckedSection = !showCheckedSection }
                                            .padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "${stringResource(R.string.items_checked_section)} (${checkedItems.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Icon(
                                            imageVector = if (showCheckedSection) {
                                                Icons.Rounded.ExpandLess
                                            } else {
                                                Icons.Rounded.ExpandMore
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(
                                            onClick = { onUncheckAll(checkedItems) },
                                            modifier = Modifier.testTag("uncheck_all_button"),
                                        ) {
                                            Text("Reutilizar")
                                        }
                                        TextButton(
                                            onClick = { onClearChecked(checkedItems) },
                                            colors = ButtonDefaults.textButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error,
                                            ),
                                            modifier = Modifier.testTag("clear_checked_button"),
                                        ) {
                                            Text("Limpiar")
                                        }
                                    }
                                }
                            }

                            if (showCheckedSection) {
                                items(
                                    items = checkedItems,
                                    key = { it.id },
                                ) { item ->
                                    ShoppingItemRow(
                                        item = item,
                                        accentColor = accentColor,
                                        onToggle = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleItemChecked(item)
                                        },
                                        onEdit = { editingItem = item },
                                        onDelete = { onDeleteItem(item.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDetailsDialog) {
        ItemEditorDialog(
            initialItem = if (quickName.isNotBlank()) {
                ShoppingItem(name = quickName.trim())
            } else {
                null
            },
            onDismiss = { showAddDetailsDialog = false },
            onSave = { name, quantity, aisle, note ->
                showAddDetailsDialog = false
                quickName = ""
                onAddItem(name, quantity, aisle, note)
            },
            onSaveAndAddAnother = { name, quantity, aisle, note ->
                quickName = ""
                onAddItem(name, quantity, aisle, note)
            },
        )
    }

    editingItem?.let { item ->
        ItemEditorDialog(
            initialItem = item,
            onDismiss = { editingItem = null },
            onSave = { name, quantity, aisle, note ->
                editingItem = null
                onUpdateItem(item.id, name, quantity, aisle, note, item.checked)
            },
            onDelete = {
                editingItem = null
                onDeleteItem(item.id)
            },
        )
    }

    if (showEditStoreDialog) {
        StoreEditorDialog(
            initialStore = store,
            onDismiss = { showEditStoreDialog = false },
            onSave = { name, category, colorKey, note ->
                showEditStoreDialog = false
                onUpdateStore(name, category, colorKey, note)
            },
        )
    }

    if (showDeleteStoreConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteStoreConfirm = false },
            title = { Text(stringResource(R.string.store_delete_confirm_title)) },
            text = { Text("${store.name}: ${stringResource(R.string.store_delete_confirm_body)}") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteStoreConfirm = false
                        onDeleteStore()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteStoreConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ShoppingItemRow(
    item: ShoppingItem,
    accentColor: Color,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue = if (item.checked) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "itemContainerColor",
    )

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (item.checked) 0.dp else 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onToggle)
            .testTag("shopping_item_${item.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (item.checked) accentColor else Color.Transparent)
                    .border(
                        width = 2.dp,
                        color = if (item.checked) accentColor else accentColor.copy(alpha = 0.65f),
                        shape = CircleShape,
                    )
                    .clickable(onClick = onToggle)
                    .testTag("toggle_item_${item.id}"),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.animation.AnimatedVisibility(visible = item.checked) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (item.checked) FontWeight.Normal else FontWeight.SemiBold,
                        color = if (item.checked) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.weight(1f, fill = false),
                    )

                    if (item.quantity.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (item.checked) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                accentColor.copy(alpha = 0.14f)
                            },
                        ) {
                            Text(
                                text = item.quantity,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (item.checked) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    accentColor
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                if (item.aisle.isNotBlank() || item.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = listOfNotNull(
                            item.aisle.takeIf { it.isNotBlank() },
                            item.note.takeIf { it.isNotBlank() },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("edit_item_${item.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Editar producto",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }

            if (item.checked) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_item_${item.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Eliminar producto",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}
