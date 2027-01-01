package com.colgateTotal77.tracker.core.enums

import androidx.compose.ui.graphics.Color
import com.colgateTotal77.tracker.R

enum class Category(val id: String, val labelRes: Int) {
    DAIRY("dairy", R.string.category_dairy),
    MEAT("meat", R.string.category_meat),
    PRODUCE("produce", R.string.category_produce),
    BREAD("bread", R.string.category_bread),
    PANTRY("pantry", R.string.category_pantry),
    FROZEN("frozen", R.string.category_frozen),
    SWEETS("sweets", R.string.category_sweets),
    DRINKS("drinks", R.string.category_drinks),
    ALCOHOL("alcohol", R.string.category_alcohol),
    TOBACCO("tobacco", R.string.category_tobacco),
    CAFE("cafe", R.string.category_cafe),
    HOUSEHOLD("household", R.string.category_household),
    REPAIR("repair", R.string.category_repair),
    COSMETICS("cosmetics", R.string.category_cosmetics),
    PHARMACY("pharmacy", R.string.category_pharmacy),
    CLOTHES("clothes", R.string.category_clothes),
    KIDS("kids", R.string.category_kids),
    PETS("pets", R.string.category_pets),
    FUEL("fuel", R.string.category_fuel),
    CAR("car", R.string.category_car),
    ELECTRONICS("electronics", R.string.category_electronics),
    STATIONERY("stationery", R.string.category_stationery),
    SERVICES("services", R.string.category_services),
    OTHER("other", R.string.category_other);

    companion object {
        private val byId = entries.associateBy { it.id }
        fun fromId(id: String): Category = byId[id] ?: OTHER
    }
}

fun Category.getColor(): Color = when (this) {
    Category.DAIRY -> Color(0xFFA0CBE8)
    Category.MEAT -> Color(0xFFE15759)
    Category.PRODUCE -> Color(0xFF59A14F)
    Category.BREAD -> Color(0xFFFFBE7D)
    Category.PANTRY -> Color(0xFF9C755F)
    Category.FROZEN -> Color(0xFF64B5F6)
    Category.SWEETS -> Color(0xFFFF9DA7)
    Category.DRINKS -> Color(0xFF4E79A7)
    Category.ALCOHOL -> Color(0xFF8E24AA)
    Category.TOBACCO -> Color(0xFF5D4037)
    Category.CAFE -> Color(0xFF795548)
    Category.HOUSEHOLD -> Color(0xFF76B7B2)
    Category.REPAIR -> Color(0xFFF28E2B)
    Category.COSMETICS -> Color(0xFFF48FB1)
    Category.PHARMACY -> Color(0xFF26A69A)
    Category.CLOTHES -> Color(0xFF5C6BC0)
    Category.KIDS -> Color(0xFFEDC948)
    Category.PETS -> Color(0xFFD4A373)
    Category.FUEL -> Color(0xFF37474F)
    Category.CAR -> Color(0xFF3949AB)
    Category.ELECTRONICS -> Color(0xFF00ACC1)
    Category.STATIONERY -> Color(0xFF8CD17D)
    Category.SERVICES -> Color(0xFFB07AA1)
    Category.OTHER -> Color(0xFF90A4AE)
}