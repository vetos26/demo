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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import data.db.DatabaseFactory
import data.models.AppSettings
import data.models.Employee
import data.repository.EmployeeRepository
import di.AppContainer
import domain.Validation
import ui.components.ConfirmDialog
import ui.components.EditDialog
import ui.components.ErrorBanner
import ui.components.FormField
import util.FileDialogs
import util.csvNumber
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class SettingsViewModel(
    private val container: AppContainer,
    private val employeeRepository: EmployeeRepository
) {

    var form by mutableStateOf(container.settings)
    var zoneRows by mutableStateOf(
        container.settings.zonePrices.entries.map { (zone, price) -> zone to csvNumber(price) }
    )
    var employees by mutableStateOf(employeeRepository.all())
        private set

    var showEmployeeEditor by mutableStateOf(false)
    var editingEmployee by mutableStateOf<Employee?>(null)
    var deletingEmployee by mutableStateOf<Employee?>(null)
    var error by mutableStateOf<String?>(null)
    var info by mutableStateOf<String?>(null)

    fun save() {
        val fixed = form.deliveryFixedPrice
        val tax = form.taxPercent
        val errs = mutableListOf<String>()
        if (form.companyName.isBlank()) errs += "Укажите название компании"
        if (form.phone.isNotBlank()) Validation.phone(form.phone)?.let { errs += it }
        if (fixed < 0.0) errs += "Цена доставки не может быть отрицательной"
        if (tax < 0.0 || tax > 100.0) errs += "Налог/наценка должны быть в диапазоне от 0 до 100"
        val zones = mutableMapOf<String, Double>()
        zoneRows.forEach { (zone, priceText) ->
            val price = priceText.replace(',', '.').toDoubleOrNull()
            when {
                zone.isBlank() -> errs += "Название зоны не может быть пустым"
                price == null || price < 0.0 -> errs += "Цена доставки для зоны «$zone»: некорректное значение"
                else -> zones[zone.trim()] = price
            }
        }
        if (errs.isNotEmpty()) {
            error = errs.joinToString("\n")
            return
        }
        container.updateSettings(form.copy(zonePrices = zones))
        error = null
        info = "Настройки сохранены"
    }

    fun saveEmployee(employee: Employee) {
        try {
            employeeRepository.save(employee)
            showEmployeeEditor = false
            employees = employeeRepository.all()
            error = null
        } catch (e: Exception) {
            error = e.message ?: "Ошибка сохранения работника"
        }
    }

    fun confirmDeleteEmployee() {
        try {
            deletingEmployee?.let { employeeRepository.delete(it.id) }
            deletingEmployee = null
            employees = employeeRepository.all()
        } catch (e: Exception) {
            error = e.message ?: "Ошибка удаления работника"
        }
    }

    fun backupDatabase() {
        try {
            val target = FileDialogs.saveFile("Резервная копия базы данных", "dairy-delivery-backup.db")
            if (target != null) {
                Files.copy(
                    DatabaseFactory.dataDir.resolve("app.db"),
                    target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
                )
                info = "Копия базы данных сохранена: ${target.absolutePath}"
                error = null
            }
        } catch (e: Exception) {
            error = e.message ?: "Ошибка резервного копирования"
        }
    }
}

