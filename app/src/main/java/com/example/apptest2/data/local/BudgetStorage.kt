package com.example.apptest2.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Abstraction for persisting and observing the user's INR budget across screens and app restarts.
 * Using an interface makes [com.example.apptest2.viewmodel.ShoppingViewModel] easy to unit-test.
 */
interface BudgetStorage {
    val budget: StateFlow<Double>
    fun updateBudget(newBudget: Double)
}

class SharedPreferencesBudgetStorage(context: Context) : BudgetStorage {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _budget = MutableStateFlow(loadBudget())
    override val budget: StateFlow<Double> = _budget.asStateFlow()

    override fun updateBudget(newBudget: Double) {
        if (newBudget < 0) return
        prefs.edit().putLong(KEY_BUDGET_BITS, newBudget.toRawBits()).apply()
        _budget.value = newBudget
    }

    private fun loadBudget(): Double {
        return if (prefs.contains(KEY_BUDGET_BITS)) {
            Double.fromBits(prefs.getLong(KEY_BUDGET_BITS, DEFAULT_BUDGET.toRawBits()))
        } else {
            DEFAULT_BUDGET
        }
    }

    companion object {
        private const val PREFS_NAME = "budget_prefs"
        private const val KEY_BUDGET_BITS = "budget_inr_bits"
        const val DEFAULT_BUDGET = 50_000.0
    }
}
