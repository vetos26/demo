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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import data.models.AppSettings
import data.models.Client
import data.models.Order
import data.models.OrderDraftItem
import data.models.OrderStatus
import data.models.Product
import data.repository.ClientRepository
import data.repository.OrderRepository
import data.repository.ProductRepository
import di.AppContainer
import domain.orderTotal
import ui.components.AppDropdown
import ui.components.ConfirmDialog
import ui.components.DataTable
import ui.components.EditDialog
import ui.components.ErrorBanner
import ui.components.FormField
import ui.components.SearchField
import ui.components.StatCard
import ui.components.TableColumn
import util.PrintUtil
import util.csvNumber
import util.formatDateTime
import util.formatMoney
import util.formatQty

class OrdersViewModel(
    private val ordersRepository: OrderRepository,
    private val clientsRepository: ClientRepository,
    private val productsRepository: ProductRepository,
    private val settingsProvider: () -> AppSettings
) {

    var orders by mutableStateOf(ordersRepository.all())
        private set
    var clients by mutableStateOf(clientsRepository.all())
        private set
    var products by mutableStateOf(productsRepository.all())
        private set
    var searchQuery by mutableStateOf("")
    var statusFilter by mutableStateOf<OrderStatus?>(null)
    var showEditor by mutableStateOf(false)
    var editing by mutableStateOf<Order?>(null)
    var cancelling by mutableStateOf<Order?>(null)
    var deleting by mutableStateOf<Order?>(null)
    var error by mutableStateOf<String?>(null)

    val filtered: List<Order>
        get() {
            val q = searchQuery.trim()
            return orders.filter { o ->
                (statusFilter == null || o.status == statusFilter) &&
                    (q.isBlank() || o.clientName.contains(q, ignoreCase = true) || o.id.toString().contains(q))
            }
        }

    fun refresh() {
        orders = ordersRepository.all()
        clients = clientsRepository.all()
        products = productsRepository.all()
    }

    fun openCreate() {
        editing = null
        showEditor = true
    }

    fun openEdit(order: Order) {
        editing = order
        showEditor = true
    }

    /** Сохранение заказа. Ошибки (например, нехватка товара) пробрасываются в диалог. */
    fun saveOrder(clientId: Int, items: List<OrderDraftItem>, deliveryPrice: Double, notes: String) {
        val tax = settingsProvider().taxPercent
        val current = editing
        if (current == null) {
            ordersRepository.create(clientId, items, deliveryPrice, notes, tax)
        } else {
            ordersRepository.update(current.id, clientId, items, deliveryPrice, notes, tax)
        }
        showEditor = false
        error = null
        refresh()
    }

    fun changeStatus(order: Order, newStatus: OrderStatus) {
        try {
            ordersRepository.changeStatus(order.id, newStatus)
            error = null
            refresh()
        } catch (e: Exception) {
            error = e.message ?: "Ошибка смены статуса"
        }
    }

    fun confirmCancel() {
        try {
            cancelling?.let { ordersRepository.cancel(it.id) }
            cancelling = null
            error = null
            refresh()
        } catch (e: Exception) {
            error = e.message ?: "Ошибка отмены заказа"
        }
    }

    fun confirmDelete() {
        try {
            deleting?.let { ordersRepository.delete(it.id) }
            deleting = null
            error = null
            refresh()
        } catch (e: Exception) {
            error = e.message ?: "Ошибка удаления заказа"
        }
    }
}

