package com.bugfarmers.localservice

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import com.bugfarmers.localservice.ui.theme.AppSpacing
import com.bugfarmers.localservice.ui.theme.LocalServiceBookingTheme
import com.bugfarmers.localservice.ui.theme.StatusAccepted
import com.bugfarmers.localservice.ui.theme.StatusAcceptedText
import com.bugfarmers.localservice.ui.theme.StatusCancelled
import com.bugfarmers.localservice.ui.theme.StatusCancelledText
import com.bugfarmers.localservice.ui.theme.StatusCompleted
import com.bugfarmers.localservice.ui.theme.StatusCompletedText
import com.bugfarmers.localservice.ui.theme.StatusPending
import com.bugfarmers.localservice.ui.theme.StatusPendingText
import com.bugfarmers.localservice.ui.theme.StatusRejected
import com.bugfarmers.localservice.ui.theme.StatusRejectedText
import java.time.OffsetDateTime
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { BookingApp() } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun BookingApp(vm: AppViewModel = viewModel()) = LocalServiceBookingTheme {
    val s by vm.state.collectAsState()
    var selectedService by remember { mutableStateOf<Map<String,Any>?>(null) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<Map<String,Any>?>(null) }
    var editingUser by remember { mutableStateOf<Map<String,Any>?>(null) }
    var categoryEdit by remember { mutableStateOf<Map<String,Any>?>(null) }
    var reviewBooking by remember { mutableStateOf<Map<String,Any>?>(null) }
    if(s.initializing) {
        StartupScreen()
        return@LocalServiceBookingTheme
    }
    if(s.session == null) {
        LoginScreen(s.loading,s.error,{name,username,email,phone,password,role->vm.register(name,username,email,phone,password,role)},{email,password->vm.login(email,password)})
        return@LocalServiceBookingTheme
    }
    val role = s.session!!.user["role"].toString()
    val tabs = when(role) { "ADMIN" -> listOf("Dashboard","Users","Categories","Bookings","Account"); "PROVIDER" -> listOf("Dashboard","Bookings","My services","Account"); else -> listOf("Explore","Bookings","Account") }
    val startTab = tabs.first()
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route ?: startTab.routeKey()
    Scaffold(topBar={ TopAppBar(title={ Column { Text(stringResource(R.string.local_service_booking),fontWeight=FontWeight.Bold); Text(stringResource(R.string.signed_in_as,s.session!!.user["name"].toString(),roleLabel(role)),style=MaterialTheme.typography.labelMedium) } }, actions={ IconButton(onClick={vm.refresh()}) { Icon(Icons.Outlined.Refresh,contentDescription=stringResource(R.string.refresh)) } }) },
        bottomBar={ NavigationBar { tabs.forEach { tab -> val route=tab.routeKey(); NavigationBarItem(selected=currentRoute==route,onClick={navController.navigate(route) { popUpTo(navController.graph.findStartDestination().id) { saveState=true }; launchSingleTop=true; restoreState=true }},icon={Icon(tabIcon(tab),contentDescription=stringResource(tabLabel(tab)))},label={Text(stringResource(tabLabel(tab)))}) } } }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=AppSpacing.screen)) {
            if(s.offline) OfflineBanner()
            s.error?.let { ErrorCard(it) }; s.notice?.let { Text(it,color=MaterialTheme.colorScheme.secondary,modifier=Modifier.padding(AppSpacing.xs)) }
            NavHost(navController=navController,startDestination=startTab.routeKey(),modifier=Modifier.weight(1f)) {
                tabs.forEach { tab -> composable(tab.routeKey()) {
                    Column(Modifier.fillMaxSize()) {
                        when(tab) {
                            "Explore" -> Explore(s,vm,{selectedService=it;vm.openProvider(it.lng("provider_id"))})
                            "Bookings" -> BookingList(s,vm,{reviewBooking=it},{vm.openBooking(it)})
                            "Account" -> Account(s,vm)
                            "My services" -> { ProviderProfile(s,vm); ProviderServices(s,vm,{editing=it;dialog="service"},{dialog="service";editing=null}) }
                            "Dashboard" -> if(role=="ADMIN") AdminOverview(s) else if(role=="PROVIDER") ProviderDashboard(s,vm) else Explore(s,vm,{selectedService=it;vm.openProvider(it.lng("provider_id"))})
                            "Users" -> AdminUsers(s,vm,{dialog="user"},{editingUser=it;dialog="user_edit"})
                            "Categories" -> AdminCategories(s,vm,{categoryEdit=it;dialog="category"},{dialog="category";categoryEdit=null})
                        }
                    }
                } }
            }
        }
    }
    if(selectedService!=null) ServiceDialog(selectedService!!,s,vm,s.providerDetail,{selectedService=null;vm.closeProvider()})
    if(dialog=="service") ServiceEditor(editing,s.categories,{title,desc,cat,price->vm.providerSave(title,desc,cat,price,editing?.lng("id"));dialog=null},{dialog=null})
    if(dialog=="category") CategoryEditor(categoryEdit,{n,d,icon,active-> if(categoryEdit==null)vm.addCategory(n,d,icon) else vm.updateCategory(categoryEdit!!.lng("id"),n,d,icon,active);dialog=null},{dialog=null})
    if(dialog=="user") UserEditor({n,username,e,p,r,phone->vm.addUser(n,username,e,p,r,phone);dialog=null},{dialog=null})
    if(dialog=="user_edit" && editingUser!=null) UserEditEditor(editingUser!!,{n,username,e,phone,r,password->vm.editUser(editingUser!!.lng("id"),n,username,e,phone,r,password);dialog=null;editingUser=null},{dialog=null;editingUser=null})
    if(s.bookingDetail.isNotEmpty()) BookingDetailDialog(s.bookingDetail,role,vm,{vm.closeBooking()},{reviewBooking=s.bookingDetail;vm.closeBooking()})
    if(reviewBooking!=null) ReviewEditor({rating,comment->vm.review(reviewBooking!!.lng("id"),rating,comment);reviewBooking=null},{reviewBooking=null})
}

@Composable private fun StartupScreen(){
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit){visible=true}
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),contentAlignment=Alignment.Center){
        AnimatedVisibility(visible=visible,enter=fadeIn(),exit=fadeOut()){
            Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(AppSpacing.md)){
                Surface(shape=CircleShape,color=MaterialTheme.colorScheme.primaryContainer){Icon(Icons.Outlined.WorkOutline,contentDescription=null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.padding(AppSpacing.lg).size(40.dp))}
                Text(stringResource(R.string.local_service_booking),style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
            }
        }
    }
}

