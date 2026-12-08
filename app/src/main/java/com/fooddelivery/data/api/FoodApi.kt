package com.fooddelivery.data.api

import com.fooddelivery.data.model.*
import retrofit2.http.*

interface FoodApi {

    // ─── Auth ────────────────────────────────────────────────────────────

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): ApiResponse<AuthResponse>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<AuthResponse>

    // ─── Foods ───────────────────────────────────────────────────────────

    @GET("api/categories")
    suspend fun getCategories(): ApiResponse<List<CategoryDto>>

    @GET("api/foods")
    suspend fun getFoods(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): ApiResponse<List<FoodDto>>

    @GET("api/foods/search")
    suspend fun searchFoods(@Query("q") query: String): ApiResponse<List<FoodDto>>

    @GET("api/foods/{id}")
    suspend fun getFoodById(@Path("id") id: Long): ApiResponse<FoodDto>

    // ─── Orders ──────────────────────────────────────────────────────────

    @POST("api/orders")
    suspend fun createOrder(
        @Header("Authorization") token: String,
        @Body request: CreateOrderRequest
    ): ApiResponse<OrderDto>

    @GET("api/orders")
    suspend fun getUserOrders(
        @Header("Authorization") token: String
    ): ApiResponse<List<OrderDto>>
}
