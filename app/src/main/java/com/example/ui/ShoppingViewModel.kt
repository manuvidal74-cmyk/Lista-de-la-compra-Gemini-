package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ShoppingItem
import com.example.data.ShoppingRepository
import com.example.data.Store
import com.example.data.StoreCategory
import com.example.data.StoreColor
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class StoreWithSummary(
    val store: Store,
    val items: List<ShoppingItem>,
    val pendingCount: Int,
    val checkedCount: Int,
) {
    val totalCount: Int get() = pendingCount + checkedCount
}

data class DashboardData(
    val stores: List<StoreWithSummary>,
    val totalPendingItems: Int,
    val totalCheckedItems: Int,
)

class ShoppingViewModel(
    private val repository: ShoppingRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val dashboardState: StateFlow<UiState<DashboardData>> = combine(
        repository.observeStores(currentUserId),
        repository.observeItems(currentUserId),
    ) { stores, items ->
        val itemsByStore = items.groupBy { it.storeId }
        val sortedStores = stores
            .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            .map { store ->
                val storeItems = itemsByStore[store.id].orEmpty()
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                val pending = storeItems.count { !it.checked }
                val checked = storeItems.count { it.checked }
                StoreWithSummary(
                    store = store,
                    items = storeItems,
                    pendingCount = pending,
                    checkedCount = checked,
                )
            }
        DashboardData(
            stores = sortedStores,
            totalPendingItems = items.count { !it.checked },
            totalCheckedItems = items.count { it.checked },
        )
    }
        .mapUiState()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing shopping data", rootError)
            emit(UiState.Error(rootError.message ?: "Error al sincronizar los datos"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private fun kotlinx.coroutines.flow.Flow<DashboardData>.mapUiState(): kotlinx.coroutines.flow.Flow<UiState<DashboardData>> =
        kotlinx.coroutines.flow.flow {
            collect { data -> emit(UiState.Success(data)) }
        }

    fun createStore(
        name: String,
        category: StoreCategory,
        colorKey: StoreColor,
        note: String,
        onCreated: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.createStore(name, category, colorKey, note)
                .onSuccess { storeId -> onCreated(storeId) }
                .onFailure { error ->
                    _events.tryEmit(error.localizedMessage ?: "No se pudo crear el establecimiento")
                }
        }
    }

    fun updateStore(
        storeId: String,
        name: String,
        category: StoreCategory,
        colorKey: StoreColor,
        note: String,
    ) {
        viewModelScope.launch {
            repository.updateStore(storeId, name, category, colorKey, note)
                .onFailure { error ->
                    _events.tryEmit(error.localizedMessage ?: "No se pudo actualizar el establecimiento")
                }
        }
    }

    fun deleteStore(storeId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteStoreAndItems(storeId)
                .onSuccess { onDeleted() }
                .onFailure { error ->
                    _events.tryEmit(error.localizedMessage ?: "No se pudo eliminar el establecimiento")
                }
        }
    }

    fun addItem(
        storeId: String,
        name: String,
        quantity: String,
        aisle: String,
        note: String,
        onAdded: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.addItem(storeId, name, quantity, aisle, note)
                .onSuccess { onAdded() }
                .onFailure { error ->
                    _events.tryEmit(error.localizedMessage ?: "No se pudo añadir el producto")
                }
        }
    }

    fun toggleItemChecked(item: ShoppingItem) {
        viewModelScope.launch {
            repository.toggleItemChecked(item.id, !item.checked)
                .onFailure { error ->
                    _events.tryEmit(error.localizedMessage ?: "No se pudo actualizar el producto")
                }
        }
    }

    fun updateItem(
        itemId: String,
        name: String,
        quantity: String,
        aisle: String,
        note: String,
        checked: Boolean,
    ) {
        viewModelScope.launch {
            repository.updateItem(itemId, name, quantity, aisle, note, checked)
                .onFailure { error ->
                    _events.tryEmit(error.localizedMessage ?: "No se pudo guardar el producto")
                }
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteItem(itemId)
                .onFailure { error ->
                    _events.tryEmit(error.localizedMessage ?: "No se pudo eliminar el producto")
                }
        }
    }

    fun clearCheckedItems(checkedItems: List<ShoppingItem>) {
        if (checkedItems.isEmpty()) return
        viewModelScope.launch {
            repository.clearCheckedItems(checkedItems.map { it.id })
                .onSuccess {
                    _events.tryEmit("Productos comprados eliminados")
                }
                .onFailure { error ->
                    _events.tryEmit(error.localizedMessage ?: "No se pudieron eliminar los comprados")
                }
        }
    }

    fun uncheckAllItems(checkedItems: List<ShoppingItem>) {
        if (checkedItems.isEmpty()) return
        viewModelScope.launch {
            repository.uncheckAllItems(checkedItems.map { it.id })
                .onSuccess {
                    _events.tryEmit("Lista lista para volver a comprar")
                }
                .onFailure { error ->
                    _events.tryEmit(error.localizedMessage ?: "No se pudieron desmarcar los productos")
                }
        }
    }

    private companion object {
        const val TAG = "ShoppingVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
