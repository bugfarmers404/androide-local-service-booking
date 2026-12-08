package com.bugfarmers.localservice

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

private val Context.store by preferencesDataStore("service_booking_session")
private val TOKEN = stringPreferencesKey("token")
private val USER = stringPreferencesKey("user")

data class Session(val token: String, val user: Map<String, Any>)

interface BookingApiService {
    @POST("api/auth/login") suspend fun login(@Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @POST("api/auth/register") suspend fun register(@Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @POST("api/auth/logout") suspend fun logout(@Header("Authorization") auth: String): Map<String, Any>
    @GET("api/me") suspend fun me(@Header("Authorization") auth: String): Map<String, Any>
    @GET("api/categories") suspend fun categories(): List<Map<String, Any>>
    @GET("api/services") suspend fun services(@Query("q") query: String? = null, @Query("categoryId") category: Long? = null): List<Map<String, Any>>
    @GET("api/services/{id}") suspend fun service(@Path("id") id: Long): Map<String, Any>
    @POST("api/provider/services") suspend fun addService(@Header("Authorization") auth: String, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @PUT("api/provider/services/{id}") suspend fun updateService(@Header("Authorization") auth: String, @Path("id") id: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @DELETE("api/provider/services/{id}") suspend fun deleteService(@Header("Authorization") auth: String, @Path("id") id: Long): Map<String, Any>
    @GET("api/provider/profile") suspend fun profile(@Header("Authorization") auth: String): Map<String, Any>
    @PUT("api/provider/profile") suspend fun updateProfile(@Header("Authorization") auth: String, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @POST("api/bookings") suspend fun book(@Header("Authorization") auth: String, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @GET("api/bookings") suspend fun bookings(@Header("Authorization") auth: String, @Query("status") status: String? = null, @Query("date") date: String? = null): List<Map<String, Any>>
    @PATCH("api/bookings/{id}/status") suspend fun changeBooking(@Header("Authorization") auth: String, @Path("id") id: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @POST("api/bookings/{id}/review") suspend fun review(@Header("Authorization") auth: String, @Path("id") id: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @GET("api/admin/dashboard") suspend fun dashboard(@Header("Authorization") auth: String): Map<String, Any>
    @GET("api/admin/users") suspend fun users(@Header("Authorization") auth: String): List<Map<String, Any>>
    @POST("api/admin/users") suspend fun addUser(@Header("Authorization") auth: String, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @PATCH("api/admin/users/{id}") suspend fun updateUser(@Header("Authorization") auth: String, @Path("id") id: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @POST("api/admin/categories") suspend fun addCategory(@Header("Authorization") auth: String, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @PUT("api/admin/categories/{id}") suspend fun updateCategory(@Header("Authorization") auth: String, @Path("id") id: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @DELETE("api/admin/categories/{id}") suspend fun deleteCategory(@Header("Authorization") auth: String, @Path("id") id: Long): Map<String, Any>
}

class ApiClient(private val context: Context) {
    private val gson = Gson()
    private val api = Retrofit.Builder().baseUrl(BuildConfig.API_BASE_URL)
        .client(OkHttpClient.Builder().addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }).build())
        .addConverterFactory(GsonConverterFactory.create(gson)).build().create(BookingApiService::class.java)

    suspend fun session(): Session? {
        val p = context.store.data.first(); val t = p[TOKEN] ?: return null; val u = p[USER] ?: return null
        val type = object : TypeToken<Map<String, Any>>() {}.type
        return Session(t, gson.fromJson(u, type))
    }
    suspend fun saveSession(s: Session) { context.store.edit { it[TOKEN] = s.token; it[USER] = gson.toJson(s.user) } }
    suspend fun clearSession() { context.store.edit { it.remove(TOKEN); it.remove(USER) } }
    fun auth(s: Session) = "Bearer ${s.token}"
    suspend fun login(email: String, password: String) = api.login(mapOf("email" to email, "password" to password)).toSession()
    suspend fun register(name: String, email: String, phone: String, password: String) = api.register(mapOf("name" to name, "email" to email, "phone" to phone, "password" to password)).toSession()
    private fun Map<String, Any>.toSession(): Session {
        val u = this["user"] as Map<*, *>
        return Session(this["token"].toString(), u.entries.associate { it.key.toString() to (it.value ?: "") })
    }
    suspend fun loginOut(s: Session) { runCatching { api.logout(auth(s)) }; clearSession() }
    val service = api
}
