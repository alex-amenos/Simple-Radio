package com.alxnophis.simpleradio.core.base.crypto

import android.content.SharedPreferences
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test

internal class EncryptedValueStoreTest {
    private val preferences = InMemorySharedPreferences()
    private val store = EncryptedValueStore(preferences, inMemoryTinkCipher(), name = "app_night_mode")

    @Test
    fun `GIVEN a stored string WHEN read THEN the original value comes back`() {
        store.putString("night_mode", "DARK")

        store.getString("night_mode") shouldBeEqualTo "DARK"
    }

    @Test
    fun `GIVEN a stored string WHEN the raw preferences are read THEN the value is not readable`() {
        store.putString("night_mode", "DARK")

        preferences.getString("night_mode", null)!!.contains("DARK") shouldBeEqualTo false
    }

    @Test
    fun `GIVEN a stored boolean WHEN read THEN the original value comes back`() {
        store.putBoolean("asked", true)

        store.getBoolean("asked", defaultValue = false) shouldBeEqualTo true
    }

    @Test
    fun `GIVEN nothing stored WHEN read THEN the default is used`() {
        store.getString("night_mode") shouldBeEqualTo null
        store.getBoolean("asked", defaultValue = true) shouldBeEqualTo true
    }

    @Test
    fun `GIVEN a plaintext value from an older build WHEN read THEN the default is used`() {
        preferences.edit().putString("night_mode", "DARK").apply()

        store.getString("night_mode") shouldBeEqualTo null
    }

    @Test
    fun `GIVEN a value copied to another key WHEN read THEN the default is used`() {
        store.putString("night_mode", "DARK")
        preferences.edit().putString("other", preferences.getString("night_mode", null)).apply()

        store.getString("other") shouldBeEqualTo null
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val values = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = values.toMutableMap()

        override fun getString(
            key: String,
            defValue: String?,
        ): String? = values[key] as String? ?: defValue

        override fun getStringSet(
            key: String,
            defValues: MutableSet<String>?,
        ): MutableSet<String>? = defValues

        override fun getInt(
            key: String,
            defValue: Int,
        ): Int = defValue

        override fun getLong(
            key: String,
            defValue: Long,
        ): Long = defValue

        override fun getFloat(
            key: String,
            defValue: Float,
        ): Float = defValue

        override fun getBoolean(
            key: String,
            defValue: Boolean,
        ): Boolean = defValue

        override fun contains(key: String): Boolean = key in values

        override fun edit(): SharedPreferences.Editor = Editor()

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) = Unit

        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) = Unit

        private inner class Editor : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()

            override fun putString(
                key: String,
                value: String?,
            ) = apply { pending[key] = value }

            override fun putStringSet(
                key: String,
                values: MutableSet<String>?,
            ) = this

            override fun putInt(
                key: String,
                value: Int,
            ) = this

            override fun putLong(
                key: String,
                value: Long,
            ) = this

            override fun putFloat(
                key: String,
                value: Float,
            ) = this

            override fun putBoolean(
                key: String,
                value: Boolean,
            ) = this

            override fun remove(key: String) = apply { pending[key] = null }

            override fun clear() = this

            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun apply() {
                values.putAll(pending)
            }
        }
    }
}
