package ir.holoonext.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

fun categoryIcon(key: String): ImageVector = when (key) {
    "work" -> Icons.Rounded.Work
    "gift" -> Icons.Rounded.CardGiftcard
    "star" -> Icons.Rounded.Star
    "store" -> Icons.Rounded.Storefront
    "home" -> Icons.Rounded.Home
    "car" -> Icons.Rounded.DirectionsCar
    "shopping" -> Icons.Rounded.ShoppingBag
    "trending" -> Icons.Rounded.TrendingUp
    "business" -> Icons.Rounded.Business
    "savings" -> Icons.Rounded.Savings
    "people" -> Icons.Rounded.People
    "fuel" -> Icons.Rounded.LocalGasStation
    "shield" -> Icons.Rounded.Shield
    "warning" -> Icons.Rounded.Warning
    "build" -> Icons.Rounded.Build
    "book" -> Icons.Rounded.MenuBook
    "transit" -> Icons.Rounded.DirectionsBus
    "food" -> Icons.Rounded.Restaurant
    "coffee" -> Icons.Rounded.Coffee
    "receipt" -> Icons.Rounded.ReceiptLong
    "bolt" -> Icons.Rounded.Bolt
    "phone" -> Icons.Rounded.Phone
    "wifi" -> Icons.Rounded.Wifi
    "health" -> Icons.Rounded.LocalHospital
    "movie" -> Icons.Rounded.Movie
    "bank" -> Icons.Rounded.AccountBalance
    else -> Icons.Rounded.Category
}
