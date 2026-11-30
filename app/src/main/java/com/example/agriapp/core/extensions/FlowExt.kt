package com.example.agriapp.core.extensions

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

sealed interface FlowResult<out T> {
    data object Loading : FlowResult<Nothing>
    data class Success<T>(val data: T) : FlowResult<T>
    data class Failure(val throwable: Throwable) : FlowResult<Nothing>
}

fun <T> Flow<T>.asResult(): Flow<FlowResult<T>> =
    this.map<T, FlowResult<T>> { FlowResult.Success(it) }
        .onStart { emit(FlowResult.Loading) }
        .catch { emit(FlowResult.Failure(it)) }