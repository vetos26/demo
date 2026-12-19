package ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Button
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
import data.models.SalesReport
import data.models.StockRow
import data.models.TopProduct
import data.repository.ReportsRepository
import di.AppContainer
import ui.components.DataTable
import ui.components.ErrorBanner
import ui.components.FormField
import ui.components.StatCard
import ui.components.TableColumn
import util.CsvExport
import util.FileDialogs
import util.PrintUtil
import util.XlsxExport
import util.csvNumber
import util.formatDateInput
import util.formatMoney
import util.formatQty
import util.parseDateInput
import java.time.LocalDate

class ReportsViewModel(private val repository: ReportsRepository) {

    var fromText by mutableStateOf(formatDateInput(LocalDate.now().withDayOfMonth(1)))
    var toText by mutableStateOf(formatDateInput(LocalDate.now()))
    var report by mutableStateOf<SalesReport?>(null)
    var stockRows by mutableStateOf(repository.stockReport())
    var error by mutableStateOf<String?>(null)

    init {
        generate()
    }

    fun generate() {
        val from = parseDateInput(fromText)
        val to = parseDateInput(toText)
        when {
            from == null -> error = "Некорректная дата «от». Используйте формат дд.мм.гггг"
            to == null -> error = "Некорректная дата «до». Используйте формат дд.мм.гггг"
            from.isAfter(to) -> error = "Дата «от» не может быть позже даты «до»"
            else -> {
                report = repository.salesReport(from, to)
                stockRows = repository.stockReport()
                error = null
            }
        }
    }
}

@Composable
fun ReportsScreen(container: AppContainer) {
    val vm = remember { ReportsViewModel(container.reportsRepository) }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Отчёты", fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = { vm.generate() }) { Text("Сформировать") }
        }
        Spacer(Modifier.height(12.dp))
        ErrorBanner(vm.error) { vm.error = null }
        Spacer(Modifier.height(8.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
            FormField(vm.fromText, { vm.fromText = it }, "Период с (дд.мм.гггг)", modifier = Modifier.weight(1f))
            FormField(vm.toText, { vm.toText = it }, "Период по (дд.мм.гггг)", modifier = Modifier.weight(1f))
            OutlinedButton(onClick = {
                val file = FileDialogs.saveFile("Экспорт продаж в CSV", "sales-report.csv")
                if (file != null && vm.report != null) {
                    val r = vm.report!!
                    val headers = listOf("Показатель", "Значение")
                    val rows = listOf(
                        listOf("Выручка", csvNumber(r.revenue)),
                        listOf("Количество заказов", r.ordersCount.toString()),
                        listOf("Средний чек", csvNumber(r.avgCheck))
                    ) + r.topProducts.map { listOf("Товар: ${it.name}", "${csvNumber(it.quantity)} x ${csvNumber(it.revenue)}") }
                    CsvExport.write(file, headers, rows)
                }
            }) {
                Icon(Icons.Default.FileDownload, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Продажи CSV")
            }
            OutlinedButton(onClick = {
                val file = FileDialogs.saveFile("Экспорт остатков в XLSX", "stock-report.xlsx")
                if (file != null) {
                    val headers = listOf("Товар", "Ед.", "Количество", "Цена, ₽", "Стоимость, ₽")
                    val rows = vm.stockRows.map {
                        listOf(it.productName, it.unit, csvNumber(it.quantity), csvNumber(it.price), csvNumber(it.value))
                    }
                    XlsxExport.write(file, "Остатки склада", headers, rows)
                }
            }) {
                Icon(Icons.Default.FileDownload, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Остатки XLSX")
            }
            OutlinedButton(onClick = {
                val r = vm.report
                val lines = mutableListOf<String>()
                lines += "Период: ${vm.fromText} — ${vm.toText}"
                lines += ""
                if (r != null) {
                    lines += "Выручка: ${formatMoney(r.revenue)}"
                    lines += "Количество заказов: ${r.ordersCount}"
                    lines += "Средний чек: ${formatMoney(r.avgCheck)}"
                    lines += ""
                    lines += "Топ-5 товаров по выручке:"
                    r.topProducts.forEachIndexed { i, t ->
                        lines += "${i + 1}. ${t.name} — ${formatQty(t.quantity)}, ${formatMoney(t.revenue)}"
                    }
                    lines += ""
                }
                lines += "Остатки склада:"
                vm.stockRows.forEach {
                    lines += "${it.productName}: ${formatQty(it.quantity)} ${it.unit} × ${formatMoney(it.price)} = ${formatMoney(it.value)}"
                }
                val ok = PrintUtil.printText("Отчёт по продажам и остаткам", lines)
                if (!ok) vm.error = "Печать недоступна в этой системе"
            }) {
                Icon(Icons.Default.Print, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Печать")
            }
        }
        Spacer(Modifier.height(12.dp))

        val r = vm.report
        if (r != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Выручка за период", formatMoney(r.revenue), Modifier.weight(1f))
                StatCard("Количество заказов", r.ordersCount.toString(), Modifier.weight(1f))
                StatCard("Средний чек", formatMoney(r.avgCheck), Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }

        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Text("Топ-5 товаров по выручке", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Spacer(Modifier.height(8.dp))
                DataTable<TopProduct>(
                    columns = listOf(
                        TableColumn("Товар", weight = 2.2f, sortKey = { it.name }) {
                            Text(it.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        TableColumn("Количество", weight = 1f, sortKey = { it.quantity }) {
                            Text(formatQty(it.quantity))
                        },
                        TableColumn("Выручка", weight = 1f, sortKey = { it.revenue }) {
                            Text(formatMoney(it.revenue), fontWeight = FontWeight.SemiBold)
                        }
                    ),
                    rows = r?.topProducts ?: emptyList(),
                    rowKey = { it.name },
                    modifier = Modifier.weight(1f),
                    emptyMessage = "Нет продаж за период"
                )
            }
            Column(Modifier.weight(1.2f).fillMaxHeight()) {
                Text("Остатки склада", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Spacer(Modifier.height(8.dp))
                DataTable<StockRow>(
                    columns = listOf(
                        TableColumn("Товар", weight = 2.2f, sortKey = { it.productName }) {
                            Text(it.productName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        TableColumn("Кол-во", weight = 0.8f, sortKey = { it.quantity }) {
                            Text("${formatQty(it.quantity)} ${it.unit}")
                        },
                        TableColumn("Цена", weight = 0.9f, sortKey = { it.price }) { Text(formatMoney(it.price)) },
                        TableColumn("Стоимость", weight = 1f, sortKey = { it.value }) {
                            Text(formatMoney(it.value), fontWeight = FontWeight.SemiBold)
                        }
                    ),
                    rows = vm.stockRows,
                    rowKey = { it.productId },
                    modifier = Modifier.weight(1f),
                    emptyMessage = "Склад пуст"
                )
            }
        }
    }
}