private fun String.routeKey() = lowercase().replace(' ', '_')
@Composable private fun tabLabel(tab: String): Int = when(tab) {
    "Explore" -> R.string.explore
    "Bookings" -> R.string.bookings
    "Account" -> R.string.account
    "Users" -> R.string.users
    "Categories" -> R.string.service_categories
    "Dashboard" -> R.string.dashboard
    else -> R.string.my_services
}
@Composable private fun roleLabel(role: String): String = stringResource(when(role) {
    "ADMIN" -> R.string.role_admin
    "PROVIDER" -> R.string.role_provider
    else -> R.string.role_customer
})
@Composable private fun statusLabel(status: String): String = stringResource(when(status.uppercase()) {
    "PENDING" -> R.string.status_pending
    "ACCEPTED" -> R.string.status_accepted
    "COMPLETED" -> R.string.status_completed
    "REJECTED" -> R.string.status_rejected
    else -> R.string.status_cancelled
})
@Composable private fun availabilityLabel(status: String): String = stringResource(when(status.uppercase()) {
    "AVAILABLE" -> R.string.availability_available
    "BUSY" -> R.string.availability_busy
    else -> R.string.availability_offline
})
private fun tabIcon(tab: String) = when(tab) {
    "Explore" -> Icons.Outlined.Explore
    "Bookings" -> Icons.AutoMirrored.Outlined.EventNote
    "Account" -> Icons.Outlined.AccountCircle
    "Users" -> Icons.Outlined.People
    "Categories" -> Icons.Outlined.Category
    "Dashboard" -> Icons.Outlined.Dashboard
    else -> Icons.Outlined.WorkOutline
}

@Composable private fun LoginScreen(loading:Boolean,error:String?,register:(String,String,String,String,String,String)->Unit,login:(String,String)->Unit) {
    var isRegister by remember { mutableStateOf(false) }; var name by remember{mutableStateOf("")}; var username by remember{mutableStateOf("")}; var email by remember{mutableStateOf("")}; var phone by remember{mutableStateOf("")}; var password by remember{mutableStateOf("")}; var confirmPassword by remember{mutableStateOf("")}; var role by remember{mutableStateOf("CUSTOMER")}
    val validEmail=email.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")); val validUsername=username.matches(Regex("[a-zA-Z0-9_.-]{3,60}")); val passwordWithinBcryptLimit=password.toByteArray(Charsets.UTF_8).size<=72; val validPassword=password.isNotEmpty()&&passwordWithinBcryptLimit
    Box(Modifier.fillMaxSize().padding(20.dp),contentAlignment=Alignment.Center) { Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge,elevation=CardDefaults.cardElevation(4.dp)) { Column(Modifier.padding(24.dp).verticalScroll(rememberScrollState()).imePadding(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.find_trusted_local_help),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold); Text(stringResource(R.string.book_reliable_services_near_you))
        if(isRegister) {
            Field(stringResource(R.string.full_name),name,{name=it}); Field(stringResource(R.string.username),username,{username=it}); Field(stringResource(R.string.phone_optional),phone,{phone=it})
            Text(stringResource(R.string.i_need_services_or_i_offer_services),style=MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { FilterChip(selected=role=="CUSTOMER",onClick={role="CUSTOMER"},label={Text(stringResource(R.string.i_need_services))}); FilterChip(selected=role=="PROVIDER",onClick={role="PROVIDER"},label={Text(stringResource(R.string.i_offer_services))}) }
        }
        Field(stringResource(R.string.email_or_username),email,{email=it}); Field(stringResource(R.string.password),password,{password=it},password=true)
        if (isRegister) {
            PasswordRule(stringResource(R.string.at_least_1_character), password.isNotEmpty())
            PasswordRule(stringResource(R.string.password_length_limit), passwordWithinBcryptLimit)
            Text(stringResource(R.string.development_mode_any_non_empty_password_is_accepted), style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
            Field(stringResource(R.string.confirm_password),confirmPassword,{confirmPassword=it},password=true)
            PasswordRule(stringResource(R.string.passwords_match),confirmPassword.isNotEmpty()&&confirmPassword==password)
        }
        error?.let { ErrorCard(it) }
        val canRegister=name.isNotBlank()&&validUsername&&validEmail&&validPassword&&confirmPassword==password
        Button(onClick={if(isRegister)register(name,username,email,phone,password,role) else login(email,password)},enabled=!loading && (!isRegister || canRegister),modifier=Modifier.fillMaxWidth()) { Text(stringResource(if(loading)R.string.please_wait else if(isRegister)R.string.create_account else R.string.sign_in)) }
        TextButton(onClick={isRegister=!isRegister}) { Text(stringResource(if(isRegister)R.string.already_have_account_sign_in else R.string.new_here_create_account)) }
    } } }
}

@Composable private fun PasswordRule(label:String, satisfied:Boolean) {
    Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(stringResource(if(satisfied)R.string.check_password_rule else R.string.unmet_password_rule), color=if(satisfied) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error, fontWeight=FontWeight.Bold)
        Text(label, color=MaterialTheme.colorScheme.onSurfaceVariant, style=MaterialTheme.typography.bodySmall)
    }
}

