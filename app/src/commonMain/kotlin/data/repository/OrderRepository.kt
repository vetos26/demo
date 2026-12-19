package data.repository

import data.db.Clients
import data.db.Deliveries
import data.db.OrderItems
import data.db.Orders
import data.db.Products
import data.db.StockMovements
import data.models.Client
import data.models.MovementType
import data.models.Order
import data.models.OrderDraftItem
import data.models.OrderItem
import data.models.OrderStatus
import domain.orderTotal
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import util.formatQty
import util.nowIso
import java.time.LocalDate

/**
 * Работа с заказами: создание, редактирование, смена статусов.
 * Создание заказа списывает товар со склада, отмена — возвращает его.
 */
class OrderRepository(private val db: Database) {

    fun all(): List<Order> = transaction(db) {
        val itemsByOrder = OrderItems.selectAll().map { it.toOrderItem() }.groupBy { it.orderId }
        val clients = Clients.selectAll().associate { it[Clients.id] to it.toClient() }
        Orders.selectAll().map { row ->
            row.toOrder(clients[row[Orders.clientId]], itemsByOrder[row[Orders.id]].orEmpty())
        }
    }

    fun byId(id: Int): Order? = all().firstOrNull { it.id == id }

    /** Создание заказа: резервирует/списывает товар со склада. */
    fun create(
        clientId: Int,
        items: List<OrderDraftItem>,
        deliveryPrice: Double,
        notes: String,
        taxPercent: Double
    ): Int {
        if (clientId <= 0) throw IllegalArgumentException("Выберите клиента")
        if (deliveryPrice < 0) throw IllegalArgumentException("Цена доставки не может быть отрицательной")
        return transaction(db) {
            val client = Clients.selectAll().where { Clients.id eq clientId }.firstOrNull()?.toClient()
                ?: throw IllegalArgumentException("Клиент не найден")
            validateItems(items, excludeOrderId = null)
            val total = orderTotal(items, deliveryPrice, taxPercent)
            val orderId = Orders.insert {
                it[Orders.clientId] = clientId
                it[Orders.createdAt] = nowIso()
                it[Orders.status] = OrderStatus.NEW.name
                it[Orders.deliveryPrice] = deliveryPrice
                it[Orders.total] = total
                it[Orders.notes] = notes
            } get Orders.id
            items.forEach { item ->
                insertItem(orderId, item)
                takeStock(orderId, item.productId, item.quantity, client.fullName)
            }
            orderId
        }
    }

    /** Редактирование заказа (доступно до статуса «Доставлен»). */
    fun update(
        orderId: Int,
        clientId: Int,
        items: List<OrderDraftItem>,
        deliveryPrice: Double,
        notes: String,
        taxPercent: Double
    ) {
        if (clientId <= 0) throw IllegalArgumentException("Выберите клиента")
        if (deliveryPrice < 0) throw IllegalArgumentException("Цена доставки не может быть отрицательной")
        transaction(db) {
            val row = orderRow(orderId)
            val status = OrderStatus.fromString(row[Orders.status])
            if (!status.canEdit) {
                throw IllegalArgumentException("Заказ в статусе «${status.display}» нельзя редактировать")
            }
            val client = Clients.selectAll().where { Clients.id eq clientId }.firstOrNull()?.toClient()
                ?: throw IllegalArgumentException("Клиент не найден")
            validateItems(items, excludeOrderId = orderId)

            // Возвращаем товар старых позиций на склад и убираем движения по заказу
            val oldItems = OrderItems.selectAll().where { OrderItems.orderId eq orderId }.map { it.toOrderItem() }
            oldItems.forEach { restoreStock(it.productId, it.quantity) }
            deleteSaleMovements(orderId)

            OrderItems.deleteWhere { OrderItems.orderId eq orderId }
            Orders.update({ Orders.id eq orderId }) {
                it[Orders.clientId] = clientId
                it[Orders.deliveryPrice] = deliveryPrice
                it[Orders.total] = orderTotal(items, deliveryPrice, taxPercent)
                it[Orders.notes] = notes
            }
            items.forEach { item ->
                insertItem(orderId, item)
                takeStock(orderId, item.productId, item.quantity, client.fullName)
            }
        }
    }

