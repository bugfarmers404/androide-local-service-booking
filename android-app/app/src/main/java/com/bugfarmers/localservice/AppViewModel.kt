package com.bugfarmers.localservice

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class AppState(
    val session: Session? = null, val loading: Boolean = false, val error: String? = null,
    val services: List<Map<String, Any>> = emptyList(), val categories: List<Map<String, Any>> = emptyList(),
    val bookings: List<Map<String, Any>> = emptyList(), val profile: Map<String, Any> = emptyMap(),
    val users: List<Map<String, Any>> = emptyList(), val dashboard: Map<String, Any> = emptyMap(),
    val search: String = "", val categoryId: Long? = null, val bookingDate: String? = null, val notice: String? = null
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val client = ApiClient(app)
    private val _state = MutableStateFlow(AppState())
    val state = _state.asStateFlow()
    init { viewModelScope.launch { _state.value = _state.value.copy(session = client.session()); loadInitialData() } }

    fun clearMessages() { _state.value = _state.value.copy(error = null, notice = null) }
    fun login(email: String, password: String) = act {
        val s = client.login(email.trim(), password); client.saveSession(s); _state.value = _state.value.copy(session = s, error = null); refreshInside()
    }
    fun register(name: String, email: String, phone: String, password: String) = act {
        val s = client.register(name.trim(), email.trim(), phone.trim(), password); client.saveSession(s); _state.value = _state.value.copy(session = s, error = null); refreshInside()
    }
    fun logout() = act { _state.value.session?.let { client.loginOut(it) }; _state.value = AppState(notice = "You are signed out") }
    fun refresh() = act { refreshInside() }
    fun search(q: String, category: Long?) { _state.value = _state.value.copy(search = q, categoryId = category); viewModelScope.launch { refreshInside() } }
    fun filterBookings(date: String?) { _state.value = _state.value.copy(bookingDate=date?.takeIf{it.isNotBlank()}); viewModelScope.launch { refreshInside() } }
    fun book(serviceId: Long, scheduledAt: String, address: String, notes: String) = act {
        val s = requireSession(); client.service.book(client.auth(s), mapOf("serviceId" to serviceId,"scheduledAt" to scheduledAt,"address" to address,"notes" to notes)); refreshInside("Booking request sent")
    }
    fun providerSave(title: String, description: String, categoryId: Long, price: Double, id: Long? = null) = act {
        val s=requireSession(); val body=mapOf("title" to title,"description" to description,"categoryId" to categoryId,"price" to price)
        if(id==null) client.service.addService(client.auth(s),body) else client.service.updateService(client.auth(s),id,body); refreshInside("Service saved")
    }
    fun providerDelete(id: Long) = act { val s=requireSession(); client.service.deleteService(client.auth(s),id); refreshInside("Service removed") }
    fun profileSave(description: String, rate: Double, availability: String, contact: String) = act {
        val s=requireSession(); _state.value=_state.value.copy(profile=client.service.updateProfile(client.auth(s),mapOf("description" to description,"hourlyRate" to rate,"availability" to availability,"contact" to contact))); refreshInside("Profile saved")
    }
    fun bookingStatus(id: Long, status: String) = act { val s=requireSession(); client.service.changeBooking(client.auth(s),id,mapOf("status" to status)); refreshInside("Booking updated") }
    fun review(id: Long, rating: Int, comment: String) = act { val s=requireSession(); client.service.review(client.auth(s),id,mapOf("rating" to rating,"comment" to comment)); refreshInside("Review submitted") }
    fun addUser(name: String,email: String,password: String,role: String,phone: String) = act {
        val s=requireSession(); client.service.addUser(client.auth(s),mapOf("name" to name,"email" to email,"password" to password,"role" to role,"phone" to phone)); refreshInside("Account created")
    }
    fun toggleUser(id: Long, active: Boolean) = act { val s=requireSession(); client.service.updateUser(client.auth(s),id,mapOf("active" to !active)); refreshInside("Account updated") }
    fun editUser(id:Long,name:String,email:String,phone:String,role:String,password:String) = act {
        val s=requireSession(); val body=mutableMapOf<String,Any>("name" to name,"email" to email,"phone" to phone,"role" to role); if(password.isNotBlank()) body["password"]=password
        client.service.updateUser(client.auth(s),id,body); refreshInside("Account updated")
    }
    fun addCategory(name: String, description: String) = act { val s=requireSession(); client.service.addCategory(client.auth(s),mapOf("name" to name,"description" to description)); refreshInside("Category added") }
    fun updateCategory(id: Long,name: String,description: String) = act { val s=requireSession(); client.service.updateCategory(client.auth(s),id,mapOf("name" to name,"description" to description,"active" to true)); refreshInside("Category updated") }
    fun deleteCategory(id: Long) = act { val s=requireSession(); client.service.deleteCategory(client.auth(s),id); refreshInside("Category removed") }

    private fun requireSession() = _state.value.session ?: error("Please sign in again")
    private fun act(block: suspend () -> Unit) { viewModelScope.launch { _state.value = _state.value.copy(loading = true, error = null, notice = null); try { block() } catch (e: Exception) { _state.value = _state.value.copy(error = message(e)) } finally { _state.value = _state.value.copy(loading = false) } } }
    private suspend fun refreshInside(notice: String? = null) {
        val s = _state.value.session
        if(s == null) { _state.value = _state.value.copy(loading = false, categories = client.service.categories(), services = client.service.services()); return }
        val auth = client.auth(s)
        val cats = client.service.categories()
        when(s.user["role"].toString()) {
            "CUSTOMER" -> _state.value = _state.value.copy(categories=cats,services=client.service.services(_state.value.search.takeIf{it.isNotBlank()},_state.value.categoryId),bookings=client.service.bookings(auth,date=_state.value.bookingDate),notice=notice)
            "PROVIDER" -> _state.value = _state.value.copy(categories=cats,services=client.service.services(),bookings=client.service.bookings(auth,date=_state.value.bookingDate),profile=client.service.profile(auth),notice=notice)
            "ADMIN" -> _state.value = _state.value.copy(categories=cats,bookings=client.service.bookings(auth,date=_state.value.bookingDate),users=client.service.users(auth),dashboard=client.service.dashboard(auth),notice=notice)
        }
    }
    private suspend fun loadInitialData() { runCatching { refreshInside() }.onFailure { _state.value = _state.value.copy(error = message(it)) } }
    private fun message(e: Throwable): String = when(e) {
        is HttpException -> runCatching { e.response()?.errorBody()?.string()?.take(220) }.getOrNull() ?: "Request failed (${e.code()})"
        else -> e.message?.take(220) ?: "Could not reach the server. Check the backend and API address."
    }
}
