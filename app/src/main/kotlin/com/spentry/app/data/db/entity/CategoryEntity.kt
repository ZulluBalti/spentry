package com.spentry.app.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.spentry.app.domain.model.CategoryKind

@Entity(
    tableName = "categories",
    indices = [Index("kind"), Index("parentId"), Index("archived")],
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String,
    val colorArgb: Int,
    val kind: CategoryKind,
    val parentId: Long? = null,
    val sortOrder: Int = 0,
    val archived: Boolean = false,
)
