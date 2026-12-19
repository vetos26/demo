package data.repository

import data.db.Clients
import data.db.Deliveries
import data.db.Orders
import data.models.Delivery
import data.models.OrderStatus
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import util.nowIso

/** Доставки: назначение курьера, расписание, отметка о выполнении. */
class DeliveryRepository(private val db: Database) {

    fun all(): List<Delivery> = transaction(db) {
        val clients = Clients.selectAll().associate { it[Clients.id] to it.toClient() }
        val orderToClientName = Orders.selectAll().associate { row ->
            row[Orders.id] to (clients[row[Orders.clientId]]?.fullName ?: "—")
        }
        Deliveries.selectAll().map { row -> row.toDelivery(orderToClientName[row[Deliveries.orderId]] ?: "—") }
    }

    fun updateCourier(deliveryId: Int, courier: String) {
        transaction(db) {
            Deliveries.update({ Deliveries.id eq deliveryId }) {
                it[Deliveries.courier] = courier
            }
        }
    }

    /** [scheduledAtIso] — время доставки в ISO-формате. */
    fun updateSchedule(deliveryId: Int, scheduledAtIso: String) {
        transaction(db) {
            Deliveries.update({ Deliveries.id eq deliveryId }) {
                it[Deliveries.scheduledAt] = scheduledAtIso
            }
        }
    }

    /** Отметка о выполнении: фиксируется фактическое время, заказ становится «Доставлен». */
    fun complete(deliveryId: Int) {
        transaction(db) {
            val row = Deliveries.selectAll().where { Deliveries.id eq deliveryId }.firstOrNull()
                ?: throw IllegalArgumentException("Доставка не найдена")
            Deliveries.update({ Deliveries.id eq deliveryId }) {
                it[Deliveries.completed] = true
                it[Deliveries.actualAt] = nowIso()
            }
            Orders.update({ Orders.id eq row[Deliveries.orderId] }) {
                it[Orders.status] = OrderStatus.DELIVERED.name
            }
        }
    }

    fun deleteByOrder(orderId: Int) {
        transaction(db) {
            Deliveries.deleteWhere { Deliveries.orderId eq orderId }
        }
    }
}

internal fun ResultRow.toDelivery(clientName: String): Delivery = Delivery(
    id = this[Deliveries.id],
    orderId = this[Deliveries.orderId],
    clientName = clientName,
    address = this[Deliveries.address],
    zone = this[Deliveries.zone],
    scheduledAt = this[Deliveries.scheduledAt],
    actualAt = this[Deliveries.actualAt],
    courier = this[Deliveries.courier],
    completed = this[Deliveries.completed]
)
