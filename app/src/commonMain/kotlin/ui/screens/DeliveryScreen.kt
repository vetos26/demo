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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import data.models.Delivery
import data.repository.DeliveryRepository
import data.repository.EmployeeRepository
import di.AppContainer
import ui.components.AppDropdown
import ui.components.DataTable
import ui.components.EditDialog
import ui.components.ErrorBanner
import ui.components.FormField
import ui.components.StatCard
import ui.components.TableColumn
import util.formatDateTime
import util.formatDate
import util.parseDateTimeInput

class DeliveryViewModel(
    private val repository: DeliveryRepository,
    private val employeeRepository: EmployeeRepository
) {

    var deliveries by mutableStateOf(repository.all())
        private set
    var employees by mutableStateOf(employeeRepository.all())
        private set

    /** false — активные доставки, true — завершённые. */
    var showCompleted by mutableStateOf(false)
    var sortRoute by mutableStateOf(false)
    var editing by mutableStateOf<Delivery?>(null)
    var error by mutableStateOf<String?>(null)

    val filtered: List<Delivery>
        get() {
            val base = deliveries.filter { it.completed == showCompleted }
            val sorted = if (sortRoute) base.sortedWith(compareBy({ it.zone }, { it.address })) else base
            return sorted
        }

    fun refresh() {
        deliveries = repository.all()
        employees = employeeRepository.all()
    }

    fun saveDelivery(deliveryId: Int, courier: String, scheduledAtIso: String) {
        try {
            repository.updateCourier(deliveryId, courier)
            repository.updateSchedule(deliveryId, scheduledAtIso)
            editing = null
            error = null
            refresh()
        } catch (e: Exception) {
            error = e.message ?: "Ошибка сохранения доставки"
        }
    }

    fun complete(delivery: Delivery) {
        try {
            repository.complete(delivery.id)
            error = null
            refresh()
        } catch (e: Exception) {
            error = e.message ?: "Ошибка отметки о выполнении"
        }
    }
}

@Composable
fun DeliveryScreen(container: AppContainer) {
    val vm = remember { DeliveryViewModel(container.deliveryRepository, container.employeeRepository) }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Доставка", fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (!vm.showCompleted) {
                Button(
                    onClick = { vm.sortRoute = !vm.sortRoute },
                    colors = if (vm.sortRoute) ButtonDefaults.buttonColors()
                    else ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(Icons.Default.Sort, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Маршрут (по адресам)")
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        ErrorBanner(vm.error) { vm.error = null }
        Spacer(Modifier.height(8.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Активных доставок", vm.deliveries.count { !it.completed }.toString(), Modifier.weight(1f))
            StatCard("Завершено", vm.deliveries.count { it.completed }.toString(), Modifier.weight(1f))
            StatCard(
                "Без курьера",
                vm.deliveries.count { !it.completed && it.courier.isBlank() }.toString(),
                Modifier.weight(1f),
                accent = if (vm.deliveries.any { !it.completed && it.courier.isBlank() }) MaterialTheme.colorScheme.error else null
            )
        }
        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val activeStyle = if (!vm.showCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
            val doneStyle = if (vm.showCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
            Button(
                onClick = { vm.showCompleted = false },
                colors = ButtonDefaults.buttonColors(containerColor = activeStyle)
            ) { Text("Активные доставки") }
            Button(
                onClick = { vm.showCompleted = true },
                colors = ButtonDefaults.buttonColors(containerColor = doneStyle)
            ) { Text("Завершённые") }
        }
        Spacer(Modifier.height(12.dp))

        DataTable<Delivery>(
            columns = listOf(
                TableColumn("№ заказа", weight = 0.8f, sortKey = { it.orderId }) {
                    Text("${it.orderId}", fontWeight = FontWeight.SemiBold)
                },
                TableColumn("Клиент", weight = 1.6f, sortKey = { it.clientName }) {
                    Text(it.clientName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                TableColumn("Зона", weight = 0.9f, sortKey = { it.zone }) { Text(it.zone) },
                TableColumn("Адрес", weight = 1.8f, sortKey = { it.address }) {
                    Text(it.address, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                TableColumn("Курьер", weight = 1.3f, sortKey = { it.courier }) {
                    if (it.courier.isBlank()) {
                        Text("не назначен", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    } else {
                        Text(it.courier, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                TableColumn("Дата доставки", weight = 1.3f, sortKey = { it.scheduledAt }) {
                    Text(formatDateTime(it.scheduledAt), fontSize = 12.sp)
                },
                TableColumn("Факт", weight = 1.1f, sortKey = { it.actualAt ?: "" }) {
                    Text(it.actualAt?.let { a -> formatDate(a) } ?: "—", fontSize = 12.sp)
                },
                TableColumn("Действия", weight = 1.2f) { delivery ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!delivery.completed) {
                            OutlinedButton(onClick = { vm.complete(delivery) }) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.width(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Выполнено", fontSize = 12.sp)
                            }
                        }
                        IconButton(onClick = { vm.editing = delivery }) {
                            Icon(Icons.Default.Edit, contentDescription = "Изменить", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            ),
            rows = vm.filtered,
            rowKey = { it.id },
            modifier = Modifier.weight(1f),
            emptyMessage = if (vm.showCompleted) "Завершённых доставок нет" else "Активных доставок нет"
        )
    }

    vm.editing?.let { delivery ->
        DeliveryEditDialog(
            delivery = delivery,
            couriers = vm.employees.map { it.fullName },
            onSave = { courier, iso -> vm.saveDelivery(delivery.id, courier, iso) },
            onDismiss = { vm.editing = null }
        )
    }
}

@Composable
private fun DeliveryEditDialog(
    delivery: Delivery,
    couriers: List<String>,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var courier by remember { mutableStateOf(delivery.courier) }
    var schedule by remember { mutableStateOf(formatDateTime(delivery.scheduledAt)) }
    var errorText by remember { mutableStateOf<String?>(null) }

    EditDialog(
        title = "Доставка заказа №${delivery.orderId}",
        onDismiss = onDismiss,
        onSave = {
            val parsed = parseDateTimeInput(schedule)
            if (parsed == null) {
                errorText = "Некорректная дата и время. Используйте формат дд.мм.гггг чч:мм"
            } else {
                onSave(courier.trim(), parsed.toString())
            }
        },
        width = 480.dp,
        error = errorText
    ) {
        Text("Клиент: ${delivery.clientName}", fontSize = 13.sp)
        Text("Адрес: ${delivery.address}", fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        AppDropdown(
            value = courier.ifBlank { null },
            options = couriers,
            label = "Сборщик / курьер",
            display = { it },
            onChange = { courier = it },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        FormField(
            schedule,
            { schedule = it },
            "Дата и время доставки (дд.мм.гггг чч:мм)",
            error = null
        )
    }
}
