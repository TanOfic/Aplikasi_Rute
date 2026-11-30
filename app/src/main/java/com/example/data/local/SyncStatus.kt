package com.example.data.local

import androidx.room.TypeConverter

enum class SyncStatus {
    PENDING_UPSERT,
    SYNCED,
    PENDING_DELETE
}

class RoomConverters {
    @TypeConverter
    fun fromSyncStatus(status: SyncStatus): String = status.name

    @TypeConverter
    fun toSyncStatus(raw: String): SyncStatus =
        enumValues<SyncStatus>().firstOrNull { it.name == raw } ?: SyncStatus.PENDING_UPSERT
}
