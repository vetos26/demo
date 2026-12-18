package ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import data.models.MovementType
import data.models.Product
import data.models.StockMovement
import data.repository.ProductRepository
import data.repository.StockRepository
import di.AppContainer
import ui.components.AppDropdown
import ui.components.DataTable
import ui.components.EditDialog
import ui.components.ErrorBanner
import ui.components.FormField
import ui.components.SearchField
import ui.components.StatCard
import ui.components.TableColumn
import util.CsvExport
import util.FileDialogs
import util.XlsxExport
import util.csvNumber
import util.formatDateTime
import util.formatMoney
import util.formatQty

class WarehouseViewModel(
    private val stockRepository: StockRepository,
    private val productRepository: ProductRepository
) {

    var movements by mutableStateOf(stockRepository.movements())
        private set
    var products by mutableStateOf(productRepository.all())
        private set
    var searchQuery by mutableStateOf("")
    var typeFilter by mutableStateOf<MovementType?>(null)
    var operation by mutableStateOf<MovementType?>(null)
    var error by mutableStateOf<String?>(null)

    val filtered: List<StockMovement>
        get() {
            val q = searchQuery.trim()
            return movements
                .filter { m ->
                    (typeFilter == null || m.type == typeFilter) &&
                        (q.isBlank() || m.productName.contains(q, ignoreCase = true))
                }
                .sortedByDescending { it.date }
        }

    fun refresh() {
        movements = stockRepository.movements()
        products = productRepository.all()
    }

    fun apply(productId: Int, type: MovementType, quantity: Double, responsible: String, comment: String) {
        try {
            stockRepository.addMovement(productId, type, quantity, responsible, comment)
            operation = null
            error = null
            refresh()
        } catch (e: Exception) {
            error = e.message ?: "Ошибка операции со складом"
        }
    }

    fun exportRows(): Pair<List<String>, List<List<String>>> {
        val headers = listOf("Дата", "Товар", "Операция", "Количество", "Ответственный", "Комментарий")
        val rows = filtered.map {
            listOf(
                formatDateTime(it.date),
                it.productName,
                it.type.display,
                csvNumber(it.quantity),
                it.responsible,
                it.comment
            )
        }
        return headers to rows
    }
}

