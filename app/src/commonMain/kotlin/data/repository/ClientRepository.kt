package data.repository

import data.db.Clients
import data.models.Client
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update

/** CRUD клиентов. */
class ClientRepository(private val db: Database) {

    fun all(): List<Client> = transaction(db) {
        Clients.selectAll().map { it.toClient() }
    }

    fun byId(id: Int): Client? = transaction(db) {
        Clients.selectAll().where { Clients.id eq id }.map { it.toClient() }.firstOrNull()
    }

    fun save(client: Client): Client = transaction(db) {
        if (client.id == 0) {
            val newId = Clients.insert {
                it[Clients.fullName] = client.fullName
                it[Clients.phone] = client.phone
                it[Clients.address] = client.address
                it[Clients.zone] = client.zone
                it[Clients.notes] = client.notes
            } get Clients.id
            client.copy(id = newId)
        } else {
            Clients.update({ Clients.id eq client.id }) {
                it[Clients.fullName] = client.fullName
                it[Clients.phone] = client.phone
                it[Clients.address] = client.address
                it[Clients.zone] = client.zone
                it[Clients.notes] = client.notes
            }
            client
        }
    }

    fun delete(id: Int) {
        transaction(db) {
            Clients.deleteWhere { Clients.id eq id }
        }
    }
}

internal fun ResultRow.toClient(): Client = Client(
    id = this[Clients.id],
    fullName = this[Clients.fullName],
    phone = this[Clients.phone],
    address = this[Clients.address],
    zone = this[Clients.zone],
    notes = this[Clients.notes]
)