@Composable private fun Explore(s:AppState,vm:AppViewModel,onSelect:(Map<String,Any>)->Unit) {
    var query by remember { mutableStateOf(s.search) }
    val listState=rememberLazyListState()
    LaunchedEffect(query,s.categoryId) { kotlinx.coroutines.delay(400); if(query!=s.search)vm.search(query,s.categoryId) }
    LaunchedEffect(listState,s.services.size,s.hasMoreServices,s.loading,s.error) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .distinctUntilChanged()
            .collectLatest { lastVisible ->
                if(s.services.isNotEmpty() && s.hasMoreServices && !s.loading && s.error==null && lastVisible>=s.services.size-2) vm.loadMoreServices()
            }
    }
    Column(Modifier.fillMaxSize()) {
        Text(stringResource(R.string.greeting_hi,s.session?.user?.get("name")?.toString()?.substringBefore(' ').orEmpty()),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=12.dp))
        Text(stringResource(R.string.what_service_do_you_need_today),color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(bottom=10.dp))
        OutlinedTextField(query,{query=it},modifier=Modifier.fillMaxWidth(),label={Text(stringResource(R.string.search_plumbers_cleaners_tutors))},singleLine=true,trailingIcon={if(query.isNotBlank())IconButton(onClick={query="";vm.search("",s.categoryId)}){Icon(Icons.Outlined.Close,contentDescription=stringResource(R.string.clear_search))}})
        LazyRow(contentPadding=PaddingValues(start=AppSpacing.xxs,end=AppSpacing.md,top=AppSpacing.xs,bottom=AppSpacing.xs),horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)) {
            item { FilterChip(selected=s.categoryId==null,onClick={vm.search(query,null)},label={Text(stringResource(R.string.all))}) }
            items(s.categories) { c-> FilterChip(selected=s.categoryId==c.lng("id"),onClick={vm.search(query,c.lng("id"))},label={Text(c["name"].toString())}) }
        }
        when {
            s.services.isEmpty() && s.loading -> Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)){repeat(3){LoadingPlaceholder()}}
            s.services.isEmpty() -> Box(Modifier.weight(1f),contentAlignment=Alignment.Center){EmptyState(stringResource(R.string.no_services_found),stringResource(R.string.try_another_search_or_category),stringResource(R.string.clear_filters)){query="";vm.search("",null)}}
            else -> PullToRefreshBox(modifier=Modifier.weight(1f),isRefreshing=s.loading,onRefresh=vm::refresh) {
                LazyColumn(state=listState,contentPadding=PaddingValues(bottom=AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
                    items(s.services){ item -> Card(onClick={onSelect(item)},modifier=Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)) {
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
                                ProviderAvatar(item["photo_url"]?.toString(),item["provider"].toString(),48.dp)
                                Column(Modifier.weight(1f)) { Text(item["title"].toString(),fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium); Text(stringResource(R.string.service_by_provider,item["category"].toString(),item["provider"].toString()),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.secondary) }
                                Text(stringResource(R.string.price_per_hour,item.money("price")),color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
                            }
                            Text(item["description"].toString(),maxLines=2)
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                                Column(verticalArrangement=Arrangement.spacedBy(AppSpacing.xxs)) {
                                    Text(stringResource(R.string.rating_review_count,item.dec("rating").oneDecimal(),item["review_count"]?:0),style=MaterialTheme.typography.labelMedium)
                                    val city=item["city"]?.toString().orEmpty()
                                    if(city.isNotBlank())Text(stringResource(R.string.city_value,city),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(stringResource(R.string.availability_value,availabilityLabel(item["availability_status"]?.toString().orEmpty())),style=MaterialTheme.typography.labelMedium,color=if(item["availability_status"]=="AVAILABLE")MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary)
                                }
                                TextButton(onClick={onSelect(item)}){Text(stringResource(R.string.book_service))}
                            }
                        }
                    } }
                    if(s.hasMoreServices) item { Box(Modifier.fillMaxWidth().padding(AppSpacing.sm),contentAlignment=Alignment.Center){CircularProgressIndicator(Modifier.size(24.dp),strokeWidth=2.dp)} }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun ServiceDialog(item:Map<String,Any>,s:AppState,vm:AppViewModel,provider:Map<String,Any>,close:()->Unit) {
    val nairobi=ZoneId.of("Africa/Nairobi")
    var date by remember { mutableStateOf(LocalDate.now(nairobi).plusDays(1)) }; var time by remember { mutableStateOf(LocalTime.of(10,0)) }; var duration by remember { mutableIntStateOf(1) }
    var address by remember { mutableStateOf("") }; var notes by remember{mutableStateOf("")}; var showDate by remember{mutableStateOf(false)}; var showTime by remember{mutableStateOf(false)}
    val dateState=rememberDatePickerState(initialSelectedDateMillis=date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    val timeState=rememberTimePickerState(initialHour=10,initialMinute=0,is24Hour=true)
    val currentProvider=if(provider.isNotEmpty())provider else item
    val providerAvailable=currentProvider["availability_status"]=="AVAILABLE"
    val futureSlot=date.atTime(time).atZone(nairobi).isAfter(java.time.ZonedDateTime.now(nairobi))
    val providerName=provider["display_name"]?.toString()?.takeIf{it.isNotBlank()}?:item["provider"].toString()
    val reviews=provider["reviews"] as? List<*> ?: emptyList<Any>()
    AlertDialog(onDismissRequest=close,title={Text(stringResource(R.string.book_service_title,item["title"].toString()))},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.sm)){
            ProviderAvatar(provider["photo_url"]?.toString()?:item["photo_url"]?.toString(),providerName,64.dp)
            Column { Text(providerName,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium);Text(stringResource(R.string.service_by_provider,item["category"].toString(),providerName),color=MaterialTheme.colorScheme.secondary) }
        }
        Text(item["description"].toString())
        val providerDescription=provider["description"]?.toString().orEmpty()
        if(providerDescription.isNotBlank())Text(providerDescription,color=MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(R.string.service_hourly_price,item["category"].toString(),providerName,item.money("price")))
        Text(stringResource(R.string.rating_review_count,provider["avg_rating"]?:item.dec("rating").oneDecimal(),provider["review_count"]?:item["review_count"]?:0))
        provider["city"]?.toString()?.takeIf{it.isNotBlank()}?.let{Text(stringResource(R.string.city_value,it))}
        provider["contact"]?.toString()?.takeIf{it.isNotBlank()}?.let{Text(stringResource(R.string.contact_value,it))}
        if(!providerAvailable)Text(stringResource(R.string.provider_unavailable),color=MaterialTheme.colorScheme.error)
        if(provider.isEmpty())Text(stringResource(R.string.loading_provider_details),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        if(reviews.isNotEmpty()){
            Text(stringResource(R.string.provider_reviews),style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold)
            reviews.take(5).filterIsInstance<Map<String,Any>>().forEach { review ->
                Column(verticalArrangement=Arrangement.spacedBy(AppSpacing.xxs)){
                    Text(stringResource(R.string.review_rating_and_customer,review["rating"]?:"",review["customer"]?:""),style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.SemiBold)
                    review["comment"]?.toString()?.takeIf{it.isNotBlank()}?.let{Text(it,style=MaterialTheme.typography.bodySmall)}
                }
            }
        }
        if(!providerAvailable)Text(stringResource(R.string.provider_unavailable),color=MaterialTheme.colorScheme.error)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(onClick={showDate=true},modifier=Modifier.weight(1f)){Text(date.format(DateTimeFormatter.ofPattern("dd MMM yyyy",Locale.getDefault())))};OutlinedButton(onClick={showTime=true},modifier=Modifier.weight(1f)){Text(time.format(DateTimeFormatter.ofPattern("hh:mm a",Locale.getDefault())))}}
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){Text(stringResource(R.string.duration),modifier=Modifier.weight(1f));OutlinedButton(onClick={duration=(duration-1).coerceAtLeast(1)}){Text(stringResource(R.string.decrease))};Text(stringResource(R.string.hour_abbreviation,duration));OutlinedButton(onClick={duration=(duration+1).coerceAtMost(8)}){Text(stringResource(R.string.increase))}}
        Field(stringResource(R.string.service_address),address,{address=it}); Field(stringResource(R.string.notes_optional),notes,{notes=it},singleLine=false)
        Text(stringResource(R.string.estimated_total,"%.2f".format(item.dec("price")*duration)),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
    }},confirmButton={Button(onClick={val scheduled=date.atTime(time).atZone(nairobi).toOffsetDateTime().toString();vm.book(item.lng("id"),scheduled,address,notes,duration);close()},enabled=address.isNotBlank()&&futureSlot&&providerAvailable){Text(stringResource(R.string.confirm_booking))}},dismissButton={TextButton(onClick=close){Text(stringResource(R.string.close))}})
    if(showDate) DatePickerDialog(onDismissRequest={showDate=false},confirmButton={TextButton(onClick={dateState.selectedDateMillis?.let{date=Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()};showDate=false}){Text(stringResource(R.string.ok))}},dismissButton={TextButton(onClick={showDate=false}){Text(stringResource(R.string.cancel))}}){DatePicker(state=dateState)}
    if(showTime) AlertDialog(onDismissRequest={showTime=false},title={Text(stringResource(R.string.choose_a_time))},text={TimePicker(state=timeState)},confirmButton={TextButton(onClick={time=LocalTime.of(timeState.hour,timeState.minute);showTime=false}){Text(stringResource(R.string.ok))}},dismissButton={TextButton(onClick={showTime=false}){Text(stringResource(R.string.cancel))}})
}

