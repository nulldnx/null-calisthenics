package com.nulldnx.calistenia

import java.io.Serializable

enum class Category(val displayName: String) : Serializable {
    JALON("Jalón"),
    EMPUJE("Empuje"),
    PIERNA("Pierna"),
    CORE("Core");

    companion object {
        fun fromString(value: String): Category {
            return try {
                valueOf(value.uppercase())
            } catch (e: Exception) {
                JALON
            }
        }
    }
}

data class Exercise(
    val id: Long = 0,
    val name: String,
    val category: Category,
    val defaultRestSeconds: Int = 90,
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false
) : Serializable
