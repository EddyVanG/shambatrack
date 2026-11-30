package com.example.agriapp.data.local.entity

enum class SyncStatus {
    PENDING,    // created/modified locally, not yet pushed
    SYNCED,     // last state matches server
    CONFLICT,   // server returned newer version, needs resolve
    DELETED     // tombstone, awaiting server delete ack
}