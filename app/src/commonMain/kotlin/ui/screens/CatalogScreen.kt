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
import di.AppContainer
import domain.Validation
import data.models.Product
import data.models.ProductType
import data.repository.ProductRepository
import ui.components.AppDropdown
import ui.components.ConfirmDialog
import ui.components.DataTable
import ui.components.EditDialog
import ui.components.ErrorBanner
import ui.components.FormField
import ui.components.SearchField
import ui.components.StatCard
import ui.components.TableColumn
import util.csvNumber
import util.formatMoney
import util.formatQty

class CatalogViewModel(private val repository: ProductRepository) {

    var products by mutableStateOf(repository.all())
        private set
    var searchQuery by mutableStateOf("")
    var typeFilter by mutableStateOf<ProductType?>(null)
    var showEditor by mutableStateOf(false)
    var editing by mutableStateOf<Product?>(null)
    var deleting by mutableStateOf<Product?>(null)
    var error by mutableStateOf<String?>(null)

    val filtered: List<Product>
        get() = products.filter { p ->
            (typeFilter == null || p.type == typeFilter) &&
                (searchQuery.isBlank() || p.name.contains(searchQuery.trim(), ignoreCase = true))
        }

    fun refresh() {
        products = repository.all()
    }

    fun openCreate() {
        editing = null
        showEditor = true
    }

    fun openEdit(product: Product) {
        editing = product
        showEditor = true
    }

    fun save(product: Product) {
        try {
            repository.save(product)
            showEditor = false
            error = null
            refresh()
        } catch (e: Exception) {
            error = e.message ?: "Ошибка сохранения товара"
        }
    }

    fun confirmDelete() {
        try {
            deleting?.let { repository.delete(it.id) }
            deleting = null
            error = null
            refresh()
        } catch (e: Exception) {
            error = e.message ?: "Ошибка удаления товара"
        }
    }
}

