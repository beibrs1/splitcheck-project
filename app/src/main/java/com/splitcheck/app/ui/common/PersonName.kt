package com.splitcheck.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.splitcheck.app.R
import com.splitcheck.app.data.local.AppDatabase

@Composable
fun personName(name: String): String =
    if (name == AppDatabase.ME_NAME) stringResource(R.string.me_name) else name
