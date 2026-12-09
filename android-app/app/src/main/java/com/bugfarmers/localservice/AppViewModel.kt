package com.bugfarmers.localservice

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import com.google.gson.JsonParser

data class AppState(
    val session: Session? = null, val initializing:Boolean=true, val loading: Boolean = false, val error: String? = null, val offline:Boolean=false,
    val services: List<Map<String, Any>> = emptyList(), val categories: List<Map<String, Any>> = emptyList(), val adminCategories:List<Map<String,Any>> = emptyList(),
    val bookings: List<Map<String, Any>> = emptyList(), val profile: Map<String, Any> = emptyMap(),
    val conversations: List<Map<String,Any>> = emptyList(), val activeConversation: Map<String,Any>? = null, val conversationMessages: List<Map<String,Any>> = emptyList(),
    val users: List<Map<String, Any>> = emptyList(), val dashboard: Map<String, Any> = emptyMap(),
    val providerDetail: Map<String,Any> = emptyMap(), val providerReviews: List<Map<String,Any>> = emptyList(),
    val bookingDetail: Map<String,Any> = emptyMap(),
    val search: String = "", val categoryId: Long? = null, val bookingDate: String? = null,
    val servicePage: Int = 0, val hasMoreServices: Boolean = true, val notice: String? = null
)

