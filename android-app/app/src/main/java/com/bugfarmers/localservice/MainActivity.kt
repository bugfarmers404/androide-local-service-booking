package com.bugfarmers.localservice

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.OffsetDateTime

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { BookingApp() } }
}

private val Blue = androidx.compose.ui.graphics.Color(0xFF2457D6)
@Composable private fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = lightColorScheme(primary=Blue, secondary=androidx.compose.ui.graphics.Color(0xFF087E70), background=androidx.compose.ui.graphics.Color(0xFFF6F7FB), surface=androidx.compose.ui.graphics.Color.White), content=content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun BookingApp(vm: AppViewModel = viewModel()) = AppTheme {
    val s by vm.state.collectAsState()
    var selectedTab by remember { mutableStateOf("Explore") }
    var selectedService by remember { mutableStateOf<Map<String,Any>?>(null) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<Map<String,Any>?>(null) }
    var editingUser by remember { mutableStateOf<Map<String,Any>?>(null) }
    var categoryEdit by remember { mutableStateOf<Map<String,Any>?>(null) }
    var reviewBooking by remember { mutableStateOf<Map<String,Any>?>(null) }
    LaunchedEffect(s.session?.user?.get("role")) { selectedTab = when(s.session?.user?.get("role")) { "ADMIN" -> "Overview"; "PROVIDER" -> "My services"; else -> "Explore" } }
    if(s.session == null) {
        LoginScreen(s.loading,s.error,{name,email,phone,password->vm.register(name,email,phone,password)},{email,password->vm.login(email,password)})
        return@AppTheme
    }
    val role = s.session!!.user["role"].toString()
    val tabs = when(role) { "ADMIN" -> listOf("Overview","Accounts","Categories"); "PROVIDER" -> listOf("My services","Bookings","Profile"); else -> listOf("Explore","Bookings","Account") }
    Scaffold(topBar={ TopAppBar(title={ Column { Text("Local Service Booking",fontWeight=FontWeight.Bold); Text("${s.session!!.user["name"]} · ${role.lowercase().replaceFirstChar { it.uppercase() }}",style=MaterialTheme.typography.labelMedium) } }, actions={ TextButton(onClick={vm.refresh()}) { Text("Refresh") } }) },
        bottomBar={ NavigationBar { tabs.forEach { tab -> NavigationBarItem(selected=selectedTab==tab,onClick={selectedTab=tab},icon={},label={Text(tab)}) } } }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=16.dp)) {
            s.error?.let { ErrorCard(it) }; s.notice?.let { Text(it,color=MaterialTheme.colorScheme.secondary,modifier=Modifier.padding(8.dp)) }
            when(selectedTab) {
                "Explore" -> Explore(s,vm,{selectedService=it})
                "Bookings" -> BookingList(s,vm,{reviewBooking=it})
                "Account" -> Account(s,vm)
                "My services" -> ProviderServices(s,vm,{editing=it;dialog="service"},{dialog="service";editing=null})
                "Profile" -> ProviderProfile(s,vm)
                "Overview" -> AdminOverview(s)
                "Accounts" -> AdminUsers(s,vm,{dialog="user"},{editingUser=it;dialog="user_edit"})
                "Categories" -> AdminCategories(s,vm,{categoryEdit=it;dialog="category"},{dialog="category";categoryEdit=null})
            }
        }
    }
    if(selectedService!=null) ServiceDialog(selectedService!!,s,vm,{selectedService=null})
    if(dialog=="service") ServiceEditor(editing,s.categories,{title,desc,cat,price->vm.providerSave(title,desc,cat,price,editing?.lng("id"));dialog=null},{dialog=null})
    if(dialog=="category") CategoryEditor(categoryEdit,{n,d-> if(categoryEdit==null)vm.addCategory(n,d) else vm.updateCategory(categoryEdit!!.lng("id"),n,d);dialog=null},{dialog=null})
    if(dialog=="user") UserEditor({n,e,p,r,phone->vm.addUser(n,e,p,r,phone);dialog=null},{dialog=null})
    if(dialog=="user_edit" && editingUser!=null) UserEditEditor(editingUser!!,{n,e,phone,r,password->vm.editUser(editingUser!!.lng("id"),n,e,phone,r,password);dialog=null;editingUser=null},{dialog=null;editingUser=null})
    if(reviewBooking!=null) ReviewEditor({rating,comment->vm.review(reviewBooking!!.lng("id"),rating,comment);reviewBooking=null},{reviewBooking=null})
}

