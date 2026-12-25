package com.splitcheck.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

@Serializable
data class RatesResponseDto(
    val result: String? = null,
    @SerialName("base_code") val baseCode: String? = null,
    @SerialName("time_last_update_unix") val updatedAtUnix: Long? = null,
    @SerialName("time_next_update_unix") val nextUpdateAtUnix: Long? = null,
    val rates: Map<String, JsonPrimitive>? = null,
)
