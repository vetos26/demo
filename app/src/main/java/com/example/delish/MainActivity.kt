package com.example.delish

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.delish.ui.theme.DelishTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DelishTheme { DelishApp() } }
    }
}

private val Ink = Color(0xFF25211E)
private val Muted = Color(0xFF8C8580)
private val Cream = Color(0xFFFFF9F3)
private val Orange = Color(0xFFFF7043)
private val Green = Color(0xFF46745C)
private val categories = listOf("Все", "Бургеры", "Пицца", "Суши", "Десерты", "Боулы")

private data class Dish(
    val id: String,
    val name: String,
    val description: String,
    val price: Double,
    val rating: String,
    val eta: String,
    val emoji: String,
    val tint: Color,
    val category: String
)

private data class OrderRecord(val number: Int, val items: Int, val total: Double)

private val dishes = listOf(
    Dish("salmon-bowl", "Боул с лососем", "Авокадо · рис · кунжут", 12.90, "4.9", "20 мин", "🥗", Color(0xFFFFE9C9), "Боулы"),
    Dish("brooklyn-burger", "Бургер Бруклин", "Говядина · чеддер · соус", 10.50, "4.8", "25 мин", "🍔", Color(0xFFFFE1D4), "Бургеры"),
    Dish("philadelphia", "Ролл Филадельфия", "Лосось · сливочный сыр", 13.20, "4.9", "30 мин", "🍣", Color(0xFFE5F0DF), "Суши"),
    Dish("margherita", "Пицца Маргарита", "Томаты · моцарелла · базилик", 11.90, "4.7", "25 мин", "🍕", Color(0xFFFFE5D3), "Пицца"),
    Dish("cheesecake", "Чизкейк Нью-Йорк", "Ваниль · сливочный сыр", 6.50, "4.9", "20 мин", "🍰", Color(0xFFF3E5F5), "Десерты"),
    Dish("veggie-bowl", "Зелёный боул", "Киноа · авокадо · зелень", 9.80, "4.8", "18 мин", "🥑", Color(0xFFE5F0DF), "Боулы")
)

@Composable
private fun DelishApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var cart by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var favorites by remember { mutableStateOf<Set<String>>(emptySet()) }
    val orders = remember { mutableStateListOf<OrderRecord>() }
    val cartCount = cart.values.sum()

    fun addToCart(dishId: String) {
        cart = cart + (dishId to ((cart[dishId] ?: 0) + 1))
    }

    fun removeFromCart(dishId: String) {
        val quantity = cart[dishId] ?: return
        cart = if (quantity <= 1) cart - dishId else cart + (dishId to quantity - 1)
    }

    fun toggleFavorite(dishId: String) {
        favorites = if (dishId in favorites) favorites - dishId else favorites + dishId
    }

    Scaffold(
        containerColor = Cream,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                contentColor = Ink,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                val tabs = listOf(
                    Triple("Главная", Icons.Default.Home, 0),
                    Triple("Поиск", Icons.Default.Search, 1),
                    Triple("Заказы", Icons.Default.ShoppingBag, 2),
                    Triple("Профиль", Icons.Default.Person, 3)
                )
                tabs.forEach { (label, icon, index) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {
                            if (index == 2 && cartCount > 0) {
                                BadgedBox(badge = { Badge { Text(cartCount.toString()) } }) {
                                    Icon(icon, contentDescription = label)
                                }
                            } else Icon(icon, contentDescription = label)
                        },
                        label = { Text(label, fontSize = 10.sp) },
                        alwaysShowLabel = true
                    )
                }
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> HomeScreen(
                modifier = Modifier.padding(innerPadding),
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                cartCount = cartCount,
                favorites = favorites,
                onOpenCart = { selectedTab = 2 },
                onSearch = { selectedTab = 1 },
                onAdd = ::addToCart,
                onToggleFavorite = ::toggleFavorite
            )
            1 -> SearchScreen(
                modifier = Modifier.padding(innerPadding),
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                favorites = favorites,
                onAdd = ::addToCart,
                onToggleFavorite = ::toggleFavorite
            )
            2 -> OrdersScreen(
                modifier = Modifier.padding(innerPadding),
                cart = cart,
                orders = orders,
                onAdd = ::addToCart,
                onRemove = ::removeFromCart,
                onCheckout = {
                    if (cartCount > 0) {
                        val subtotal = dishes.sumOf { dish -> dish.price * (cart[dish.id] ?: 0) }
                        val total = subtotal + if (subtotal >= 20.0) 0.0 else 2.50
                        orders.add(OrderRecord(orders.size + 1, cartCount, total))
                        cart = emptyMap()
                    }
                }
            )
            else -> ProfileScreen(
                modifier = Modifier.padding(innerPadding),
                favorites = dishes.filter { it.id in favorites },
                onAdd = ::addToCart,
                onToggleFavorite = ::toggleFavorite
            )
        }
    }
}