@Composable private fun LoginScreen(loading:Boolean,error:String?,register:(String,String,String,String)->Unit,login:(String,String)->Unit) {
    var isRegister by remember { mutableStateOf(false) }; var name by remember{mutableStateOf("")}; var email by remember{mutableStateOf("")}; var phone by remember{mutableStateOf("")}; var password by remember{mutableStateOf("")}
    Box(Modifier.fillMaxSize().padding(24.dp),contentAlignment=Alignment.Center) { Card(Modifier.fillMaxWidth(),elevation=CardDefaults.cardElevation(4.dp)) { Column(Modifier.padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text("Find trusted local help",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold); Text("Book reliable services near you.")
        if(isRegister) { Field("Full name",name,{name=it}); Field("Phone (optional)",phone,{phone=it}) }
        Field("Email",email,{email=it}); Field("Password",password,{password=it},true)
        if (isRegister) {
            PasswordRule("At least 1 character", password.isNotEmpty())
            PasswordRule("100 characters or fewer", password.length <= 100)
            Text("Development mode: any non-empty password is accepted.", style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        error?.let { ErrorCard(it) }
        Button(onClick={if(isRegister)register(name,email,phone,password) else login(email,password)},enabled=!loading && (!isRegister || (password.isNotEmpty() && password.length <= 100)),modifier=Modifier.fillMaxWidth()) { Text(if(loading)"Please wait…" else if(isRegister)"Create customer account" else "Sign in") }
        TextButton(onClick={isRegister=!isRegister}) { Text(if(isRegister)"Already have an account? Sign in" else "New here? Create an account") }
    } } }
}

@Composable private fun PasswordRule(label:String, satisfied:Boolean) {
    Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(if(satisfied) "✓" else "×", color=if(satisfied) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error, fontWeight=FontWeight.Bold)
        Text(label, color=MaterialTheme.colorScheme.onSurfaceVariant, style=MaterialTheme.typography.bodySmall)
    }
}

@Composable private fun Explore(s:AppState,vm:AppViewModel,onSelect:(Map<String,Any>)->Unit) {
    var query by remember { mutableStateOf(s.search) }
    Column(Modifier.fillMaxSize()) {
        Text("Discover services",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=8.dp))
        Row(verticalAlignment=Alignment.CenterVertically) { OutlinedTextField(query,{query=it},modifier=Modifier.weight(1f),label={Text("Search providers or services")},singleLine=true); TextButton(onClick={vm.search(query,s.categoryId)}){Text("Search")} }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            FilterChip(selected=s.categoryId==null,onClick={vm.search(query,null)},label={Text("All")})
            s.categories.forEach { c-> FilterChip(selected=s.categoryId==c.lng("id"),onClick={vm.search(query,c.lng("id"))},label={Text(c["name"].toString())}) }
        }
        if(s.services.isEmpty()) EmptyState("No services found", "Try another search or category.")
        LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(bottom=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) { items(s.services){ item -> Card(onClick={onSelect(item)},modifier=Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){ Text(item["title"].toString(),fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium); Text("\$${item.money("price")}",color=Blue,fontWeight=FontWeight.Bold) }
            Text("${item["category"]} · ${item["provider"]}",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.secondary)
            Text(item["description"].toString(),maxLines=2,modifier=Modifier.padding(top=5.dp)); Text("★ ${item.dec("rating").oneDecimal()} (${item["review_count"] ?: 0} reviews)",style=MaterialTheme.typography.labelMedium,modifier=Modifier.padding(top=6.dp))
        } } } }
    }
}

@Composable private fun ServiceDialog(item:Map<String,Any>,s:AppState,vm:AppViewModel,close:()->Unit) {
    var date by remember { mutableStateOf(OffsetDateTime.now().plusDays(1).withMinute(0).withSecond(0).withNano(0).toString()) }; var address by remember { mutableStateOf("") }; var notes by remember{mutableStateOf("")}
    AlertDialog(onDismissRequest=close,title={Text(item["title"].toString())},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(item["description"].toString()); Text("${item["category"]} · ${item["provider"]} · \$${item.money("price")}")
        Text("Average rating ${item.dec("rating").oneDecimal()} / 5")
        Field("Appointment time (ISO, e.g. 2027-01-15T10:00:00+03:00)",date,{date=it}); Field("Service address",address,{address=it}); Field("Notes",notes,{notes=it},singleLine=false)
    }},confirmButton={Button(onClick={vm.book(item.lng("id"),date,address,notes);close()}){Text("Request booking")}},dismissButton={TextButton(onClick=close){Text("Close")}})
}

