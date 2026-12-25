package com.colgateTotal77.tracker.core.enums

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