@Composable
fun SettingsScreen(container: AppContainer) {
    val vm = remember { SettingsViewModel(container, container.employeeRepository) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Настройки", fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = { vm.save() }) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Сохранить настройки")
            }
        }
        Spacer(Modifier.height(12.dp))
        ErrorBanner(vm.error) { vm.error = null }
        if (vm.info != null) {
            Text(vm.info!!, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
        }

        Text("Компания", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormField(vm.form.companyName, { vm.form = vm.form.copy(companyName = it) }, "Название компании", modifier = Modifier.weight(1f))
            FormField(vm.form.phone, { vm.form = vm.form.copy(phone = it) }, "Телефон компании", modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormField(vm.form.requisites, { vm.form = vm.form.copy(requisites = it) }, "Реквизиты (ИНН, р/с)", modifier = Modifier.weight(2f))
            FormField(vm.form.responsiblePerson, { vm.form = vm.form.copy(responsiblePerson = it) }, "Ответственное лицо", modifier = Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(Modifier.height(12.dp))

        Text("Доставка и цены", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            FormField(
                csvNumber(vm.form.deliveryFixedPrice),
                { vm.form = vm.form.copy(deliveryFixedPrice = it.replace(',', '.').toDoubleOrNull() ?: vm.form.deliveryFixedPrice) },
                "Фиксированная цена доставки, ₽",
                modifier = Modifier.weight(1f)
            )
            FormField(
                csvNumber(vm.form.taxPercent),
                { vm.form = vm.form.copy(taxPercent = it.replace(',', '.').toDoubleOrNull() ?: vm.form.taxPercent) },
                "Налог / наценка, %",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text("Цены доставки по зонам", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        vm.zoneRows.forEachIndexed { index, (zone, price) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FormField(
                    zone,
                    { v -> vm.zoneRows = vm.zoneRows.mapIndexed { i, r -> if (i == index) r.copy(first = v) else r } },
                    "Зона",
                    modifier = Modifier.weight(1f)
                )
                FormField(
                    price,
                    { v -> vm.zoneRows = vm.zoneRows.mapIndexed { i, r -> if (i == index) r.copy(second = v) else r } },
                    "Цена, ₽",
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { vm.zoneRows = vm.zoneRows.filterIndexed { i, _ -> i != index } }) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить зону", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
        OutlinedButton(onClick = { vm.zoneRows = vm.zoneRows + ("Новая зона" to "0") }) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Добавить зону")
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Работники (сборщики и курьеры)", fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Button(onClick = {
                vm.editingEmployee = null
                vm.showEmployeeEditor = true
            }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Добавить работника")
            }
        }
        Spacer(Modifier.height(8.dp))
        if (vm.employees.isEmpty()) {
            Text("Список работников пуст", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
        vm.employees.forEach { employee ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(employee.fullName, modifier = Modifier.weight(1.6f), fontSize = 14.sp)
                Text(employee.role, modifier = Modifier.weight(1f), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(employee.phone, modifier = Modifier.weight(1f), fontSize = 13.sp)
                IconButton(onClick = {
                    vm.editingEmployee = employee
                    vm.showEmployeeEditor = true
                }) {
                    Icon(Icons.Default.Edit, contentDescription = "Изменить", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { vm.deletingEmployee = employee }) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(Modifier.height(12.dp))

        Text("Обслуживание", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { vm.backupDatabase() }) { Text("Резервное копирование базы данных") }
        Spacer(Modifier.height(24.dp))
    }

    if (vm.showEmployeeEditor) {
        EmployeeEditorDialog(
            employee = vm.editingEmployee,
            onSave = { vm.saveEmployee(it) },
            onDismiss = { vm.showEmployeeEditor = false }
        )
    }
    vm.deletingEmployee?.let { employee ->
        ConfirmDialog(
            title = "Удаление работника",
            message = "Удалить работника «${employee.fullName}»?",
            onConfirm = { vm.confirmDeleteEmployee() },
            onDismiss = { vm.deletingEmployee = null }
        )
    }
}

@Composable
private fun EmployeeEditorDialog(
    employee: Employee?,
    onSave: (Employee) -> Unit,
    onDismiss: () -> Unit
) {
    var fullName by remember { mutableStateOf(employee?.fullName ?: "") }
    var role by remember { mutableStateOf(employee?.role ?: "Курьер") }
    var phone by remember { mutableStateOf(employee?.phone ?: "") }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }

    EditDialog(
        title = if (employee == null) "Новый работник" else "Редактирование работника",
        onDismiss = onDismiss,
        onSave = {
            val errs = mutableMapOf<String, String>()
            Validation.required(fullName, "ФИО")?.let { errs["fullName"] = it }
            Validation.required(role, "Должность")?.let { errs["role"] = it }
            Validation.phone(phone)?.let { errs["phone"] = it }
            if (errs.isEmpty()) {
                onSave(
                    Employee(
                        id = employee?.id ?: 0,
                        fullName = fullName.trim(),
                        role = role.trim(),
                        phone = phone.trim()
                    )
                )
            } else {
                errors = errs
            }
        },
        width = 480.dp
    ) {
        FormField(fullName, { fullName = it }, "ФИО", error = errors["fullName"])
        Spacer(Modifier.height(10.dp))
        FormField(role, { role = it }, "Должность (курьер / сборщик)", error = errors["role"])
        Spacer(Modifier.height(10.dp))
        FormField(phone, { phone = it }, "Телефон", error = errors["phone"])
    }
}
