package com.fooddelivery.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// ─── Auth ────────────────────────────────────────────────────────────────

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    val token: String,
    val user: UserDto
)

@JsonClass(generateAdapter = true)
data class UserDto(
    val id: Long,
    val name: String,
    val email: String
)

// ─── Food ────────────────────────────────────────────────────────────────

@JsonClass(generateAdapter = true)
data class CategoryDto(
    val id: Int,
    val name: String,
    @Json(name = "image_url") val imageUrl: String?
)

@JsonClass(generateAdapter = true)
data class FoodDto(
    val id: Long,
    val name: String,
    val description: String,
    val price: Double,
    @Json(name = "weight_grams") val weightGrams: Int,
    @Json(name = "cook_time_min") val cookTimeMin: Int,
    val rating: Double,
    @Json(name = "image_url") val imageUrl: String?,
    val category: CategoryDto?
)

// ─── Order ───────────────────────────────────────────────────────────────

@JsonClass(generateAdapter = true)
data class CartItemRequest(
    @Json(name = "food_id") val foodId: Long,
    val quantity: Int
)

@JsonClass(generateAdapter = true)
data class CreateOrderRequest(
    @Json(name = "delivery_address") val deliveryAddress: String,
    val items: List<CartItemRequest>
)

@JsonClass(generateAdapter = true)
data class OrderDto(
    val id: Long,
    @Json(name = "delivery_address") val deliveryAddress: String,
    @Json(name = "total_price") val totalPrice: Double,
    val status: String,
    @Json(name = "created_at") val createdAt: String,
    val items: List<OrderItemDto>?
)

@JsonClass(generateAdapter = true)
data class OrderItemDto(
    val food: FoodDto,
    val quantity: Int,
    @Json(name = "price_at_order") val priceAtOrder: Double
)

// ─── Generic response ────────────────────────────────────────────────────

@JsonClass(generateAdapter = true)
data class ApiResponse<T>(
    val data: T?,
    val error: String?
)
