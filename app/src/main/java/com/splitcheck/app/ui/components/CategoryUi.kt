package com.splitcheck.app.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.splitcheck.app.R
import com.splitcheck.app.domain.model.Category
import com.splitcheck.app.ui.theme.Orange
import com.splitcheck.app.ui.theme.Green
import com.splitcheck.app.ui.theme.Violet
import com.splitcheck.app.ui.theme.Pink
import com.splitcheck.app.ui.theme.Teal
import com.splitcheck.app.ui.theme.Blue
import com.splitcheck.app.ui.theme.Gray
import com.splitcheck.app.ui.theme.Red

@get:DrawableRes
val Category.icon: Int
    get() = when (this) {
        Category.FOOD -> R.drawable.ic_food
        Category.CAFE -> R.drawable.ic_cafe
        Category.TRANSPORT -> R.drawable.ic_transport
        Category.HOME -> R.drawable.ic_home
        Category.SHOPPING -> R.drawable.ic_shopping
        Category.FUN -> R.drawable.ic_fun
        Category.TRAVEL -> R.drawable.ic_travel
        Category.OTHER -> R.drawable.ic_other
    }

val Category.color: Color
    get() = when (this) {
        Category.FOOD -> Red
        Category.CAFE -> Orange
        Category.TRANSPORT -> Blue
        Category.HOME -> Green
        Category.SHOPPING -> Violet
        Category.FUN -> Pink
        Category.TRAVEL -> Teal
        Category.OTHER -> Gray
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
