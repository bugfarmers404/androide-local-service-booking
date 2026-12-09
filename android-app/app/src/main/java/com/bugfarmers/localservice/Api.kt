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
    @GET("api/auth/me") suspend fun me(@Header("Authorization") auth: String): Map<String, Any>
    @PUT("api/auth/me") suspend fun updateMe(@Header("Authorization") auth: String,@Body body:Map<String,@JvmSuppressWildcards Any>):Map<String,Any>
    @GET("api/categories") suspend fun categories(@Header("Authorization") auth: String): List<Map<String, Any>>
    @GET("api/admin/categories") suspend fun adminCategories(@Header("Authorization") auth: String): List<Map<String, Any>>
    @GET("api/services") suspend fun services(@Header("Authorization") auth: String, @Query("q") query: String? = null, @Query("categoryId") category: Long? = null, @Query("page") page: Int = 0, @Query("size") size: Int = 20): List<Map<String, Any>>
    @GET("api/providers") suspend fun providers(@Header("Authorization") auth: String, @Query("search") query: String? = null, @Query("categoryId") category: Long? = null, @Query("page") page: Int = 0, @Query("size") size: Int = 20, @Query("sort") sort: String = "rating"): Map<String, Any>
    @GET("api/providers/{id}") suspend fun provider(@Header("Authorization") auth: String, @Path("id") id: Long): Map<String, Any>
    @GET("api/providers/{id}/reviews") suspend fun providerReviews(@Header("Authorization") auth: String, @Path("id") id: Long, @Query("page") page: Int = 0, @Query("size") size: Int = 20): List<Map<String, Any>>
    @GET("api/services/{id}") suspend fun service(@Path("id") id: Long): Map<String, Any>
    @POST("api/provider/services") suspend fun addService(@Header("Authorization") auth: String, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @PUT("api/provider/services/{id}") suspend fun updateService(@Header("Authorization") auth: String, @Path("id") id: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @DELETE("api/provider/services/{id}") suspend fun deleteService(@Header("Authorization") auth: String, @Path("id") id: Long): Map<String, Any>
    @GET("api/provider/profile") suspend fun profile(@Header("Authorization") auth: String): Map<String, Any>
    @PUT("api/provider/profile") suspend fun updateProfile(@Header("Authorization") auth: String, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @POST("api/bookings") suspend fun book(@Header("Authorization") auth: String, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @GET("api/bookings") suspend fun bookings(@Header("Authorization") auth: String, @Query("status") status: String? = null, @Query("date") date: String? = null): List<Map<String, Any>>
    @GET("api/bookings/{id}") suspend fun booking(@Header("Authorization") auth: String, @Path("id") id: Long): Map<String, Any>
    @POST("api/bookings/{bookingId}/conversation") suspend fun startConversation(@Header("Authorization") auth: String, @Path("bookingId") bookingId: Long): Map<String, Any>
    @GET("api/conversations") suspend fun conversations(@Header("Authorization") auth: String): List<Map<String, Any>>
    @GET("api/conversations/{id}/messages") suspend fun conversationMessages(@Header("Authorization") auth: String, @Path("id") id: Long): List<Map<String, Any>>
    @POST("api/conversations/{id}/messages") suspend fun sendConversationMessage(@Header("Authorization") auth: String, @Path("id") id: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @PATCH("api/bookings/{id}/status") suspend fun changeBooking(@Header("Authorization") auth: String, @Path("id") id: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @POST("api/bookings/{id}/review") suspend fun review(@Header("Authorization") auth: String, @Path("id") id: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @GET("api/admin/dashboard") suspend fun dashboard(@Header("Authorization") auth: String): Map<String, Any>
    @GET("api/provider/dashboard") suspend fun providerDashboard(@Header("Authorization") auth: String): Map<String, Any>
    @GET("api/customer/dashboard") suspend fun customerDashboard(@Header("Authorization") auth: String): Map<String, Any>
    @GET("api/admin/users") suspend fun users(@Header("Authorization") auth: String): List<Map<String, Any>>
    @POST("api/admin/users") suspend fun addUser(@Header("Authorization") auth: String, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @PATCH("api/admin/users/{id}") suspend fun updateUser(@Header("Authorization") auth: String, @Path("id") id: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @POST("api/admin/categories") suspend fun addCategory(@Header("Authorization") auth: String, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @PUT("api/admin/categories/{id}") suspend fun updateCategory(@Header("Authorization") auth: String, @Path("id") id: Long, @Body body: Map<String, @JvmSuppressWildcards Any>): Map<String, Any>
    @DELETE("api/admin/categories/{id}") suspend fun deleteCategory(@Header("Authorization") auth: String, @Path("id") id: Long): Map<String, Any>
}

class ApiClient(private val context: Context) {
    private val gson = Gson()
    private val cacheDao = CacheDatabase.get(context).cacheDao()
    @Volatile private var accessToken: String? = null
    private val api = Retrofit.Builder().baseUrl(BuildConfig.API_BASE_URL)
        .client(OkHttpClient.Builder()
            .addInterceptor { chain ->
                val original=chain.request()
                val request=if(original.header("Authorization")==null) accessToken?.let { original.newBuilder().header("Authorization","Bearer $it").build() } ?: original else original
                chain.proceed(request)
            }
            .apply { if(BuildConfig.DEBUG) addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }) }
            .build())
        .addConverterFactory(GsonConverterFactory.create(gson)).build().create(BookingApiService::class.java)

    suspend fun session(): Session? {
        val p = context.store.data.first(); val t = p[TOKEN] ?: run { accessToken=null; return null }; val u = p[USER] ?: run { accessToken=null; return null }
        val type = object : TypeToken<Map<String, Any>>() {}.type
        accessToken=t
        return Session(t, gson.fromJson(u, type))
    }
    suspend fun saveSession(s: Session) { accessToken=s.token; context.store.edit { it[TOKEN] = s.token; it[USER] = gson.toJson(s.user) } }
    suspend fun clearSession() { accessToken=null; context.store.edit { it.remove(TOKEN); it.remove(USER) }; cacheDao.clear() }
    suspend fun saveCachedList(key:String,rows:List<Map<String,Any>>) { cacheDao.put(CachedPayload(key,gson.toJson(rows),System.currentTimeMillis())) }
    suspend fun cachedList(key:String):List<Map<String,Any>>? {
        val record=cacheDao.get(key)?:return null
        val type=object:TypeToken<List<Map<String,Any>>>(){}.type
        return gson.fromJson(record.payload,type)
    }
    fun auth(s: Session) = "Bearer ${s.token}"
    suspend fun login(email: String, password: String) = api.login(mapOf("email" to email, "password" to password)).toSession()
    suspend fun register(name: String, username: String, email: String, phone: String, password: String, role: String) = api.register(mapOf("name" to name, "username" to username, "email" to email, "phone" to phone, "password" to password, "role" to role)).toSession()
    private fun Map<String, Any>.toSession(): Session {
        val u = this["user"] as Map<*, *>
        return Session(this["token"].toString(), u.entries.associate { it.key.toString() to (it.value ?: "") })
    }
    suspend fun loginOut(s: Session) { runCatching { api.logout(auth(s)) }; clearSession() }
    val service = api
}
