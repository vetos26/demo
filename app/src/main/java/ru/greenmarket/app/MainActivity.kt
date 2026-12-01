package ru.greenmarket.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Green = Color(0xFF245C40)
private val Dark = Color(0xFF20372B)
private val Muted = Color(0xFF829087)
private val Canvas = Color(0xFFF8F9F4)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Green, background = Canvas, surface = Color.White)) {
                GreenMarketApp()
            }
        }
    }
}

private data class Product(
    val id: Int, val name: String, val detail: String, val price: Int,
    val unit: String, val emoji: String, val category: String, val color: Color,
    val badge: String? = null
)

private val products = listOf(
    Product(1, "Авокадо Хасс", "Спелое и нежное", 189, "шт", "🥑", "Фрукты", Color(0xFFE8F0D8), "ХИТ"),
    Product(2, "Клубника", "Сладкая, ароматная", 349, "уп", "🍓", "Ягоды", Color(0xFFFFE9E4), "СЕЗОН"),
    Product(3, "Томаты черри", "Сочные и сладкие", 229, "уп", "🍅", "Овощи", Color(0xFFFFEADF)),
    Product(4, "Бананы", "Солнечный Эквадор", 149, "кг", "🍌", "Фрукты", Color(0xFFFFF3CF)),
    Product(5, "Брокколи", "Свежая и хрустящая", 199, "шт", "🥦", "Овощи", Color(0xFFE5F1DF)),
    Product(6, "Апельсины", "Сочные и яркие", 179, "кг", "🍊", "Фрукты", Color(0xFFFFEBD8)),
    Product(7, "Черника", "Отборная ягода", 399, "уп", "🫐", "Ягоды", Color(0xFFEAE9F9)),
    Product(8, "Морковь", "С местной фермы", 99, "кг", "🥕", "Овощи", Color(0xFFFFEBD8))
)

private val productPrices = products.associate { it.id to it.price }

private enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Главная", Icons.Outlined.Home), CATALOG("Каталог", Icons.Outlined.GridView),
    FAVORITES("Избранное", Icons.Outlined.FavoriteBorder), CART("Корзина", Icons.Outlined.ShoppingBag),
    PROFILE("Профиль", Icons.Outlined.Person)
}