@Composable private fun ColumnScope.BookingList(s:AppState,vm:AppViewModel,onReview:(Map<String,Any>)->Unit,onOpen:(Long)->Unit) {
    var filter by remember { mutableStateOf("All") }
    var date by remember { mutableStateOf(s.bookingDate.orEmpty()) }
    var cancelTarget by remember{mutableStateOf<Map<String,Any>?>(null)}
    Text(stringResource(R.string.your_bookings),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=10.dp))
    Row(verticalAlignment=Alignment.CenterVertically){ OutlinedTextField(date,{date=it},modifier=Modifier.weight(1f),label={Text(stringResource(R.string.date_filter_yyyy_mm_dd))},singleLine=true); TextButton(onClick={vm.filterBookings(date)}){Text(stringResource(R.string.apply))} }
    LazyRow(contentPadding=PaddingValues(horizontal=4.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)) { items(listOf("All","PENDING","ACCEPTED","COMPLETED","CANCELLED","REJECTED")){ f->FilterChip(selected=filter==f,onClick={filter=f},label={Text(if(f=="All")stringResource(R.string.all) else statusLabel(f))}) } }
    val role=s.session?.user?.get("role").toString()
    val items=s.bookings.filter{filter=="All"||it["status"]==filter}
    if(items.isEmpty()) EmptyState(stringResource(R.string.no_bookings_yet),stringResource(if(role=="CUSTOMER")R.string.customer_booking_empty else R.string.provider_booking_empty))
    LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(bottom=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) { items(items){ b-> Card(onClick={onOpen(b.lng("id"))},modifier=Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Text(b["service"].toString(),fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
        Text(stringResource(if(role=="PROVIDER")R.string.customer_name else R.string.provider_name,if(role=="PROVIDER")b["customer"].toString() else b["provider"].toString()))
        Text(formatDateTime(b["scheduled_at"])); Text(b["address"].toString()); Text(stringResource(R.string.price_total_value,b.money("total_price"))); StatusBadge(b["status"].toString())
        if(role=="PROVIDER" && b["status"]=="PENDING") Row { TextButton(onClick={vm.bookingStatus(b.lng("id"),"ACCEPTED")}){Text(stringResource(R.string.accept))}; TextButton(onClick={vm.bookingStatus(b.lng("id"),"REJECTED")}){Text(stringResource(R.string.decline))} }
        if(role=="PROVIDER" && b["status"]=="ACCEPTED") Button(onClick={vm.bookingStatus(b.lng("id"),"COMPLETED")}){Text(stringResource(R.string.mark_complete))}
        if(role=="CUSTOMER" && b["status"]=="COMPLETED" && b["reviewed"]!=true) TextButton(onClick={onReview(b)}){Text(stringResource(R.string.rate_this_service))}
        if(role=="CUSTOMER" && canCustomerCancel(b["status"].toString(),b["scheduled_at"])) TextButton(onClick={cancelTarget=b}){Text(stringResource(R.string.cancel_booking))}
    } } } }
    cancelTarget?.let{booking->AlertDialog(onDismissRequest={cancelTarget=null},title={Text(stringResource(R.string.cancel_booking))},text={Text(stringResource(R.string.confirm_cancel_booking))},confirmButton={Button(onClick={cancelTarget=null;vm.cancelBooking(booking.lng("id"))},colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.error)){Text(stringResource(R.string.cancel_booking))}},dismissButton={TextButton(onClick={cancelTarget=null}){Text(stringResource(R.string.close))}})}
}

@Composable private fun BookingDetailDialog(item:Map<String,Any>,role:String,vm:AppViewModel,close:()->Unit,onReview:()->Unit){
    val history=item["history"] as? List<*> ?: emptyList<Any>()
    var confirmCancel by remember{mutableStateOf(false)}
    AlertDialog(onDismissRequest=close,title={Text(stringResource(R.string.booking_details))},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
        Text(item["service"].toString(),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold);Text(stringResource(R.string.service_by_provider,item["category"].toString(),item["provider"].toString()));Text(stringResource(R.string.customer_name,item["customer"].toString()));Text(formatDateTime(item["scheduled_at"]));Text(stringResource(R.string.duration_total_price,item["duration_hours"].toString(),item.money("total_price")));Text(stringResource(R.string.address_value,item["address"].toString()));if(!item["notes"].toString().isNullOrBlank())Text(stringResource(R.string.notes_value,item["notes"].toString()));StatusBadge(item["status"].toString());Text(stringResource(R.string.status_history),fontWeight=FontWeight.Bold);history.filterIsInstance<Map<String,Any>>().forEach{Text(stringResource(R.string.status_history_entry,statusLabel(it["status"].toString()),formatDateTime(it["changed_at"]))) }
    }},confirmButton={Row{if(role=="CUSTOMER"&&canCustomerCancel(item["status"].toString(),item["scheduled_at"]))TextButton(onClick={confirmCancel=true}){Text(stringResource(R.string.cancel))};if(role=="PROVIDER"&&item["status"]=="PENDING"){TextButton(onClick={vm.bookingStatus(item.lng("id"),"REJECTED");close()}){Text(stringResource(R.string.decline))};Button(onClick={vm.bookingStatus(item.lng("id"),"ACCEPTED");close()}){Text(stringResource(R.string.accept))}};if(role=="PROVIDER"&&item["status"]=="ACCEPTED")Button(onClick={vm.bookingStatus(item.lng("id"),"COMPLETED");close()}){Text(stringResource(R.string.complete))};if(role=="CUSTOMER"&&item["status"]=="COMPLETED"&&item["reviewed"]!=true)TextButton(onClick=onReview){Text(stringResource(R.string.review))};TextButton(onClick=close){Text(stringResource(R.string.close))}}})
    if(confirmCancel)AlertDialog(onDismissRequest={confirmCancel=false},title={Text(stringResource(R.string.cancel_booking))},text={Text(stringResource(R.string.confirm_cancel_booking))},confirmButton={Button(onClick={confirmCancel=false;vm.cancelBooking(item.lng("id"));close()},colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.error)){Text(stringResource(R.string.cancel_booking))}},dismissButton={TextButton(onClick={confirmCancel=false}){Text(stringResource(R.string.close))}})
}

