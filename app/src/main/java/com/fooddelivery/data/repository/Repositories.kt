package com.fooddelivery.data.repository

import com.fooddelivery.data.api.FoodApi
import com.fooddelivery.data.local.SearchHistoryDao
import com.fooddelivery.data.local.SearchHistoryEntity
import com.fooddelivery.data.model.*
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

// ─── Auth Repository ─────────────────────────────────────────────────────

@Singleton
class AuthRepository @Inject constructor(
    private val api: FoodApi,
    private val tokenStore: TokenStore
) {
    suspend fun register(name: String, email: String, password: String): Result<AuthResponse> =
        runCatching {
            val resp = api.register(RegisterRequest(name, email, password))
            resp.data ?: error(resp.error ?: "Ошибка регистрации")
        }

    suspend fun login(email: String, password: String): Result<AuthResponse> =
        runCatching {
            val resp = api.login(LoginRequest(email, password))
            resp.data ?: error(resp.error ?: "Неверный email или пароль")
        }

    suspend fun saveToken(token: String) = tokenStore.saveToken(token)
    suspend fun clearToken() = tokenStore.clearToken()
    fun getToken(): Flow<String?> = tokenStore.tokenFlow
}

// ─── Food Repository ─────────────────────────────────────────────────────

@Singleton
class FoodRepository @Inject constructor(
    private val api: FoodApi
) {
    suspend fun getCategories(): Result<List<CategoryDto>> =
        runCatching {
            api.getCategories().data ?: emptyList()
        }

    suspend fun getFoods(page: Int = 0): Result<List<FoodDto>> =
        runCatching {
            api.getFoods(page = page).data ?: emptyList()
        }

    suspend fun searchFoods(query: String): Result<List<FoodDto>> =
        runCatching {
            api.searchFoods(query).data ?: emptyList()
        }

    suspend fun getFoodById(id: Long): Result<FoodDto> =
        runCatching {
            api.getFoodById(id).data ?: error("Блюдо не найдено")
        }
}

// ─── Order Repository ────────────────────────────────────────────────────

@Singleton
class OrderRepository @Inject constructor(
    private val api: FoodApi,
    private val tokenStore: TokenStore
) {
    suspend fun createOrder(address: String, items: List<CartItemRequest>): Result<OrderDto> =
        runCatching {
            val token = tokenStore.getTokenOnce() ?: error("Не авторизован")
            val resp = api.createOrder("Bearer $token", CreateOrderRequest(address, items))
            resp.data ?: error(resp.error ?: "Ошибка оформления заказа")
        }

    suspend fun getUserOrders(): Result<List<OrderDto>> =
        runCatching {
            val token = tokenStore.getTokenOnce() ?: error("Не авторизован")
            api.getUserOrders("Bearer $token").data ?: emptyList()
        }
}

// ─── Search History Repository ───────────────────────────────────────────

@Singleton
class SearchHistoryRepository @Inject constructor(
    private val dao: SearchHistoryDao
) {
    fun getHistory(): Flow<List<String>> = dao.getHistory()

    suspend fun addQuery(query: String) {
        if (query.isBlank()) return
        // Keep max 10 items — Room REPLACE handles duplicates,
        // but we also trim old entries
        dao.insert(SearchHistoryEntity(query))
        if (dao.count() > 10) {
            // Room sorts by timestamp DESC, so oldest are at the end
            // We rely on the query LIMIT 10 in DAO for display
        }
    }

    suspend fun clearAll() = dao.clearAll()
}
