package com.splitcheck.app.domain.model

sealed interface RatesError {
    data object Timeout : RatesError
    data object NoNetwork : RatesError
    data class Server(val code: Int?) : RatesError
    data object EmptyResponse : RatesError
    data class MissingCurrency(val currency: String) : RatesError
}

sealed interface RefreshState {
    data object Idle : RefreshState
    data object Refreshing : RefreshState
    data class Failed(val error: RatesError) : RefreshState
}
