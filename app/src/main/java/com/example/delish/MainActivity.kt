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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
        setContent {
            DelishTheme {
                DelishApp()
            }
        }
    }
}

private val Ink = Color(0xFF25211E)
private val Muted = Color(0xFF8C8580)
private val Cream = Color(0xFFFFF9F3)
private val Orange = Color(0xFFFF7043)
private val Green = Color(0xFF46745C)

@Composable
private fun DelishApp() {
    var cartCount by remember { mutableIntStateOf(0) }
    var selectedTab by remember { mutableIntStateOf(0) }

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
                            } else {
                                Icon(icon, contentDescription = label)
                            }
                        },
                        label = { Text(label, fontSize = 10.sp) },
                        alwaysShowLabel = true
                    )
                }
            }
        }
    ) { innerPadding ->
        HomeScreen(
            modifier = Modifier.padding(innerPadding),
            onAddToCart = { cartCount++ }
        )
    }
}

@Composable
private fun HomeScreen(modifier: Modifier = Modifier, onAddToCart: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Все") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 20.dp,
            top = 18.dp,
            end = 20.dp,
            bottom = 22.dp
        ),
        verticalArrangement = Arrangement.spacedBy(23.dp)
    ) {
        item {
            Header()
        }
        item {
            SearchField(value = query, onValueChange = { query = it })
        }
        item {
            PromoBanner()
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionHeading(title = "Что будем есть?", action = "Все меню")
                CategoryRow(selected = selectedCategory, onSelect = { selectedCategory = it })
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionHeading(title = "Популярное", action = "Смотреть всё")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                    items(dishes) { dish ->
                        DishCard(dish = dish, onAdd = onAddToCart)
                    }
                }
            }
        }
        item {
            DeliveryNote()
        }
    }
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("ДОБРОЕ УТРО ☀️", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
            Text("Привет, Алекс!", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = Orange, modifier = Modifier.size(15.dp))
                Text("Дом · Берлинская, 12", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.width(4.dp))
                Text("⌄", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color(0xFFFFE0D2)),
            contentAlignment = Alignment.Center
        ) {
            Text("👨🏻‍🍳", fontSize = 25.sp)
        }
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit) {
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
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFFFFF0E9)), contentAlignment = Alignment.Center) {
            Text("☷", color = Orange, fontSize = 20.sp)
        }
    }
}

@Composable
private fun PromoBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(188.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFFF7950), Color(0xFFEF5738))))
    ) {
        Box(
            modifier = Modifier
                .size(174.dp)
                .align(Alignment.CenterEnd)
                .padding(end = 5.dp)
                .clip(CircleShape)
                .background(Color(0x22FFFFFF))
        )
        Box(
            modifier = Modifier
                .size(132.dp)
                .align(Alignment.CenterEnd)
                .padding(end = 25.dp)
                .clip(CircleShape)
                .background(Color(0x1AFFFFFF))
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 19.dp, top = 16.dp, bottom = 16.dp)
                .fillMaxWidth(0.62f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text("ТОЛЬКО СЕГОДНЯ", color = Color(0xFFFFE1D5), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
            Text("Вкуснее вместе", color = Color.White, fontSize = 22.sp, lineHeight = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("Скидка 25% на первый заказ", color = Color.White.copy(alpha = .88f), fontSize = 11.sp)
            Row(
                modifier = Modifier
                    .padding(top = 5.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Заказать", color = Orange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
private fun SectionHeading(title: String, action: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(action, color = Orange, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

private data class FoodCategory(val title: String, val emoji: String)

@Composable
private fun CategoryRow(selected: String, onSelect: (String) -> Unit) {
    val categories = listOf(
        FoodCategory("Все", "✨"), FoodCategory("Бургеры", "🍔"), FoodCategory("Пицца", "🍕"),
        FoodCategory("Суши", "🍣"), FoodCategory("Десерты", "🍰")
    )
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        categories.forEach { category ->
            val active = category.title == selected
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelect(category.title) }
                    .background(if (active) Color(0xFFFFE8DE) else Color.White)
                    .padding(horizontal = 15.dp, vertical = 11.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(category.emoji, fontSize = 24.sp)
                Text(
                    category.title,
                    color = if (active) Orange else Ink,
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

private data class Dish(
    val name: String,
    val description: String,
    val price: String,
    val rating: String,
    val eta: String,
    val emoji: String,
    val tint: Color
)

private val dishes = listOf(
    Dish("Боул с лососем", "Авокадо · рис · кунжут", "€ 12.90", "4.9", "20 мин", "🥗", Color(0xFFFFE9C9)),
    Dish("Бургер Бруклин", "Говядина · чеддер · соус", "€ 10.50", "4.8", "25 мин", "🍔", Color(0xFFFFE1D4)),
    Dish("Ролл Филадельфия", "Лосось · сливочный сыр", "€ 13.20", "4.9", "30 мин", "🍣", Color(0xFFE5F0DF))
)

@Composable
private fun DishCard(dish: Dish, onAdd: () -> Unit) {
    var favorite by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .width(184.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(118.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(dish.tint),
            contentAlignment = Alignment.Center
        ) {
            Text(dish.emoji, fontSize = 62.sp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = .92f))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFB547), modifier = Modifier.size(12.dp))
                    Text(dish.rating, color = Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            IconButton(onClick = { favorite = !favorite }, modifier = Modifier.align(Alignment.TopEnd).size(34.dp)) {
                Icon(
                    imageVector = if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "В избранное",
                    tint = if (favorite) Orange else Muted,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(dish.name, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(dish.description, color = Muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(dish.price, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Text("◷  ${dish.eta}", color = Green, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            }
            IconButton(
                onClick = onAdd,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Orange)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Добавить в корзину", tint = Color.White, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun DeliveryNote() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFFEAF2E8),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Text("🚲", fontSize = 25.sp)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Доставим с заботой", color = Green, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Бесплатная доставка от € 20", color = Color(0xFF718477), fontSize = 10.sp)
            }
        }
    }
}
