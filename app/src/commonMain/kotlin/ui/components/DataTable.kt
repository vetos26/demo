package ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Колонка таблицы: заголовок, вес, ключ сортировки и ячейка. */
data class TableColumn<T>(
    val title: String,
    val weight: Float = 1f,
    val sortKey: ((T) -> Comparable<*>?)? = null,
    val cell: @Composable (T) -> Unit
)

/**
 * Таблица данных с сортировкой по клику на заголовок.
 * Сортировка выполняется на лету, без перезагрузки списка.
 */
@Composable
fun <T> DataTable(
    columns: List<TableColumn<T>>,
    rows: List<T>,
    rowKey: (T) -> Any,
    modifier: Modifier = Modifier,
    onRowClick: ((T) -> Unit)? = null,
    emptyMessage: String = "Нет данных"
) {
    var sortColumn by remember { mutableStateOf(-1) }
    var sortDesc by remember { mutableStateOf(false) }

    val sortedRows = if (sortColumn < 0 || columns[sortColumn].sortKey == null) {
        rows
    } else {
        val key = columns[sortColumn].sortKey!!
        rows.sortedWith(
            Comparator { a, b ->
                val ka = key(a)
                val kb = key(b)
                val result = when {
                    ka == null && kb == null -> 0
                    ka == null -> 1
                    kb == null -> -1
                    else -> {
                        @Suppress("UNCHECKED_CAST")
                        (ka as Comparable<Any>).compareTo(kb as Any)
                    }
                }
                if (sortDesc) -result else result
            }
        )
    }

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(vertical = 10.dp, horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            columns.forEachIndexed { index, col ->
                val clickableModifier = if (col.sortKey != null) {
                    Modifier.clickable {
                        if (sortColumn == index) sortDesc = !sortDesc else {
                            sortColumn = index
                            sortDesc = false
                        }
                    }
                } else {
                    Modifier
                }
                Row(
                    Modifier.weight(col.weight).then(clickableModifier).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        col.title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (sortColumn == index) {
                        Icon(
                            if (sortDesc) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        HorizontalDivider()
        if (sortedRows.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(emptyMessage, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(sortedRows, key = { _, item -> rowKey(item) }) { index, item ->
                    val rowModifier = if (onRowClick != null) {
                        Modifier.clickable { onRowClick(item) }
                    } else {
                        Modifier
                    }
                    Row(
                        Modifier.fillMaxWidth()
                            .then(rowModifier)
                            .background(
                                if (index % 2 == 0) MaterialTheme.colorScheme.surface
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            )
                            .padding(vertical = 8.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        columns.forEach { col ->
                            Box(Modifier.weight(col.weight), contentAlignment = Alignment.CenterStart) {
                                col.cell(item)
                            }
                        }
                    }
                }
            }
        }
    }
}
