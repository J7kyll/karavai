package com.fooddelivery.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fooddelivery.data.model.CartItemRequest
import com.fooddelivery.data.model.FoodDto
import com.fooddelivery.data.model.OrderDto
import com.fooddelivery.data.repository.FoodRepository
import com.fooddelivery.data.repository.OrderRepository
import com.fooddelivery.ui.theme.Linen
import com.fooddelivery.ui.theme.Stitch
import com.fooddelivery.ui.theme.Wine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CartItem(val food: FoodDto, val quantity: Int)

@HiltViewModel
class CartViewModel @Inject constructor(private val orderRepository: OrderRepository) : ViewModel() {
    private val _items = MutableStateFlow<List<CartItem>>(emptyList())
    val items: StateFlow<List<CartItem>> = _items.asStateFlow()

    private val _orderState = MutableStateFlow<OrderState>(OrderState.Idle)
    val orderState: StateFlow<OrderState> = _orderState.asStateFlow()

    fun addItem(food: FoodDto) {
        _items.update { list ->
            if (list.none { it.food.id == food.id }) list + CartItem(food, 1)
            else list.map { if (it.food.id == food.id) it.copy(quantity = (it.quantity + 1).coerceAtMost(99)) else it }
        }
    }

    fun decreaseItem(foodId: Long) {
        _items.update { list ->
            list.mapNotNull { item ->
                when {
                    item.food.id != foodId -> item
                    item.quantity > 1 -> item.copy(quantity = item.quantity - 1)
                    else -> null
                }
            }
        }
    }

    fun removeItem(foodId: Long) {
        _items.update { list -> list.filterNot { it.food.id == foodId } }
    }

    fun placeOrder(address: String) {
        val cart = _items.value
        if (cart.isEmpty() || address.isBlank() || _orderState.value is OrderState.Loading) return
        _orderState.value = OrderState.Loading
        viewModelScope.launch {
            orderRepository.createOrder(address.trim(), cart.map { CartItemRequest(it.food.id, it.quantity) })
                .onSuccess { order ->
                    _items.value = emptyList()
                    _orderState.value = OrderState.Success(order)
                }
                .onFailure { _orderState.value = OrderState.Error(it.message ?: "Попробуйте ещё раз") }
        }
    }

    fun resetOrderState() { _orderState.value = OrderState.Idle }
}

sealed interface OrderState {
    data object Idle : OrderState
    data object Loading : OrderState
    data class Success(val order: OrderDto) : OrderState
    data class Error(val message: String) : OrderState
}

sealed interface MenuState<out T> {
    data object Loading : MenuState<Nothing>
    data object Error : MenuState<Nothing>
    data class Ready<T>(val value: T) : MenuState<T>
}

@HiltViewModel
class HomeViewModel @Inject constructor(private val foodRepository: FoodRepository) : ViewModel() {
    var menu by mutableStateOf<MenuState<List<FoodDto>>>(MenuState.Loading)
        private set

    init { loadMenu() }

    fun loadMenu() {
        viewModelScope.launch {
            menu = MenuState.Loading
            foodRepository.getFoods().fold(
                onSuccess = { menu = MenuState.Ready(it) },
                onFailure = { menu = MenuState.Error }
            )
        }
    }
}