private fun Map<String,Any>.longValue(key:String):Long=(this[key] as? Number)?.toLong()?:this[key]?.toString()?.toDoubleOrNull()?.toLong()?:0L

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val client = ApiClient(app)
    private val _state = MutableStateFlow(AppState())
    val state = _state.asStateFlow()
    init { viewModelScope.launch {
        val savedSession=runCatching{client.session()}.getOrNull()
        _state.value = _state.value.copy(session=savedSession,initializing=false,loading=savedSession!=null)
        loadInitialData()
    } }

    fun clearMessages() { _state.value = _state.value.copy(error = null, notice = null) }
    fun login(email: String, password: String) = act {
        val s = client.login(email.trim(), password); client.saveSession(s); _state.value = _state.value.copy(session = s, error = null); refreshInside()
    }
    fun register(name: String, username: String, email: String, phone: String, password: String, role: String) = act {
        val s = client.register(name.trim(), username.trim(), email.trim(), phone.trim(), password, role); client.saveSession(s); _state.value = _state.value.copy(session = s, error = null); refreshInside()
    }
    fun logout() = act { _state.value.session?.let { client.loginOut(it) }; _state.value = AppState(initializing=false,notice = text(R.string.signed_out)) }
    fun updateAccount(name:String,phone:String)=act {
        val s=requireSession()
        val updated=client.service.updateMe(client.auth(s),mapOf("name" to name,"phone" to phone))
        val user=s.user.toMutableMap().apply { put("name",updated["name"]?:name); put("phone",updated["phone"]?:phone) }
        val next=s.copy(user=user);client.saveSession(next);_state.value=_state.value.copy(session=next)
        refreshInside(getApplication<Application>().getString(R.string.profile_saved))
    }
    fun refresh() = act { refreshInside() }
    fun search(q: String, category: Long?) {
        _state.value = _state.value.copy(search = q, categoryId = category, servicePage = 0, hasMoreServices = true, services = emptyList())
        act { refreshInside() }
    }
    fun loadMoreServices() = act {
        val state=_state.value
        val session=requireSession()
        if(!state.hasMoreServices || session.user["role"]!="CUSTOMER") return@act
        val nextPage=state.servicePage+1
        val more=client.service.services(client.auth(session),state.search.trim().takeIf{it.isNotBlank()},state.categoryId,nextPage,20)
        val merged=(_state.value.services+more).distinctBy { it["id"]?.toString() }
        _state.value=_state.value.copy(services=merged,servicePage=nextPage,hasMoreServices=more.size==20)
        client.saveCachedList("services_${session.user["id"]}_${state.categoryId?:0}_${state.search.trim().hashCode()}",merged)
    }
    fun filterBookings(date: String?) = act { _state.value = _state.value.copy(bookingDate=date?.takeIf{it.isNotBlank()}); refreshInside() }
    fun book(serviceId: Long, scheduledAt: String, address: String, notes: String, durationHours:Int) = act {
        val s = requireSession(); client.service.book(client.auth(s), mapOf("serviceId" to serviceId,"scheduledAt" to scheduledAt,"durationHours" to durationHours,"address" to address,"notes" to notes)); refreshInside(text(R.string.booking_request_sent))
    }
    fun providerSave(title: String, description: String, categoryId: Long, price: Double, id: Long? = null) = act {
        val s=requireSession(); val body=mapOf("title" to title,"description" to description,"categoryId" to categoryId,"price" to price)
        if(id==null) client.service.addService(client.auth(s),body) else client.service.updateService(client.auth(s),id,body); refreshInside(text(R.string.service_saved))
    }
    fun providerDelete(id: Long) = act { val s=requireSession(); client.service.deleteService(client.auth(s),id); refreshInside(text(R.string.service_removed)) }
    fun profileSave(name:String,categoryId:Long?,description: String, rate: Double, availabilityStatus:String, availability:String, contact: String,city:String,photoUrl:String) = act {
        val s=requireSession(); val body=mutableMapOf<String,Any>("displayName" to name,"description" to description,"hourlyRate" to rate,"availabilityStatus" to availabilityStatus,"availability" to availability,"contact" to contact,"city" to city,"photoUrl" to photoUrl); if(categoryId!=null)body["categoryId"]=categoryId
        _state.value=_state.value.copy(profile=client.service.updateProfile(client.auth(s),body)); refreshInside(text(R.string.profile_saved))
    }
    fun setAvailability(status:String)=act {
        val session=requireSession();val profile=_state.value.profile
        val body=mutableMapOf<String,Any>(
            "displayName" to (profile["display_name"]?.toString()?:session.user["name"].toString()),
            "description" to (profile["description"]?.toString()?:""),
            "hourlyRate" to ((profile["hourly_rate"] as? Number)?.toDouble()?:0.0),
            "availabilityStatus" to status,
            "availability" to (profile["availability"]?.toString()?:""),
            "contact" to (profile["contact"]?.toString()?:""),
            "city" to (profile["city"]?.toString()?:""),
            "photoUrl" to (profile["photo_url"]?.toString()?:"")
        )
        (profile["category_id"] as? Number)?.toLong()?.let{body["categoryId"]=it}
        client.service.updateProfile(client.auth(session),body);refreshInside(text(R.string.profile_saved))
    }
    fun bookingStatus(id: Long, status: String) = act { val s=requireSession(); client.service.changeBooking(client.auth(s),id,mapOf("status" to status)); refreshInside(text(R.string.booking_updated)) }
    fun cancelBooking(id:Long)=bookingStatus(id,"CANCELLED")
    fun openBooking(id:Long)=act { val s=requireSession(); _state.value=_state.value.copy(bookingDetail=client.service.booking(client.auth(s),id)) }
    fun closeBooking(){_state.value=_state.value.copy(bookingDetail=emptyMap())}
    fun startConversation(bookingId:Long)=act {
        val s=requireSession();val auth=client.auth(s);val conversation=client.service.startConversation(auth,bookingId)
        val messages=client.service.conversationMessages(auth,conversation.longValue("id"));val conversations=client.service.conversations(auth)
        _state.value=_state.value.copy(activeConversation=conversation,conversationMessages=messages,conversations=conversations,bookingDetail=emptyMap())
    }
    fun openConversation(conversation:Map<String,Any>)=act {
        val s=requireSession();val id=conversation.longValue("id");val messages=client.service.conversationMessages(client.auth(s),id)
        val conversations=client.service.conversations(client.auth(s))
        _state.value=_state.value.copy(activeConversation=conversation,conversationMessages=messages,conversations=conversations)
    }
    fun closeConversation(){_state.value=_state.value.copy(activeConversation=null,conversationMessages=emptyList())}
    fun sendMessage(body:String)=act {
        val s=requireSession();val conversation=_state.value.activeConversation?:return@act;val id=conversation.longValue("id");val auth=client.auth(s)
        val message=client.service.sendConversationMessage(auth,id,mapOf("body" to body.trim()))
        val conversations=client.service.conversations(auth)
        _state.value=_state.value.copy(conversationMessages=_state.value.conversationMessages+message,conversations=conversations,activeConversation=conversations.firstOrNull{it.longValue("id")==id}?:conversation)
    }
    fun openProvider(id:Long)=act { val s=requireSession(); _state.value=_state.value.copy(providerDetail=client.service.provider(client.auth(s),id)) }
    fun closeProvider(){_state.value=_state.value.copy(providerDetail=emptyMap())}
    fun review(id: Long, rating: Int, comment: String) = act { val s=requireSession(); client.service.review(client.auth(s),id,mapOf("rating" to rating,"comment" to comment)); refreshInside(text(R.string.review_submitted)) }
    fun addUser(name: String,username:String,email: String,password: String,role: String,phone: String) = act {
        val s=requireSession(); client.service.addUser(client.auth(s),mapOf("name" to name,"username" to username,"email" to email,"password" to password,"role" to role,"phone" to phone)); refreshInside(getApplication<Application>().getString(R.string.account_created))
    }
    fun toggleUser(id: Long, active: Boolean) = act { val s=requireSession(); client.service.updateUser(client.auth(s),id,mapOf("active" to !active)); refreshInside(text(R.string.account_updated)) }
    fun editUser(id:Long,name:String,username:String,email:String,phone:String,role:String,password:String) = act {
        val s=requireSession(); val body=mutableMapOf<String,Any>("name" to name,"username" to username,"email" to email,"phone" to phone,"role" to role); if(password.isNotBlank()) body["password"]=password
        client.service.updateUser(client.auth(s),id,body); refreshInside(text(R.string.account_updated))
    }
    fun addCategory(name: String, description: String, iconKey:String) = act { val s=requireSession(); client.service.addCategory(client.auth(s),mapOf("name" to name,"description" to description,"iconKey" to iconKey)); refreshInside(text(R.string.category_added)) }
    fun updateCategory(id: Long,name: String,description: String,iconKey:String,active:Boolean) = act { val s=requireSession(); client.service.updateCategory(client.auth(s),id,mapOf("name" to name,"description" to description,"iconKey" to iconKey,"active" to active)); refreshInside(text(R.string.category_updated)) }
    fun deleteCategory(id: Long) = act { val s=requireSession(); client.service.deleteCategory(client.auth(s),id); refreshInside(text(R.string.category_removed)) }

    private fun requireSession() = _state.value.session ?: error(text(R.string.please_sign_in_again))
    private fun text(id:Int,vararg args:Any)=getApplication<Application>().getString(id,*args)
    private fun act(block: suspend () -> Unit) { viewModelScope.launch { _state.value = _state.value.copy(loading = true, error = null, notice = null); try { block() } catch (e: Exception) {
        if(e is HttpException && e.code()==401) { client.clearSession(); _state.value=AppState(initializing=false,error=text(R.string.session_expired)) }
        else if(_state.value.offline) _state.value=_state.value.copy(error=null,notice=text(R.string.offline_banner))
        else _state.value = _state.value.copy(error = message(e))
    } finally { _state.value = _state.value.copy(loading = false) } } }
    private suspend fun refreshInside(notice: String? = null) {
        val s = _state.value.session
        if(s == null) { _state.value = _state.value.copy(loading = false, categories = emptyList(), services = emptyList(),offline=false); return }
        val auth = client.auth(s)
        val id=s.user["id"]?.toString().orEmpty()
        val query=_state.value.search.trim()
        val category=_state.value.categoryId
        val servicesKey="services_${id}_${category?:0}_${query.hashCode()}"
        val bookingsKey="bookings_$id"
        val categoriesKey="categories_$id"
        val cachedServices=client.cachedList(servicesKey)
        val cachedBookings=client.cachedList(bookingsKey)
        val cachedCategories=client.cachedList(categoriesKey)
        if(cachedServices!=null||cachedBookings!=null||cachedCategories!=null) _state.value=_state.value.copy(
            categories=cachedCategories?:_state.value.categories,services=cachedServices?:_state.value.services,bookings=cachedBookings?:_state.value.bookings,offline=true)
        val cats = client.service.categories(auth)
        val remoteServices=when(s.user["role"].toString()){
            "CUSTOMER"->client.service.services(auth,query.takeIf{it.isNotBlank()},category,0,20)
            "PROVIDER","ADMIN"->client.service.services(auth)
            else->emptyList()
        }
        val remoteBookings=client.service.bookings(auth,date=_state.value.bookingDate)
        val remoteConversations=if(s.user["role"]=="CUSTOMER"||s.user["role"]=="PROVIDER")client.service.conversations(auth) else emptyList()
        client.saveCachedList(categoriesKey,cats)
        client.saveCachedList(servicesKey,remoteServices)
        client.saveCachedList(bookingsKey,remoteBookings)
        when(s.user["role"].toString()) {
            "CUSTOMER" -> _state.value = _state.value.copy(categories=cats,services=remoteServices,servicePage=0,hasMoreServices=remoteServices.size==20,bookings=remoteBookings,conversations=remoteConversations,dashboard=client.service.customerDashboard(auth),notice=notice,offline=false)
            "PROVIDER" -> {
                val profile=client.service.profile(auth)
                val profileId=(profile["id"] as? Number)?.toLong()?:0L
                val reviews=if(profileId>0)client.service.providerReviews(auth,profileId) else emptyList()
                _state.value = _state.value.copy(categories=cats,services=remoteServices,servicePage=0,hasMoreServices=remoteServices.size==20,bookings=remoteBookings,conversations=remoteConversations,profile=profile,providerReviews=reviews,dashboard=client.service.providerDashboard(auth),notice=notice,offline=false)
            }
            "ADMIN" -> _state.value = _state.value.copy(categories=cats,adminCategories=client.service.adminCategories(auth),services=remoteServices,servicePage=0,hasMoreServices=remoteServices.size==20,bookings=remoteBookings,users=client.service.users(auth),dashboard=client.service.dashboard(auth),notice=notice,offline=false)
        }
    }
    private suspend fun loadInitialData() { runCatching { refreshInside() }.onFailure { if(it is HttpException && it.code()==401){client.clearSession();_state.value=AppState(initializing=false,error=text(R.string.session_expired))} else if(_state.value.offline)_state.value=_state.value.copy(error=null,notice=text(R.string.offline_banner)) else _state.value = _state.value.copy(error = message(it)) } }
    private fun message(e: Throwable): String = when(e) {
        is HttpException -> runCatching {
            val raw=e.response()?.errorBody()?.string().orEmpty(); val json=JsonParser.parseString(raw).asJsonObject
            json.get("message")?.takeIf{it.isJsonPrimitive}?.asString
                ?: json.get("detail")?.takeIf{it.isJsonPrimitive}?.asString
                ?: text(R.string.request_failed,e.code())
        }.getOrNull() ?: text(R.string.request_failed,e.code())
        else -> e.message?.take(220) ?: text(R.string.network_error)
    }
}
