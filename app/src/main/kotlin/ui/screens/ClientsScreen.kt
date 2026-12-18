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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import data.models.Client
import data.models.Order
import data.repository.ClientRepository
import data.repository.OrderRepository
import di.AppContainer
import domain.Validation
import ui.components.ConfirmDialog
import ui.components.DataTable
import ui.components.EditDialog
import ui.components.ErrorBanner
import ui.components.FormField
import ui.components.InfoDialog
import ui.components.SearchField
import ui.components.TableColumn
import util.formatDateTime
import util.formatMoney

class ClientsViewModel(
    private val repository: ClientRepository,
    private val ordersRepository: OrderRepository
) {

    var clients by mutableStateOf(repository.all())
        private set
    var orders by mutableStateOf(ordersRepository.all())
        private set
    var searchQuery by mutableStateOf("")
    var showEditor by mutableStateOf(false)
    var editing by mutableStateOf<Client?>(null)
    var deleting by mutableStateOf<Client?>(null)
    var historyClient by mutableStateOf<Client?>(null)
    var error by mutableStateOf<String?>(null)

    val filtered: List<Client>
        get() {
            val q = searchQuery.trim()
            return clients.filter { c ->
                q.isBlank() || c.fullName.contains(q, ignoreCase = true) ||
                    c.address.contains(q, ignoreCase = true) ||
                    c.phone.contains(q, ignoreCase = true)
            }
        }

    fun refresh() {
        clients = repository.all()
        orders = ordersRepository.all()
    }

    fun openCreate() {
        editing = null
        showEditor = true
    }

    fun openEdit(client: Client) {
        editing = client
        showEditor = true
    }

    fun save(client: Client) {
        try {
            repository.save(client)
            showEditor = false
            error = null
            refresh()
        } catch (e: Exception) {
            error = e.message ?: "Ошибка сохранения клиента"
        }
    }

    fun confirmDelete() {
        try {
            deleting?.let { repository.delete(it.id) }
            deleting = null
            error = null
            refresh()
        } catch (e: Exception) {
            error = e.message ?: "Ошибка удаления клиента"
        }
    }

    fun ordersOf(clientId: Int): List<Order> = orders.filter { it.clientId == clientId }
}

@Composable
fun ClientsScreen(container: AppContainer) {
    val vm = remember { ClientsViewModel(container.clientRepository, container.orderRepository) }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Клиенты", fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = { vm.openCreate() }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Добавить клиента")
            }
        }
        Spacer(Modifier.height(12.dp))
        ErrorBanner(vm.error) { vm.error = null }
        Spacer(Modifier.height(8.dp))

        SearchField(vm.searchQuery, { vm.searchQuery = it }, "Поиск по имени, адресу или телефону...", Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))

        DataTable<Client>(
            columns = listOf(
                TableColumn("ФИО", weight = 2f, sortKey = { it.fullName }) {
                    Text(it.fullName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                TableColumn("Телефон", weight = 1.2f, sortKey = { it.phone }) { Text(it.phone) },
                TableColumn("Адрес", weight = 2f, sortKey = { it.address }) {
                    Text(it.address, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                TableColumn("Зона доставки", weight = 1f, sortKey = { it.zone }) { Text(it.zone) },
                TableColumn("Заказов", weight = 0.7f, sortKey = { vm.ordersOf(it.id).size }) {
                    Text(vm.ordersOf(it.id).size.toString())
                },
                TableColumn("Действия", weight = 1.2f) {
                    Row {
                        IconButton(onClick = { vm.historyClient = it }) {
                            Icon(Icons.Default.History, contentDescription = "История заказов", tint = MaterialTheme.colorScheme.secondary)
                        }
                        IconButton(onClick = { vm.openEdit(it) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Изменить", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { vm.deleting = it }) {
                            Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            ),
            rows = vm.filtered,
            rowKey = { it.id },
            modifier = Modifier.weight(1f),
            emptyMessage = "Клиенты не найдены"
        )
    }

    if (vm.showEditor) {
        ClientEditorDialog(
            client = vm.editing,
            onSave = { vm.save(it) },
            onDismiss = { vm.showEditor = false }
        )
    }
    vm.deleting?.let { client ->
        ConfirmDialog(
            title = "Удаление клиента",
            message = "Удалить клиента «${client.fullName}»?",
            onConfirm = { vm.confirmDelete() },
            onDismiss = { vm.deleting = null }
        )
    }
    vm.historyClient?.let { client ->
        ClientHistoryDialog(
            client = client,
            orders = vm.ordersOf(client.id),
            onDismiss = { vm.historyClient = null }
        )
    }
}

@Composable
private fun ClientEditorDialog(
    client: Client?,
    onSave: (Client) -> Unit,
    onDismiss: () -> Unit
) {
    var fullName by remember { mutableStateOf(client?.fullName ?: "") }
    var phone by remember { mutableStateOf(client?.phone ?: "") }
    var address by remember { mutableStateOf(client?.address ?: "") }
    var zone by remember { mutableStateOf(client?.zone ?: "") }
    var notes by remember { mutableStateOf(client?.notes ?: "") }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }

    EditDialog(
        title = if (client == null) "Новый клиент" else "Редактирование клиента",
        onDismiss = onDismiss,
        onSave = {
            val errs = mutableMapOf<String, String>()
            Validation.required(fullName, "ФИО")?.let { errs["fullName"] = it }
            Validation.phone(phone)?.let { errs["phone"] = it }
            Validation.required(address, "Адрес")?.let { errs["address"] = it }

            if (errs.isEmpty()) {
                onSave(
                    Client(
                        id = client?.id ?: 0,
                        fullName = fullName.trim(),
                        phone = phone.trim(),
                        address = address.trim(),
                        zone = zone.trim(),
                        notes = notes.trim()
                    )
                )
            } else {
                errors = errs
            }
        },
        width = 520.dp
    ) {
        FormField(fullName, { fullName = it }, "ФИО", error = errors["fullName"])
        Spacer(Modifier.height(10.dp))
        FormField(phone, { phone = it }, "Телефон", error = errors["phone"])
        Spacer(Modifier.height(10.dp))
        FormField(address, { address = it }, "Адрес доставки", error = errors["address"])
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormField(zone, { zone = it }, "Зона доставки", modifier = Modifier.weight(1f))
            FormField(notes, { notes = it }, "Примечания", modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ClientHistoryDialog(
    client: Client,
    orders: List<Order>,
    onDismiss: () -> Unit
) {
    InfoDialog(title = "История заказов — ${client.fullName}", onDismiss = onDismiss) {
        if (orders.isEmpty()) {
            Text("У клиента пока нет заказов.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            orders.sortedByDescending { it.createdAt }.forEach { order ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("№${order.id}", fontWeight = FontWeight.SemiBold, modifier = Modifier.width(60.dp))
                    Text(formatDateTime(order.createdAt), modifier = Modifier.width(130.dp), fontSize = 13.sp)
                    Text(order.status.display, modifier = Modifier.weight(1f), fontSize = 13.sp)
                    Text(formatMoney(order.total), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
