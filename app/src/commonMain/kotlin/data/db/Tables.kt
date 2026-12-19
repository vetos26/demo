package data.db

import org.jetbrains.exposed.sql.Table

/**
 * Таблицы локальной БД SQLite (DSL Exposed).
 * Все внешние ключи хранятся как обычные целые колонки — этого достаточно
 * для локального приложения и упрощает работу со слоем репозиториев.
 */

object Products : Table("products") {
    val id = integer("id").autoIncrement()
    val name = varchar("name", 200)
    val type = varchar("type", 40)
    val fatContent = double("fat_content")
    val volumeWeight = double("volume_weight")
    val unit = varchar("unit", 10)
    val price = double("price")
    val stockQty = double("stock_qty")
    val shelfLifeDays = integer("shelf_life_days")
    override val primaryKey = PrimaryKey(id)
}

object Clients : Table("clients") {
    val id = integer("id").autoIncrement()
    val fullName = varchar("full_name", 200)
    val phone = varchar("phone", 40)
    val address = varchar("address", 300)
    val zone = varchar("zone", 60)
    val notes = varchar("notes", 500)
    override val primaryKey = PrimaryKey(id)
}

object Employees : Table("employees") {
    val id = integer("id").autoIncrement()
    val fullName = varchar("full_name", 200)
    val role = varchar("role", 60)
    val phone = varchar("phone", 40)
    override val primaryKey = PrimaryKey(id)
}

object Orders : Table("orders") {
    val id = integer("id").autoIncrement()
    val clientId = integer("client_id")
    val createdAt = varchar("created_at", 32)
    val status = varchar("status", 32)
    val deliveryPrice = double("delivery_price")
    val total = double("total")
    val notes = varchar("notes", 500)
    override val primaryKey = PrimaryKey(id)
}

object OrderItems : Table("order_items") {
    val id = integer("id").autoIncrement()
    val orderId = integer("order_id")
    val productId = integer("product_id")
    val productName = varchar("product_name", 200)
    val quantity = double("quantity")
    val unitPrice = double("unit_price")
    override val primaryKey = PrimaryKey(id)
}

object Deliveries : Table("deliveries") {
    val id = integer("id").autoIncrement()
    val orderId = integer("order_id")
    val scheduledAt = varchar("scheduled_at", 32)
    val actualAt = varchar("actual_at", 32).nullable()
    val courier = varchar("courier", 200)
    val zone = varchar("zone", 60)
    val address = varchar("address", 300)
    val completed = bool("completed")
    override val primaryKey = PrimaryKey(id)
}

object StockMovements : Table("stock_movements") {
    val id = integer("id").autoIncrement()
    val productId = integer("product_id")
    val productName = varchar("product_name", 200)
    val date = varchar("date", 32)
    val type = varchar("type", 20)
    val quantity = double("quantity")
    val responsible = varchar("responsible", 200)
    val comment = varchar("comment", 300)
    override val primaryKey = PrimaryKey(id)
}
