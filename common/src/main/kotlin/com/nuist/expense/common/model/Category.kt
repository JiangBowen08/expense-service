package com.nuist.expense.common.model

import kotlinx.serialization.Serializable

/**
 * The closed set of expense categories, each carrying a monthly budget.
 *
 * The enum is shared by the server and the client so that both sides agree on
 * the valid category names and budget values.
 */
@Serializable
enum class Category(val displayName: String, val monthlyBudget: String) {
    FOOD("Food", "1500.00"),
    TRANSPORT("Transport", "400.00"),
    HOUSING("Housing", "2000.00"),
    ENTERTAINMENT("Entertainment", "300.00"),
    EDUCATION("Education", "500.00"),
    HEALTH("Health", "300.00"),
    SHOPPING("Shopping", "600.00"),
    OTHER("Other", "400.00"), ;

    companion object {
        /** Resolves a category by enum name or display name, ignoring case. */
        fun resolve(raw: String): Category? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.displayName.equals(raw, ignoreCase = true) }
    }
}
