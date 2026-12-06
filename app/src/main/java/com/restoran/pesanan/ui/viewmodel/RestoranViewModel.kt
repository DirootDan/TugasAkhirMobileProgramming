package com.restoran.pesanan.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.restoran.pesanan.BuildConfig
import com.restoran.pesanan.data.auth.AuthStore
import com.restoran.pesanan.data.model.BuatPesananRequest
import com.restoran.pesanan.data.model.MenuItem
import com.restoran.pesanan.data.model.PesananDetail
import com.restoran.pesanan.data.model.PesananItemRequest
import com.restoran.pesanan.data.model.PesananSummary
import com.restoran.pesanan.data.model.StatistikHarian
import com.restoran.pesanan.data.repository.ApiResult
import com.restoran.pesanan.data.repository.RestoranRepository
import com.restoran.pesanan.domain.OrderValidator
import com.restoran.pesanan.domain.ValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

data class AuthUiState(
    val baseUrl: String = BuildConfig.API_BASE_URL,
    val username: String = "",
    val password: String = "",
    val isLoggedIn: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null
)

data class MenuUiState(
    val items: List<MenuItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val hasLoadedOnce: Boolean = false
)

data class BuatPesananUiState(
    val nomorMeja: String = "",
    val quantities: Map<String, Int> = emptyMap(),
    val idempotencyKey: String = UUID.randomUUID().toString(),
    val isSubmitting: Boolean = false,
    val validationError: String? = null,
    val submitError: String? = null,
    val lastResult: PesananDetail? = null,
    val lastHttpCode: Int? = null
)

data class RiwayatUiState(
    val orders: List<PesananSummary> = emptyList(),
    val nextCursor: String? = null,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val hasLoadedOnce: Boolean = false
)

data class DetailUiState(
    val orderId: String? = null,
    val detail: PesananDetail? = null,
    val isLoading: Boolean = false,
    val isUpdatingStatus: Boolean = false,
    val error: String? = null,
    val statusMessage: String? = null
)

