package data.db

import data.models.ProductType
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import java.nio.file.Files
import java.nio.file.Path

/**
 * Инициализация локальной БД SQLite: создание каталога данных,
 * создание таблиц при первом старте и заполнение демо-данными.
 */
object DatabaseFactory {

    val dataDir: Path = Path.of(System.getProperty("user.home"), ".dairy-delivery")

    fun init(): Database {
        Files.createDirectories(dataDir)
        val dbFile = dataDir.resolve("app.db")
        val db = Database.connect(
            url = "jdbc:sqlite:${dbFile.toAbsolutePath()}",
            driver = "org.sqlite.JDBC"
        )
        transaction(db) {
            SchemaUtils.createMissingTablesAndColumns(
                Products, Clients, Employees, Orders, OrderItems, Deliveries, StockMovements
            )
            seedIfEmpty()
        }
        return db
    }

    private data class SeedProduct(
        val name: String,
        val type: ProductType,
        val fat: Double,
        val volume: Double,
        val unit: String,
        val price: Double,
        val stock: Double,
        val shelf: Int
    )

    private fun seedIfEmpty() {
        if (Products.selectAll().count() > 0L) return

        listOf(
            SeedProduct("Молоко пастеризованное 2,5%", ProductType.MILK, 2.5, 0.9, "л", 89.0, 40.0, 5),
            SeedProduct("Молоко деревенское 3,2%", ProductType.MILK, 3.2, 1.0, "л", 109.0, 25.0, 3),
            SeedProduct("Кефир 1%", ProductType.KEFIR, 1.0, 0.9, "л", 79.0, 30.0, 7),
            SeedProduct("Кефир 2,5%", ProductType.KEFIR, 2.5, 0.5, "л", 59.0, 0.0, 7),
            SeedProduct("Творог 5%", ProductType.TVOROG, 5.0, 0.2, "кг", 129.0, 20.0, 5),
            SeedProduct("Творог 9%", ProductType.TVOROG, 9.0, 0.25, "кг", 149.0, 15.0, 5),
            SeedProduct("Сметана 15%", ProductType.SMETANA, 15.0, 0.4, "кг", 119.0, 18.0, 10),
            SeedProduct("Сметана 20%", ProductType.SMETANA, 20.0, 0.3, "кг", 139.0, 12.0, 10),
            SeedProduct("Йогурт питьевой клубника", ProductType.YOGURT, 1.5, 0.29, "л", 69.0, 35.0, 14),
            SeedProduct("Йогурт натуральный", ProductType.YOGURT, 3.5, 0.12, "кг", 55.0, 40.0, 14),
            SeedProduct("Масло сливочное 72,5%", ProductType.BUTTER, 72.5, 0.18, "кг", 189.0, 22.0, 30),
            SeedProduct("Масло сливочное 82,5%", ProductType.BUTTER, 82.5, 0.18, "кг", 219.0, 16.0, 30),
            SeedProduct("Сыр Российский 45%", ProductType.CHEESE, 45.0, 0.3, "кг", 329.0, 10.0, 45),
            SeedProduct("Сыр Гауда 48%", ProductType.CHEESE, 48.0, 0.25, "кг", 389.0, 8.0, 45)
        ).forEach { p ->
            Products.insert {
                it[Products.name] = p.name
                it[Products.type] = p.type.name
                it[Products.fatContent] = p.fat
                it[Products.volumeWeight] = p.volume
                it[Products.unit] = p.unit
                it[Products.price] = p.price
                it[Products.stockQty] = p.stock
                it[Products.shelfLifeDays] = p.shelf
            }
        }

        listOf(
            Triple("Иванов Пётр Сергеевич", "+7 (918) 123-45-67", "ул. Чехова, 12, кв. 5"),
            Triple("Петрова Анна Владимировна", "+7 (928) 765-43-21", "пер. Садовый, 3"),
            Triple("Сидоров Алексей Николаевич", "+7 (903) 555-12-34", "ул. Гагарина, 45, кв. 12"),
            Triple("ООО «Завтрак» (кафе)", "+7 (8634) 33-22-11", "пр. Революции, 108")
        ).forEachIndexed { i, (name, phone, address) ->
            Clients.insert {
                it[Clients.fullName] = name
                it[Clients.phone] = phone
                it[Clients.address] = address
                it[Clients.zone] = listOf("Центр", "Север", "Юг", "Пригород")[i]
                it[Clients.notes] = if (i == 3) "Оптовый покупатель, доставка до 10:00" else ""
            }
        }

        listOf(
            Triple("Кузнецов Игорь Валентинович", "Курьер", "+7 (918) 111-22-33"),
            Triple("Морозова Елена Павловна", "Сборщик заказов", "+7 (928) 222-33-44"),
            Triple("Волков Дмитрий Андреевич", "Курьер", "+7 (903) 333-44-55")
        ).forEach { (name, role, phone) ->
            Employees.insert {
                it[Employees.fullName] = name
                it[Employees.role] = role
                it[Employees.phone] = phone
            }
        }
    }
}