@Composable
fun CatalogScreen(container: AppContainer) {
    val vm = remember { CatalogViewModel(container.productRepository) }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Каталог продукции",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { vm.openCreate() }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Добавить товар")
            }
        }
        Spacer(Modifier.height(12.dp))
        ErrorBanner(vm.error) { vm.error = null }
        Spacer(Modifier.height(8.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Позиций в каталоге", vm.products.size.toString(), Modifier.weight(1f))
            StatCard(
                "Нет в наличии",
                vm.products.count { it.stockQty <= 0.0 }.toString(),
                Modifier.weight(1f),
                accent = MaterialTheme.colorScheme.error
            )
            StatCard(
                "Стоимость остатков",
                formatMoney(vm.products.sumOf { it.stockQty * it.price }),
                Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SearchField(vm.searchQuery, { vm.searchQuery = it }, "Поиск по названию...", Modifier.weight(1f))
            AppDropdown(
                value = vm.typeFilter,
                options = listOf<ProductType?>(null) + ProductType.entries,
                label = "Тип продукции",
                display = { it?.display ?: "Все типы" },
                onChange = { vm.typeFilter = it },
                modifier = Modifier.width(220.dp)
            )
        }
        Spacer(Modifier.height(12.dp))

        DataTable<Product>(
            columns = listOf(
                TableColumn("Название", weight = 2.4f, sortKey = { it.name }) {
                    Text(it.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                TableColumn("Тип", weight = 1.1f, sortKey = { it.type.display }) { Text(it.type.display) },
                TableColumn("Жирность", weight = 0.8f, sortKey = { it.fatContent }) { Text("${formatQty(it.fatContent)}%") },
                TableColumn("Объём/вес", weight = 0.9f, sortKey = { it.volumeWeight }) {
                    Text("${formatQty(it.volumeWeight)} ${it.unit}")
                },
                TableColumn("Цена", weight = 0.9f, sortKey = { it.price }) {
                    Text(formatMoney(it.price), fontWeight = FontWeight.SemiBold)
                },
                TableColumn("Остаток", weight = 1f, sortKey = { it.stockQty }) {
                    if (it.stockQty <= 0.0) {
                        Text("Нет в наличии", color = MaterialTheme.colorScheme.error, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Text("${formatQty(it.stockQty)} ${it.unit}")
                    }
                },
                TableColumn("Срок годности", weight = 1f, sortKey = { it.shelfLifeDays }) {
                    Text("${it.shelfLifeDays} дн.")
                },
                TableColumn("Действия", weight = 1f) {
                    Row {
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
            emptyMessage = "Товары не найдены"
        )
    }

    if (vm.showEditor) {
        ProductEditorDialog(
            product = vm.editing,
            onSave = { vm.save(it) },
            onDismiss = { vm.showEditor = false }
        )
    }
    vm.deleting?.let { product ->
        ConfirmDialog(
            title = "Удаление товара",
            message = "Удалить «${product.name}» из каталога?",
            onConfirm = { vm.confirmDelete() },
            onDismiss = { vm.deleting = null }
        )
    }
}

@Composable
private fun ProductEditorDialog(
    product: Product?,
    onSave: (Product) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(product?.name ?: "") }
    var type by remember { mutableStateOf(product?.type ?: ProductType.MILK) }
    var fat by remember { mutableStateOf(product?.fatContent?.let { csvNumber(it) } ?: "") }
    var volume by remember { mutableStateOf(product?.volumeWeight?.let { csvNumber(it) } ?: "") }
    var unit by remember { mutableStateOf(product?.unit ?: "л") }
    var price by remember { mutableStateOf(product?.price?.let { csvNumber(it) } ?: "") }
    var stock by remember { mutableStateOf(product?.stockQty?.let { csvNumber(it) } ?: "") }
    var shelf by remember { mutableStateOf(product?.shelfLifeDays?.toString() ?: "") }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }

    EditDialog(
        title = if (product == null) "Новый товар" else "Редактирование товара",
        onDismiss = onDismiss,
        onSave = {
            val fatV = fat.replace(',', '.').toDoubleOrNull()
            val volumeV = volume.replace(',', '.').toDoubleOrNull()
            val priceV = price.replace(',', '.').toDoubleOrNull()
            val stockV = stock.replace(',', '.').toDoubleOrNull()
            val shelfV = shelf.trim().toIntOrNull()

            val errs = mutableMapOf<String, String>()
            Validation.required(name, "Название")?.let { errs["name"] = it }
            Validation.percent(fatV, "Жирность")?.let { errs["fat"] = it }
            Validation.positive(volumeV, "Объём/вес")?.let { errs["volume"] = it }
            Validation.positive(priceV, "Цена")?.let { errs["price"] = it }
            Validation.notNegative(stockV, "Остаток")?.let { errs["stock"] = it }
            Validation.positiveInt(shelfV, "Срок годности")?.let { errs["shelf"] = it }

            if (errs.isEmpty()) {
                onSave(
                    Product(
                        id = product?.id ?: 0,
                        name = name.trim(),
                        type = type,
                        fatContent = fatV!!,
                        volumeWeight = volumeV!!,
                        unit = unit,
                        price = priceV!!,
                        stockQty = stockV!!,
                        shelfLifeDays = shelfV!!
                    )
                )
            } else {
                errors = errs
            }
        },
        width = 520.dp
    ) {
        FormField(name, { name = it }, "Название", error = errors["name"])
        Spacer(Modifier.height(10.dp))
        AppDropdown(
            value = type,
            options = ProductType.entries,
            label = "Тип продукции",
            display = { it.display },
            onChange = { type = it },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormField(fat, { fat = it }, "Жирность, %", error = errors["fat"], modifier = Modifier.weight(1f))
            FormField(volume, { volume = it }, "Объём / вес", error = errors["volume"], modifier = Modifier.weight(1f))
            AppDropdown(
                value = unit,
                options = listOf("л", "кг", "шт"),
                label = "Ед. изм.",
                display = { it },
                onChange = { unit = it },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormField(price, { price = it }, "Цена за единицу, ₽", error = errors["price"], modifier = Modifier.weight(1f))
            FormField(stock, { stock = it }, "Остаток на складе", error = errors["stock"], modifier = Modifier.weight(1f))
            FormField(shelf, { shelf = it }, "Срок годности, дн.", error = errors["shelf"], modifier = Modifier.weight(1f))
        }
    }
}