@Composable
fun WarehouseScreen(container: AppContainer) {
    val vm = remember { WarehouseViewModel(container.stockRepository, container.productRepository) }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Склад", fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = { vm.operation = MovementType.IN }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Приход")
            }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { vm.operation = MovementType.OUT }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                Icon(Icons.Default.Remove, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Списание")
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = { vm.operation = MovementType.ADJUST }) { Text("Корректировка") }
        }
        Spacer(Modifier.height(12.dp))
        ErrorBanner(vm.error) { vm.error = null }
        Spacer(Modifier.height(8.dp))

        val stockValue = vm.products.sumOf { it.stockQty * it.price }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Позиций на складе", vm.products.size.toString(), Modifier.weight(1f))
            StatCard("Стоимость остатков", formatMoney(stockValue), Modifier.weight(1f))
            StatCard(
                "Нулевые остатки",
                vm.products.count { it.stockQty <= 0.0 }.toString(),
                Modifier.weight(1f),
                accent = MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SearchField(vm.searchQuery, { vm.searchQuery = it }, "Поиск по товару...", Modifier.weight(1f))
            AppDropdown(
                value = vm.typeFilter,
                options = listOf<MovementType?>(null) + MovementType.entries,
                label = "Операция",
                display = { it?.display ?: "Все операции" },
                onChange = { vm.typeFilter = it },
                modifier = Modifier.width(220.dp)
            )
            OutlinedButton(onClick = {
                val file = FileDialogs.saveFile("Экспорт журнала в CSV", "stock-movements.csv")
                if (file != null) {
                    val (headers, rows) = vm.exportRows()
                    CsvExport.write(file, headers, rows)
                }
            }) {
                Icon(Icons.Default.FileDownload, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("CSV")
            }
            OutlinedButton(onClick = {
                val file = FileDialogs.saveFile("Экспорт журнала в XLSX", "stock-movements.xlsx")
                if (file != null) {
                    val (headers, rows) = vm.exportRows()
                    XlsxExport.write(file, "Журнал движения", headers, rows)
                }
            }) {
                Icon(Icons.Default.FileDownload, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("XLSX")
            }
        }
        Spacer(Modifier.height(12.dp))

        DataTable<StockMovement>(
            columns = listOf(
                TableColumn("Дата", weight = 1.3f, sortKey = { it.date }) {
                    Text(formatDateTime(it.date), fontSize = 12.sp)
                },
                TableColumn("Товар", weight = 2f, sortKey = { it.productName }) {
                    Text(it.productName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                TableColumn("Операция", weight = 1f, sortKey = { it.type.display }) {
                    Text(
                        it.type.display,
                        color = when (it.type) {
                            MovementType.IN -> MaterialTheme.colorScheme.primary
                            MovementType.OUT -> MaterialTheme.colorScheme.error
                            MovementType.ADJUST -> MaterialTheme.colorScheme.secondary
                            MovementType.SALE -> MaterialTheme.colorScheme.onSurface
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                },
                TableColumn("Количество", weight = 0.9f, sortKey = { it.quantity }) {
                    Text(formatQty(it.quantity), fontWeight = FontWeight.SemiBold)
                },
                TableColumn("Ответственный", weight = 1.3f, sortKey = { it.responsible }) {
                    Text(it.responsible, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                },
                TableColumn("Комментарий", weight = 1.6f) {
                    Text(it.comment, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                }
            ),
            rows = vm.filtered,
            rowKey = { it.id },
            modifier = Modifier.weight(1f),
            emptyMessage = "Журнал движения пуст"
        )
    }

    vm.operation?.let { type ->
        MovementDialog(
            type = type,
            products = vm.products,
            defaultResponsible = container.settings.responsiblePerson,
            onApply = { productId, quantity, responsible, comment ->
                vm.apply(productId, type, quantity, responsible, comment)
            },
            onDismiss = { vm.operation = null }
        )
    }
}

@Composable
private fun MovementDialog(
    type: MovementType,
    products: List<Product>,
    defaultResponsible: String,
    onApply: (Int, Double, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var product by remember { mutableStateOf(products.firstOrNull()) }
    var qty by remember { mutableStateOf("") }
    var responsible by remember { mutableStateOf(defaultResponsible) }
    var comment by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val title = when (type) {
        MovementType.IN -> "Приход товара"
        MovementType.OUT -> "Списание товара"
        MovementType.ADJUST -> "Корректировка остатков"
        MovementType.SALE -> "Операция"
    }

    EditDialog(
        title = title,
        onDismiss = onDismiss,
        onSave = {
            val p = product
            val q = qty.replace(',', '.').toDoubleOrNull()
            when {
                p == null -> errorText = "Выберите товар"
                q == null -> errorText = "Введите корректное количество"
                type == MovementType.ADJUST && q == 0.0 -> errorText = "Корректировка не может быть нулевой"
                type != MovementType.ADJUST && q <= 0.0 -> errorText = "Количество должно быть больше нуля"
                else -> onApply(p.id, q, responsible.trim(), comment.trim())
            }
        },
        width = 500.dp,
        error = errorText
    ) {
        AppDropdown(
            value = product,
            options = products,
            label = "Товар",
            display = { "${it.displayName} — остаток ${formatQty(it.stockQty)}" },
            onChange = { product = it },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        FormField(
            qty,
            { qty = it },
            if (type == MovementType.ADJUST) "Количество (+/-)" else "Количество",
            error = null
        )
        Spacer(Modifier.height(10.dp))
        FormField(responsible, { responsible = it }, "Ответственный", error = null)
        Spacer(Modifier.height(10.dp))
        FormField(comment, { comment = it }, "Комментарий", error = null)
    }
}
