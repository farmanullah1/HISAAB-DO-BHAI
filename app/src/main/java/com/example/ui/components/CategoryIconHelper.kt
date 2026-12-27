package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

object CategoryIconHelper {

    fun getIcon(iconKey: String?): ImageVector {
        return when (iconKey?.trim()?.lowercase()) {
            "chai", "tea", "cafe", "coffee", "local_cafe" -> Icons.Default.LocalCafe
            "restaurant", "food", "dining", "lunch", "dinner", "nashta", "biryani" -> Icons.Default.Restaurant
            "shopping_cart", "grocery", "groceries", "ration", "sabzi", "bazaar" -> Icons.Default.ShoppingCart
            "fuel", "petrol", "diesel", "cng", "local_gas_station" -> Icons.Default.LocalGasStation
            "directions_car", "transport", "car", "bike", "rickshaw", "uber", "careem", "indrive" -> Icons.Default.DirectionsCar
            "mobile", "load", "easyload", "recharge", "jazzcash", "easypaisa", "phone", "phone_android" -> Icons.Default.PhoneAndroid
            "internet", "wifi", "ptcl", "nayatel", "stormfiber", "data" -> Icons.Default.Wifi
            "electricity", "wapda", "kelectric", "k_electric", "gas", "sui_gas", "utility", "utilities", "bolt" -> Icons.Default.Bolt
            "receipt_long", "bills", "bill" -> Icons.AutoMirrored.Filled.ReceiptLong
            "home", "rent", "housing", "maintenance" -> Icons.Default.Home
            "medical_services", "health", "medicine", "pharmacy", "doctor", "hospital" -> Icons.Default.MedicalServices
            "shopping_bag", "shopping", "clothes", "kapray", "eid_shopping" -> Icons.Default.ShoppingBag
            "school", "education", "fees", "tuition", "books", "university" -> Icons.Default.School
            "zakat", "sadqah", "sadaqah", "fitrana", "fidya", "charity", "donation", "khairat" -> Icons.Default.VolunteerActivism
            "ramadan", "iftaar", "iftar", "sehri", "suhoor", "mosque", "masjid", "crescent" -> Icons.Default.NightlightRound
            "kameti", "bc", "committee", "rosca", "groups" -> Icons.Default.Groups
            "payments", "salary", "tankhwa", "bonus" -> Icons.Default.Payments
            "laptop", "freelance", "fiverr", "upwork", "tech" -> Icons.Default.Laptop
            "redeem", "gift", "eidi", "salami" -> Icons.Default.CardGiftcard
            "replay", "refund", "cashback" -> Icons.Default.Replay
            "bank", "account_balance", "hbl", "meezan", "ubl", "mcb", "alfalah", "sadapay", "nayapay" -> Icons.Default.AccountBalance
            "wallet", "cash", "pocket" -> Icons.Default.Wallet
            else -> Icons.Default.Category
        }
    }

    @DrawableRes
    fun getCustomDrawableRes(iconKey: String?): Int? {
        return when (iconKey?.trim()?.lowercase()) {
            "fuel", "petrol", "diesel", "cng", "local_gas_station" -> R.drawable.ic_fuel_pump
            "mobile", "load", "easyload", "recharge", "jazzcash", "easypaisa", "phone", "phone_android" -> R.drawable.ic_mobile_load
            "electricity", "wapda", "kelectric", "k_electric", "gas", "sui_gas", "utility", "utilities", "bolt" -> R.drawable.ic_utility_bolt
            "ramadan", "iftaar", "iftar", "sehri", "suhoor", "crescent", "qada" -> R.drawable.ic_ramadan_crescent
            "mosque", "masjid", "prayer", "salah", "jamaat" -> R.drawable.ic_mosque
            else -> null
        }
    }
}