@Composable private fun ColumnScope.ProviderServices(s:AppState,vm:AppViewModel,onEdit:(Map<String,Any>)->Unit,onAdd:()->Unit) {
    var removeTarget by remember{mutableStateOf<Map<String,Any>?>(null)}
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){Text(stringResource(R.string.my_services),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Button(onClick=onAdd){Text(stringResource(R.string.add_service))}}
    if(s.services.isEmpty()) EmptyState(stringResource(R.string.your_business_starts_here),stringResource(R.string.no_service_empty_detail))
    LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm),contentPadding=PaddingValues(bottom=AppSpacing.md)){items(s.services.filter{it.lng("provider_id")==s.session?.user?.lng("id")}) { item->Card(Modifier.fillMaxWidth()){Column(Modifier.padding(AppSpacing.md)){Text(item["title"].toString(),fontWeight=FontWeight.Bold);Text(stringResource(R.string.category_and_price,item["category"].toString(),item.money("price")));Row{TextButton(onClick={onEdit(item)}){Text(stringResource(R.string.edit))};TextButton(onClick={removeTarget=item}){Text(stringResource(R.string.remove))}}}}}}
    removeTarget?.let{item->AlertDialog(onDismissRequest={removeTarget=null},title={Text(stringResource(R.string.remove))},text={Text(stringResource(R.string.confirm_remove_service))},confirmButton={Button(onClick={removeTarget=null;vm.providerDelete(item.lng("id"))},colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.error)){Text(stringResource(R.string.remove))}},dismissButton={TextButton(onClick={removeTarget=null}){Text(stringResource(R.string.cancel))}})}
}

@Composable private fun ProviderProfile(s:AppState,vm:AppViewModel) {
    var name by remember(s.profile){mutableStateOf(s.profile["display_name"]?.toString()?.takeIf{it!="null"}?:s.session?.user?.get("name")?.toString().orEmpty())}
    var category by remember(s.profile){mutableStateOf(s.profile["category_id"]?.let{(it as? Number)?.toLong()?.toString()}?:"")}
    var desc by remember(s.profile){mutableStateOf(s.profile["description"]?.toString()?.takeIf{it!="null"}?:"")}; var rate by remember(s.profile){mutableStateOf(s.profile.money("hourly_rate"))}; var available by remember(s.profile){mutableStateOf(s.profile["availability"]?.toString()?.takeIf{it!="null"}?:"")};var contact by remember(s.profile){mutableStateOf(s.profile["contact"]?.toString()?.takeIf{it!="null"}?:"")};var city by remember(s.profile){mutableStateOf(s.profile["city"]?.toString()?.takeIf{it!="null"}?:"")};var photo by remember(s.profile){mutableStateOf(s.profile["photo_url"]?.toString()?.takeIf{it!="null"}?:"")};var availabilityStatus by remember(s.profile){mutableStateOf(s.profile["availability_status"]?.toString()?.takeIf{it!="null"}?:"AVAILABLE")}
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.provider_profile),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
        Field(stringResource(R.string.display_name),name,{name=it}); Text(stringResource(R.string.service_category)); LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){items(s.categories){c->FilterChip(selected=category==c.lng("id").toString(),onClick={category=c.lng("id").toString()},label={Text(c["name"].toString())})}}
        Field(stringResource(R.string.about_your_service),desc,{desc=it},false); Field(stringResource(R.string.hourly_rate),rate,{rate=it}); Field(stringResource(R.string.city),city,{city=it}); Field(stringResource(R.string.contact_phone),contact,{contact=it}); Field(stringResource(R.string.photo_url_optional),photo,{photo=it})
        Text(stringResource(R.string.availability)); Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("AVAILABLE","BUSY","OFFLINE").forEach{FilterChip(selected=availabilityStatus==it,onClick={availabilityStatus=it},label={Text(availabilityLabel(it))})}}
        Field(stringResource(R.string.working_hours),available,{available=it})
        Button(onClick={vm.profileSave(name,category.toLongOrNull(),desc,rate.toDoubleOrNull()?:0.0,availabilityStatus,available,contact,city,photo)},enabled=name.isNotBlank()&&category.toLongOrNull()!=null&&(rate.toDoubleOrNull()?:-1.0)>=0,modifier=Modifier.fillMaxWidth()){Text(stringResource(if(s.loading)R.string.saving else R.string.save_provider_profile))}
    }
}

@Composable private fun ProviderDashboard(s:AppState,vm:AppViewModel){
    val d=s.dashboard
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
        Text(stringResource(R.string.provider_dashboard),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=AppSpacing.xs))
        Text(stringResource(R.string.availability),style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold)
        Row(horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
            listOf("AVAILABLE","BUSY","OFFLINE").forEach{status->FilterChip(selected=s.profile["availability_status"]==status,onClick={if(s.profile["category_id"]!=null)vm.setAvailability(status)},enabled=!s.loading,label={Text(availabilityLabel(status))})}
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)){Metric(stringResource(R.string.pending),d["pending"],Modifier.weight(1f));Metric(stringResource(R.string.accepted),d["accepted"],Modifier.weight(1f))}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)){Metric(stringResource(R.string.completed),d["completed"],Modifier.weight(1f));Metric(stringResource(R.string.earnings),d["earnings"]?.let{stringResource(R.string.earnings_value,it.toString())},Modifier.weight(1f))}
        Text(stringResource(R.string.average_rating_value,d["avgRating"]?:"0.0"),modifier=Modifier.padding(vertical=AppSpacing.xs))
        val upcoming=d["upcoming"] as? List<*> ?: emptyList<Any>()
        LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs),contentPadding=PaddingValues(bottom=AppSpacing.md)){
            item{Text(stringResource(R.string.upcoming_bookings),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)}
            if(upcoming.isEmpty())item{EmptyState(stringResource(R.string.no_upcoming_bookings),stringResource(R.string.no_upcoming_bookings_detail))}
            items(upcoming.filterIsInstance<Map<String,Any>>()){b->Card(Modifier.fillMaxWidth()){Column(Modifier.padding(AppSpacing.md)){Text(b["service"].toString(),fontWeight=FontWeight.Bold);Text(stringResource(R.string.customer_and_datetime,b["customer"].toString(),formatDateTime(b["scheduled_at"])));StatusBadge(b["status"].toString())}}}
            item{Text(stringResource(R.string.profile_reviews),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=AppSpacing.md))}
            if(s.providerReviews.isEmpty())item{Text(stringResource(R.string.no_reviews_yet),color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(vertical=AppSpacing.sm))}
            items(s.providerReviews){review->Card(Modifier.fillMaxWidth()){Column(Modifier.padding(AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.xxs)){
                Text(stringResource(R.string.review_rating_and_customer,review["rating"]?:"",review["customer"]?:""),fontWeight=FontWeight.SemiBold)
                review["comment"]?.toString()?.takeIf{it.isNotBlank()}?.let{Text(it)}
                review["created_at"]?.let{Text(formatDateTime(it),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
            }}}
        }
    }
}

