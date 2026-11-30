package com.example.agriapp.core.util

import java.util.UUID

object UuidProvider {
    fun newId(): String = UUID.randomUUID().toString()
}