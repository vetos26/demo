package domain

/** Валидация полей форм. */
object Validation {

    private val phoneRegex = Regex("""^\+?[0-9][0-9 ()\-]{6,}$""")

    fun required(value: String, fieldName: String): String? =
        if (value.isBlank()) "Поле «$fieldName» обязательно для заполнения" else null

    fun phone(value: String): String? = when {
        value.isBlank() -> "Поле «Телефон» обязательно для заполнения"
        !phoneRegex.matches(value.trim()) -> "Некорректный телефон. Пример: +7 (900) 123-45-67"
        else -> null
    }

    fun positive(value: Double?, fieldName: String): String? = when {
        value == null -> "Поле «$fieldName» должно быть числом"
        value <= 0.0 -> "«$fieldName» должно быть больше нуля"
        else -> null
    }

    fun notNegative(value: Double?, fieldName: String): String? = when {
        value == null -> "Поле «$fieldName» должно быть числом"
        value < 0.0 -> "«$fieldName» не может быть отрицательным"
        else -> null
    }

    fun percent(value: Double?, fieldName: String): String? = when {
        value == null -> "Поле «$fieldName» должно быть числом"
        value < 0.0 || value > 100.0 -> "«$fieldName» должно быть в диапазоне от 0 до 100"
        else -> null
    }

    fun nonNegativeInt(value: Int?, fieldName: String): String? = when {
        value == null -> "Поле «$fieldName» должно быть целым числом"
        value < 0 -> "«$fieldName» не может быть отрицательным"
        else -> null
    }

    fun positiveInt(value: Int?, fieldName: String): String? = when {
        value == null -> "Поле «$fieldName» должно быть целым числом"
        value <= 0 -> "«$fieldName» должно быть больше нуля"
        else -> null
    }
}
