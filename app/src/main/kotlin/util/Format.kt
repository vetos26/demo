package util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val displayDateTime = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
private val displayDate = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val inputDateTime = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
private val inputDate = DateTimeFormatter.ofPattern("dd.MM.yyyy")

/** Текущий момент в ISO-формате (единый формат хранения дат в БД). */
fun nowIso(): String = LocalDateTime.now().withNano(0).toString()

/** ISO → «дд.мм.гггг чч:мм». */
fun formatDateTime(iso: String): String = try {
    LocalDateTime.parse(iso).format(displayDateTime)
} catch (e: Exception) {
    iso
}

/** ISO → «дд.мм.гггг». */
fun formatDate(iso: String): String = try {
    LocalDateTime.parse(iso).format(displayDate)
} catch (e: Exception) {
    iso
}

/** «дд.мм.гггг чч:мм» → ISO (null при некорректном вводе). */
fun parseDateTimeInput(text: String): LocalDateTime? = try {
    LocalDateTime.parse(text.trim(), inputDateTime)
} catch (e: Exception) {
    null
}

/** «дд.мм.гггг» → LocalDate (null при некорректном вводе). */
fun parseDateInput(text: String): LocalDate? = try {
    LocalDate.parse(text.trim(), inputDate)
} catch (e: Exception) {
    null
}

/** LocalDate → «дд.мм.гггг». */
fun formatDateInput(date: LocalDate): String = date.format(inputDate)

/** Число с двумя знаками и символом рубля. */
fun formatMoney(value: Double): String = String.format(Locale.getDefault(), "%,.2f ₽", value)

/** Количество: без хвостовых нулей для целых значений. */
fun formatQty(value: Double): String =
    if (value == Math.floor(value) && !value.isInfinite()) value.toLong().toString()
    else String.format(Locale.getDefault(), "%.2f", value)

/** Число в машиночитаемом виде (точка как разделитель) — для CSV/XLSX. */
fun csvNumber(value: Double): String =
    if (value == Math.floor(value) && !value.isInfinite()) value.toLong().toString()
    else String.format(Locale.US, "%.2f", value)