    /** Отмена заказа: возвращает товар на склад. */
    fun cancel(orderId: Int) {
        transaction(db) {
            val row = orderRow(orderId)
            val status = OrderStatus.fromString(row[Orders.status])
            if (status.isFinal) {
                throw IllegalArgumentException("Заказ уже в статусе «${status.display}»")
            }
            doCancel(orderId)
        }
    }

    /** Удаление заказа (доставленный удалить нельзя). */
    fun delete(orderId: Int) {
        transaction(db) {
            val row = orderRow(orderId)
            val status = OrderStatus.fromString(row[Orders.status])
            if (status == OrderStatus.DELIVERED) {
                throw IllegalArgumentException("Доставленный заказ нельзя удалить")
            }
            if (status != OrderStatus.CANCELLED) doCancel(orderId)
            OrderItems.deleteWhere { OrderItems.orderId eq orderId }
            Deliveries.deleteWhere { Deliveries.orderId eq orderId }
            Orders.deleteWhere { Orders.id eq orderId }
        }
    }

    /**
     * Смена статуса: Новый → Подтверждён → Передан в доставку → Доставлен / Отменён.
     * При передаче в доставку создаётся запись доставки.
     */
    fun changeStatus(orderId: Int, newStatus: OrderStatus) {
        transaction(db) {
            val row = orderRow(orderId)
            val current = OrderStatus.fromString(row[Orders.status])
            val allowed = when (current) {
                OrderStatus.NEW -> listOf(OrderStatus.CONFIRMED, OrderStatus.CANCELLED)
                OrderStatus.CONFIRMED -> listOf(OrderStatus.SHIPPED, OrderStatus.CANCELLED)
                OrderStatus.SHIPPED -> listOf(OrderStatus.DELIVERED, OrderStatus.CANCELLED)
                else -> emptyList()
            }
            if (newStatus !in allowed) {
                throw IllegalArgumentException(
                    "Недопустимый переход статуса: ${current.display} → ${newStatus.display}"
                )
            }
            if (newStatus == OrderStatus.CANCELLED) {
                doCancel(orderId)
                return@transaction
            }
            Orders.update({ Orders.id eq orderId }) { it[Orders.status] = newStatus.name }

            when (newStatus) {
                OrderStatus.SHIPPED -> {
                    val exists = Deliveries.selectAll().where { Deliveries.orderId eq orderId }.count() > 0L
                    if (!exists) {
                        val client = Clients.selectAll()
                            .where { Clients.id eq row[Orders.clientId] }.firstOrNull()
                        Deliveries.insert {
                            it[Deliveries.orderId] = orderId
                            it[Deliveries.scheduledAt] = defaultDeliveryTime()
                            it[Deliveries.actualAt] = null
                            it[Deliveries.courier] = ""
                            it[Deliveries.zone] = client?.get(Clients.zone) ?: ""
                            it[Deliveries.address] = client?.get(Clients.address) ?: ""
                            it[Deliveries.completed] = false
                        }
                    }
                }
                OrderStatus.DELIVERED -> {
                    Deliveries.update({ Deliveries.orderId eq orderId }) {
                        it[Deliveries.completed] = true
                        it[Deliveries.actualAt] = nowIso()
                    }
                }
                else -> Unit
            }
        }
    }

    // ------------------------------------------------------------------ private

    private fun orderRow(orderId: Int): ResultRow =
        Orders.selectAll().where { Orders.id eq orderId }.firstOrNull()
            ?: throw IllegalArgumentException("Заказ №$orderId не найден")

    private fun doCancel(orderId: Int) {
        val items = OrderItems.selectAll().where { OrderItems.orderId eq orderId }.map { it.toOrderItem() }
        items.forEach { restoreStock(it.productId, it.quantity) }
        deleteSaleMovements(orderId)
        Orders.update({ Orders.id eq orderId }) { it[Orders.status] = OrderStatus.CANCELLED.name }
        Deliveries.deleteWhere { Deliveries.orderId eq orderId }
    }

