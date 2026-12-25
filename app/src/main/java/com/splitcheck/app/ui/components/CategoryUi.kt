package com.splitcheck.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.splitcheck.app.R
import com.splitcheck.app.domain.model.Category
import com.splitcheck.app.ui.theme.Amber
import com.splitcheck.app.ui.theme.Coral
import com.splitcheck.app.ui.theme.InkSoft
import com.splitcheck.app.ui.theme.Mint
import com.splitcheck.app.ui.theme.Orchid
import com.splitcheck.app.ui.theme.Sky
import com.splitcheck.app.ui.theme.Violet

val Category.emoji: String
    get() = when (this) {
        Category.FOOD -> "🍕"
        Category.CAFE -> "☕"
        Category.TRANSPORT -> "🚕"
        Category.HOME -> "🏠"
        Category.SHOPPING -> "🛍️"
        Category.FUN -> "🎉"
        Category.TRAVEL -> "✈️"
        Category.OTHER -> "📦"
    }

val Category.color: Color
    get() = when (this) {
        Category.FOOD -> Coral
        Category.CAFE -> Amber
        Category.TRANSPORT -> Sky
        Category.HOME -> Mint
        Category.SHOPPING -> Orchid
        Category.FUN -> Violet
        Category.TRAVEL -> Color(0xFF00B8A9)
        Category.OTHER -> InkSoft
    }

@get:StringRes
val Category.title: Int
    get() = when (this) {
        Category.FOOD -> R.string.category_food
        Category.CAFE -> R.string.category_cafe
        Category.TRANSPORT -> R.string.category_transport
        Category.HOME -> R.string.category_home
        Category.SHOPPING -> R.string.category_shopping
        Category.FUN -> R.string.category_fun
        Category.TRAVEL -> R.string.category_travel
        Category.OTHER -> R.string.category_other
    }