@HiltViewModel
class FoodDetailViewModel @Inject constructor(
    private val foodRepository: FoodRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val foodId = requireNotNull(savedStateHandle.get<Long>("foodId"))
    var state by mutableStateOf<MenuState<FoodDto>>(MenuState.Loading)
        private set

    init { loadDish() }

    fun loadDish() {
        viewModelScope.launch {
            state = MenuState.Loading
            foodRepository.getFoodById(foodId).fold(
                onSuccess = { state = MenuState.Ready(it) },
                onFailure = { state = MenuState.Error }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onFoodClick: (Long) -> Unit,
    onSearch: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    var category by rememberSaveable { mutableStateOf<Int?>(null) }
    val menu = viewModel.menu
    val foods = (menu as? MenuState.Ready)?.value.orEmpty()
    val categories = foods.mapNotNull { it.category }.distinctBy { it.id }
    val visible = foods.filter { category == null || it.category?.id == category }
    val grouped = visible.groupBy { it.category?.name ?: "Блюда" }

    LazyColumn(contentPadding = PaddingValues(start = 18.dp, top = 12.dp, end = 18.dp, bottom = 20.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BrandMark(Modifier.size(42.dp))
                Text(RestaurantName, style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(start = 10.dp).weight(1f))
                OutlinedIconButton(onClick = onSearch) {
                    Icon(Icons.Default.Search, contentDescription = "Поиск по меню")
                }
            }
            MenuCover(Modifier.padding(top = 15.dp))
        }
        when (menu) {
            MenuState.Loading -> item { MenuLoading("Загружаем меню") }
            MenuState.Error -> item {
                MenuMessage("Меню недоступно", subtitle = "Проверьте подключение к интернету",
                    actionLabel = "Повторить", onAction = viewModel::loadMenu)
            }
            is MenuState.Ready -> {
                if (foods.isEmpty()) item { MenuMessage("Меню пока пусто") }
                if (categories.isNotEmpty()) {
                    item {
                        Text("Меню", style = MaterialTheme.typography.headlineLarge,
                            modifier = Modifier.padding(top = 21.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp),
                            contentPadding = PaddingValues(top = 5.dp, bottom = 9.dp)) {
                            item {
                                FilterChip(selected = category == null, onClick = { category = null },
                                    label = { Text("Все блюда") }, shape = RoundedCornerShape(50))
                            }
                            items(categories, key = { it.id }) { entry ->
                                FilterChip(selected = category == entry.id, onClick = { category = entry.id },
                                    label = { Text(entry.name) }, shape = RoundedCornerShape(50))
                            }
                        }
                    }
                }
                grouped.forEach { (name, dishes) ->
                    item(key = "category-$name") {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(name, style = MaterialTheme.typography.headlineMedium)
                            HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                    items(dishes, key = { it.id }) { food ->
                        Box(Modifier.padding(bottom = 8.dp)) { DishMenuRow(food) { onFoodClick(food.id) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuCover(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Wine)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compact = maxWidth < 360.dp
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 21.dp, vertical = 19.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Славянская\nкухня", Modifier.weight(1f), color = Linen,
                    style = if (compact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium)
                PlateIllustration(Modifier.size(if (compact) 76.dp else 112.dp), ornate = true)
            }
        }
        Embroidery(Modifier.fillMaxWidth().height(25.dp))
        Spacer(Modifier.height(9.dp))
    }
}

@Composable
internal fun MenuLoading(label: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 34.dp), horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        Text(label, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun FoodDetailScreen(
    onBack: () -> Unit,
    onAddToCart: () -> Unit,
    cartViewModel: CartViewModel,
    viewModel: FoodDetailViewModel = hiltViewModel()
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        PageHeading("О блюде", Modifier.padding(vertical = 10.dp), onBack)
        when (val state = viewModel.state) {
            MenuState.Loading -> MenuLoading("Загружаем блюдо")
            MenuState.Error -> MenuMessage("Блюдо недоступно", actionLabel = "Повторить", onAction = viewModel::loadDish)
            is MenuState.Ready -> {
                val food = state.value
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    DishArtwork(food, Modifier.fillMaxWidth().height(230.dp), 24)
                    food.category?.let {
                        Text(it.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(food.name, style = MaterialTheme.typography.headlineLarge)
                    Text(food.description, style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceAround) {
                            DishFact(food.portion(), "Порция")
                            DishFact("${food.cookTimeMin} мин", "Приготовление")
                            DishFact(food.rating.toString().replace('.', ','), "Оценка")
                        }
                    }
                }
                Column(Modifier.padding(vertical = 12.dp)) {
                    FullAction("В корзину · ${formatPrice(food.price)}", onClick = {
                        cartViewModel.addItem(food)
                        onAddToCart()
                    })
                }
            }
        }
    }
}

@Composable
private fun DishFact(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.titleMedium)
        Text(label, color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun CartScreen(onCheckout: () -> Unit, onBrowse: () -> Unit, viewModel: CartViewModel) {
    val items by viewModel.items.collectAsState()
    val total = items.sumOf { it.food.price * it.quantity }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        PageHeading("Корзина", Modifier.padding(vertical = 12.dp))
        if (items.isEmpty()) {
            MenuMessage("Корзина пуста", subtitle = "Добавьте блюда из меню",
                icon = Icons.Default.ShoppingBag, actionLabel = "К меню", onAction = onBrowse)
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(top = 3.dp, bottom = 12.dp)) {
                items(items, key = { it.food.id }) { item ->
                    CartLine(item, onAdd = { viewModel.addItem(item.food) },
                        onRemove = { viewModel.decreaseItem(item.food.id) },
                        onDelete = { viewModel.removeItem(item.food.id) })
                }
            }
            Surface(shape = RoundedCornerShape(19.dp), color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.padding(bottom = 12.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TotalRow(total)
                    FullAction("Перейти к оформлению", onClick = onCheckout)
                }
            }
        }
    }
}

@Composable
private fun CartLine(item: CartItem, onAdd: () -> Unit, onRemove: () -> Unit, onDelete: () -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            DishArtwork(item.food, Modifier.size(width = 74.dp, height = 83.dp), 12)
            Column(Modifier.weight(1f)) {
                Text(item.food.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(formatPrice(item.food.price * item.quantity), color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onRemove) { Icon(Icons.Default.Remove, "Уменьшить количество") }
                    Text(item.quantity.toString(), style = MaterialTheme.typography.titleSmall)
                    IconButton(onClick = onAdd, enabled = item.quantity < 99) { Icon(Icons.Default.Add, "Увеличить количество") }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, "Убрать блюдо", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TotalRow(total: Double) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Text("Итого", style = MaterialTheme.typography.titleMedium)
        Text(formatPrice(total), style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
fun OrderScreen(onBack: () -> Unit, onFinish: () -> Unit, viewModel: CartViewModel) {
    var address by rememberSaveable { mutableStateOf("") }
    val items by viewModel.items.collectAsState()
    val orderState by viewModel.orderState.collectAsState()
    val success = orderState as? OrderState.Success
    val leaveOrder = {
        if (success == null) onBack()
        else {
            viewModel.resetOrderState()
            onFinish()
        }
    }
    BackHandler { leaveOrder() }

    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PageHeading("Оформление", onBack = leaveOrder)
        if (success != null) {
            MenuMessage("Заказ принят", subtitle = "Заказ №${success.order.id} · ${formatPrice(success.order.totalPrice)}",
                icon = Icons.Default.Check, actionLabel = "Вернуться в меню", onAction = leaveOrder)
            return@Column
        }
        Surface(shape = RoundedCornerShape(19.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Куда доставить", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = address, onValueChange = { if (it.length <= 300) address = it },
                    label = { Text("Адрес доставки") }, placeholder = { Text("Улица, дом, квартира") },
                    modifier = Modifier.fillMaxWidth(), minLines = 2, shape = RoundedCornerShape(12.dp))
            }
        }
        Surface(shape = RoundedCornerShape(19.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("В заказе", style = MaterialTheme.typography.titleLarge)
                items.forEach { item ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("${item.quantity} × ${item.food.name}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text(formatPrice(item.food.price * item.quantity), style = MaterialTheme.typography.labelLarge)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TotalRow(items.sumOf { it.food.price * it.quantity })
            }
        }
        (orderState as? OrderState.Error)?.let { Text(it.message, color = MaterialTheme.colorScheme.error) }
        FullAction("Подтвердить заказ", onClick = { viewModel.placeOrder(address) },
            enabled = address.isNotBlank() && items.isNotEmpty(), loading = orderState == OrderState.Loading)
    }
}

@Composable
fun ProfileScreen(onLogout: () -> Unit, isDarkMode: Boolean, onToggleTheme: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PageHeading("Профиль")
        Surface(shape = RoundedCornerShape(24.dp), color = Wine, contentColor = Linen) {
            Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                PlateIllustration(Modifier.size(66.dp), Stitch)
                Text(RestaurantName, Modifier.padding(start = 10.dp), style = MaterialTheme.typography.headlineMedium)
            }
        }
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("Тёмная тема", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Switch(checked = isDarkMode, onCheckedChange = { onToggleTheme() })
            }
        }
        OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            shape = RoundedCornerShape(14.dp)) {
            Text("Выйти из аккаунта")
        }
    }
}
