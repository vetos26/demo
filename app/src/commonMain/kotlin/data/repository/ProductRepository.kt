package data.repository

import data.db.Products
import data.models.Product
import data.models.ProductType
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update

/** CRUD каталога продукции. */
class ProductRepository(private val db: Database) {

    fun all(): List<Product> = transaction(db) {
        Products.selectAll().map { it.toProduct() }
    }

    fun byId(id: Int): Product? = transaction(db) {
        Products.selectAll().where { Products.id eq id }.map { it.toProduct() }.firstOrNull()
    }

    fun save(product: Product): Product = transaction(db) {
        if (product.id == 0) {
            val newId = Products.insert {
                it[Products.name] = product.name
                it[Products.type] = product.type.name
                it[Products.fatContent] = product.fatContent
                it[Products.volumeWeight] = product.volumeWeight
                it[Products.unit] = product.unit
                it[Products.price] = product.price
                it[Products.stockQty] = product.stockQty
                it[Products.shelfLifeDays] = product.shelfLifeDays
            } get Products.id
            product.copy(id = newId)
        } else {
            Products.update({ Products.id eq product.id }) {
                it[Products.name] = product.name
                it[Products.type] = product.type.name
                it[Products.fatContent] = product.fatContent
                it[Products.volumeWeight] = product.volumeWeight
                it[Products.unit] = product.unit
                it[Products.price] = product.price
                it[Products.stockQty] = product.stockQty
                it[Products.shelfLifeDays] = product.shelfLifeDays
            }
            product
        }
    }

    fun delete(id: Int) {
        transaction(db) {
            Products.deleteWhere { Products.id eq id }
        }
    }
}

internal fun ResultRow.toProduct(): Product = Product(
    id = this[Products.id],
    name = this[Products.name],
    type = ProductType.fromString(this[Products.type]),
    fatContent = this[Products.fatContent],
    volumeWeight = this[Products.volumeWeight],
    unit = this[Products.unit],
    price = this[Products.price],
    stockQty = this[Products.stockQty],
    shelfLifeDays = this[Products.shelfLifeDays]
)
