package com.splitcheck.app.ui.common

import com.splitcheck.app.domain.model.RatesError
import com.splitcheck.app.domain.model.RatesSnapshot
import com.splitcheck.app.domain.model.RefreshState

data class RatesStatus(
    val updatedAt: Long? = null,
    val isRefreshing: Boolean = false,
    val error: RatesError? = null,
) {
    companion object {
        fun from(snapshot: RatesSnapshot, refresh: RefreshState) = RatesStatus(
            updatedAt = snapshot.updatedAt,
            isRefreshing = refresh is RefreshState.Refreshing,
            error = (refresh as? RefreshState.Failed)?.error,
        )
    }
}
