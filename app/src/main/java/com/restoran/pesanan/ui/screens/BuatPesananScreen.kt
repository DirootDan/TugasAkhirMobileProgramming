package com.restoran.pesanan.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.restoran.pesanan.data.model.MenuItem
import com.restoran.pesanan.domain.Formatters
import com.restoran.pesanan.ui.components.CenteredEmptyState
import com.restoran.pesanan.ui.components.ErrorBanner
import com.restoran.pesanan.ui.components.StatusBadge
import com.restoran.pesanan.ui.viewmodel.BuatPesananUiState
import com.restoran.pesanan.ui.viewmodel.MenuUiState

@Composable
fun BuatPesananScreen(
    menuState: MenuUiState,
    orderState: BuatPesananUiState,
    onRefreshMenu: () -> Unit,
    onNomorMejaChange: (String) -> Unit,
    onQuantityChange: (kodeMakanan: String, newQty: Int) -> Unit,
    onSubmit: () -> Unit,
    onResetNewOrder: () -> Unit,
    onOpenDetail: (String) -> Unit
) {
    val estimatedTotal = menuState.items.sumOf { item ->
        val qty = orderState.quantities[item.kodeMakanan] ?: 0
        item.hargaRupiah.toLong() * qty
    }
    val selectedItemCount = orderState.quantities.count { it.value > 0 }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Buat Pesanan Baru",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Idempotency-Key: ${orderState.idempotencyKey}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (orderState.lastResult != null) {
            item {
                val result = orderState.lastResult
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (orderState.lastHttpCode == 201) {
                                    "Pesanan Tercatat (201 Created)"
                                } else {
                                    "Pesanan Idempoten (HTTP ${orderState.lastHttpCode ?: 200})"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            StatusBadge(result.status)
                        }
                        Text("ID Pesanan: #${result.id}")
                        Text("Nomor Meja: ${result.nomorMeja}")
                        Text(
                            text = "Total: ${Formatters.rupiah(result.totalRupiah)}",
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onOpenDetail(result.id) }) {
                                Text("Lihat Detail")
                            }
                            OutlinedButton(onClick = onResetNewOrder) {
                                Text("Pesanan Baru")
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = orderState.nomorMeja,
                onValueChange = onNomorMejaChange,
                label = { Text("Nomor Meja (1–999)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                enabled = !orderState.isSubmitting
            )
        }

        if (orderState.validationError != null) {
            item {
                ErrorBanner(message = orderState.validationError)
            }
        }

        if (orderState.submitError != null) {
            item {
                ErrorBanner(
                    message = orderState.submitError,
                    onRetry = onSubmit,
                    retryLabel = "Kirim Ulang"
                )
            }
        }

        if (menuState.items.isEmpty()) {
            item {
                CenteredEmptyState(
                    title = "Menu belum tersedia",
                    subtitle = "Muat daftar menu terlebih dahulu sebelum membuat pesanan.",
                    actionLabel = "Muat Menu",
                    onAction = onRefreshMenu
                )
            }
        } else {
            item {
                Text(
                    text = "Pilih Menu ($selectedItemCount jenis dipilih)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            items(menuState.items, key = { it.kodeMakanan }) { item ->
                val qty = orderState.quantities[item.kodeMakanan] ?: 0
                OrderMenuPickerRow(
                    item = item,
                    quantity = qty,
                    enabled = !orderState.isSubmitting,
                    onQuantityChange = { onQuantityChange(item.kodeMakanan, it) }
                )
            }

            item {
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Estimasi Total",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = Formatters.rupiah(estimatedTotal),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSubmit,
                        enabled = !orderState.isSubmitting,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (orderState.isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(
                                if (orderState.lastResult != null) "Kirim Ulang (Kunci Sama)"
                                else "Kirim Pesanan"
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onResetNewOrder,
                        enabled = !orderState.isSubmitting
                    ) {
                        Text("Reset")
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderMenuPickerRow(
    item: MenuItem,
    quantity: Int,
    enabled: Boolean,
    onQuantityChange: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.kodeMakanan} • ${item.namaMakanan}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = Formatters.rupiah(item.hargaRupiah),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onQuantityChange((quantity - 1).coerceAtLeast(0)) },
                    enabled = enabled && quantity > 0
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Kurangi porsi")
                }
                Text(
                    text = quantity.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(32.dp)
                )
                IconButton(
                    onClick = { onQuantityChange(quantity + 1) },
                    enabled = enabled && quantity < 999
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah porsi")
                }
            }
        }
    }
}
