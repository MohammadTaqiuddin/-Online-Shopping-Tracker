package com.example.apptest2.data.remote.dto

data class ProductDto(
    val id: String,
    val name: String,
    val price: Double?,
    val source: String?,
    val description: String?
)