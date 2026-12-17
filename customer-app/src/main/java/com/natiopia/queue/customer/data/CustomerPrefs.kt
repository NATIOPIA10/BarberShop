package com.natiopia.queue.customer.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Remembers the customer's name and phone on this device so they type them only once. */
@Singleton
class CustomerPrefs @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("customer", Context.MODE_PRIVATE)

    var name: String
        get() = prefs.getString("name", "").orEmpty()
        set(v) = prefs.edit().putString("name", v).apply()

    var phone: String
        get() = prefs.getString("phone", "").orEmpty()
        set(v) = prefs.edit().putString("phone", v).apply()
}
