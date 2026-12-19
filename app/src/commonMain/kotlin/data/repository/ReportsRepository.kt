package data.repository

import data.db.Orders
import data.db.Products
import data.models.OrderStatus
import data.models.SalesReport
import data.models.StockRow
import data.models.TopProduct
import domain.round2
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import java.time.LocalDate

/** Отчётность: продажи за период и остатки склада. */
class ReportsRepository(private val db: Database) {

    private val ordersRepository = OrderRepository(db)

    /** Отчёт по продажам за период (по дате создания заказа). */
    fun salesReport(from: LocalDate, to: LocalDate): SalesReport = transaction(db) {
        val orders = ordersRepository.all().filter { order ->
            val day = LocalDate.parse(order.createdAt.substring(0, 10))
            order.status != OrderStatus.CANCELLED && !day.isBefore(from) && !day.isAfter(to)
        }
        val revenue = orders.sumOf { it.total }
        val count = orders.size
        val avg = if (count == 0) 0.0 else revenue / count
        val top = orders.flatMap { it.items }
            .groupBy { it.productName }
            .map { (name, items) ->
                TopProduct(name, items.sumOf { it.quantity }, round2(items.sumOf { it.sum }))
            }
            .sortedByDescending { it.revenue }
            .take(5)
        SalesReport(revenue = round2(revenue), ordersCount = count, avgCheck = round2(avg), topProducts = top)
    }

    /** Отчёт по остаткам склада. */
    fun stockReport(): List<StockRow> = transaction(db) {
        Products.selectAll().map { row ->
            val qty = row[Products.stockQty]
            val price = row[Products.price]
            StockRow(
                productId = row[Products.id],
                productName = row[Products.name],
                unit = row[Products.unit],
                quantity = qty,
                price = price,
                value = round2(qty * price)
            )
        }.sortedByDescending { it.value }
    }
}
