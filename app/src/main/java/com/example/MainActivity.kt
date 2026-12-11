package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutWithCleanup
import com.example.data.CustomizationRepository
import com.example.data.ShoppingRepository
import com.example.ui.AccountSyncDialog
import com.example.ui.AuthScreen
import com.example.ui.ShoppingViewModel
import com.example.ui.StoreDetailScreen
import com.example.ui.StoresScreen
import com.example.ui.UiState
import com.example.ui.theme.CompraListaTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompraListaTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedApp(
                currentUserId = uid,
                userEmail = user.email,
                userDisplayName = user.displayName,
                onSignOut = {
                    signOutWithCleanup(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null },
                    )
                },
            )
        }
    }
}

@Composable
private fun AuthenticatedApp(
    currentUserId: String,
    userEmail: String?,
    userDisplayName: String?,
    onSignOut: () -> Unit,
) {
    val viewModel: ShoppingViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ShoppingViewModel(
                    repository = ShoppingRepository(db),
                    customizationRepository = CustomizationRepository(db),
                    currentUserId = currentUserId,
                )
            }
        },
    )

    val uiState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedStoreId by rememberSaveable(currentUserId) { mutableStateOf<String?>(null) }
    var showAccountDialog by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val selectedStoreSummary = remember(uiState, selectedStoreId) {
        val targetId = selectedStoreId ?: return@remember null
        val success = uiState as? UiState.Success ?: return@remember null
        success.data.stores.firstOrNull { it.store.id == targetId }
    }

    // If the selected store was deleted from another device, cleanly return to stores list
    LaunchedEffect(uiState, selectedStoreId) {
        if (selectedStoreId != null && uiState is UiState.Success) {
            val stillExists = (uiState as UiState.Success).data.stores.any { it.store.id == selectedStoreId }
            if (!stillExists) {
                selectedStoreId = null
            }
        }
    }

    Crossfade(
        targetState = selectedStoreSummary,
        label = "screenTransition",
    ) { detailSummary ->
        if (detailSummary == null) {
            StoresScreen(
                uiState = uiState,
                userEmail = userEmail,
                userDisplayName = userDisplayName,
                snackbarHostState = snackbarHostState,
                onOpenStore = { storeId -> selectedStoreId = storeId },
                onCreateStore = { name, category, colorKey, note ->
                    viewModel.createStore(name, category, colorKey, note) { createdId ->
                        selectedStoreId = createdId
                    }
                },
                onUpdateStore = { storeId, name, category, colorKey, note ->
                    viewModel.updateStore(storeId, name, category, colorKey, note)
                },
                onDeleteStore = { storeId ->
                    viewModel.deleteStore(storeId)
                },
                onOpenAccountDialog = { showAccountDialog = true },
            )
        } else {
            val dashboardData = (uiState as? UiState.Success)?.data
            val aisles = dashboardData?.aisles.orEmpty()
            val habitualItems = dashboardData?.habitualItems.orEmpty()

            StoreDetailScreen(
                summary = detailSummary,
                aisles = aisles,
                habitualItems = habitualItems,
                snackbarHostState = snackbarHostState,
                onBack = { selectedStoreId = null },
                onUpdateStore = { name, category, colorKey, note ->
                    viewModel.updateStore(detailSummary.store.id, name, category, colorKey, note)
                },
                onDeleteStore = {
                    val storeId = detailSummary.store.id
                    selectedStoreId = null
                    viewModel.deleteStore(storeId)
                },
                onAddItem = { name, quantity, aisle, note ->
                    viewModel.addItem(detailSummary.store.id, name, quantity, aisle, note)
                },
                onToggleItemChecked = { item ->
                    viewModel.toggleItemChecked(item)
                },
                onUpdateItem = { itemId, name, quantity, aisle, note, checked ->
                    viewModel.updateItem(itemId, name, quantity, aisle, note, checked)
                },
                onDeleteItem = { itemId ->
                    viewModel.deleteItem(itemId)
                },
                onClearChecked = { checkedItems ->
                    viewModel.clearCheckedItems(checkedItems)
                },
                onUncheckAll = { checkedItems ->
                    viewModel.uncheckAllItems(checkedItems)
                },
                onAddAisle = { name, colorKey ->
                    viewModel.addAisle(name, colorKey, aisles.size)
                },
                onUpdateAisle = { aisle, newName, newColorKey ->
                    viewModel.updateAisle(aisle, newName, newColorKey)
                },
                onMoveAisle = { fromIndex, toIndex ->
                    viewModel.moveAisle(aisles, fromIndex, toIndex)
                },
                onDeleteAisle = { aisleId ->
                    viewModel.deleteAisle(aisleId)
                },
                onAddHabitual = { name, quantity, aisle ->
                    viewModel.addHabitualItem(name, quantity, aisle)
                },
                onUpdateHabitual = { id, name, quantity, aisle ->
                    viewModel.updateHabitualItem(id, name, quantity, aisle)
                },
                onDeleteHabitual = { id ->
                    viewModel.deleteHabitualItem(id)
                },
            )
        }
    }

    if (showAccountDialog) {
        AccountSyncDialog(
            displayName = userDisplayName,
            email = userEmail,
            onDismiss = { showAccountDialog = false },
            onSignOut = {
                showAccountDialog = false
                onSignOut()
            },
        )
    }
}