private fun formatPrice(price: Double): String = "€ ${"%.2f".format(price).replace('.', ',')}"

private fun matchingDishes(query: String, category: String = "Все"): List<Dish> = dishes.filter { dish ->
    (category == "Все" || dish.category == category) &&
        (query.isBlank() || dish.name.contains(query, ignoreCase = true) ||
            dish.description.contains(query, ignoreCase = true) || dish.category.contains(query, ignoreCase = true))
}

@Composable
private fun HomeScreen(
    modifier: Modifier,
    query: String,
    onQueryChange: (String) -> Unit,
    cartCount: Int,
    favorites: Set<String>,
    onOpenCart: () -> Unit,
    onSearch: () -> Unit,
    onAdd: (String) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("Все") }
    val visibleDishes = matchingDishes(query, selectedCategory)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(23.dp)
    ) {
        item { Header(cartCount = cartCount, onOpenCart = onOpenCart) }
        item { SearchField(value = query, onValueChange = onQueryChange, onFocus = onSearch) }
        item { PromoBanner(onClick = onSearch) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionHeading(title = "Что будем есть?", action = "Все меню", onClick = onSearch)
                CategoryRow(selected = selectedCategory, onSelect = { selectedCategory = it })
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionHeading(title = if (query.isBlank()) "Популярное" else "Результаты поиска", action = "Смотреть всё", onClick = onSearch)
                if (visibleDishes.isEmpty()) {
                    EmptyMessage("Ничего не нашлось", "Попробуйте другое блюдо или категорию")
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                        items(visibleDishes, key = { it.id }) { dish ->
                            DishCard(dish, dish.id in favorites, onAdd = { onAdd(dish.id) }, onFavorite = { onToggleFavorite(dish.id) })
                        }
                    }
                }
            }
        }
        item { DeliveryNote() }
    }
}

@Composable
private fun Header(cartCount: Int, onOpenCart: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("ДОБРОЕ УТРО ☀️", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
            Text("Привет, Алекс!", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = Orange, modifier = Modifier.size(15.dp))
                Text("Дом · Берлинская, 12", color = Muted, fontSize = 12.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onOpenCart) {
                if (cartCount > 0) {
                    BadgedBox(badge = { Badge { Text(cartCount.toString()) } }) {
                        Icon(Icons.Default.ShoppingBag, contentDescription = "Открыть корзину", tint = Ink)
                    }
                } else Icon(Icons.Default.ShoppingBag, contentDescription = "Открыть корзину", tint = Ink)
            }
            Box(Modifier.size(46.dp).clip(CircleShape).background(Color(0xFFFFE0D2)), contentAlignment = Alignment.Center) {
                Text("👨🏻‍🍳", fontSize = 24.sp)
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit, onFocus: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .shadow(5.dp, RoundedCornerShape(17.dp), ambientColor = Color(0x12000000), spotColor = Color(0x12000000))
            .clip(RoundedCornerShape(17.dp))
            .background(Color.White)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text("Блюдо, ресторан или кухня", color = Color(0xFFAAA39D), fontSize = 13.sp)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFFFFF0E9)).clickable(onClick = onFocus),
            contentAlignment = Alignment.Center
        ) { Text("☷", color = Orange, fontSize = 20.sp) }
    }
}

@Composable
private fun PromoBanner(onClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().height(188.dp).clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFFF7950), Color(0xFFEF5738))))
    ) {
        Box(Modifier.size(174.dp).align(Alignment.CenterEnd).padding(end = 5.dp).clip(CircleShape).background(Color(0x22FFFFFF)))
        Box(Modifier.size(132.dp).align(Alignment.CenterEnd).padding(end = 25.dp).clip(CircleShape).background(Color(0x1AFFFFFF)))
        Column(
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 19.dp, top = 16.dp, bottom = 16.dp).fillMaxWidth(0.62f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text("ТОЛЬКО СЕГОДНЯ", color = Color(0xFFFFE1D5), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
            Text("Вкуснее вместе", color = Color.White, fontSize = 22.sp, lineHeight = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("Скидка 25% на первый заказ", color = Color.White.copy(alpha = .88f), fontSize = 11.sp)
            Row(
                modifier = Modifier.padding(top = 5.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                    .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Выбрать блюдо", color = Orange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(5.dp))
                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Orange, modifier = Modifier.size(13.dp))
            }
        }
        Text("🍜", modifier = Modifier.align(Alignment.CenterEnd).padding(end = 7.dp), fontSize = 76.sp)
        Text("✦", modifier = Modifier.align(Alignment.TopEnd).padding(top = 23.dp, end = 27.dp), color = Color.White, fontSize = 20.sp)
        Text("✧", modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 29.dp, end = 125.dp), color = Color.White.copy(alpha = .8f), fontSize = 20.sp)
    }
}