    private fun insertItem(orderId: Int, item: OrderDraftItem) {
        OrderItems.insert {
            it[OrderItems.orderId] = orderId
            it[OrderItems.productId] = item.productId
            it[OrderItems.productName] = item.productName
            it[OrderItems.quantity] = item.quantity
            it[OrderItems.unitPrice] = item.unitPrice
        }
    }

    private fun validateItems(items: List<OrderDraftItem>, excludeOrderId: Int?) {
        if (items.isEmpty()) throw IllegalArgumentException("Добавьте хотя бы одну позицию в заказ")
        items.forEach { item ->
            if (item.quantity <= 0.0) {
                throw IllegalArgumentException("Количество товара «${item.productName}» должно быть больше нуля")
            }
            if (item.unitPrice < 0.0) {
                throw IllegalArgumentException("Цена товара «${item.productName}» не может быть отрицательной")
            }
            val product = Products.selectAll().where { Products.id eq item.productId }.firstOrNull()
                ?: throw IllegalArgumentException("Товар «${item.productName}» не найден")
            var available = product[Products.stockQty]
            if (excludeOrderId != null) {
                available += OrderItems.selectAll()
                    .where { (OrderItems.orderId eq excludeOrderId) and (OrderItems.productId eq item.productId) }
                    .sumOf { it[OrderItems.quantity] }
            }
            if (item.quantity > available + 1e-9) {
                throw IllegalArgumentException(
                    "Недостаточно товара «${item.productName}» на складе (доступно: ${formatQty(available)})"
                )
            }
        }
    }

    private fun takeStock(orderId: Int, productId: Int, qty: Double, responsible: String) {
        val product = Products.selectAll().where { Products.id eq productId }.first()
        val newStock = product[Products.stockQty] - qty
        if (newStock < -1e-9) {
            throw IllegalArgumentException(
                "Недостаточно товара «${product[Products.name]}» на складе (остаток: ${formatQty(product[Products.stockQty])})"
            )
        }
        Products.update({ Products.id eq productId }) { it[Products.stockQty] = newStock }
        StockMovements.insert {
            it[StockMovements.productId] = productId
            it[StockMovements.productName] = product[Products.name]
            it[StockMovements.date] = nowIso()
            it[StockMovements.type] = MovementType.SALE.name
            it[StockMovements.quantity] = qty
            it[StockMovements.responsible] = responsible
            it[StockMovements.comment] = "Заказ №$orderId"
        }
    }

    private fun restoreStock(productId: Int, qty: Double) {
        val product = Products.selectAll().where { Products.id eq productId }.firstOrNull() ?: return
        Products.update({ Products.id eq productId }) {
            it[Products.stockQty] = product[Products.stockQty] + qty
        }
    }

    private fun deleteSaleMovements(orderId: Int) {
        StockMovements.deleteWhere { StockMovements.comment eq "Заказ №$orderId" }
    }

    private fun defaultDeliveryTime(): String {
        // Завтра в 10:00, в ISO-формате (как и все остальные даты в БД)
        return LocalDate.now().plusDays(1).atTime(10, 0).withNano(0).toString()
    }
}

internal fun ResultRow.toOrderItem(): OrderItem = OrderItem(
    id = this[OrderItems.id],
    orderId = this[OrderItems.orderId],
    productId = this[OrderItems.productId],
    productName = this[OrderItems.productName],
    quantity = this[OrderItems.quantity],
    unitPrice = this[OrderItems.unitPrice]
)

internal fun ResultRow.toOrder(client: Client?, items: List<OrderItem>): Order = Order(
    id = this[Orders.id],
    clientId = this[Orders.clientId],
    clientName = client?.fullName ?: "—",
    clientAddress = client?.address ?: "",
    clientZone = client?.zone ?: "",
    createdAt = this[Orders.createdAt],
    status = OrderStatus.fromString(this[Orders.status]),
    deliveryPrice = this[Orders.deliveryPrice],
    total = this[Orders.total],
    notes = this[Orders.notes],
    items = items
)
