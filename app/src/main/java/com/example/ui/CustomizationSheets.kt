package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AISLE_SUGGESTIONS
import com.example.data.AisleClassifier
import com.example.data.AisleColor
import com.example.data.CustomAisle
import com.example.data.HabitualItem
import com.example.data.ShoppingItem

enum class PersonalizeTab {
    AISLES,
    HABITUALS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitualsPickerSheet(
    habitualItems: List<HabitualItem>,
    pendingStoreItems: List<ShoppingItem>,
    accentColor: Color,
    onDismiss: () -> Unit,
    onAddHabitualToStore: (HabitualItem) -> Unit,
    onRemovePendingItem: (String) -> Unit,
    onOpenPersonalizeHabituals: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current

    val pendingByNormalizedName = remember(pendingStoreItems) {
        pendingStoreItems.associateBy { it.name.trim().lowercase() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.items_habituals),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "Toca para añadir o quitar de la lista",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenPersonalizeHabituals()
                    },
                    modifier = Modifier.testTag("manage_habituals_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Editar")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (habitualItems.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "No tienes productos habituales configurados.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenPersonalizeHabituals()
                            }
                        ) {
                            Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Añadir habituales")
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        itemsIndexed(
                            items = habitualItems,
                            key = { _, item -> item.id },
                        ) { index, habitual ->
                            val existingPending = pendingByNormalizedName[habitual.name.trim().lowercase()]
                            val isSelected = existingPending != null

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (existingPending != null) {
                                            onRemovePendingItem(existingPending.id)
                                        } else {
                                            onAddHabitualToStore(habitual)
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .testTag("habitual_pick_${habitual.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (isSelected) accentColor else Color.Transparent)
                                        .border(
                                            width = 1.75.dp,
                                            color = if (isSelected) accentColor else MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(7.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = habitual.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (habitual.quantity.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                            ) {
                                                Text(
                                                    text = habitual.quantity,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (habitual.aisle.isNotBlank()) {
                                        Text(
                                            text = habitual.aisle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                if (isSelected) {
                                    Text(
                                        text = "En lista",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentColor,
                                    )
                                }
                            }

                            if (index < habitualItems.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.75.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("habituals_done_button"),
            ) {
                Text("Listo")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalizeSheet(
    initialTab: PersonalizeTab,
    aisles: List<CustomAisle>,
    habitualItems: List<HabitualItem>,
    onDismiss: () -> Unit,
    onAddAisle: (name: String, colorKey: AisleColor) -> Unit,
    onUpdateAisle: (aisle: CustomAisle, newName: String, newColorKey: AisleColor) -> Unit,
    onMoveAisle: (fromIndex: Int, toIndex: Int) -> Unit,
    onDeleteAisle: (String) -> Unit,
    onAddHabitual: (name: String, quantity: String, aisle: String) -> Unit,
    onUpdateHabitual: (id: String, name: String, quantity: String, aisle: String) -> Unit,
    onDeleteHabitual: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }

    var showCreateAisleDialog by remember { mutableStateOf(false) }
    var editingAisle by remember { mutableStateOf<CustomAisle?>(null) }

    var showCreateHabitualDialog by remember { mutableStateOf(false) }
    var editingHabitual by remember { mutableStateOf<HabitualItem?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.items_personalize),
                    style = MaterialTheme.typography.titleLarge,
                )
                TextButton(onClick = onDismiss) {
                    Text("Cerrar")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 2-tab pill selector: Pasillos | Habituales
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PersonalizeTabButton(
                        label = "Pasillos (${aisles.size})",
                        selected = selectedTab == PersonalizeTab.AISLES,
                        onClick = { selectedTab = PersonalizeTab.AISLES },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("personalize_tab_aisles"),
                    )
                    PersonalizeTabButton(
                        label = "Habituales (${habitualItems.size})",
                        selected = selectedTab == PersonalizeTab.HABITUALS,
                        onClick = { selectedTab = PersonalizeTab.HABITUALS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("personalize_tab_habituals"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (selectedTab) {
                PersonalizeTab.AISLES -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Orden, nombres y colores",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = { showCreateAisleDialog = true },
                            modifier = Modifier.testTag("add_aisle_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Nuevo pasillo")
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp),
                    ) {
                        LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
                            itemsIndexed(
                                items = aisles,
                                key = { _, aisle -> aisle.id },
                            ) { index, aisle ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .clickable { editingAisle = aisle }
                                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(aisle.resolvedColor.color),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = aisle.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )

                                    IconButton(
                                        onClick = { onMoveAisle(index, index - 1) },
                                        enabled = index > 0,
                                        modifier = Modifier.testTag("move_aisle_up_${aisle.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowUp,
                                            contentDescription = "Subir pasillo",
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveAisle(index, index + 1) },
                                        enabled = index < aisles.lastIndex,
                                        modifier = Modifier.testTag("move_aisle_down_${aisle.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Bajar pasillo",
                                        )
                                    }
                                    IconButton(
                                        onClick = { editingAisle = aisle },
                                        modifier = Modifier.testTag("edit_aisle_${aisle.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Editar pasillo",
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                                if (index < aisles.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.75.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    )
                                }
                            }
                        }
                    }
                }

                PersonalizeTab.HABITUALS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Productos de compra frecuente",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = { showCreateHabitualDialog = true },
                            modifier = Modifier.testTag("add_habitual_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Añadir")
                        }
                    }

                    if (habitualItems.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Aún no hay productos habituales. Pulsa + Añadir para crear tu lista.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 400.dp),
                        ) {
                            LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
                                items(
                                    items = habitualItems,
                                    key = { it.id },
                                ) { habitual ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 52.dp)
                                            .clickable { editingHabitual = habitual }
                                            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = habitual.name,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                                if (habitual.quantity.isNotBlank()) {
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                                    ) {
                                                        Text(
                                                            text = habitual.quantity,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            if (habitual.aisle.isNotBlank()) {
                                                Text(
                                                    text = habitual.aisle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = { editingHabitual = habitual },
                                            modifier = Modifier.testTag("edit_habitual_${habitual.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Editar producto habitual",
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                    }
                                    HorizontalDivider(
                                        thickness = 0.75.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showCreateAisleDialog) {
        AisleEditorDialog(
            initialAisle = null,
            canDelete = false,
            onDismiss = { showCreateAisleDialog = false },
            onSave = { name, color ->
                showCreateAisleDialog = false
                onAddAisle(name, color)
            },
        )
    }

    editingAisle?.let { aisle ->
        AisleEditorDialog(
            initialAisle = aisle,
            canDelete = aisles.size > 1,
            onDismiss = { editingAisle = null },
            onSave = { name, color ->
                editingAisle = null
                onUpdateAisle(aisle, name, color)
            },
            onDelete = {
                editingAisle = null
                onDeleteAisle(aisle.id)
            },
        )
    }

    if (showCreateHabitualDialog) {
        HabitualItemEditorDialog(
            initialItem = null,
            availableAisles = aisles,
            onDismiss = { showCreateHabitualDialog = false },
            onSave = { name, quantity, aisle ->
                showCreateHabitualDialog = false
                onAddHabitual(name, quantity, aisle)
            },
        )
    }

    editingHabitual?.let { habitual ->
        HabitualItemEditorDialog(
            initialItem = habitual,
            availableAisles = aisles,
            onDismiss = { editingHabitual = null },
            onSave = { name, quantity, aisle ->
                editingHabitual = null
                onUpdateHabitual(habitual.id, name, quantity, aisle)
            },
            onDelete = {
                editingHabitual = null
                onDeleteHabitual(habitual.id)
            },
        )
    }
}

@Composable
private fun PersonalizeTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .defaultMinSize(minHeight = 38.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AisleEditorDialog(
    initialAisle: CustomAisle?,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, colorKey: AisleColor) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var name by remember(initialAisle) { mutableStateOf(initialAisle?.name.orEmpty()) }
    var colorKey by remember(initialAisle) {
        mutableStateOf(initialAisle?.resolvedColor ?: AisleColor.EMERALD)
    }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialAisle == null) "Nuevo pasillo" else "Editar pasillo",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 40) {
                            name = it
                            showError = false
                        }
                    },
                    label = { Text("Nombre del pasillo") },
                    placeholder = { Text("Ej. Mascotas, Bodega…") },
                    singleLine = true,
                    isError = showError && name.trim().isEmpty(),
                    supportingText = {
                        if (showError && name.trim().isEmpty()) {
                            Text("Introduce un nombre")
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("aisle_name_input"),
                )

                Text(
                    text = "Color de la barra",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AisleColor.entries.forEach { swatch ->
                        val selected = colorKey == swatch
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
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
                                .clickable { colorKey = swatch },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = swatch.labelEs,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                if (initialAisle != null && canDelete && onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Eliminar pasillo")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) showError = true else onSave(trimmed, colorKey)
                },
                modifier = Modifier.testTag("save_aisle_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitualItemEditorDialog(
    initialItem: HabitualItem?,
    availableAisles: List<CustomAisle>,
    onDismiss: () -> Unit,
    onSave: (name: String, quantity: String, aisle: String) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val isEditing = initialItem != null
    var name by remember(initialItem) { mutableStateOf(initialItem?.name.orEmpty()) }
    var quantity by remember(initialItem) { mutableStateOf(initialItem?.quantity.orEmpty()) }
    var aisle by remember(initialItem) { mutableStateOf(initialItem?.aisle.orEmpty()) }
    var hasManualAisle by remember(initialItem) { mutableStateOf(isEditing) }
    var showError by remember { mutableStateOf(false) }
    var aisleMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) "Editar habitual" else "Nuevo habitual",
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
                                if (!hasManualAisle) {
                                    aisle = AisleClassifier.detectAisle(it, availableAisles)
                                }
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
                        modifier = Modifier.weight(1.65f),
                    )

                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { if (it.length <= 30) quantity = it },
                        label = { Text("Cantidad", maxLines = 1) },
                        placeholder = { Text("6 L") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val trimmed = name.trim()
                                if (trimmed.isEmpty()) showError = true
                                else onSave(trimmed, quantity.trim(), aisle.trim())
                            }
                        ),
                        modifier = Modifier.weight(1f),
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
                        label = { Text("Sección o pasillo") },
                        placeholder = { Text("Se detecta al escribir") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = aisleMenuExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )

                    ExposedDropdownMenu(
                        expanded = aisleMenuExpanded,
                        onDismissRequest = { aisleMenuExpanded = false },
                    ) {
                        val options = remember(availableAisles) {
                            availableAisles.map { it.name }.ifEmpty { AISLE_SUGGESTIONS }
                        }
                        options.forEach { suggestion ->
                            DropdownMenuItem(
                                text = { Text(suggestion) },
                                onClick = {
                                    aisle = suggestion
                                    hasManualAisle = true
                                    aisleMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                if (isEditing && onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Eliminar habitual")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) showError = true
                    else onSave(trimmed, quantity.trim(), aisle.trim())
                }
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