@Composable private fun ColumnScope.BookingList(s:AppState,vm:AppViewModel,onReview:(Map<String,Any>)->Unit) {
    var filter by remember { mutableStateOf("All") }
    var date by remember { mutableStateOf(s.bookingDate.orEmpty()) }
    Text("Your bookings",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=10.dp))
    Row(verticalAlignment=Alignment.CenterVertically){ OutlinedTextField(date,{date=it},modifier=Modifier.weight(1f),label={Text("Date filter (YYYY-MM-DD)")},singleLine=true); TextButton(onClick={vm.filterBookings(date)}){Text("Apply")} }
    Row(Modifier.horizontalScroll(rememberScrollState())) { listOf("All","PENDING","ACCEPTED","COMPLETED","REJECTED").forEach { f->FilterChip(selected=filter==f,onClick={filter=f},label={Text(f)}) } }
    val role=s.session?.user?.get("role").toString()
    val items=s.bookings.filter{filter=="All"||it["status"]==filter}
    if(items.isEmpty()) EmptyState("No bookings yet",if(role=="CUSTOMER")"Your booking requests will appear here." else "Incoming bookings will appear here.")
    LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(bottom=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) { items(items){ b-> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Text(b["service"].toString(),fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
        Text(if(role=="PROVIDER")"Customer: ${b["customer"]}" else "Provider: ${b["provider"]}")
        Text("${b["scheduled_at"]}" ); Text(b["address"].toString()); StatusBadge(b["status"].toString())
        if(role=="PROVIDER" && b["status"]=="PENDING") Row { TextButton(onClick={vm.bookingStatus(b.lng("id"),"ACCEPTED")}){Text("Accept")}; TextButton(onClick={vm.bookingStatus(b.lng("id"),"REJECTED")}){Text("Decline")} }
        if(role=="PROVIDER" && b["status"]=="ACCEPTED") Button(onClick={vm.bookingStatus(b.lng("id"),"COMPLETED")}){Text("Mark complete")}
        if(role=="CUSTOMER" && b["status"]=="COMPLETED") TextButton(onClick={onReview(b)}){Text("Rate this service")}
    } } } }
}

@Composable private fun ColumnScope.ProviderServices(s:AppState,vm:AppViewModel,onEdit:(Map<String,Any>)->Unit,onAdd:()->Unit) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){Text("My services",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Button(onClick=onAdd){Text("Add service")}}
    if(s.services.isEmpty()) EmptyState("Your business starts here","Publish a service for customers to discover.")
    LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(bottom=16.dp)){items(s.services.filter{it.lng("provider_id")==s.session?.user?.lng("id")}) { item->Card(Modifier.fillMaxWidth()){Column(Modifier.padding(14.dp)){Text(item["title"].toString(),fontWeight=FontWeight.Bold);Text("${item["category"]} · KSh ${item.money("price")}");Row{TextButton(onClick={onEdit(item)}){Text("Edit")};TextButton(onClick={vm.providerDelete(item.lng("id"))}){Text("Remove")}}}}}}
}

@Composable private fun ProviderProfile(s:AppState,vm:AppViewModel) {
    var desc by remember(s.profile){mutableStateOf(s.profile["description"]?.toString()?:"")}; var rate by remember(s.profile){mutableStateOf(s.profile.money("hourly_rate"))}; var available by remember(s.profile){mutableStateOf(s.profile["availability"]?.toString()?:"")};var contact by remember(s.profile){mutableStateOf(s.profile["contact"]?.toString()?:"")}
    Text("Provider profile",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=12.dp)); Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) { Text("${s.session?.user?.get("name")} · ${s.session?.user?.get("email")}");Field("About your service",desc,{desc=it},false);Field("Hourly rate",rate,{rate=it});Field("Availability",available,{available=it});Field("Contact",contact,{contact=it});Button(onClick={vm.profileSave(desc,rate.toDoubleOrNull()?:0.0,available,contact)}){Text("Save profile")}; TextButton(onClick={vm.logout()}){Text("Sign out")} }
}

