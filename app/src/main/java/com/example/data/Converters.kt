package com.example.data

import androidx.room.TypeConverter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class Converters {
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val actionListType = Types.newParameterizedType(List::class.java, Action::class.java)
    private val mapType = Types.newParameterizedType(Map::class.java, String::class.java, String::class.java)

    private val actionListAdapter by lazy { moshi.adapter<List<Action>>(actionListType) }
    private val mapAdapter by lazy { moshi.adapter<Map<String, String>>(mapType) }

    @TypeConverter
    fun fromActionList(value: List<Action>?): String? {
        return actionListAdapter.toJson(value ?: emptyList())
    }

    @TypeConverter
    fun toActionList(value: String?): List<Action>? {
        if (value.isNullOrEmpty()) return emptyList()
        return try {
            actionListAdapter.fromJson(value)
        } catch (e: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromMap(value: Map<String, String>?): String? {
        return mapAdapter.toJson(value ?: emptyMap())
    }

    @TypeConverter
    fun toMap(value: String?): Map<String, String>? {
        if (value.isNullOrEmpty()) return emptyMap()
        return try {
            mapAdapter.fromJson(value)
        } catch (e: Exception) {
            emptyMap()
        }
    }
}