@Composable
private fun GreenMarketApp() {
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var category by rememberSaveable { mutableStateOf("Все") }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedProductId by rememberSaveable { mutableStateOf<Int?>(null) }
    var checkoutStep by rememberSaveable { mutableStateOf("none") }
    var completedTotal by rememberSaveable { mutableIntStateOf(0) }
    val favorites = remember { mutableStateMapOf<Int, Boolean>() }
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("green_market_cart", android.content.Context.MODE_PRIVATE) }
    val cart = remember {
        mutableStateMapOf<Int, Int>().apply {
            products.forEach { product ->
                val quantity = preferences.getInt("product_${product.id}", 0)
                if (quantity > 0) put(product.id, quantity)
            }
        }
    }
    val cartCount = cart.values.sum()
    val change: (Product, Int) -> Unit = { product, delta ->
        val quantity = CartLogic.nextQuantity(cart[product.id] ?: 0, delta)
        if (quantity == 0) cart.remove(product.id) else cart[product.id] = quantity
        preferences.edit().apply {
            if (quantity == 0) remove("product_${product.id}") else putInt("product_${product.id}", quantity)
        }.apply()
    }
    val add: (Product) -> Unit = { change(it, 1) }
    val toggleFavorite: (Product) -> Unit = { favorites[it.id] = favorites[it.id] != true }
    val openProduct: (Product) -> Unit = { selectedProductId = it.id }
    val openCatalog: (String) -> Unit = { category = it; query = ""; tab = Tab.CATALOG; selectedProductId = null; checkoutStep = "none" }
    val goBack: () -> Unit = {
        when {
            selectedProductId != null -> selectedProductId = null
            checkoutStep == "form" -> checkoutStep = "none"
            checkoutStep == "success" -> { checkoutStep = "none"; tab = Tab.HOME }
        }
    }
    BackHandler(enabled = selectedProductId != null || checkoutStep != "none") { goBack() }

    Scaffold(
        containerColor = Canvas,
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                Tab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item; selectedProductId = null; checkoutStep = "none" },
                        icon = {
                            BadgedBox(badge = {
                                if (item == Tab.CART && cartCount > 0) Badge(containerColor = Color(0xFFEC895D)) { Text(cartCount.toString()) }
                            }) { Icon(item.icon, contentDescription = item.label) }
                        },
                        label = { Text(item.label, fontSize = 10.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Green, selectedTextColor = Green, indicatorColor = Color(0xFFEAF2E8), unselectedIconColor = Muted, unselectedTextColor = Muted)
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val selectedProduct = products.find { it.id == selectedProductId }
            when {
                selectedProduct != null -> ProductDetailsScreen(selectedProduct, favorites[selectedProduct.id] == true, cart[selectedProduct.id] ?: 0, { add(selectedProduct) }, { toggleFavorite(selectedProduct) }, goBack)
                checkoutStep == "form" -> CheckoutScreen(cart, goBack) {
                    completedTotal = CartLogic.total(cart, productPrices)
                    cart.clear()
                    preferences.edit().clear().apply()
                    checkoutStep = "success"
                }
                checkoutStep == "success" -> OrderSuccessScreen(completedTotal) { checkoutStep = "none"; tab = Tab.HOME }
                else -> when (tab) {
                    Tab.HOME -> HomeScreen(favorites, add, toggleFavorite, openCatalog, openProduct)
                    Tab.CATALOG -> CatalogScreen(category, { category = it }, query, { query = it }, favorites, add, toggleFavorite, openProduct)
                    Tab.FAVORITES -> FavoritesScreen(products.filter { favorites[it.id] == true }, favorites, add, toggleFavorite, { tab = Tab.CATALOG }, openProduct)
                    Tab.CART -> CartScreen(cart, change, { tab = Tab.CATALOG }, { checkoutStep = "form" })
                    Tab.PROFILE -> ProfileScreen()
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(favorites: Map<Int, Boolean>, add: (Product) -> Unit, favorite: (Product) -> Unit, openCatalog: (String) -> Unit, openProduct: (Product) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Green), contentAlignment = Alignment.Center) { Text("✳", color = Color.White, fontSize = 26.sp) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("ЗЕЛЁНАЯ ЛАВКА", color = Green, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                Text("Свежесть каждый день", color = Muted, fontSize = 11.sp)
            }
            Surface(shape = CircleShape, color = Color.White) {
                Icon(Icons.Outlined.Notifications, contentDescription = "Уведомления", modifier = Modifier.padding(10.dp).size(21.dp), tint = Dark)
            }
        }
        Spacer(Modifier.height(26.dp))
        Text("Привет! 👋", fontSize = 15.sp, color = Muted)
        Spacer(Modifier.height(3.dp))
        Text("Что свежего сегодня?", fontSize = 27.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, color = Dark)
        Spacer(Modifier.height(18.dp))
        SearchPrompt { openCatalog("Все") }
        Spacer(Modifier.height(20.dp))
        PromoBanner { openCatalog("Все") }
        Spacer(Modifier.height(27.dp))
        SectionTitle("Категории", "Все товары") { openCatalog("Все") }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(Triple("Фрукты", "🍊", Color(0xFFFFEBD9)), Triple("Овощи", "🥦", Color(0xFFE4F0DF)), Triple("Ягоды", "🍓", Color(0xFFFFE8E4))).forEach { (name, emoji, color) ->
                Column(Modifier.width(105.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).clickable { openCatalog(name) }.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(55.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) { Text(emoji, fontSize = 29.sp) }
                    Spacer(Modifier.height(8.dp))
                    Text(name, color = Dark, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(27.dp))
        SectionTitle("Популярное", "Смотреть все") { openCatalog("Все") }
        Text("Самое любимое у наших покупателей", fontSize = 12.sp, color = Muted)
        Spacer(Modifier.height(14.dp))
        ProductGrid(products.take(4), favorites, add, favorite, openProduct)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SearchPrompt(onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).clickable(onClick = onClick).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = Green)
        Spacer(Modifier.width(10.dp))
        Text("Найти фрукты, овощи...", color = Muted, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Icon(Icons.Outlined.Tune, contentDescription = null, tint = Green, modifier = Modifier.size(21.dp))
    }
}

@Composable
private fun PromoBanner(onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Green).clickable(onClick = onClick).padding(start = 20.dp, top = 20.dp, bottom = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("ПРЯМО С ГРЯДКИ  ✦", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Color(0xFFC5E1BB))
            Spacer(Modifier.height(8.dp))
            Text("Больше вкуса\nв каждом дне", color = Color.White, fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("Свежие продукты с заботой о вас", color = Color(0xFFD4E6D2), fontSize = 11.sp)
            Spacer(Modifier.height(13.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("За покупками", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(5.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        Text("🥬\n🍊🥑", fontSize = 41.sp, lineHeight = 50.sp)
    }
}

@Composable
private fun SectionTitle(title: String, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Dark, modifier = Modifier.weight(1f))
        Text(action, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Green, modifier = Modifier.clickable(onClick = onClick))
    }
}

@Composable
private fun ProductGrid(items: List<Product>, favorites: Map<Int, Boolean>, add: (Product) -> Unit, favorite: (Product) -> Unit, openProduct: (Product) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { product -> ProductCard(product, favorites[product.id] == true, { add(product) }, { favorite(product) }, { openProduct(product) }, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ProductCard(product: Product, isFavorite: Boolean, onAdd: () -> Unit, onFavorite: () -> Unit, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(Color.White).clickable(onClick = onOpen).padding(10.dp)) {
        Box(Modifier.fillMaxWidth().height(125.dp).clip(RoundedCornerShape(15.dp)).background(product.color)) {
            Text(product.emoji, fontSize = 64.sp, modifier = Modifier.align(Alignment.Center))
            if (product.badge != null) Text(product.badge, modifier = Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = .85f)).padding(horizontal = 6.dp, vertical = 3.dp), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Green)
            IconButton(onClick = onFavorite, modifier = Modifier.align(Alignment.TopEnd).size(38.dp)) {
                Icon(if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = if (isFavorite) "Убрать из избранного" else "В избранное", tint = if (isFavorite) Color(0xFFE46C68) else Dark, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(product.name, color = Dark, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(product.detail, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${product.price} ₽", color = Dark, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("за ${product.unit}", color = Muted, fontSize = 10.sp)
            }
            IconButton(onClick = onAdd, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Green)) {
                Icon(Icons.Filled.Add, "Добавить ${product.name} в корзину", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun CatalogScreen(category: String, setCategory: (String) -> Unit, query: String, setQuery: (String) -> Unit, favorites: Map<Int, Boolean>, add: (Product) -> Unit, favorite: (Product) -> Unit, openProduct: (Product) -> Unit) {
    val filtered = products.filter { (category == "Все" || it.category == category) && (it.name.contains(query.trim(), ignoreCase = true) || it.detail.contains(query.trim(), ignoreCase = true)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        ScreenTitle("Каталог", "Всё самое свежее для вас")
        OutlinedTextField(value = query, onValueChange = setQuery, modifier = Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Поиск продуктов", color = Muted, fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = Green) },
            trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { setQuery("") }) { Icon(Icons.Filled.Close, "Очистить поиск") } },
            shape = RoundedCornerShape(16.dp), colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White, unfocusedBorderColor = Color.Transparent, focusedBorderColor = Green))
        Spacer(Modifier.height(18.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Все", "Фрукты", "Овощи", "Ягоды").forEach { item ->
                val selected = category == item
                Text(item, modifier = Modifier.clip(RoundedCornerShape(50)).background(if (selected) Green else Color.White).clickable { setCategory(item) }.padding(horizontal = 18.dp, vertical = 10.dp), color = if (selected) Color.White else Dark, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("Товары · ${filtered.size}", color = Dark, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        if (filtered.isEmpty()) EmptyState("🔎", "Ничего не нашли", "Попробуйте изменить запрос или категорию") else ProductGrid(filtered, favorites, add, favorite, openProduct)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun FavoritesScreen(items: List<Product>, favorites: Map<Int, Boolean>, add: (Product) -> Unit, favorite: (Product) -> Unit, browse: () -> Unit, openProduct: (Product) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        ScreenTitle("Избранное", "Всё, что вам понравилось")
        if (items.isEmpty()) {
            EmptyState("💚", "Здесь пока пусто", "Нажимайте на сердечко у товаров, чтобы сохранить их здесь")
            PrimaryButton("Перейти в каталог", browse)
        } else ProductGrid(items, favorites, add, favorite, openProduct)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun CartScreen(cart: SnapshotStateMap<Int, Int>, change: (Product, Int) -> Unit, browse: () -> Unit, checkout: () -> Unit) {
    val items = products.filter { (cart[it.id] ?: 0) > 0 }
    val total = CartLogic.total(cart, productPrices)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        ScreenTitle("Корзина", "Ваши свежие покупки")
        if (items.isEmpty()) {
            EmptyState("🛒", "Корзина пока пуста", "Добавьте что-нибудь вкусное из каталога")
            PrimaryButton("Перейти в каталог", browse)
        } else {
            items.forEach { product ->
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(18.dp)).background(Color.White).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(70.dp).clip(RoundedCornerShape(14.dp)).background(product.color), contentAlignment = Alignment.Center) { Text(product.emoji, fontSize = 38.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(product.name, color = Dark, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("${product.price} ₽ / ${product.unit}", color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("${product.price * (cart[product.id] ?: 0)} ₽", color = Green, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        QuantityButton("−") { change(product, -1) }
                        Text("${cart[product.id] ?: 0}", modifier = Modifier.padding(horizontal = 9.dp), color = Dark, fontWeight = FontWeight.Bold)
                        QuantityButton("+") { change(product, 1) }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Итого", fontSize = 18.sp, color = Dark, fontWeight = FontWeight.Bold)
                Text("$total ₽", fontSize = 20.sp, color = Dark, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Text("Стоимость доставки пока не рассчитана", fontSize = 12.sp, color = Muted)
            Spacer(Modifier.height(20.dp))
            PrimaryButton("Оформить заказ", checkout)
            Spacer(Modifier.height(10.dp))
            Text("Демонстрационная корзина — заказ не будет отправлен", color = Muted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun productDescription(product: Product): String = when (product.id) {
    1 -> "Нежный авокадо для тостов, салатов и домашних соусов. Перед употреблением удалите кожуру и косточку."
    2 -> "Ароматная клубника для десертов, завтраков и фруктовых салатов. Перед употреблением промойте ягоды."
    3 -> "Сладкие томаты черри отлично дополнят салаты и закуски. Перед употреблением промойте."
    4 -> "Бананы для перекуса, каш и смузи. Очистите кожуру перед употреблением."
    5 -> "Брокколи подходит для запекания, супов и блюд на пару. Перед приготовлением промойте."
    6 -> "Сочные апельсины хороши для перекуса и фруктовых салатов. Очистите кожуру перед употреблением."
    7 -> "Черника для каш, выпечки и десертов. Перед употреблением промойте ягоды."
    else -> "Морковь для супов, салатов и гарниров. Перед приготовлением промойте и очистите."
}

@Composable
private fun BackTitle(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.clip(CircleShape).background(Color.White)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = Dark)
        }
        Spacer(Modifier.width(14.dp))
        Text(title, fontSize = 19.sp, color = Dark, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ProductDetailsScreen(product: Product, isFavorite: Boolean, quantity: Int, add: () -> Unit, favorite: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        BackTitle("О товаре", onBack)
        Box(Modifier.fillMaxWidth().height(245.dp).clip(RoundedCornerShape(24.dp)).background(product.color)) {
            Text(product.emoji, fontSize = 120.sp, modifier = Modifier.align(Alignment.Center))
            IconButton(onClick = favorite, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).clip(CircleShape).background(Color.White)) {
                Icon(if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, if (isFavorite) "Убрать из избранного" else "В избранное", tint = if (isFavorite) Color(0xFFE46C68) else Dark)
            }
            product.badge?.let { badge ->
                Text(badge, modifier = Modifier.align(Alignment.TopStart).padding(16.dp).clip(RoundedCornerShape(8.dp)).background(Color.White).padding(horizontal = 9.dp, vertical = 5.dp), color = Green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(product.category.uppercase(), color = Green, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(6.dp))
        Text(product.name, color = Dark, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(product.detail, color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(20.dp))
        Text("Описание", color = Dark, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(productDescription(product), color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Цена за ${product.unit}", color = Muted, fontSize = 14.sp)
            Text("${product.price} ₽", color = Dark, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        if (quantity > 0) {
            Spacer(Modifier.height(12.dp))
            Text("В корзине: $quantity ${product.unit}", color = Green, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton("Добавить в корзину · ${product.price} ₽", add)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun CheckoutScreen(cart: Map<Int, Int>, onBack: () -> Unit, onConfirm: () -> Unit) {
    var address by rememberSaveable { mutableStateOf("") }
    var deliveryTime by rememberSaveable { mutableStateOf("Сегодня, 18:00–21:00") }
    var payment by rememberSaveable { mutableStateOf("Картой при получении") }
    var showAddressError by rememberSaveable { mutableStateOf(false) }
    val items = products.filter { (cart[it.id] ?: 0) > 0 }
    val total = CartLogic.total(cart, productPrices)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        BackTitle("Оформление заказа", onBack)
        Text("Почти готово 🌿", color = Dark, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Это демонстрация: доставка и оплата не выполняются.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
        Spacer(Modifier.height(22.dp))
        Text("Адрес доставки", color = Dark, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(value = address, onValueChange = { address = it; showAddressError = false }, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Улица, дом, квартира", color = Muted) },
            singleLine = true, isError = showAddressError, shape = RoundedCornerShape(16.dp),
            supportingText = { if (showAddressError) Text("Укажите адрес для демо-заказа") else Text("Можно указать вымышленный адрес") },
            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White, unfocusedBorderColor = Color.Transparent, focusedBorderColor = Green))
        Spacer(Modifier.height(12.dp))
        Text("Время доставки", color = Dark, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        listOf("Сегодня, 18:00–21:00", "Завтра, 10:00–13:00").forEach { option ->
            CheckoutOption(option, deliveryTime == option) { deliveryTime = option }
        }
        Spacer(Modifier.height(14.dp))
        Text("Способ оплаты", color = Dark, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        listOf("Картой при получении", "Наличными при получении").forEach { option ->
            CheckoutOption(option, payment == option) { payment = option }
        }
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).padding(16.dp)) {
            Text("Ваш заказ", color = Dark, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            items.forEach { product ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${product.name} × ${cart[product.id]}", color = Muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text("${product.price * (cart[product.id] ?: 0)} ₽", color = Dark, fontSize = 13.sp)
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 10.dp), color = Color(0xFFEDF0E9))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Итого за товары", color = Dark, fontWeight = FontWeight.Bold)
                Text("$total ₽", color = Green, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Text("Доставка не рассчитывается в демоверсии", color = Muted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton("Подтвердить демо-заказ") {
            if (!CartLogic.addressIsValid(address)) showAddressError = true else if (items.isNotEmpty()) onConfirm()
        }
        Spacer(Modifier.height(8.dp))
        Text("Данные никуда не отправляются. После подтверждения корзина очистится.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun CheckoutOption(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).clickable(onClick = onClick).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Green))
        Text(text, color = Dark, fontSize = 14.sp)
    }
}

@Composable
private fun OrderSuccessScreen(total: Int, onHome: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(45.dp))
        EmptyState("🎉", "Демо-заказ оформлен", "Спасибо! Вы прошли все шаги оформления. Заказ не отправлен, доставка и оплата не выполняются.")
        Text("Сумма товаров: $total ₽", color = Dark, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(28.dp))
        PrimaryButton("На главную", onHome)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun QuantityButton(text: String, onClick: () -> Unit) {
    Box(Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFFF0F5ED)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(text, color = Green, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

@Composable
private fun ProfileScreen() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        ScreenTitle("Профиль", "Рады видеть вас в нашей лавке")
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(60.dp).clip(CircleShape).background(Color(0xFFEAF2E5)), contentAlignment = Alignment.Center) { Text("👋", fontSize = 30.sp) }
            Spacer(Modifier.width(14.dp))
            Column {
                Text("Гость", color = Dark, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Text("Демонстрационный профиль", color = Muted, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("О приложении", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Dark)
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).padding(18.dp)) {
            Text("🌿  Зелёная лавка", fontSize = 16.sp, color = Dark, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("Это демоверсия магазина фруктов и овощей. Товары и цены вымышлены. Корзина хранится на устройстве, избранное — только во время работы приложения.", color = Muted, fontSize = 13.sp, lineHeight = 20.sp)
        }
    }
}

@Composable
private fun ScreenTitle(title: String, subtitle: String) {
    Spacer(Modifier.height(24.dp))
    Text(title, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Dark)
    Spacer(Modifier.height(4.dp))
    Text(subtitle, fontSize = 14.sp, color = Muted)
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun EmptyState(emoji: String, title: String, description: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(95.dp).clip(CircleShape).background(Color(0xFFEAF2E5)), contentAlignment = Alignment.Center) { Text(emoji, fontSize = 45.sp) }
        Spacer(Modifier.height(18.dp))
        Text(title, color = Dark, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(Modifier.height(8.dp))
        Text(description, color = Muted, fontSize = 13.sp, lineHeight = 19.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Green)) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}