@Composable private fun Account(s:AppState,vm:AppViewModel){
    val user=s.session?.user.orEmpty()
    var name by remember(user["name"]){mutableStateOf(user["name"]?.toString().orEmpty())}
    var phone by remember(user["phone"]){mutableStateOf(user["phone"]?.toString().orEmpty())}
    var confirmSignOut by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top=AppSpacing.sm),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)){
        Text(stringResource(R.string.account),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
        Card(Modifier.fillMaxWidth()){Column(Modifier.padding(AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
            ProviderAvatar(null,name,56.dp)
            Text(name,style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.SemiBold)
            Text(user["email"]?.toString().orEmpty(),color=MaterialTheme.colorScheme.onSurfaceVariant)
            AssistChip(onClick={},label={Text(roleLabel(user["role"]?.toString().orEmpty()))})
        }}
        Text(stringResource(R.string.edit_profile),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
        Field(stringResource(R.string.full_name),name,{name=it})
        Field(stringResource(R.string.phone),phone,{phone=it})
        Button(onClick={vm.updateAccount(name,phone)},enabled=name.isNotBlank()&&!s.loading,modifier=Modifier.fillMaxWidth()){Text(stringResource(if(s.loading)R.string.saving else R.string.save_changes))}
        Button(onClick={confirmSignOut=true},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.error)){Text(stringResource(R.string.sign_out))}
    }
    if(confirmSignOut)AlertDialog(onDismissRequest={confirmSignOut=false},title={Text(stringResource(R.string.confirm_sign_out_title))},text={Text(stringResource(R.string.confirm_sign_out_message))},confirmButton={Button(onClick={confirmSignOut=false;vm.logout()}){Text(stringResource(R.string.sign_out))}},dismissButton={TextButton(onClick={confirmSignOut=false}){Text(stringResource(R.string.cancel))}})
}

@Composable private fun AdminOverview(s:AppState){
    val d=s.dashboard
    val categories=(d["byCategory"] as? List<*>)?.filterIsInstance<Map<String,Any>>().orEmpty()
    val statuses=(d["bookingsByStatus"] as? List<*>)?.filterIsInstance<Map<String,Any>>().orEmpty()
    val top=(d["topProviders"] as? List<*>)?.filterIsInstance<Map<String,Any>>().orEmpty()
    val recent=(d["recentBookings"] as? List<*>)?.filterIsInstance<Map<String,Any>>().orEmpty()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)){
        Text(stringResource(R.string.operations_overview),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=AppSpacing.xs))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)){Metric(stringResource(R.string.users),d["users"],Modifier.weight(1f));Metric(stringResource(R.string.providers),d["providers"],Modifier.weight(1f))}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)){Metric(stringResource(R.string.customers),d["customers"],Modifier.weight(1f));Metric(stringResource(R.string.bookings),d["bookings"],Modifier.weight(1f))}
        Text(stringResource(R.string.reports),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=AppSpacing.xs))
        Card(Modifier.fillMaxWidth()){Column(Modifier.padding(AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
            Text(stringResource(R.string.bookings_by_category),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
            val max=categories.maxOfOrNull{it["bookings"].toIntValue()}?:0
            if(categories.isEmpty())Text(stringResource(R.string.no_report_data),color=MaterialTheme.colorScheme.onSurfaceVariant)
            categories.forEach{ReportBar(it["name"].toString(),it["bookings"].toIntValue(),max,MaterialTheme.colorScheme.primary)}
        }}
        Card(Modifier.fillMaxWidth()){Column(Modifier.padding(AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
            Text(stringResource(R.string.bookings_by_status),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
            val max=statuses.maxOfOrNull{it["count"].toIntValue()}?:0
            if(statuses.isEmpty())Text(stringResource(R.string.no_report_data),color=MaterialTheme.colorScheme.onSurfaceVariant)
            statuses.forEach{ReportBar(statusLabel(it["status"].toString()),it["count"].toIntValue(),max,MaterialTheme.colorScheme.tertiary)}
        }}
        Text(stringResource(R.string.top_rated_providers),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=AppSpacing.xs))
        if(top.isEmpty())Text(stringResource(R.string.no_report_data),color=MaterialTheme.colorScheme.onSurfaceVariant)
        top.forEach{provider->Card(Modifier.fillMaxWidth()){Row(Modifier.padding(AppSpacing.md),horizontalArrangement=Arrangement.SpaceBetween){Text(provider["name"].toString(),fontWeight=FontWeight.SemiBold);Text(stringResource(R.string.rating_and_reviews,provider["rating"].toString(),provider["reviews"].toString()))}}}
        Text(stringResource(R.string.recent_bookings),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=AppSpacing.xs))
        if(recent.isEmpty())Text(stringResource(R.string.no_recent_bookings),color=MaterialTheme.colorScheme.onSurfaceVariant)
        recent.forEach{booking->Card(Modifier.fillMaxWidth()){Column(Modifier.padding(AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.xxs)){Text(booking["service"].toString(),fontWeight=FontWeight.SemiBold);Text(stringResource(R.string.customer_and_datetime,booking["customer"].toString(),formatDateTime(booking["scheduled_at"])));StatusBadge(booking["status"].toString())}}}
    }
}

@Composable private fun ReportBar(label:String,value:Int,max:Int,color:Color){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
        Text(label,modifier=Modifier.weight(1f),style=MaterialTheme.typography.bodySmall)
        LinearProgressIndicator(progress={if(max<=0)0f else value.toFloat()/max},modifier=Modifier.weight(1.2f),color=color,trackColor=MaterialTheme.colorScheme.surfaceVariant)
        Text(value.toString(),style=MaterialTheme.typography.labelMedium)
    }
}
private fun Any?.toIntValue()=(this as? Number)?.toInt()?:this?.toString()?.toIntOrNull()?:0
@Composable private fun Metric(label:String,value:Any?,modifier:Modifier=Modifier) { Card(modifier){Column(Modifier.padding(14.dp)){Text(value?.toString()?:"0",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary);Text(label,style=MaterialTheme.typography.labelMedium)}} }
@Composable private fun ColumnScope.AdminUsers(s:AppState,vm:AppViewModel,onAdd:()->Unit,onEdit:(Map<String,Any>)->Unit){
    var search by remember{mutableStateOf("")};var role by remember{mutableStateOf("ALL")}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text(stringResource(R.string.user_accounts),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Button(onClick=onAdd){Text(stringResource(R.string.add))}}
    OutlinedTextField(search,{search=it},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text(stringResource(R.string.search_users))},trailingIcon={if(search.isNotEmpty())IconButton(onClick={search=""}){Icon(Icons.Outlined.Close,contentDescription=stringResource(R.string.clear_search))}})
    LazyRow(horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs),contentPadding=PaddingValues(vertical=AppSpacing.xs)){
        items(listOf("ALL","CUSTOMER","PROVIDER","ADMIN")){filter->FilterChip(selected=role==filter,onClick={role=filter},label={Text(when(filter){"ALL"->stringResource(R.string.all_roles);else->roleLabel(filter)})})}
    }
    val visible=s.users.filter{u->(role=="ALL"||u["role"]==role)&&(search.isBlank()||listOf("name","email","username").any{u[it]?.toString()?.contains(search,true)==true})}
    LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs),contentPadding=PaddingValues(bottom=AppSpacing.md)){
        items(visible){u->Card(Modifier.fillMaxWidth()){Row(Modifier.padding(AppSpacing.md).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
            Column(Modifier.weight(1f)){Text(u["name"].toString(),fontWeight=FontWeight.Bold);Text(u["email"].toString(),style=MaterialTheme.typography.bodySmall);Text(stringResource(R.string.signed_in_as,u["username"].toString(),roleLabel(u["role"].toString())),style=MaterialTheme.typography.labelMedium);Text(stringResource(if(u["active"]==true)R.string.active else R.string.inactive),style=MaterialTheme.typography.labelSmall,color=if(u["active"]==true)MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error)}
            TextButton(onClick={onEdit(u)}){Text(stringResource(R.string.edit))}
            TextButton(onClick={vm.toggleUser(u.lng("id"),u["active"]==true)}){Text(stringResource(if(u["active"]==true)R.string.deactivate else R.string.activate))}
        }}}
        if(visible.isEmpty())item{EmptyState(stringResource(R.string.no_users_found),stringResource(R.string.try_another_search_or_category))}
    }
}
@Composable private fun ColumnScope.AdminCategories(s:AppState,vm:AppViewModel,onEdit:(Map<String,Any>)->Unit,onAdd:()->Unit) {
    var removeTarget by remember{mutableStateOf<Map<String,Any>?>(null)}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text(stringResource(R.string.service_categories),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Button(onClick=onAdd){Text(stringResource(R.string.add))}}
    LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
        items(s.adminCategories){c->Card(Modifier.fillMaxWidth()){Row(Modifier.padding(AppSpacing.md).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
            Column(Modifier.weight(1f)){Text(c["name"].toString(),fontWeight=FontWeight.Bold);Text(c["description"].toString(),color=MaterialTheme.colorScheme.onSurfaceVariant);Text(stringResource(if(c["active"]==true)R.string.active else R.string.inactive),style=MaterialTheme.typography.labelSmall)}
            Switch(checked=c["active"]==true,onCheckedChange={vm.updateCategory(c.lng("id"),c["name"].toString(),c["description"].toString(),c["icon_key"]?.toString()?:"handyman",it)})
            TextButton(onClick={onEdit(c)}){Text(stringResource(R.string.edit))}
            TextButton(onClick={removeTarget=c}){Text(stringResource(R.string.remove))}
        }}}
    }
    removeTarget?.let{category->AlertDialog(onDismissRequest={removeTarget=null},title={Text(stringResource(R.string.remove))},text={Text(stringResource(R.string.confirm_remove_category))},confirmButton={Button(onClick={removeTarget=null;vm.deleteCategory(category.lng("id"))},colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.error)){Text(stringResource(R.string.remove))}},dismissButton={TextButton(onClick={removeTarget=null}){Text(stringResource(R.string.cancel))}})}
}

