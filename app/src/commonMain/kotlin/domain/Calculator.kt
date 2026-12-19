package domain

import data.models.OrderDraftItem

/** Округление до 2 знаков (денежный формат). */
fun round2(value: Double): Double = Math.round(value * 100.0) / 100.0

/** Сумма позиций заказа. */
fun itemsSum(items: List<OrderDraftItem>): Double =
    round2(items.sumOf { it.quantity * it.unitPrice })

/**
 * Итоговая сумма заказа: сумма позиций с учётом наценки/налога плюс доставка.
 */
fun orderTotal(items: List<OrderDraftItem>, deliveryPrice: Double, taxPercent: Double): Double {
    val sum = itemsSum(items)
    return round2(sum * (1.0 + taxPercent / 100.0) + deliveryPrice)
}
