package data.repository

import data.db.Products
import data.db.StockMovements
import data.models.MovementType
import data.models.StockMovement
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import util.formatQty
import util.nowIso

/** Журнал движения товара и операции со складом. */
class StockRepository(private val db: Database) {

    fun movements(): List<StockMovement> = transaction(db) {
        StockMovements.selectAll().map { it.toMovement() }
    }

    /**
     * Операция со складом: приход / списание / корректировка.
     * Для [MovementType.ADJUST] [quantity] — дельта (+/-), для остальных — абсолютное количество.
     */
    fun addMovement(
        productId: Int,
        type: MovementType,
        quantity: Double,
        responsible: String,
        comment: String
    ) {
        if (responsible.isBlank()) throw IllegalArgumentException("Укажите ответственного за операцию")
        if (type == MovementType.ADJUST) {
            if (quantity == 0.0) throw IllegalArgumentException("Корректировка не может быть нулевой")
        } else if (quantity <= 0.0) {
            throw IllegalArgumentException("Количество должно быть больше нуля")
        }
        transaction(db) {
            val product = Products.selectAll().where { Products.id eq productId }.firstOrNull()
                ?: throw IllegalArgumentException("Товар не найден")
            val current = product[Products.stockQty]
            val newStock = when (type) {
                MovementType.IN, MovementType.ADJUST -> current + quantity
                MovementType.OUT, MovementType.SALE -> current - quantity
            }
            if (newStock < -1e-9) {
                throw IllegalArgumentException(
                    "Недостаточно товара «${product[Products.name]}» на складе (остаток: ${formatQty(current)})"
                )
            }
            Products.update({ Products.id eq productId }) { it[Products.stockQty] = newStock }
            StockMovements.insert {
                it[StockMovements.productId] = productId
                it[StockMovements.productName] = product[Products.name]
                it[StockMovements.date] = nowIso()
                it[StockMovements.type] = type.name
                it[StockMovements.quantity] = quantity
                it[StockMovements.responsible] = responsible
                it[StockMovements.comment] = comment
            }
        }
    }
}

internal fun ResultRow.toMovement(): StockMovement = StockMovement(
    id = this[StockMovements.id],
    productId = this[StockMovements.productId],
    productName = this[StockMovements.productName],
    date = this[StockMovements.date],
    type = MovementType.fromString(this[StockMovements.type]),
    quantity = this[StockMovements.quantity],
    responsible = this[StockMovements.responsible],
    comment = this[StockMovements.comment]
)