@Composable private fun ServiceEditor(old:Map<String,Any>?,categories:List<Map<String,Any>>,save:(String,String,Long,Double)->Unit,close:()->Unit) {
    var title by remember{mutableStateOf(old?.get("title")?.toString()?:"")};var desc by remember{mutableStateOf(old?.get("description")?.toString()?:"")};var cat by remember{mutableStateOf(old?.get("category_id")?.toString()?:categories.firstOrNull()?.lng("id")?.toString().orEmpty())};var price by remember{mutableStateOf(old?.money("price")?:"")}
    AlertDialog(onDismissRequest=close,title={Text(stringResource(if(old==null)R.string.publish_service else R.string.edit_service))},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){Field(stringResource(R.string.service_title),title,{title=it});Field(stringResource(R.string.description),desc,{desc=it},false);Text(stringResource(R.string.choose_a_category));categories.forEach{c->FilterChip(selected=cat==c.lng("id").toString(),onClick={cat=c.lng("id").toString()},label={Text(c["name"].toString())})};Field(stringResource(R.string.price),price,{price=it})}},confirmButton={Button(onClick={save(title,desc,cat.toLongOrNull()?:0,price.toDoubleOrNull()?:0.0)}){Text(stringResource(R.string.save))}},dismissButton={TextButton(onClick=close){Text(stringResource(R.string.cancel))}})
}
@Composable private fun CategoryEditor(old:Map<String,Any>?,save:(String,String,String,Boolean)->Unit,close:()->Unit){
    var name by remember{mutableStateOf(old?.get("name")?.toString().orEmpty())};var desc by remember{mutableStateOf(old?.get("description")?.toString().orEmpty())};var icon by remember{mutableStateOf(old?.get("icon_key")?.toString()?:"handyman")};var active by remember{mutableStateOf(old?.get("active")!=false)}
    val icons=listOf("handyman" to R.string.category_icon_general,"plumbing" to R.string.category_icon_plumbing,"electrical_services" to R.string.category_icon_electrical,"cleaning_services" to R.string.category_icon_cleaning,"school" to R.string.category_icon_tutoring,"format_paint" to R.string.category_icon_painting,"carpenter" to R.string.category_icon_carpentry)
    AlertDialog(onDismissRequest=close,title={Text(stringResource(if(old==null)R.string.new_category else R.string.edit_category))},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
        Field(stringResource(R.string.name),name,{name=it});Field(stringResource(R.string.description),desc,{desc=it},false);Text(stringResource(R.string.category_icon),fontWeight=FontWeight.SemiBold)
        LazyRow(horizontalArrangement=Arrangement.spacedBy(AppSpacing.xxs)){items(icons){(key,label)->FilterChip(selected=icon==key,onClick={icon=key},label={Text(stringResource(label))})}}
        if(old!=null)Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)){Text(stringResource(R.string.active));Switch(checked=active,onCheckedChange={active=it})}
    }},confirmButton={Button(onClick={save(name,desc,icon,active)},enabled=name.isNotBlank()){Text(stringResource(R.string.save))}},dismissButton={TextButton(onClick=close){Text(stringResource(R.string.cancel))}})
}
@Composable private fun UserEditor(save:(String,String,String,String,String,String)->Unit,close:()->Unit){
    var name by remember{mutableStateOf("")};var username by remember{mutableStateOf("")};var email by remember{mutableStateOf("")};var password by remember{mutableStateOf("")};var phone by remember{mutableStateOf("")};var role by remember{mutableStateOf("PROVIDER")}
    AlertDialog(onDismissRequest=close,title={Text(stringResource(R.string.create_account))},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
        Field(stringResource(R.string.full_name),name,{name=it});Field(stringResource(R.string.username),username,{username=it});Field(stringResource(R.string.email),email,{email=it});Field(stringResource(R.string.temporary_password),password,{password=it},password=true);if(password.toByteArray(Charsets.UTF_8).size>72)Text(stringResource(R.string.password_length_limit),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall);Field(stringResource(R.string.phone),phone,{phone=it})
        Row(horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)){listOf("PROVIDER","CUSTOMER","ADMIN").forEach{FilterChip(selected=role==it,onClick={role=it},label={Text(roleLabel(it))})}}
    }},confirmButton={Button(onClick={save(name,username,email,password,role,phone)},enabled=name.isNotBlank()&&username.matches(Regex("[a-zA-Z0-9_.-]{3,60}"))&&email.contains("@")&&password.isNotEmpty()&&password.toByteArray(Charsets.UTF_8).size<=72){Text(stringResource(R.string.create))}},dismissButton={TextButton(onClick=close){Text(stringResource(R.string.cancel))}})
}
@Composable private fun UserEditEditor(user:Map<String,Any>,save:(String,String,String,String,String,String)->Unit,close:()->Unit){
    var name by remember{mutableStateOf(user["name"]?.toString().orEmpty())};var username by remember{mutableStateOf(user["username"]?.toString().orEmpty())};var email by remember{mutableStateOf(user["email"]?.toString().orEmpty())};var password by remember{mutableStateOf("")};var phone by remember{mutableStateOf(user["phone"]?.toString().orEmpty())};var role by remember{mutableStateOf(user["role"]?.toString()?:"CUSTOMER")}
    AlertDialog(onDismissRequest=close,title={Text(stringResource(R.string.edit_account))},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
        Field(stringResource(R.string.full_name),name,{name=it});Field(stringResource(R.string.username),username,{username=it});Field(stringResource(R.string.email),email,{email=it});Field(stringResource(R.string.phone),phone,{phone=it});Field(stringResource(R.string.reset_password_leave_blank_to_keep_current),password,{password=it},password=true)
        Row(horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)){listOf("PROVIDER","CUSTOMER","ADMIN").forEach{FilterChip(selected=role==it,onClick={role=it},label={Text(roleLabel(it))})}}
    }},confirmButton={Button(onClick={save(name,username,email,phone,role,password)},enabled=name.isNotBlank()&&username.matches(Regex("[a-zA-Z0-9_.-]{3,60}"))&&email.contains("@")){Text(stringResource(R.string.save_changes))}},dismissButton={TextButton(onClick=close){Text(stringResource(R.string.cancel))}})
}
@Composable private fun ReviewEditor(save:(Int,String)->Unit,close:()->Unit){var rating by remember{mutableIntStateOf(5)};var comment by remember{mutableStateOf("")};AlertDialog(onDismissRequest=close,title={Text(stringResource(R.string.rate_your_booking))},text={Column{Row{(1..5).forEach{FilterChip(selected=rating==it,onClick={rating=it},label={Text(stringResource(R.string.star_rating,it))})}};Field(stringResource(R.string.comment_optional),comment,{comment=it},false)}},confirmButton={Button(onClick={save(rating,comment)}){Text(stringResource(R.string.submit_review))}},dismissButton={TextButton(onClick=close){Text(stringResource(R.string.cancel))}})}

