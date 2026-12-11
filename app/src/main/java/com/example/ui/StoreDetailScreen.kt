package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AisleColor
import com.example.data.CustomAisle
import com.example.data.HabitualItem
import com.example.data.ShoppingItem
import com.example.data.StoreCategory
import com.example.data.StoreColor
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentBerry
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTerracotta
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.MarketEmerald
import com.example.ui.theme.Saffron

private enum class ItemsFilter {
    ALL,
    PENDING,
}

private data class DepartmentGroup(
    val name: String,
    val accentColor: Color,
    val items: List<ShoppingItem>,
)

@Composable
fun StoreDetailScreen(
    summary: StoreWithSummary,
    aisles: List<CustomAisle>,
    habitualItems: List<HabitualItem>,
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
    onAddAisle: (name: String, colorKey: AisleColor) -> Unit,
    onUpdateAisle: (aisle: CustomAisle, newName: String, newColorKey: AisleColor) -> Unit,
    onMoveAisle: (fromIndex: Int, toIndex: Int) -> Unit,
    onDeleteAisle: (String) -> Unit,
    onAddHabitual: (name: String, quantity: String, aisle: String) -> Unit,
    onUpdateHabitual: (id: String, name: String, quantity: String, aisle: String) -> Unit,
    onDeleteHabitual: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val store = summary.store
    val accentColor = store.resolvedColor.color
    val haptics = LocalHapticFeedback.current

    var selectedFilter by remember { mutableStateOf(ItemsFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var showEditStoreDialog by remember { mutableStateOf(false) }
    var showDeleteStoreConfirm by remember { mutableStateOf(false) }
    var showCheckedSection by remember { mutableStateOf(true) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showHabitualsSheet by remember { mutableStateOf(false) }
    var personalizeSheetTab by remember { mutableStateOf<PersonalizeTab?>(null) }

    val pendingItems = remember(summary.items) { summary.items.filter { !it.checked } }
    val checkedItems = remember(summary.items) { summary.items.filter { it.checked } }

    val fallbackDeptColor = MaterialTheme.colorScheme.outline
    val departmentGroups = remember(pendingItems, aisles, fallbackDeptColor) {
        groupItemsByDepartment(pendingItems, aisles, fallbackDeptColor)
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
                onClick = { showAddDialog = true },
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
                .navigationBarsPadding(),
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
                                        else -> "${checkedItems.size} de ${summary.totalCount} en el carrito"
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
                                    .height(3.dp),
                            )
                        }
                    }
                }

                // List Content
                if (summary.items.isEmpty()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, top = 12.dp),
                        ) {
                            StoreToolsPillRow(
                                habitualCount = habitualItems.size,
                                onOpenPersonalize = { personalizeSheetTab = PersonalizeTab.AISLES },
                                onOpenHabituals = { showHabitualsSheet = true },
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(start = 28.dp, end = 28.dp, top = 16.dp, bottom = 96.dp),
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
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = 10.dp,
                            bottom = 104.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item(key = "tools_row") {
                            StoreToolsPillRow(
                                habitualCount = habitualItems.size,
                                onOpenPersonalize = { personalizeSheetTab = PersonalizeTab.AISLES },
                                onOpenHabituals = { showHabitualsSheet = true },
                            )
                        }

                        item(key = "filter_bar") {
                            FilterPillRow(
                                selectedFilter = selectedFilter,
                                pendingCount = pendingItems.size,
                                onSelectFilter = { selectedFilter = it },
                            )
                        }

                        if (departmentGroups.isEmpty() && selectedFilter == ItemsFilter.PENDING) {
                            item(key = "all_bought_notice") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "¡Todo comprado!",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = "No queda nada pendiente en esta lista.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        TextButton(onClick = { selectedFilter = ItemsFilter.ALL }) {
                                            Text("Ver todo")
                                        }
                                    }
                                }
                            }
                        }

                        items(
                            items = departmentGroups,
                            key = { "dept_${it.name}" },
                        ) { group ->
                            DepartmentGroupRow(
                                group = group,
                                accentColor = accentColor,
                                onToggle = { item ->
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleItemChecked(item)
                                },
                                onEdit = { editingItem = it },
                                onDelete = { onDeleteItem(it.id) },
                            )
                        }

                        if (selectedFilter == ItemsFilter.ALL && checkedItems.isNotEmpty()) {
                            item(key = "header_checked") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showCheckedSection = !showCheckedSection }
                                            .padding(horizontal = 4.dp, vertical = 6.dp),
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
                                item(key = "checked_group_card") {
                                    Surface(
                                        shape = RoundedCornerShape(13.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column {
                                            checkedItems.forEachIndexed { index, item ->
                                                CompactItemRow(
                                                    item = item,
                                                    accentColor = accentColor,
                                                    onToggle = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onToggleItemChecked(item)
                                                    },
                                                    onEdit = { editingItem = item },
                                                    onDelete = { onDeleteItem(item.id) },
                                                )
                                                if (index < checkedItems.lastIndex) {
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
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        ItemEditorDialog(
            initialItem = null,
            availableAisles = aisles,
            onDismiss = { showAddDialog = false },
            onSave = { name, quantity, aisle, note ->
                showAddDialog = false
                onAddItem(name, quantity, aisle, note)
            },
        )
    }

    editingItem?.let { item ->
        ItemEditorDialog(
            initialItem = item,
            availableAisles = aisles,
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

    if (showHabitualsSheet) {
        HabitualsPickerSheet(
            habitualItems = habitualItems,
            pendingStoreItems = pendingItems,
            accentColor = accentColor,
            onDismiss = { showHabitualsSheet = false },
            onAddHabitualToStore = { habitual ->
                onAddItem(habitual.name, habitual.quantity, habitual.aisle, "")
            },
            onRemovePendingItem = onDeleteItem,
            onOpenPersonalizeHabituals = {
                personalizeSheetTab = PersonalizeTab.HABITUALS
            },
        )
    }

    personalizeSheetTab?.let { activeTab ->
        PersonalizeSheet(
            initialTab = activeTab,
            aisles = aisles,
            habitualItems = habitualItems,
            onDismiss = { personalizeSheetTab = null },
            onAddAisle = onAddAisle,
            onUpdateAisle = onUpdateAisle,
            onMoveAisle = onMoveAisle,
            onDeleteAisle = onDeleteAisle,
            onAddHabitual = onAddHabitual,
            onUpdateHabitual = onUpdateHabitual,
            onDeleteHabitual = onDeleteHabitual,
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
private fun StoreToolsPillRow(
    habitualCount: Int,
    onOpenPersonalize: () -> Unit,
    onOpenHabituals: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onOpenPersonalize,
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = androidx.compose.foundation.BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
            ),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("personalize_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.items_personalize),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Surface(
            onClick = onOpenHabituals,
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = androidx.compose.foundation.BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
            ),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("habituals_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.items_habituals),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = habitualCount.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun FilterPillRow(
    selectedFilter: ItemsFilter,
    pendingCount: Int,
    onSelectFilter: (ItemsFilter) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterSegmentButton(
                    label = stringResource(R.string.items_filter_all),
                    selected = selectedFilter == ItemsFilter.ALL,
                    onClick = { onSelectFilter(ItemsFilter.ALL) },
                    modifier = Modifier.testTag("filter_all_button"),
                )
                FilterSegmentButton(
                    label = if (pendingCount > 0) {
                        "${stringResource(R.string.items_filter_pending)} ($pendingCount)"
                    } else {
                        stringResource(R.string.items_filter_pending)
                    },
                    selected = selectedFilter == ItemsFilter.PENDING,
                    onClick = { onSelectFilter(ItemsFilter.PENDING) },
                    modifier = Modifier.testTag("filter_pending_button"),
                )
            }
        }
    }
}

@Composable
private fun FilterSegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "filterPillBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "filterPillFg",
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(onClick = onClick)
            .defaultMinSize(minHeight = 36.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
private fun DepartmentGroupRow(
    group: DepartmentGroup,
    accentColor: Color,
    onToggle: (ShoppingItem) -> Unit,
    onEdit: (ShoppingItem) -> Unit,
    onDelete: (ShoppingItem) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left department label
        Box(
            modifier = Modifier
                .width(86.dp)
                .fillMaxHeight()
                .padding(end = 8.dp, top = 4.dp, bottom = 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = group.name.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    letterSpacing = 0.4.sp,
                ),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Thin vertical department color indicator
        Box(
            modifier = Modifier
                .padding(vertical = 2.dp)
                .width(3.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(group.accentColor),
        )

        Spacer(modifier = Modifier.width(10.dp))

        // Grouped compact item rows inside a single card
        Surface(
            shape = RoundedCornerShape(13.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 1.dp,
            modifier = Modifier.weight(1f),
        ) {
            Column {
                group.items.forEachIndexed { index, item ->
                    CompactItemRow(
                        item = item,
                        accentColor = accentColor,
                        onToggle = { onToggle(item) },
                        onEdit = { onEdit(item) },
                        onDelete = { onDelete(item) },
                    )
                    if (index < group.items.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactItemRow(
    item: ShoppingItem,
    accentColor: Color,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 38.dp)
            .combinedClickable(
                onClick = onToggle,
                onLongClick = onEdit,
            )
            .padding(start = 6.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
            .testTag("shopping_item_${item.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .clickable(onClick = onToggle)
                .testTag("toggle_item_${item.id}"),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (item.checked) accentColor else Color.Transparent)
                    .border(
                        width = 1.6.dp,
                        color = if (item.checked) accentColor else MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(6.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.animation.AnimatedVisibility(visible = item.checked) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                fontWeight = if (item.checked) FontWeight.Normal else FontWeight.Medium,
                color = if (item.checked) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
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
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(onClick = onDelete)
                .testTag("delete_item_${item.id}"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Eliminar producto",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

private fun groupItemsByDepartment(
    items: List<ShoppingItem>,
    aisles: List<CustomAisle>,
    fallbackColor: Color,
): List<DepartmentGroup> {
    if (items.isEmpty()) return emptyList()

    val othersName = aisles.firstOrNull {
        it.baseKey.equals("Otros", ignoreCase = true) ||
            it.name.equals("Otros", ignoreCase = true)
    }?.name ?: "Otros"

    val grouped = items.groupBy { item ->
        item.aisle.trim().ifEmpty { othersName }
    }

    val aisleByName = aisles.withIndex().associate { (index, aisle) ->
        aisle.name.lowercase() to (index to aisle.resolvedColor.color)
    }
    val aisleByBaseKey = aisles.withIndex()
        .filter { it.value.baseKey.isNotBlank() }
        .associate { (index, aisle) ->
            aisle.baseKey.lowercase() to (index to aisle.resolvedColor.color)
        }

    val sortedKeys = grouped.keys.sortedWith(
        compareBy<String>(
            { key ->
                val lower = key.lowercase()
                aisleByName[lower]?.first
                    ?: aisleByBaseKey[lower]?.first
                    ?: Int.MAX_VALUE - 1
            },
            { it.lowercase() },
        )
    )

    return sortedKeys.map { dept ->
        val lower = dept.lowercase()
        val matchedColor = aisleByName[lower]?.second
            ?: aisleByBaseKey[lower]?.second
            ?: departmentColor(dept, fallbackColor)
        DepartmentGroup(
            name = dept,
            accentColor = matchedColor,
            items = grouped.getValue(dept),
        )
    }
}

private fun departmentColor(department: String, fallbackColor: Color): Color {
    return when (department.lowercase()) {
        "fruta y verdura" -> MarketEmerald
        "lácteos" -> AccentCobalt
        "panadería" -> Saffron
        "carnes y pescado" -> AccentTerracotta
        "despensa" -> AccentAmber
        "bebidas" -> AccentTeal
        "congelados" -> EmeraldLight
        "limpieza" -> AccentBerry
        "higiene" -> AccentTeal
        else -> fallbackColor
    }
}
