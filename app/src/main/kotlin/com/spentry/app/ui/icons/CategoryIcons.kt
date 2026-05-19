package com.spentry.app.ui.icons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector

private val map: Map<String, ImageVector> = mapOf(
    "Restaurant" to Icons.Default.Restaurant,
    "ShoppingCart" to Icons.Default.ShoppingCart,
    "DirectionsCar" to Icons.Default.DirectionsCar,
    "Home" to Icons.Default.Home,
    "Bolt" to Icons.Default.Bolt,
    "Movie" to Icons.Default.Movie,
    "ShoppingBag" to Icons.Default.ShoppingBag,
    "FavoriteHeart" to Icons.Default.Favorite,
    "School" to Icons.Default.School,
    "Flight" to Icons.Default.Flight,
    "Subscriptions" to Icons.Default.Subscriptions,
    "CardGiftcard" to Icons.Default.CardGiftcard,
    "Spa" to Icons.Default.Spa,
    "MoreHoriz" to Icons.Default.MoreHoriz,
    "Work" to Icons.Default.Work,
    "Star" to Icons.Default.Star,
    "Laptop" to Icons.Default.Laptop,
    "TrendingUp" to Icons.AutoMirrored.Filled.TrendingUp,
    "Replay" to Icons.Default.Replay,
    "Redeem" to Icons.Default.Redeem,
    "Pets" to Icons.Default.Pets,
    "LocalGroceryStore" to Icons.Default.LocalGroceryStore,
    "Apartment" to Icons.Default.Apartment,
    "AttachMoney" to Icons.Default.AttachMoney,
    "Savings" to Icons.Default.Savings,
    // Account icons
    "Wallet" to Icons.Default.Wallet,
    "CreditCard" to Icons.Default.CreditCard,
    "AccountBalance" to Icons.Default.AccountBalance,
    "AccountBalanceWallet" to Icons.Default.AccountBalanceWallet,
)

fun iconFor(name: String): ImageVector = map[name] ?: Icons.Default.MoreHoriz

val AvailableCategoryIcons: List<String> = listOf(
    "Restaurant", "ShoppingCart", "LocalGroceryStore", "DirectionsCar", "Home",
    "Apartment", "Bolt", "Movie", "ShoppingBag", "FavoriteHeart", "School",
    "Flight", "Subscriptions", "CardGiftcard", "Spa", "Work", "Star", "Laptop",
    "TrendingUp", "Replay", "Redeem", "Pets", "AttachMoney", "Savings", "MoreHoriz",
)

val AvailableAccountIcons: List<String> = listOf(
    "Wallet", "CreditCard", "AccountBalance", "AccountBalanceWallet", "Savings",
)

val PalettePresets: List<Long> = listOf(
    0xFF7C5CFF, 0xFFFF6BB5, 0xFF3DDC97, 0xFFFFC857, 0xFF4FC3F7,
    0xFFFF5C8A, 0xFFFF8A65, 0xFF1FB85A, 0xFFE53E5E, 0xFF5A3FE0,
    0xFFE34F95, 0xFF26B07A, 0xFFE0A93B, 0xFF3D8BFD, 0xFFB7AECC,
)
