package com.colgateTotal77.tracker.core.enums

import com.colgateTotal77.tracker.R

enum class Category(val id: String, val labelRes: Int) {
    GROCERIES_DAIRY("groceries.dairy", R.string.category_groceries_dairy),
    GROCERIES_MEAT("groceries.meat", R.string.category_groceries_meat),
    GROCERIES_PRODUCE("groceries.produce", R.string.category_groceries_produce),
    GROCERIES_BREAD("groceries.bread", R.string.category_groceries_bread),
    GROCERIES_PANTRY("groceries.pantry", R.string.category_groceries_pantry),
    GROCERIES_FROZEN("groceries.frozen", R.string.category_groceries_frozen),
    GROCERIES_SWEETS("groceries.sweets", R.string.category_groceries_sweets),
    GROCERIES_DRINKS("groceries.drinks", R.string.category_groceries_drinks),
    VICES_ALCOHOL("vices.alcohol", R.string.category_vices_alcohol),
    VICES_TOBACCO("vices.tobacco", R.string.category_vices_tobacco),
    EATING_OUT_FOOD("eating_out.food", R.string.category_eating_out_food),
    HOME_CHEMICALS("home.chemicals", R.string.category_home_chemicals),
    HOME_HOUSEHOLD("home.household", R.string.category_home_household),
    HOME_REPAIR("home.repair", R.string.category_home_repair),
    PERSONAL_HYGIENE("personal.hygiene", R.string.category_personal_hygiene),
    PERSONAL_PHARMACY("personal.pharmacy", R.string.category_personal_pharmacy),
    PERSONAL_CLOTHES("personal.clothes", R.string.category_personal_clothes),
    PERSONAL_KIDS("personal.kids", R.string.category_personal_kids),
    PERSONAL_PETS("personal.pets", R.string.category_personal_pets),
    TRANSPORT_FUEL("transport.fuel", R.string.category_transport_fuel),
    TRANSPORT_CAR("transport.car", R.string.category_transport_car),
    TRANSPORT_TRANSIT("transport.transit", R.string.category_transport_transit),
    SHOPPING_ELECTRONICS("shopping.electronics", R.string.category_shopping_electronics),
    SHOPPING_STATIONERY("shopping.stationery", R.string.category_shopping_stationery),
    SHOPPING_GIFTS("shopping.gifts", R.string.category_shopping_gifts),
    OTHER_SERVICES("other.services", R.string.category_other_services),
    OTHER("other.other", R.string.category_other);

    companion object {
        private val byId = entries.associateBy { it.id }
        fun fromId(id: String): Category = byId[id] ?: OTHER
    }
}
