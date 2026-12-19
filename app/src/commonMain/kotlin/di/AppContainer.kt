package di

import data.db.DatabaseFactory
import data.models.AppSettings
import data.repository.ClientRepository
import data.repository.DeliveryRepository
import data.repository.EmployeeRepository
import data.repository.OrderRepository
import data.repository.ProductRepository
import data.repository.ReportsRepository
import data.repository.SettingsRepository
import data.repository.StockRepository

/**
 * Ручная DI-конейнер: создаёт БД и все репозитории,
 * хранит текущие настройки приложения.
 */
class AppContainer {

    val db = DatabaseFactory.init()

    val settingsRepository = SettingsRepository(DatabaseFactory.dataDir)

    var settings: AppSettings = settingsRepository.load()
        private set

    val productRepository = ProductRepository(db)
    val clientRepository = ClientRepository(db)
    val orderRepository = OrderRepository(db)
    val deliveryRepository = DeliveryRepository(db)
    val stockRepository = StockRepository(db)
    val employeeRepository = EmployeeRepository(db)
    val reportsRepository = ReportsRepository(db)

    fun updateSettings(newSettings: AppSettings) {
        settings = newSettings
        settingsRepository.save(newSettings)
    }
}