@Composable private fun Account(s:AppState,vm:AppViewModel) { Column(Modifier.fillMaxSize().padding(top=18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){Text("Account",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Text("${s.session?.user?.get("name")}");Text("${s.session?.user?.get("email")}");Text("Customer");Button(onClick={vm.logout()}){Text("Sign out")}} }

@Composable private fun AdminOverview(s:AppState) {
    val d=s.dashboard; Text("Operations overview",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=12.dp));
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){Metric("Users",d["users"],Modifier.weight(1f));Metric("Providers",d["providers"],Modifier.weight(1f));Metric("Customers",d["customers"],Modifier.weight(1f))}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){Metric("Bookings",d["bookings"],Modifier.weight(1f));Metric("Pending",d["pending"],Modifier.weight(1f))}
    Text("Bookings by category",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=16.dp)); (d["byCategory"] as? List<*>)?.forEach { (it as? Map<*,*>)?.let{m->Text("${m["name"]}: ${m["bookings"]}",modifier=Modifier.padding(5.dp))} }
    Text("Top rated providers",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=12.dp)); (d["topProviders"] as? List<*>)?.forEach { (it as? Map<*,*>)?.let{m->Text("${m["name"]}: ★ ${m["rating"]} · ${m["reviews"]} reviews",modifier=Modifier.padding(5.dp))} }
}
@Composable private fun Metric(label:String,value:Any?,modifier:Modifier=Modifier) { Card(modifier){Column(Modifier.padding(14.dp)){Text(value?.toString()?:"0",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,color=Blue);Text(label,style=MaterialTheme.typography.labelMedium)}} }
@Composable private fun ColumnScope.AdminUsers(s:AppState,vm:AppViewModel,onAdd:()->Unit,onEdit:(Map<String,Any>)->Unit) { Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text("User accounts",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Button(onClick=onAdd){Text("Add")}}; LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)){items(s.users){u->Card(Modifier.fillMaxWidth()){Row(Modifier.padding(12.dp).fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(u["name"].toString(),fontWeight=FontWeight.Bold);Text("${u["email"]} · ${u["role"]}");Text(if(u["active"]==true)"Active" else "Inactive")};TextButton(onClick={onEdit(u)}){Text("Edit")};TextButton(onClick={vm.toggleUser(u.lng("id"),u["active"]==true)}){Text(if(u["active"]==true)"Deactivate" else "Activate")}}}}} }
@Composable private fun ColumnScope.AdminCategories(s:AppState,vm:AppViewModel,onEdit:(Map<String,Any>)->Unit,onAdd:()->Unit) { Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text("Service categories",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Button(onClick=onAdd){Text("Add")}}; LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)){items(s.categories){c->Card(Modifier.fillMaxWidth()){Row(Modifier.padding(12.dp).fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Column(Modifier.weight(1f)){Text(c["name"].toString(),fontWeight=FontWeight.Bold);Text(c["description"].toString())};TextButton(onClick={onEdit(c)}){Text("Edit")};TextButton(onClick={vm.deleteCategory(c.lng("id"))}){Text("Remove")}}}}} }