@Composable
private fun SectionHeading(title: String, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(action, modifier = Modifier.clickable(onClick = onClick).padding(4.dp), color = Orange, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CategoryRow(selected: String, onSelect: (String) -> Unit) {
    val emojis = listOf("✨", "🍔", "🍕", "🍣", "🍰", "🥗")
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        categories.forEachIndexed { index, category ->
            val active = category == selected
            Column(
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { onSelect(category) }
                    .background(if (active) Color(0xFFFFE8DE) else Color.White).padding(horizontal = 15.dp, vertical = 11.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(emojis[index], fontSize = 24.sp)
                Text(category, color = if (active) Orange else Ink, fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun DishCard(dish: Dish, favorite: Boolean, onAdd: () -> Unit, onFavorite: () -> Unit) {
    Column(Modifier.width(184.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).padding(10.dp)) {
        Box(Modifier.fillMaxWidth().height(118.dp).clip(RoundedCornerShape(15.dp)).background(dish.tint), contentAlignment = Alignment.Center) {
            Text(dish.emoji, fontSize = 62.sp)
            Box(
                Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = .92f)).padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFB547), modifier = Modifier.size(12.dp))
                    Text(dish.rating, color = Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            IconButton(onClick = onFavorite, modifier = Modifier.align(Alignment.TopEnd).size(34.dp)) {
                Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "В избранное", tint = if (favorite) Orange else Muted, modifier = Modifier.size(17.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(dish.name, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(dish.description, color = Muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(formatPrice(dish.price), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Text("◷  ${dish.eta}", color = Green, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            }
            IconButton(onClick = onAdd, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Orange)) {
                Icon(Icons.Default.Add, contentDescription = "Добавить в корзину", tint = Color.White, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun SearchScreen(
    modifier: Modifier,
    query: String,
    onQueryChange: (String) -> Unit,
    favorites: Set<String>,
    onAdd: (String) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val results = matchingDishes(query)
    Column(modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text("Найти любимое", modifier = Modifier.padding(top = 24.dp, bottom = 16.dp), color = Ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        SearchField(query, onQueryChange)
        Text("${results.size} блюд в меню", modifier = Modifier.padding(top = 22.dp, bottom = 10.dp), color = Muted, fontSize = 12.sp)
        if (results.isEmpty()) {
            EmptyMessage("Ничего не нашлось", "Измените поисковый запрос")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                items(results, key = { it.id }) { dish ->
                    DishListItem(dish, favorite = dish.id in favorites, onAdd = { onAdd(dish.id) }, onFavorite = { onToggleFavorite(dish.id) })
                }
            }
        }
    }
}

@Composable
private fun DishListItem(dish: Dish, favorite: Boolean, onAdd: () -> Unit, onFavorite: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)).background(dish.tint), contentAlignment = Alignment.Center) {
            Text(dish.emoji, fontSize = 39.sp)
        }
        Column(Modifier.weight(1f).padding(horizontal = 11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(dish.name, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(dish.description, color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${formatPrice(dish.price)}  ·  ${dish.eta}", color = Green, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(onClick = onFavorite, modifier = Modifier.size(34.dp)) {
                Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "В избранное", tint = if (favorite) Orange else Muted, modifier = Modifier.size(17.dp))
            }
            IconButton(onClick = onAdd, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Orange)) {
                Icon(Icons.Default.Add, contentDescription = "Добавить", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun OrdersScreen(
    modifier: Modifier,
    cart: Map<String, Int>,
    orders: List<OrderRecord>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    onCheckout: () -> Unit
) {
    val itemCount = cart.values.sum()
    val total = dishes.sumOf { it.price * (cart[it.id] ?: 0) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Корзина", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text("${itemCount} ${pluralItems(itemCount)}", modifier = Modifier.padding(top = 4.dp), color = Muted, fontSize = 12.sp)
        }
        if (cart.isEmpty()) {
            item { EmptyMessage("Пока здесь пусто", "Добавьте что-нибудь вкусное из меню 🍜") }
        } else {
            items(dishes.filter { (cart[it.id] ?: 0) > 0 }, key = { "cart-${it.id}" }) { dish ->
                CartRow(dish, cart[dish.id] ?: 0, onAdd = { onAdd(dish.id) }, onRemove = { onRemove(dish.id) })
            }
            item {
                Surface(color = Color.White, shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PriceLine("Блюда", formatPrice(total))
                        PriceLine("Доставка", if (total >= 20.0) "Бесплатно" else "€ 2,50")
                        PriceLine("Итого", formatPrice(total + if (total >= 20.0) 0.0 else 2.50), strong = true)
                        Button(
                            onClick = onCheckout,
                            modifier = Modifier.fillMaxWidth().padding(top = 5.dp).height(50.dp),
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Orange)
                        ) { Text("Оформить заказ · ${formatPrice(total + if (total >= 20.0) 0.0 else 2.50)}", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
        if (orders.isNotEmpty()) {
            item { Text("История заказов", modifier = Modifier.padding(top = 10.dp), color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            items(orders.reversed(), key = { it.number }) { order ->
                Surface(color = Color.White, shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Заказ №${order.number}", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${order.items} ${pluralItems(order.items)} · передан ресторану", color = Muted, fontSize = 10.sp)
                        }
                        Text(formatPrice(order.total), color = Green, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CartRow(dish: Dish, quantity: Int, onAdd: () -> Unit, onRemove: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Color.White).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(62.dp).clip(RoundedCornerShape(13.dp)).background(dish.tint), contentAlignment = Alignment.Center) { Text(dish.emoji, fontSize = 34.sp) }
        Column(Modifier.weight(1f).padding(horizontal = 11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(dish.name, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(formatPrice(dish.price * quantity), color = Orange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onRemove, modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(0xFFFFF0E9))) {
                Icon(Icons.Default.Remove, contentDescription = "Уменьшить количество", tint = Orange, modifier = Modifier.size(16.dp))
            }
            Text("$quantity", modifier = Modifier.width(28.dp), color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            IconButton(onClick = onAdd, modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(0xFFFFF0E9))) {
                Icon(Icons.Default.Add, contentDescription = "Увеличить количество", tint = Orange, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun PriceLine(label: String, value: String, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = if (strong) Ink else Muted, fontSize = if (strong) 14.sp else 12.sp, fontWeight = if (strong) FontWeight.Bold else FontWeight.Normal)
        Text(value, color = if (strong) Ink else Muted, fontSize = if (strong) 14.sp else 12.sp, fontWeight = if (strong) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun ProfileScreen(modifier: Modifier, favorites: List<Dish>, onAdd: (String) -> Unit, onToggleFavorite: (String) -> Unit) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Профиль", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(16.dp))
            Surface(color = Color.White, shape = RoundedCornerShape(20.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(54.dp).clip(CircleShape).background(Color(0xFFFFE0D2)), contentAlignment = Alignment.Center) { Text("👨🏻‍🍳", fontSize = 28.sp) }
                    Column(Modifier.padding(start = 13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Александр", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("alex@example.com", color = Muted, fontSize = 11.sp)
                    }
                }
            }
        }
        item {
            Surface(color = Color.White, shape = RoundedCornerShape(18.dp)) {
                Column {
                    ProfileOption("📍", "Мои адреса", "Дом · Берлинская, 12")
                    ProfileOption("💳", "Способы оплаты", "Добавьте карту для быстрого заказа")
                    ProfileOption("🎁", "Бонусы и промокоды", "У вас есть скидка 25%")
                }
            }
        }
        item {
            Text("Избранное", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            if (favorites.isEmpty()) EmptyMessage("Сохраните любимое", "Нажмите на сердечко у блюда, чтобы оно появилось здесь")
        }
        items(favorites, key = { "favorite-${it.id}" }) { dish ->
            DishListItem(dish, favorite = true, onAdd = { onAdd(dish.id) }, onFavorite = { onToggleFavorite(dish.id) })
        }
    }
}

@Composable
private fun ProfileOption(emoji: String, title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, fontSize = 21.sp)
        Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 10.sp)
        }
        Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Muted, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun DeliveryNote() {
    Surface(Modifier.fillMaxWidth(), color = Color(0xFFEAF2E8), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.padding(horizontal = 15.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Text("🚲", fontSize = 25.sp)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Доставим с заботой", color = Green, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Бесплатная доставка от € 20", color = Color(0xFF718477), fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun EmptyMessage(title: String, subtitle: String) {
    Surface(Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("🍽️", fontSize = 32.sp)
            Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
    }
}

private fun pluralItems(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    return when {
        mod100 in 11..14 -> "позиций"
        mod10 == 1 -> "позиция"
        mod10 in 2..4 -> "позиции"
        else -> "позиций"
    }
}
