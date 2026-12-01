package ru.greenmarket.app

/** Pure cart calculations; quantities represent whole demo units, packs or kilograms. */
internal object CartLogic {
    fun nextQuantity(current: Int, delta: Int): Int = (current + delta).coerceAtLeast(0)

    fun total(quantities: Map<Int, Int>, prices: Map<Int, Int>): Int =
        quantities.entries.sumOf { (id, quantity) -> (prices[id] ?: 0) * quantity.coerceAtLeast(0) }

    fun addressIsValid(address: String): Boolean = address.isNotBlank()
}
