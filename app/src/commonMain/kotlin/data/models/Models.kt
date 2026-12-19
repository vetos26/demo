package data.models

import kotlinx.serialization.Serializable

/** Тип молочной продукции. */
enum class ProductType(val display: String) {
    MILK("Молоко"),
    KEFIR("Кефир"),
    TVOROG("Творог"),
    SMETANA("Сметана"),
    YOGURT("Йогурт"),
    BUTTER("Масло"),
    CHEESE("Сыр");

    companion object {
        fun fromString(value: String): ProductType =
            entries.firstOrNull { it.name == value || it.display == value } ?: MILK
    }
}

/** Статус заказа: Новый → Подтверждён → Передан в доставку → Доставлен / Отменён. */
enum class OrderStatus(val display: String) {
    NEW("Новый"),
    CONFIRMED("Подтверждён"),
    SHIPPED("Передан в доставку"),
    DELIVERED("Доставлен"),
    CANCELLED("Отменён");

    val isFinal: Boolean
        get() = this == DELIVERED || this == CANCELLED

    val canEdit: Boolean
        get() = this == NEW || this == CONFIRMED || this == SHIPPED

    companion object {
        fun fromString(value: String): OrderStatus =
            entries.firstOrNull { it.name == value || it.display == value } ?: NEW
    }
}

/** Тип операции в журнале движения товара. */
enum class MovementType(val display: String) {
    IN("Приход"),
    OUT("Списание"),
    ADJUST("Корректировка"),
    SALE("Продажа");

    companion object {
        fun fromString(value: String): MovementType =
            entries.firstOrNull { it.name == value || it.display == value } ?: IN
    }
}

/** Товар каталога. */
data class Product(
    val id: Int = 0,
    val name: String,
    val type: ProductType,
    val fatContent: Double,
    val volumeWeight: Double,
    val unit: String,
    val price: Double,
    val stockQty: Double,
    val shelfLifeDays: Int
) {
    val displayName: String get() = "$name, $fatContent% ($volumeWeight $unit)"
}

/** Карточка клиента. */
data class Client(
    val id: Int = 0,
    val fullName: String,
    val phone: String,
    val address: String,
    val zone: String,
    val notes: String
)

/** Позиция заказа. */
data class OrderItem(
    val id: Int = 0,
    val orderId: Int = 0,
    val productId: Int,
    val productName: String,
    val quantity: Double,
    val unitPrice: Double
) {
    val sum: Double get() = quantity * unitPrice
}

/** Заказ вместе с позициями. */
data class Order(
    val id: Int = 0,
    val clientId: Int,
    val clientName: String,
    val clientAddress: String,
    val clientZone: String,
    val createdAt: String,
    val status: OrderStatus,
    val deliveryPrice: Double,
    val total: Double,
    val notes: String,
    val items: List<OrderItem> = emptyList()
)

/** Доставка заказа. */
data class Delivery(
    val id: Int = 0,
    val orderId: Int,
    val clientName: String,
    val address: String,
    val zone: String,
    val scheduledAt: String,
    val actualAt: String?,
    val courier: String,
    val completed: Boolean
)

/** Запись журнала движения товара. */
data class StockMovement(
    val id: Int = 0,
    val productId: Int,
    val productName: String,
    val date: String,
    val type: MovementType,
    val quantity: Double,
    val responsible: String,
    val comment: String
)

/** Работник (сборщик / курьер). */
data class Employee(
    val id: Int = 0,
    val fullName: String,
    val role: String,
    val phone: String
)

/** Позиция нового/редактируемого заказа (используется в UI). */
data class OrderDraftItem(
    val productId: Int,
    val productName: String,
    val quantity: Double,
    val unitPrice: Double,
    val availableStock: Double
)

/** Итог по товару в отчёте продаж. */
data class TopProduct(
    val name: String,
    val quantity: Double,
    val revenue: Double
)

/** Отчёт по продажам за период. */
data class SalesReport(
    val revenue: Double,
    val ordersCount: Int,
    val avgCheck: Double,
    val topProducts: List<TopProduct>
)

/** Строка отчёта по остаткам склада. */
data class StockRow(
    val productId: Int,
    val productName: String,
    val unit: String,
    val quantity: Double,
    val price: Double,
    val value: Double
)

/** Настройки приложения (хранятся в JSON). */
@Serializable
data class AppSettings(
    val companyName: String = "Молочный дом",
    val requisites: String = "ИНН 0000000000, р/с 00000000000000000000",
    val phone: String = "+7 (8634) 00-00-00",
    val deliveryFixedPrice: Double = 150.0,
    val zonePrices: Map<String, Double> = mapOf(
        "Центр" to 0.0,
        "Север" to 100.0,
        "Юг" to 100.0,
        "Пригород" to 250.0
    ),
    val taxPercent: Double = 0.0,
    val darkTheme: Boolean = false,
    val responsiblePerson: String = "Администратор"
)