data class StatistikUiState(
    val selectedDate: LocalDate = LocalDate.now(ZoneId.of("Asia/Jakarta")),
    val stats: StatistikHarian? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

class RestoranViewModel(
    private val authStore: AuthStore,
    private val repository: RestoranRepository
) : ViewModel() {

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _menuState = MutableStateFlow(MenuUiState())
    val menuState: StateFlow<MenuUiState> = _menuState.asStateFlow()

    private val _buatPesananState = MutableStateFlow(BuatPesananUiState())
    val buatPesananState: StateFlow<BuatPesananUiState> = _buatPesananState.asStateFlow()

    private val _riwayatState = MutableStateFlow(RiwayatUiState())
    val riwayatState: StateFlow<RiwayatUiState> = _riwayatState.asStateFlow()

    private val _detailState = MutableStateFlow(DetailUiState())
    val detailState: StateFlow<DetailUiState> = _detailState.asStateFlow()

    private val _statistikState = MutableStateFlow(StatistikUiState())
    val statistikState: StateFlow<StatistikUiState> = _statistikState.asStateFlow()

    // --- Auth ---

    fun updateAuthInputs(baseUrl: String, username: String, password: String) {
        _authState.update {
            it.copy(baseUrl = baseUrl, username = username, password = password, error = null)
        }
    }

    fun login() {
        val current = _authState.value
        val trimmedUrl = current.baseUrl.trim()
        val trimmedUser = current.username.trim()
        if (trimmedUrl.isEmpty() || (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://"))) {
            _authState.update { it.copy(error = "Alamat API harus diawali http:// atau https://") }
            return
        }
        if (trimmedUser.isEmpty() || current.password.isEmpty()) {
            _authState.update { it.copy(error = "Username dan kata sandi wajib diisi.") }
            return
        }

        authStore.update(trimmedUrl, trimmedUser, current.password)
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, error = null) }
            when (val res = repository.getMenu()) {
                is ApiResult.Success -> {
                    _authState.update { it.copy(isLoading = false, isLoggedIn = true, error = null) }
                    _menuState.value = MenuUiState(
                        items = res.data,
                        isLoading = false,
                        error = null,
                        hasLoadedOnce = true
                    )
                    loadRiwayat(reset = true)
                }
                is ApiResult.Error -> {
                    authStore.clearCredentials()
                    _authState.update { it.copy(isLoading = false, isLoggedIn = false, error = res.message) }
                }
            }
        }
    }

    fun logout() {
        authStore.clearCredentials()
        _authState.update { it.copy(password = "", isLoggedIn = false, error = null) }
        _menuState.value = MenuUiState()
        _buatPesananState.value = BuatPesananUiState()
        _riwayatState.value = RiwayatUiState()
        _detailState.value = DetailUiState()
        _statistikState.value = StatistikUiState()
    }

    // --- Menu ---

    fun loadMenu() {
        if (_menuState.value.isLoading) return
        viewModelScope.launch {
            _menuState.update { it.copy(isLoading = true, error = null) }
            when (val res = repository.getMenu()) {
                is ApiResult.Success -> {
                    _menuState.update {
                        it.copy(
                            items = res.data,
                            isLoading = false,
                            error = null,
                            hasLoadedOnce = true
                        )
                    }
                }
                is ApiResult.Error -> {
                    _menuState.update { it.copy(isLoading = false, error = res.message) }
                }
            }
        }
    }

    // --- Buat Pesanan ---

    fun updateNomorMeja(value: String) {
        _buatPesananState.update {
            it.copy(
                nomorMeja = value,
                validationError = null,
                submitError = null
            )
        }
    }

    fun updateItemQuantity(kodeMakanan: String, newQty: Int) {
        _buatPesananState.update { state ->
            val updated = state.quantities.toMutableMap()
            if (newQty <= 0) {
                updated.remove(kodeMakanan)
            } else {
                updated[kodeMakanan] = newQty.coerceAtMost(OrderValidator.MAX_PORSI)
            }
            state.copy(
                quantities = updated,
                validationError = null,
                submitError = null
            )
        }
    }

    fun submitPesanan() {
        val current = _buatPesananState.value
        if (current.isSubmitting) return

        val rawItems = current.quantities.entries
            .filter { it.value > 0 }
            .map { PesananItemRequest(kodeMakanan = it.key, jumlahPorsi = it.value) }

        when (val validation = OrderValidator.validateAndNormalizeOrder(current.nomorMeja, rawItems)) {
            is ValidationResult.Invalid -> {
                _buatPesananState.update { it.copy(validationError = validation.message) }
                return
            }
            is ValidationResult.Valid -> {
                val request = BuatPesananRequest(
                    nomorMeja = validation.nomorMeja,
                    items = validation.items
                )
                viewModelScope.launch {
                    _buatPesananState.update {
                        it.copy(isSubmitting = true, validationError = null, submitError = null)
                    }
                    when (val res = repository.buatPesanan(current.idempotencyKey, request)) {
                        is ApiResult.Success -> {
                            _buatPesananState.update {
                                it.copy(
                                    isSubmitting = false,
                                    lastResult = res.data,
                                    lastHttpCode = res.httpCode,
                                    submitError = null
                                )
                            }
                            loadRiwayat(reset = true)
                        }
                        is ApiResult.Error -> {
                            // Pertahankan idempotencyKey agar pengiriman ulang tidak membuat duplikat
                            _buatPesananState.update {
                                it.copy(
                                    isSubmitting = false,
                                    submitError = res.message
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun resetBuatPesananUntukTransaksiBaru() {
        _buatPesananState.value = BuatPesananUiState(
            idempotencyKey = UUID.randomUUID().toString()
        )
    }

    // --- Riwayat Pesanan ---

    fun loadRiwayat(reset: Boolean = true) {
        val current = _riwayatState.value
        if (reset && current.isLoading) return
        if (!reset && (current.isLoadingMore || current.nextCursor == null)) return

        val cursor = if (reset) null else current.nextCursor
        viewModelScope.launch {
            _riwayatState.update {
                if (reset) it.copy(isLoading = true, error = null)
                else it.copy(isLoadingMore = true, error = null)
            }

            when (val res = repository.getDaftarPesanan(sebelum = cursor)) {
                is ApiResult.Success -> {
                    _riwayatState.update { state ->
                        val mergedMap = LinkedHashMap<String, PesananSummary>()
                        if (!reset) {
                            state.orders.forEach { mergedMap[it.id] = it }
                        }
                        res.data.data.forEach { mergedMap.putIfAbsent(it.id, it) }
                        state.copy(
                            orders = mergedMap.values.toList(),
                            nextCursor = res.data.sebelumBerikutnya,
                            isLoading = false,
                            isLoadingMore = false,
                            error = null,
                            hasLoadedOnce = true
                        )
                    }
                }
                is ApiResult.Error -> {
                    _riwayatState.update {
                        it.copy(isLoading = false, isLoadingMore = false, error = res.message)
                    }
                }
            }
        }
    }

    // --- Detail & Update Status ---

    fun loadDetailPesanan(id: String) {
        val trimmedId = id.trim()
        if (trimmedId.isEmpty()) {
            _detailState.update { it.copy(error = "Masukkan ID pesanan terlebih dahulu.") }
            return
        }
        viewModelScope.launch {
            _detailState.update {
                it.copy(
                    orderId = trimmedId,
                    isLoading = true,
                    error = null,
                    statusMessage = null
                )
            }
            when (val res = repository.getDetailPesanan(trimmedId)) {
                is ApiResult.Success -> {
                    _detailState.update {
                        it.copy(
                            orderId = res.data.id,
                            detail = res.data,
                            isLoading = false,
                            error = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _detailState.update {
                        it.copy(isLoading = false, error = res.message)
                    }
                }
            }
        }
    }

    fun updateStatusPesanan(id: String, statusBaru: String) {
        if (_detailState.value.isUpdatingStatus) return
        viewModelScope.launch {
            _detailState.update { it.copy(isUpdatingStatus = true, error = null, statusMessage = null) }
            when (val res = repository.updateStatus(id, statusBaru)) {
                is ApiResult.Success -> {
                    _detailState.update {
                        it.copy(
                            detail = res.data,
                            isUpdatingStatus = false,
                            error = null,
                            statusMessage = "Status pesanan #${res.data.id} diperbarui menjadi ${res.data.status}."
                        )
                    }
                    // Sinkronkan status pada daftar riwayat lokal
                    _riwayatState.update { state ->
                        state.copy(
                            orders = state.orders.map { item ->
                                if (item.id == res.data.id) item.copy(status = res.data.status) else item
                            }
                        )
                    }
                }
                is ApiResult.Error -> {
                    _detailState.update {
                        it.copy(isUpdatingStatus = false, error = res.message)
                    }
                }
            }
        }
    }

    // --- Statistik Harian ---

    fun selectStatistikDate(date: LocalDate) {
        _statistikState.update { it.copy(selectedDate = date, error = null) }
    }

    fun loadStatistikHarian() {
        if (_statistikState.value.isLoading) return
        val tanggalStr = _statistikState.value.selectedDate.toString() // YYYY-MM-DD
        viewModelScope.launch {
            _statistikState.update { it.copy(isLoading = true, error = null) }
            when (val res = repository.ambilStatistikHarian(tanggalStr)) {
                is ApiResult.Success -> {
                    _statistikState.update {
                        it.copy(
                            stats = res.data,
                            isLoading = false,
                            error = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _statistikState.update {
                        it.copy(
                            stats = null,
                            isLoading = false,
                            error = res.message
                        )
                    }
                }
            }
        }
    }

    companion object {
        fun factory(authStore: AuthStore, repository: RestoranRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return RestoranViewModel(authStore, repository) as T
                }
            }
        }
    }
}