@Suppress("DEPRECATION")
@Composable private fun Field(label:String,value:String,onValue:(String)->Unit,singleLine:Boolean=true,password:Boolean=false){
    var passwordVisible by remember { mutableStateOf(false) }
    OutlinedTextField(value=value,onValueChange=onValue,label={Text(label)},singleLine=singleLine,modifier=Modifier.fillMaxWidth(),
        visualTransformation=if(password&&!passwordVisible)PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon=if(password)({IconButton(onClick={passwordVisible=!passwordVisible}){Icon(if(passwordVisible)Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,contentDescription=stringResource(if(passwordVisible)R.string.hide_password else R.string.show_password))}}) else null)
}
private fun canCustomerCancel(status:String,scheduled:Any?):Boolean=when(status){
    "PENDING"->true
    "ACCEPTED"->runCatching{OffsetDateTime.parse(scheduled.toString()).isAfter(OffsetDateTime.now().plusHours(24))}.getOrDefault(false)
    else->false
}
@Composable private fun ErrorCard(message:String){Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.errorContainer),modifier=Modifier.fillMaxWidth().padding(vertical=4.dp)){Text(message,Modifier.padding(10.dp),color=MaterialTheme.colorScheme.onErrorContainer)} }
@Composable private fun EmptyState(title:String,detail:String,actionLabel:String?=null,onAction:(()->Unit)?=null){
    Column(Modifier.fillMaxWidth().padding(vertical=AppSpacing.xxl),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
        Text(title,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
        Text(detail,color=MaterialTheme.colorScheme.onSurfaceVariant,style=MaterialTheme.typography.bodyMedium)
        if(actionLabel!=null && onAction!=null) OutlinedButton(onClick=onAction,modifier=Modifier.padding(top=AppSpacing.xs)){Text(actionLabel)}
    }
}

@Composable private fun LoadingPlaceholder(){
    Card(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.medium,colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceVariant)){
        Column(Modifier.padding(AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)){
            Surface(Modifier.fillMaxWidth(.62f).height(AppSpacing.md),shape=CircleShape,color=MaterialTheme.colorScheme.outline.copy(alpha=.24f)){}
            Surface(Modifier.fillMaxWidth().height(AppSpacing.sm),shape=CircleShape,color=MaterialTheme.colorScheme.outline.copy(alpha=.18f)){}
            Surface(Modifier.fillMaxWidth(.82f).height(AppSpacing.sm),shape=CircleShape,color=MaterialTheme.colorScheme.outline.copy(alpha=.18f)){}
        }
    }
}

@Composable private fun ProviderAvatar(photoUrl:String?,name:String,size:Dp){
    val initials=name.trim().split(Regex("\\s+")).filter{it.isNotBlank()}.take(2).joinToString(""){it.take(1).uppercase()}.ifBlank{"?"}
    Box(Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){
        if(!photoUrl.isNullOrBlank()) AsyncImage(model=photoUrl,contentDescription=stringResource(R.string.provider_avatar_description,name),contentScale=ContentScale.Crop,modifier=Modifier.fillMaxSize())
        else Text(initials,color=MaterialTheme.colorScheme.onPrimaryContainer,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
    }
}
@Composable private fun StatusBadge(status:String){
    val colors=when(status.uppercase()){
        "PENDING"->StatusPending to StatusPendingText
        "ACCEPTED"->StatusAccepted to StatusAcceptedText
        "COMPLETED"->StatusCompleted to StatusCompletedText
        "REJECTED"->StatusRejected to StatusRejectedText
        else->StatusCancelled to StatusCancelledText
    }
    Surface(color=colors.first,contentColor=colors.second,shape=CircleShape){Text(statusLabel(status),Modifier.padding(horizontal=12.dp,vertical=5.dp),style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.SemiBold)}
}
@Composable private fun OfflineBanner(){Card(Modifier.fillMaxWidth().padding(vertical=AppSpacing.xxs),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.tertiaryContainer)){Text(stringResource(R.string.offline_banner),Modifier.padding(horizontal=AppSpacing.md,vertical=AppSpacing.xs),color=MaterialTheme.colorScheme.onTertiaryContainer,style=MaterialTheme.typography.labelLarge)}}
private fun Map<String,Any>.lng(key:String):Long=(this[key] as? Number)?.toLong()?:this[key]?.toString()?.toDoubleOrNull()?.toLong()?:0L
private fun Map<String,Any>.dec(key:String):Double=(this[key] as? Number)?.toDouble()?:this[key]?.toString()?.toDoubleOrNull()?:0.0
private fun Map<String,Any>.money(key:String):String="%.2f".format(dec(key))
private fun Double.oneDecimal()="%.1f".format(this)
private fun formatDateTime(value:Any?):String=runCatching{OffsetDateTime.parse(value.toString()).atZoneSameInstant(ZoneId.of("Africa/Nairobi")).format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a",Locale.getDefault()))}.getOrDefault(value?.toString().orEmpty())
