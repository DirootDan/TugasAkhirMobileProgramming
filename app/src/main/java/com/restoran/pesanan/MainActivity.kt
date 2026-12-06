package com.restoran.pesanan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.restoran.pesanan.ui.screens.AuthScreen
import com.restoran.pesanan.ui.screens.BuatPesananScreen
import com.restoran.pesanan.ui.screens.DetailPesananScreen
import com.restoran.pesanan.ui.screens.MenuScreen
import com.restoran.pesanan.ui.screens.RiwayatPesananScreen
import com.restoran.pesanan.ui.screens.StatistikScreen
import com.restoran.pesanan.ui.theme.RestoranTheme
import com.restoran.pesanan.ui.viewmodel.RestoranViewModel

private enum class MainTab(val label: String, val icon: ImageVector) {
    MENU("Menu", Icons.Default.RestaurantMenu),
    PESAN("Pesan", Icons.Default.AddShoppingCart),
    RIWAYAT("Riwayat", Icons.AutoMirrored.Filled.ReceiptLong),
    STATISTIK("Statistik", Icons.Default.BarChart)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as RestoranApp

        setContent {
            RestoranTheme {
                val vm: RestoranViewModel = viewModel(
                    factory = RestoranViewModel.factory(app.authStore, app.repository)
                )
                RestoranRootApp(vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RestoranRootApp(vm: RestoranViewModel) {
    val authState by vm.authState.collectAsStateWithLifecycle()
    val menuState by vm.menuState.collectAsStateWithLifecycle()
    val buatPesananState by vm.buatPesananState.collectAsStateWithLifecycle()
    val riwayatState by vm.riwayatState.collectAsStateWithLifecycle()
    val detailState by vm.detailState.collectAsStateWithLifecycle()
    val statistikState by vm.statistikState.collectAsStateWithLifecycle()

    if (!authState.isLoggedIn) {
        AuthScreen(
            state = authState,
            onUpdateInputs = vm::updateAuthInputs,
            onLogin = vm::login
        )
        return
    }

    var activeTab by rememberSaveable { mutableStateOf(MainTab.MENU) }
    var activeDetailId by rememberSaveable { mutableStateOf<String?>(null) }

    val openDetail: (String) -> Unit = { id ->
        activeDetailId = id
        vm.loadDetailPesanan(id)
    }

    if (activeDetailId != null) {
        DetailPesananScreen(
            state = detailState,
            onBack = { activeDetailId = null },
            onRefresh = { activeDetailId?.let(vm::loadDetailPesanan) },
            onUpdateStatus = { newStatus ->
                val targetId = detailState.detail?.id ?: activeDetailId
                if (targetId != null) {
                    vm.updateStatusPesanan(targetId, newStatus)
                }
            }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Restoran • ${authState.username}") },
                actions = {
                    IconButton(onClick = vm::logout) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Keluar akun"
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                MainTab.MENU -> MenuScreen(
                    state = menuState,
                    onRefresh = vm::loadMenu
                )
                MainTab.PESAN -> BuatPesananScreen(
                    menuState = menuState,
                    orderState = buatPesananState,
                    onRefreshMenu = vm::loadMenu,
                    onNomorMejaChange = vm::updateNomorMeja,
                    onQuantityChange = vm::updateItemQuantity,
                    onSubmit = vm::submitPesanan,
                    onResetNewOrder = vm::resetBuatPesananUntukTransaksiBaru,
                    onOpenDetail = openDetail
                )
                MainTab.RIWAYAT -> RiwayatPesananScreen(
                    state = riwayatState,
                    onRefresh = { vm.loadRiwayat(reset = true) },
                    onLoadMore = { vm.loadRiwayat(reset = false) },
                    onOpenDetail = openDetail
                )
                MainTab.STATISTIK -> StatistikScreen(
                    state = statistikState,
                    onSelectDate = vm::selectStatistikDate,
                    onLoadStats = vm::loadStatistikHarian
                )
            }
        }
    }
}