@Composable
fun OrdersScreen(container: AppContainer) {
    val vm = remember {
        OrdersViewModel(
            container.orderRepository,
            container.clientRepository,
            container.productRepository
        ) { container.settings }
    }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Заказы", fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = { vm.openCreate() }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Новый заказ")
            }
        }
        Spacer(Modifier.height(12.dp))
        ErrorBanner(vm.error) { vm.error = null }
        Spacer(Modifier.height(8.dp))

        val active = vm.orders.count { !it.status.isFinal }
        val delivered = vm.orders.count { it.status == OrderStatus.DELIVERED }
        val revenue = vm.orders.filter { it.status != OrderStatus.CANCELLED }.sumOf { it.total }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Всего заказов", vm.orders.size.toString(), Modifier.weight(1f))
            StatCard("Активных", active.toString(), Modifier.weight(1f))
            StatCard("Доставлено", delivered.toString(), Modifier.weight(1f))
            StatCard("Сумма заказов", formatMoney(revenue), Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SearchField(vm.searchQuery, { vm.searchQuery = it }, "Поиск по клиенту или номеру...", Modifier.weight(1f))
            AppDropdown(
                value = vm.statusFilter,
                options = listOf<OrderStatus?>(null) + OrderStatus.entries,
                label = "Статус",
                display = { it?.display ?: "Все статусы" },
                onChange = { vm.statusFilter = it },
                modifier = Modifier.width(240.dp)
            )
        }
        Spacer(Modifier.height(12.dp))

        DataTable<Order>(
            columns = listOf(
                TableColumn("№", weight = 0.5f, sortKey = { it.id }) {
                    Text("${it.id}", fontWeight = FontWeight.SemiBold)
                },
                TableColumn("Дата", weight = 1.2f, sortKey = { it.createdAt }) {
                    Text(formatDateTime(it.createdAt), fontSize = 12.sp)
                },
                TableColumn("Клиент", weight = 1.8f, sortKey = { it.clientName }) {
                    Text(it.clientName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                TableColumn("Позиций", weight = 0.7f, sortKey = { it.items.size }) {
                    Text(it.items.size.toString())
                },
                TableColumn("Сумма", weight = 1f, sortKey = { it.total }) {
                    Text(formatMoney(it.total), fontWeight = FontWeight.SemiBold)
                },
                TableColumn("Статус", weight = 1.3f, sortKey = { it.status.display }) {
                    Text(
                        it.status.display,
                        color = when (it.status) {
                            OrderStatus.DELIVERED -> MaterialTheme.colorScheme.primary
                            OrderStatus.CANCELLED -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.secondary
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                },
                TableColumn("Действия", weight = 2.6f) { order ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        when (order.status) {
                            OrderStatus.NEW -> StatusAction("Подтвердить") {
                                vm.changeStatus(order, OrderStatus.CONFIRMED)
                            }
                            OrderStatus.CONFIRMED -> StatusAction("В доставку") {
                                vm.changeStatus(order, OrderStatus.SHIPPED)
                            }
                            OrderStatus.SHIPPED -> StatusAction("Доставлен") {
                                vm.changeStatus(order, OrderStatus.DELIVERED)
                            }
                            else -> Unit
                        }
                        if (order.status.canEdit) {
                            IconButton(onClick = { vm.openEdit(order) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Редактировать", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        IconButton(onClick = {
                            val ok = printInvoice(order, container.settings)
                            if (!ok) vm.error = "Печать недоступна в этой системе"
                        }) {
                            Icon(Icons.Default.Print, contentDescription = "Печать счёта", tint = MaterialTheme.colorScheme.secondary)
                        }
                        if (!order.status.isFinal) {
                            IconButton(onClick = { vm.cancelling = order }) {
                                Icon(Icons.Default.Close, contentDescription = "Отменить заказ", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (order.status != OrderStatus.DELIVERED) {
                            IconButton(onClick = { vm.deleting = order }) {
                                Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            ),
            rows = vm.filtered,
            rowKey = { it.id },
            modifier = Modifier.weight(1f),
            emptyMessage = "Заказы не найдены"
        )
    }

    if (vm.showEditor) {
        OrderEditorDialog(
            order = vm.editing,
            clients = vm.clients,
            products = vm.products,
            settings = container.settings,
            onSave = { clientId, items, delivery, notes ->
                vm.saveOrder(clientId, items, delivery, notes)
            },
            onDismiss = { vm.showEditor = false }
        )
    }
    vm.cancelling?.let { order ->
        ConfirmDialog(
            title = "Отмена заказа",
            message = "Отменить заказ №${order.id}? Товар будет возвращён на склад.",
            confirmLabel = "Отменить заказ",
            onConfirm = { vm.confirmCancel() },
            onDismiss = { vm.cancelling = null }
        )
    }
    vm.deleting?.let { order ->
        ConfirmDialog(
            title = "Удаление заказа",
            message = "Удалить заказ №${order.id}? Товар будет возвращён на склад.",
            onConfirm = { vm.confirmDelete() },
            onDismiss = { vm.deleting = null }
        )
    }
}

@Composable
private fun StatusAction(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Строка редактируемой позиции заказа. */
private data class DraftRow(
    val productId: Int,
    val productName: String,
    val qty: String,
    val price: String,
    val stock: Double
)

@Composable
private fun OrderEditorDialog(
    order: Order?,
    clients: List<Client>,
    products: List<Product>,
    settings: AppSettings,
    onSave: (Int, List<OrderDraftItem>, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    var clientId by remember { mutableStateOf(order?.clientId ?: 0) }
    val initialItems: List<DraftRow> = if (order == null) {
        emptyList()
    } else {
        order.items.map { item ->
            DraftRow(
                productId = item.productId,
                productName = item.productName,
                qty = csvNumber(item.quantity),
                price = csvNumber(item.unitPrice),
                stock = products.firstOrNull { p -> p.id == item.productId }?.stockQty ?: 0.0
            )
        }
    }
    var items by remember { mutableStateOf(initialItems) }
    var deliveryPrice by remember {
        mutableStateOf(csvNumber(order?.deliveryPrice ?: settings.deliveryFixedPrice))
    }
    var notes by remember { mutableStateOf(order?.notes ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    var selectedProductId by remember { mutableStateOf(products.firstOrNull()?.id ?: 0) }
    var qtyText by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }

    val selectedProduct = products.firstOrNull { it.id == selectedProductId }
    val itemsTotal = items.sumOf {
        (it.qty.replace(',', '.').toDoubleOrNull() ?: 0.0) * (it.price.replace(',', '.').toDoubleOrNull() ?: 0.0)
    }
    val deliveryV = deliveryPrice.replace(',', '.').toDoubleOrNull() ?: 0.0
    val total = orderTotal(
        items.map {
            OrderDraftItem(
                it.productId, it.productName,
                it.qty.replace(',', '.').toDoubleOrNull() ?: 0.0,
                it.price.replace(',', '.').toDoubleOrNull() ?: 0.0,
                it.stock
            )
        },
        deliveryV,
        settings.taxPercent
    )

    EditDialog(
        title = if (order == null) "Новый заказ" else "Заказ №${order.id}",
        onDismiss = onDismiss,
        onSave = {
            try {
                val draftItems = items.map {
                    val q = it.qty.replace(',', '.').toDoubleOrNull()
                        ?: throw IllegalArgumentException("Количество «${it.productName}»: некорректное число")
                    val p = it.price.replace(',', '.').toDoubleOrNull()
                        ?: throw IllegalArgumentException("Цена «${it.productName}»: некорректное число")
                    OrderDraftItem(it.productId, it.productName, q, p, it.stock)
                }
                if (clientId <= 0) throw IllegalArgumentException("Выберите клиента")
                val d = deliveryPrice.replace(',', '.').toDoubleOrNull()
                    ?: throw IllegalArgumentException("Цена доставки: некорректное число")
                onSave(clientId, draftItems, d, notes.trim())
            } catch (e: Exception) {
                errorText = e.message
            }
        },
        error = errorText,
        width = 720.dp
    ) {
        AppDropdown(
            value = clients.firstOrNull { it.id == clientId },
            options = clients,
            label = "Клиент",
            display = { "${it.fullName} (${it.phone})" },
            onChange = { client ->
                clientId = client.id
                // Подставляем цену доставки по зоне клиента
                deliveryPrice = csvNumber(settings.zonePrices[client.zone] ?: settings.deliveryFixedPrice)
            },
            modifier = Modifier.fillMaxWidth(),
            error = if (clientId <= 0 && errorText != null) "Выберите клиента" else null
        )
        Spacer(Modifier.height(12.dp))

        Text("Позиции заказа", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppDropdown(
                value = selectedProduct,
                options = products,
                label = "Товар",
                display = { "${it.displayName} — остаток ${formatQty(it.stockQty)}" },
                onChange = {
                    selectedProductId = it.id
                    priceText = csvNumber(it.price)
                },
                modifier = Modifier.weight(2.2f)
            )
            OutlinedTextField(
                value = qtyText,
                onValueChange = { qtyText = it },
                label = { Text("Кол-во") },
                singleLine = true,
                modifier = Modifier.weight(0.8f)
            )
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                label = { Text("Цена, ₽") },
                singleLine = true,
                modifier = Modifier.weight(0.9f)
            )
            Button(onClick = {
                val product = products.firstOrNull { it.id == selectedProductId }
                if (product == null) {
                    errorText = "Выберите товар"
                    return@Button
                }
                val q = qtyText.replace(',', '.').toDoubleOrNull()
                val p = priceText.replace(',', '.').toDoubleOrNull()
                when {
                    q == null || q <= 0.0 -> errorText = "Количество должно быть больше нуля"
                    p == null || p < 0.0 -> errorText = "Укажите корректную цену"
                    items.any { it.productId == product.id } -> errorText = "Этот товар уже добавлен в заказ"
                    q > product.stockQty + 1e-9 -> errorText =
                        "Недостаточно товара на складе (остаток: ${formatQty(product.stockQty)})"
                    else -> {
                        items = items + DraftRow(
                            product.id, product.name, csvNumber(q), csvNumber(p), product.stockQty
                        )
                        qtyText = ""
                        errorText = null
                    }
                }
            }) { Text("Добавить") }
        }
        Spacer(Modifier.height(8.dp))

        if (items.isEmpty()) {
            Text("Позиции не добавлены", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Товар", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(2f))
                Text("Кол-во", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text("Цена", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text("Сумма", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                Spacer(Modifier.width(40.dp))
            }
            items.forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        row.productName,
                        modifier = Modifier.weight(2f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = row.qty,
                        onValueChange = { v -> items = items.map { if (it.productId == row.productId) it.copy(qty = v) else it } },
                        singleLine = true,
                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                    )
                    OutlinedTextField(
                        value = row.price,
                        onValueChange = { v -> items = items.map { if (it.productId == row.productId) it.copy(price = v) else it } },
                        singleLine = true,
                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                    )
                    Text(
                        formatMoney((row.qty.replace(',', '.').toDoubleOrNull() ?: 0.0) * (row.price.replace(',', '.').toDoubleOrNull() ?: 0.0)),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                        fontSize = 13.sp
                    )
                    IconButton(onClick = { items = items.filter { it.productId != row.productId } }) {
                        Icon(Icons.Default.Delete, contentDescription = "Убрать позицию", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormField(deliveryPrice, { deliveryPrice = it }, "Доставка, ₽", modifier = Modifier.weight(1f))
            FormField(notes, { notes = it }, "Примечание к заказу", modifier = Modifier.weight(2f))
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Column(horizontalAlignment = Alignment.End) {
                Text("Позиции: ${formatMoney(itemsTotal)}", fontSize = 13.sp)
                if (settings.taxPercent > 0.0) {
                    Text("Наценка/налог: ${settings.taxPercent}%", fontSize = 13.sp)
                }
                Text("Доставка: ${formatMoney(deliveryV)}", fontSize = 13.sp)
                Spacer(Modifier.height(4.dp))
                Text("Итого: ${formatMoney(total)}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/** Печать счёта-документа на доставку. */
private fun printInvoice(order: Order, settings: AppSettings): Boolean {
    val lines = mutableListOf<String>()
    lines += "Компания: ${settings.companyName}"
    if (settings.requisites.isNotBlank()) lines += "Реквизиты: ${settings.requisites}"
    if (settings.phone.isNotBlank()) lines += "Телефон: ${settings.phone}"
    lines += ""
    lines += "Заказ №${order.id} от ${formatDateTime(order.createdAt)}"
    lines += "Клиент: ${order.clientName}"
    lines += "Адрес доставки: ${order.clientAddress}"
    lines += "Статус: ${order.status.display}"
    lines += ""
    lines += "№  Товар                          Кол-во   Цена      Сумма"
    order.items.forEachIndexed { index, item ->
        lines += "${index + 1}. ${item.productName.take(30).padEnd(30)} ${formatQty(item.quantity).padStart(6)} " +
            "${csvNumber(item.unitPrice).padStart(9)} ${csvNumber(item.sum).padStart(9)}"
    }
    lines += ""
    lines += "Доставка: ${formatMoney(order.deliveryPrice)}"
    lines += "ИТОГО: ${formatMoney(order.total)}"
    if (order.notes.isNotBlank()) {
        lines += ""
        lines += "Примечание: ${order.notes}"
    }
    return PrintUtil.printText("Счёт на доставку — заказ №${order.id}", lines)
}
