package com.example.apptest2.data.repository

import com.example.apptest2.data.remote.dto.SerpProductDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShoppingRepositoryTest {

    @Test
    fun mapSerpResults_duplicateTitlesWithoutLink_produceUniqueIds() {
        val results = listOf(
            SerpProductDto(title = "Wireless Mouse", price = "₹599", source = "Store A", position = 1),
            SerpProductDto(title = "Wireless Mouse", price = "₹599", source = "Store A", position = 1),
            SerpProductDto(title = "Wireless Mouse", price = "₹649", source = "Store B", position = 2)
        )

        val mapped = ShoppingRepository.mapSerpResults(results)

        assertEquals(3, mapped.size)
        assertEquals(3, mapped.map { it.id }.toSet().size)
    }

    @Test
    fun mapSerpResults_duplicateProductIdsAndLinks_produceUniqueIdsWithoutSuffixCollision() {
        val results = listOf(
            SerpProductDto(productId = "prod-1", title = "Item A"),
            SerpProductDto(productId = "prod-1_2", title = "Item B"),
            SerpProductDto(productId = "prod-1", title = "Item C"),
            SerpProductDto(link = "https://example.com/p", title = "Item D"),
            SerpProductDto(link = "https://example.com/p", title = "Item E")
        )

        val mapped = ShoppingRepository.mapSerpResults(results)

        assertEquals(5, mapped.size)
        assertEquals(5, mapped.map { it.id }.toSet().size)
        assertEquals(listOf("prod-1", "prod-1_2", "prod-1_3", "https://example.com/p", "https://example.com/p_2"), mapped.map { it.id })
    }

    @Test
    fun mapSerpResults_prefersProductIdThenLinkThenProductLink_andSkipsBlankTitles() {
        val results = listOf(
            SerpProductDto(productId = "id-1", link = "https://link", productLink = "https://plink", title = "First"),
            SerpProductDto(productId = "", link = "https://link-2", productLink = "https://plink-2", title = "Second"),
            SerpProductDto(productLink = "https://plink-3", title = "Third"),
            SerpProductDto(title = null),
            SerpProductDto(title = "   ")
        )

        val mapped = ShoppingRepository.mapSerpResults(results)

        assertEquals(listOf("id-1", "https://link-2", "https://plink-3"), mapped.map { it.id })
    }

    @Test
    fun parsePrice_extractsNumericValueSafely() {
        assertEquals(1299.0, ShoppingRepository.parsePrice("Rs. 1,299"))
        assertEquals(599.5, ShoppingRepository.parsePrice("₹599.50"))
        assertNull(ShoppingRepository.parsePrice(null))
        assertNull(ShoppingRepository.parsePrice("   "))
        assertNull(ShoppingRepository.parsePrice("N/A"))
    }
}