@Composable private fun ServiceEditor(old:Map<String,Any>?,categories:List<Map<String,Any>>,save:(String,String,Long,Double)->Unit,close:()->Unit) {
    var title by remember{mutableStateOf(old?.get("title")?.toString()?:"")};var desc by remember{mutableStateOf(old?.get("description")?.toString()?:"")};var cat by remember{mutableStateOf(old?.get("category_id")?.toString()?:categories.firstOrNull()?.lng("id")?.toString().orEmpty())};var price by remember{mutableStateOf(old?.money("price")?:"")}
    AlertDialog(onDismissRequest=close,title={Text(if(old==null)"Publish service" else "Edit service")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){Field("Service title",title,{title=it});Field("Description",desc,{desc=it},false);Text("Choose a category");categories.forEach{c->FilterChip(selected=cat==c.lng("id").toString(),onClick={cat=c.lng("id").toString()},label={Text(c["name"].toString())})};Field("Price",price,{price=it})}},confirmButton={Button(onClick={save(title,desc,cat.toLongOrNull()?:0,price.toDoubleOrNull()?:0.0)}){Text("Save")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})
}
@Composable private fun CategoryEditor(old:Map<String,Any>?,save:(String,String)->Unit,close:()->Unit){var name by remember{mutableStateOf(old?.get("name")?.toString()?:"")};var desc by remember{mutableStateOf(old?.get("description")?.toString()?:"")};AlertDialog(onDismissRequest=close,title={Text(if(old==null)"New category" else "Edit category")},text={Column{Field("Name",name,{name=it});Field("Description",desc,{desc=it},false)}},confirmButton={Button(onClick={save(name,desc)}){Text("Save")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})}
@Composable private fun UserEditor(save:(String,String,String,String,String)->Unit,close:()->Unit){var name by remember{mutableStateOf("")};var email by remember{mutableStateOf("")};var password by remember{mutableStateOf("")};var phone by remember{mutableStateOf("")};var role by remember{mutableStateOf("PROVIDER")};AlertDialog(onDismissRequest=close,title={Text("Create account")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)){Field("Name",name,{name=it});Field("Email",email,{email=it});Field("Temporary password",password,{password=it});Field("Phone",phone,{phone=it});Row{listOf("PROVIDER","CUSTOMER","ADMIN").forEach{FilterChip(selected=role==it,onClick={role=it},label={Text(it)})}}}},confirmButton={Button(onClick={save(name,email,password,role,phone)}){Text("Create")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})}
@Composable private fun UserEditEditor(user:Map<String,Any>,save:(String,String,String,String,String)->Unit,close:()->Unit){var name by remember{mutableStateOf(user["name"]?.toString().orEmpty())};var email by remember{mutableStateOf(user["email"]?.toString().orEmpty())};var password by remember{mutableStateOf("")};var phone by remember{mutableStateOf(user["phone"]?.toString().orEmpty())};var role by remember{mutableStateOf(user["role"]?.toString()?:"CUSTOMER")};AlertDialog(onDismissRequest=close,title={Text("Edit account")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)){Field("Name",name,{name=it});Field("Email",email,{email=it});Field("Phone",phone,{phone=it});Field("Reset password (leave blank to keep current)",password,{password=it});Row{listOf("PROVIDER","CUSTOMER","ADMIN").forEach{FilterChip(selected=role==it,onClick={role=it},label={Text(it)})}}}},confirmButton={Button(onClick={save(name,email,phone,role,password)}){Text("Save changes")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})}
@Composable private fun ReviewEditor(save:(Int,String)->Unit,close:()->Unit){var rating by remember{mutableIntStateOf(5)};var comment by remember{mutableStateOf("")};AlertDialog(onDismissRequest=close,title={Text("Rate your booking")},text={Column{Row{(1..5).forEach{FilterChip(selected=rating==it,onClick={rating=it},label={Text("★$it")})}};Field("Comment (optional)",comment,{comment=it},false)}},confirmButton={Button(onClick={save(rating,comment)}){Text("Submit review")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})}

@Composable private fun Field(label:String,value:String,onValue:(String)->Unit,singleLine:Boolean=true){OutlinedTextField(value=value,onValueChange=onValue,label={Text(label)},singleLine=singleLine,modifier=Modifier.fillMaxWidth())}
@Composable private fun ErrorCard(message:String){Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.errorContainer),modifier=Modifier.fillMaxWidth().padding(vertical=4.dp)){Text(message,Modifier.padding(10.dp),color=MaterialTheme.colorScheme.onErrorContainer)} }
@Composable private fun EmptyState(title:String,detail:String){Column(Modifier.fillMaxWidth().padding(vertical=36.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(title,fontWeight=FontWeight.Bold);Text(detail,color=MaterialTheme.colorScheme.onSurfaceVariant)} }
@Composable private fun StatusBadge(status:String){AssistChip(onClick={},label={Text(status)})}
private fun Map<String,Any>.lng(key:String):Long=(this[key] as? Number)?.toLong()?:this[key]?.toString()?.toDoubleOrNull()?.toLong()?:0L
private fun Map<String,Any>.dec(key:String):Double=(this[key] as? Number)?.toDouble()?:this[key]?.toString()?.toDoubleOrNull()?:0.0
private fun Map<String,Any>.money(key:String):String="%.2f".format(dec(key))
private fun Double.oneDecimal()="%.1f".format(this)
