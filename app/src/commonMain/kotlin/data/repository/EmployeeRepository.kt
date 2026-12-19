package data.repository

import data.db.Employees
import data.models.Employee
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update

/** Справочник работников (сборщики, курьеры). */
class EmployeeRepository(private val db: Database) {

    fun all(): List<Employee> = transaction(db) {
        Employees.selectAll().map { it.toEmployee() }
    }

    fun save(employee: Employee): Employee = transaction(db) {
        if (employee.id == 0) {
            val newId = Employees.insert {
                it[Employees.fullName] = employee.fullName
                it[Employees.role] = employee.role
                it[Employees.phone] = employee.phone
            } get Employees.id
            employee.copy(id = newId)
        } else {
            Employees.update({ Employees.id eq employee.id }) {
                it[Employees.fullName] = employee.fullName
                it[Employees.role] = employee.role
                it[Employees.phone] = employee.phone
            }
            employee
        }
    }

    fun delete(id: Int) {
        transaction(db) {
            Employees.deleteWhere { Employees.id eq id }
        }
    }
}

internal fun ResultRow.toEmployee(): Employee = Employee(
    id = this[Employees.id],
    fullName = this[Employees.fullName],
    role = this[Employees.role],
    phone = this[Employees.phone]
)
