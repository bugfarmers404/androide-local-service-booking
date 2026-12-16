package com.bugfarmers.localservice

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.content.ContextCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import com.bugfarmers.localservice.ui.theme.AppSpacing
import com.bugfarmers.localservice.ui.theme.AuthBackgroundBottom
import com.bugfarmers.localservice.ui.theme.AuthBackgroundTop
import com.bugfarmers.localservice.ui.theme.AuthCrimson
import com.bugfarmers.localservice.ui.theme.AuthCardSurface
import com.bugfarmers.localservice.ui.theme.AuthAccent
import com.bugfarmers.localservice.ui.theme.AuthError
import com.bugfarmers.localservice.ui.theme.AuthFieldSurface
import com.bugfarmers.localservice.ui.theme.GlassBorder
import com.bugfarmers.localservice.ui.theme.GlassSurface
import com.bugfarmers.localservice.ui.theme.AuthMuted
import com.bugfarmers.localservice.ui.theme.AuthOutline
import com.bugfarmers.localservice.ui.theme.AuthText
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
import java.time.Duration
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
@Composable fun BookingApp() = LocalServiceBookingTheme(darkTheme=true) {
    Surface(modifier=Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background,contentColor=MaterialTheme.colorScheme.onBackground) {
        LocalNetworkPermissionGate { BookingAppAuthorized() }
    }
}

private const val LocalNetworkPermission = "android.permission.ACCESS_LOCAL_NETWORK"

@Composable private fun LocalNetworkPermissionGate(content:@Composable ()->Unit) {
    val context=LocalContext.current
    val permissionRequired=Build.VERSION.SDK_INT>=37
    var granted by remember(context,permissionRequired) { mutableStateOf(!permissionRequired || ContextCompat.checkSelfPermission(context,LocalNetworkPermission)==PackageManager.PERMISSION_GRANTED) }
    var denied by remember { mutableStateOf(false) }
    val requestPermission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed -> granted=allowed; denied=!allowed }
    if(!permissionRequired||granted) content() else {
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(AuthBackgroundTop,AuthBackgroundBottom))).systemBarsPadding().padding(AppSpacing.xl),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
            Surface(shape=CircleShape,color=AuthCardSurface,border=BorderStroke(2.dp,AuthAccent)) { Icon(Icons.Outlined.WorkOutline,contentDescription=null,tint=AuthAccent,modifier=Modifier.padding(AppSpacing.lg).size(44.dp)) }
            Spacer(Modifier.height(AppSpacing.xl))
            Text(stringResource(R.string.local_network_permission_title),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,color=AuthText,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(AppSpacing.sm))
            Text(stringResource(R.string.local_network_permission_explanation),style=MaterialTheme.typography.bodyLarge,color=AuthMuted,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            if(denied) {
                Spacer(Modifier.height(AppSpacing.md))
                Text(stringResource(R.string.local_network_permission_denied),style=MaterialTheme.typography.bodyMedium,color=AuthError,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            }
            Spacer(Modifier.height(AppSpacing.xl))
            Button(onClick={denied=false;requestPermission.launch(LocalNetworkPermission)},modifier=Modifier.fillMaxWidth().height(56.dp),shape=MaterialTheme.shapes.medium,colors=ButtonDefaults.buttonColors(containerColor=AuthCrimson,contentColor=Color.White)) { Text(stringResource(R.string.allow_local_network),fontWeight=FontWeight.SemiBold) }
            if(denied) {
                TextButton(onClick={context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",context.packageName,null)))}) { Text(stringResource(R.string.open_app_settings),color=AuthText) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun BookingAppAuthorized(vm: AppViewModel = viewModel()) {
    val s by vm.state.collectAsState()
    var selectedService by remember { mutableStateOf<Map<String,Any>?>(null) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<Map<String,Any>?>(null) }
    var editingUser by remember { mutableStateOf<Map<String,Any>?>(null) }
    var categoryEdit by remember { mutableStateOf<Map<String,Any>?>(null) }
    var reviewBooking by remember { mutableStateOf<Map<String,Any>?>(null) }
    if(s.initializing) {
        StartupScreen()
        return
    }
    if(s.session == null) {
        LoginScreen(s.loading,s.error,{name,username,email,phone,password,role->vm.register(name,username,email,phone,password,role)},{email,password->vm.login(email,password)})
        return
    }
    val role = s.session!!.user["role"].toString()
    val tabs = when(role) { "ADMIN" -> listOf("Dashboard","Users","Categories","Bookings","Account"); "PROVIDER" -> listOf("Dashboard","Bookings","Inbox","My services","Account"); else -> listOf("Explore","Bookings","Inbox","Account") }
    val startTab = tabs.first()
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route ?: startTab.routeKey()
    Scaffold(containerColor=Color.Transparent,topBar={ if(!(role in setOf("CUSTOMER","PROVIDER")&&currentRoute in setOf("explore","bookings","inbox","account"))) TopAppBar(colors=TopAppBarDefaults.topAppBarColors(containerColor=Color(0xD90B0910)),title={ Column { Text(stringResource(R.string.local_service_booking),fontWeight=FontWeight.Bold); Text(stringResource(R.string.signed_in_as,s.session!!.user["name"].toString(),roleLabel(role)),style=MaterialTheme.typography.labelMedium) } }, actions={ IconButton(onClick={vm.refresh()}) { Icon(Icons.Outlined.Refresh,contentDescription=stringResource(R.string.refresh)) } }) },
        bottomBar={ NavigationBar(containerColor=Color(0xE609080E),tonalElevation=0.dp) { tabs.forEach { tab -> val route=tab.routeKey(); NavigationBarItem(selected=currentRoute==route,onClick={navController.navigate(route) { popUpTo(navController.graph.findStartDestination().id) { saveState=true }; launchSingleTop=true; restoreState=true }},icon={Icon(tabIcon(tab),contentDescription=stringResource(tabLabel(tab)))},label={Text(stringResource(tabLabel(tab)))},colors=NavigationBarItemDefaults.colors(selectedIconColor=AuthAccent,selectedTextColor=AuthAccent,indicatorColor=AuthCrimson.copy(alpha=.2f),unselectedIconColor=AuthMuted,unselectedTextColor=AuthMuted)) } } }) { padding ->
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF140910),MaterialTheme.colorScheme.background,MaterialTheme.colorScheme.background)))) {
            Box(Modifier.align(Alignment.TopEnd).offset(x=78.dp,y=(-96).dp).size(280.dp).background(Brush.radialGradient(listOf(AuthCrimson.copy(alpha=.24f),Color.Transparent)),CircleShape))
            Box(Modifier.align(Alignment.BottomStart).offset(x=(-104).dp,y=84.dp).size(260.dp).background(Brush.radialGradient(listOf(AuthAccent.copy(alpha=.12f),Color.Transparent)),CircleShape))
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=AppSpacing.screen)) {
            if(s.offline) OfflineBanner()
            s.error?.let { ErrorCard(it) }; s.notice?.let { Text(it,color=MaterialTheme.colorScheme.secondary,modifier=Modifier.padding(AppSpacing.xs)) }
            NavHost(navController=navController,startDestination=startTab.routeKey(),modifier=Modifier.weight(1f)) {
                tabs.forEach { tab -> composable(tab.routeKey()) {
                    Column(Modifier.fillMaxSize()) {
                        when(tab) {
                            "Explore" -> Explore(s,vm,{selectedService=it;vm.openProvider(it.lng("provider_id"))})
                            "Bookings" -> BookingList(s,vm,{reviewBooking=it},{vm.openBooking(it)},{navController.navigate("explore") { popUpTo(navController.graph.findStartDestination().id) { saveState=true }; launchSingleTop=true; restoreState=true }})
                            "Inbox" -> InboxScreen(s,vm,{navController.navigate("bookings") { popUpTo(navController.graph.findStartDestination().id) { saveState=true }; launchSingleTop=true; restoreState=true }})
                            "Account" -> Account(s,vm,{navController.navigate("bookings") { popUpTo(navController.graph.findStartDestination().id) { saveState=true }; launchSingleTop=true; restoreState=true }},{navController.navigate("inbox") { popUpTo(navController.graph.findStartDestination().id) { saveState=true }; launchSingleTop=true; restoreState=true }})
                            "My services" -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
                                ProviderProfile(s,vm)
                                ProviderServices(s,vm,{editing=it;dialog="service"},{dialog="service";editing=null})
                            }
                            "Dashboard" -> if(role=="ADMIN") AdminOverview(s) else if(role=="PROVIDER") ProviderDashboard(s,vm) else Explore(s,vm,{selectedService=it;vm.openProvider(it.lng("provider_id"))})
                            "Users" -> AdminUsers(s,vm,{dialog="user"},{editingUser=it;dialog="user_edit"})
                            "Categories" -> AdminCategories(s,vm,{categoryEdit=it;dialog="category"},{dialog="category";categoryEdit=null})
                        }
                    }
                } }
            }
            }
        }
    }
    if(selectedService!=null) ServiceDialog(selectedService!!,s,vm,s.providerDetail,{selectedService=null;vm.closeProvider()})
    if(dialog=="service") ServiceEditor(editing,s.categories,{title,desc,cat,price->vm.providerSave(title,desc,cat,price,editing?.lng("id"));dialog=null},{dialog=null})
    if(dialog=="category") CategoryEditor(categoryEdit,{n,d,icon,active-> if(categoryEdit==null)vm.addCategory(n,d,icon) else vm.updateCategory(categoryEdit!!.lng("id"),n,d,icon,active);dialog=null},{dialog=null})
    if(dialog=="user") UserEditor({n,username,e,p,r,phone->vm.addUser(n,username,e,p,r,phone);dialog=null},{dialog=null})
    if(dialog=="user_edit" && editingUser!=null) UserEditEditor(editingUser!!,{n,username,e,phone,r,password->vm.editUser(editingUser!!.lng("id"),n,username,e,phone,r,password);dialog=null;editingUser=null},{dialog=null;editingUser=null})
    if(s.bookingDetail.isNotEmpty()) BookingDetailDialog(s.bookingDetail,role,vm,{vm.closeBooking()},{reviewBooking=s.bookingDetail;vm.closeBooking()},{id->vm.startConversation(id);navController.navigate("inbox") { popUpTo(navController.graph.findStartDestination().id) { saveState=true }; launchSingleTop=true; restoreState=true }})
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
    "Inbox" -> R.string.inbox
    "Account" -> R.string.profile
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
    "Inbox" -> Icons.Outlined.Email
    "Account" -> Icons.Outlined.AccountCircle
    "Users" -> Icons.Outlined.People
    "Categories" -> Icons.Outlined.Category
    "Dashboard" -> Icons.Outlined.Dashboard
    else -> Icons.Outlined.WorkOutline
}

@Composable private fun LoginScreen(loading:Boolean,error:String?,register:(String,String,String,String,String,String)->Unit,login:(String,String)->Unit) {
    var isRegister by remember { mutableStateOf(false) }; var name by remember{mutableStateOf("")}; var username by remember{mutableStateOf("")}; var email by remember{mutableStateOf("")}; var phone by remember{mutableStateOf("")}; var password by remember{mutableStateOf("")}; var confirmPassword by remember{mutableStateOf("")}; var role by remember{mutableStateOf("CUSTOMER")}
    if(isRegister) RegistrationScreen(name,{name=it},username,{username=it},email,{email=it},phone,{phone=it},password,{password=it},confirmPassword,{confirmPassword=it},role,{role=it},loading,error,{register(name,username,email,phone,password,role)},{isRegister=false})
    else LoginForm(email,{email=it},password,{password=it},loading,error,{login(email,password)},{isRegister=true})
}

@Composable private fun RegistrationScreen(name:String,onName:(String)->Unit,username:String,onUsername:(String)->Unit,email:String,onEmail:(String)->Unit,phone:String,onPhone:(String)->Unit,password:String,onPassword:(String)->Unit,confirmPassword:String,onConfirmPassword:(String)->Unit,role:String,onRole:(String)->Unit,loading:Boolean,error:String?,onCreate:()->Unit,onSignIn:()->Unit) {
    val validEmail=email.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")); val validUsername=username.matches(Regex("[a-zA-Z0-9_.-]{3,60}")); val passwordWithinLimit=password.toByteArray(Charsets.UTF_8).size<=72
    val canRegister=name.isNotBlank()&&validUsername&&validEmail&&password.isNotEmpty()&&passwordWithinLimit&&confirmPassword==password
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(AuthBackgroundTop,AuthBackgroundBottom)))) {
        Box(Modifier.align(Alignment.TopEnd).padding(top=94.dp,end=22.dp).size(118.dp).background(Color.White.copy(alpha=.035f),CircleShape))
        Box(Modifier.align(Alignment.BottomStart).padding(start=14.dp,bottom=42.dp).size(164.dp).background(Color.White.copy(alpha=.025f),CircleShape))
        Column(Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal=AppSpacing.lg,vertical=AppSpacing.md),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(AppSpacing.md)) {
            Box(Modifier.fillMaxWidth()) {
                GlassCard(Modifier.fillMaxWidth().padding(top=42.dp),shape=MaterialTheme.shapes.extraLarge,elevation=CardDefaults.cardElevation(defaultElevation=10.dp),border=BorderStroke(1.dp,AuthOutline.copy(alpha=.75f)),colors=CardDefaults.cardColors(containerColor=AuthCardSurface)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal=AppSpacing.lg,vertical=AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm),horizontalAlignment=Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(35.dp))
                        Text(stringResource(R.string.registration_heading),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,color=AuthText,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                        Text(stringResource(R.string.join_now),style=MaterialTheme.typography.titleMedium,color=AuthMuted)
                        Spacer(Modifier.height(AppSpacing.xs))
                        Field(stringResource(R.string.full_name),name,onName,authStyle=true)
                        Field(stringResource(R.string.username),username,onUsername,authStyle=true)
                        Field(stringResource(R.string.phone_optional),phone,onPhone,authStyle=true)
                        Field(stringResource(R.string.email),email,onEmail,authStyle=true)
                        Field(stringResource(R.string.password),password,onPassword,password=true,authStyle=true)
                        PasswordRule(stringResource(R.string.password_required),password.isNotEmpty(),darkStyle=true)
                        PasswordRule(stringResource(R.string.password_length_limit),password.isNotEmpty()&&passwordWithinLimit,darkStyle=true)
                        Text(stringResource(R.string.development_mode_any_non_empty_password_is_accepted),style=MaterialTheme.typography.bodySmall,color=AuthMuted)
                        Field(stringResource(R.string.confirm_password),confirmPassword,onConfirmPassword,password=true,authStyle=true)
                        if(confirmPassword.isNotEmpty())PasswordRule(stringResource(if(confirmPassword==password)R.string.passwords_match else R.string.confirm_password_mismatch),confirmPassword==password,darkStyle=true)
                        Text(stringResource(R.string.i_need_services_or_i_offer_services),style=MaterialTheme.typography.titleSmall,color=AuthText,modifier=Modifier.fillMaxWidth())
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)) {
                            RegistrationRoleCard(stringResource(R.string.role_customer),role=="CUSTOMER",stringResource(R.string.registration_role_customer_hint),Icons.Outlined.Home,{onRole("CUSTOMER")},Modifier.weight(1f))
                            RegistrationRoleCard(stringResource(R.string.role_provider),role=="PROVIDER",stringResource(R.string.registration_role_provider_hint),Icons.Outlined.WorkOutline,{onRole("PROVIDER")},Modifier.weight(1f))
                        }
                        error?.let { RegistrationError(it) }
                        Button(onClick=onCreate,enabled=!loading&&canRegister,modifier=Modifier.fillMaxWidth().height(54.dp),shape=MaterialTheme.shapes.medium,colors=ButtonDefaults.buttonColors(containerColor=AuthCrimson,contentColor=Color.White)) {
                            Text(stringResource(if(loading)R.string.please_wait else R.string.create_account),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
                        }
                    }
                }
                Surface(Modifier.align(Alignment.TopCenter).size(88.dp),shape=CircleShape,color=AuthCardSurface,border=BorderStroke(2.dp,AuthAccent),shadowElevation=8.dp) {
                    Box(contentAlignment=Alignment.Center){Icon(Icons.Outlined.WorkOutline,contentDescription=stringResource(R.string.registration_icon_description),tint=AuthAccent,modifier=Modifier.size(42.dp))}
                }
            }
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
                Text(stringResource(R.string.already_have_an_account),color=AuthMuted)
                TextButton(onClick=onSignIn,contentPadding=PaddingValues(start=4.dp,end=8.dp)) { Text(stringResource(R.string.sign_in),color=AuthText,fontWeight=FontWeight.SemiBold) }
            }
        }
    }
}

@Composable private fun LoginForm(email:String,onEmail:(String)->Unit,password:String,onPassword:(String)->Unit,loading:Boolean,error:String?,onLogin:()->Unit,onRegister:()->Unit) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(AuthBackgroundTop,AuthBackgroundBottom)))) {
        Box(Modifier.align(Alignment.TopEnd).padding(top=110.dp,end=18.dp).size(130.dp).background(Color.White.copy(alpha=.035f),CircleShape))
        Box(Modifier.align(Alignment.BottomStart).padding(start=10.dp,bottom=60.dp).size(155.dp).background(Color.White.copy(alpha=.025f),CircleShape))
        Column(Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal=AppSpacing.lg),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
            Box(Modifier.fillMaxWidth()) {
                GlassCard(Modifier.fillMaxWidth().padding(top=42.dp),shape=MaterialTheme.shapes.extraLarge,elevation=CardDefaults.cardElevation(defaultElevation=10.dp),border=BorderStroke(1.dp,AuthOutline.copy(alpha=.75f)),colors=CardDefaults.cardColors(containerColor=AuthCardSurface)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal=AppSpacing.lg,vertical=AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.md),horizontalAlignment=Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(34.dp))
                        Text(stringResource(R.string.login_heading),style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold,color=AuthText,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                        Text(stringResource(R.string.login_subtitle),style=MaterialTheme.typography.bodyLarge,color=AuthMuted)
                        Spacer(Modifier.height(AppSpacing.xs))
                        Field(stringResource(R.string.email_or_username),email,onEmail,authStyle=true)
                        Field(stringResource(R.string.password),password,onPassword,password=true,authStyle=true)
                        error?.let { RegistrationError(it) }
                        Button(onClick=onLogin,enabled=!loading&&email.isNotBlank()&&password.isNotEmpty(),modifier=Modifier.fillMaxWidth().height(56.dp),shape=MaterialTheme.shapes.medium,colors=ButtonDefaults.buttonColors(containerColor=AuthCrimson,contentColor=Color.White)) {
                            Text(stringResource(if(loading)R.string.please_wait else R.string.sign_in),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
                        }
                    }
                }
                Surface(Modifier.align(Alignment.TopCenter).size(88.dp),shape=CircleShape,color=AuthCardSurface,border=BorderStroke(2.dp,AuthAccent),shadowElevation=8.dp) {
                    Box(contentAlignment=Alignment.Center){Icon(Icons.Outlined.WorkOutline,contentDescription=stringResource(R.string.registration_icon_description),tint=AuthAccent,modifier=Modifier.size(42.dp))}
                }
            }
            Spacer(Modifier.height(AppSpacing.md))
            TextButton(onClick=onRegister) { Text(stringResource(R.string.new_here_create_account),color=AuthText,fontWeight=FontWeight.SemiBold) }
        }
    }
}

@Composable private fun RegistrationRoleCard(title:String,selected:Boolean,subtitle:String,icon:androidx.compose.ui.graphics.vector.ImageVector,onClick:()->Unit,modifier:Modifier=Modifier) {
    Surface(onClick=onClick,modifier=modifier.heightIn(min=78.dp),shape=MaterialTheme.shapes.medium,color=if(selected)AuthAccent.copy(alpha=.16f) else AuthFieldSurface,border=BorderStroke(1.dp,if(selected)AuthAccent else AuthOutline.copy(alpha=.5f))) {
        Row(Modifier.fillMaxWidth().padding(AppSpacing.xs),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)) {
            Icon(icon,contentDescription=null,tint=if(selected)AuthAccent else AuthMuted,modifier=Modifier.size(24.dp))
            Column { Text(title,color=AuthText,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.SemiBold);Text(subtitle,color=AuthMuted,style=MaterialTheme.typography.labelSmall) }
        }
    }
}

@Composable private fun RegistrationError(message:String) {
    Surface(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.small,color=AuthError.copy(alpha=.16f)) { Text(message,Modifier.padding(AppSpacing.sm),color=AuthError,style=MaterialTheme.typography.bodySmall) }
}

@Composable private fun PasswordRule(label:String, satisfied:Boolean,darkStyle:Boolean=false) {
    Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(stringResource(if(satisfied)R.string.check_password_rule else R.string.unmet_password_rule), color=if(satisfied)AuthAccent else if(darkStyle)AuthError else MaterialTheme.colorScheme.error, fontWeight=FontWeight.Bold)
        Text(label, color=if(darkStyle)AuthMuted else MaterialTheme.colorScheme.onSurfaceVariant, style=MaterialTheme.typography.bodySmall)
    }
}

@Composable private fun Explore(s:AppState,vm:AppViewModel,onSelect:(Map<String,Any>)->Unit) {
    var query by remember { mutableStateOf(s.search) }
    var showCategoryFilters by remember { mutableStateOf(true) }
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
        val firstName=s.session?.user?.get("name")?.toString()?.substringBefore(' ').orEmpty()
        Row(Modifier.fillMaxWidth().padding(top=AppSpacing.sm,bottom=AppSpacing.md),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
            Surface(Modifier.size(48.dp),shape=CircleShape,color=MaterialTheme.colorScheme.primaryContainer) { Box(contentAlignment=Alignment.Center){Text(firstName.take(1).uppercase().ifBlank{"?"},color=MaterialTheme.colorScheme.onPrimaryContainer,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)} }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(AppSpacing.xxs)) {
                Text(stringResource(R.string.greeting_hi,firstName),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                Text(stringResource(R.string.what_service_do_you_need_today),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick=vm::refresh){Icon(Icons.Outlined.Refresh,contentDescription=stringResource(R.string.refresh),tint=MaterialTheme.colorScheme.onSurfaceVariant)}
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)) {
            OutlinedTextField(query,{query=it},modifier=Modifier.weight(1f),label={Text(stringResource(R.string.search_plumbers_cleaners_tutors))},singleLine=true,shape=MaterialTheme.shapes.medium,leadingIcon={Icon(Icons.Outlined.Search,contentDescription=null)},trailingIcon={if(query.isNotBlank())IconButton(onClick={query="";vm.search("",s.categoryId)}){Icon(Icons.Outlined.Close,contentDescription=stringResource(R.string.clear_search))}})
            FilledTonalIconButton(onClick={showCategoryFilters=!showCategoryFilters},modifier=Modifier.size(54.dp)){Icon(Icons.Outlined.Tune,contentDescription=stringResource(R.string.filter_categories))}
        }
        AnimatedVisibility(visible=showCategoryFilters,enter=fadeIn(),exit=fadeOut()) {
            LazyRow(contentPadding=PaddingValues(start=AppSpacing.xxs,end=AppSpacing.md,top=AppSpacing.sm,bottom=AppSpacing.xs),horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)) {
                item { FilterChip(selected=s.categoryId==null,onClick={vm.search(query,null)},label={Text(stringResource(R.string.all))}) }
                items(s.categories) { c-> FilterChip(selected=s.categoryId==c.lng("id"),onClick={vm.search(query,c.lng("id"))},label={Text(c["name"].toString())}) }
            }
        }
        Text(stringResource(R.string.popular_services),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=AppSpacing.sm,bottom=AppSpacing.xs))
        when {
            s.services.isEmpty() && s.loading -> Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)){repeat(3){LoadingPlaceholder()}}
            s.services.isEmpty() -> Box(Modifier.weight(1f),contentAlignment=Alignment.Center){EmptyState(stringResource(R.string.no_services_found),stringResource(R.string.try_another_search_or_category),stringResource(R.string.clear_filters)){query="";vm.search("",null)}}
            else -> PullToRefreshBox(modifier=Modifier.weight(1f),isRefreshing=s.loading,onRefresh=vm::refresh) {
                LazyColumn(state=listState,contentPadding=PaddingValues(bottom=AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
                    items(s.services){ item -> GlassCard(onClick={onSelect(item)},modifier=Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)) {
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
                                ProviderAvatar(item["photo_url"]?.toString(),item["provider"].toString(),48.dp)
                                Column(Modifier.weight(1f)) { Text(item["title"].toString(),fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium); Text(stringResource(R.string.service_by_provider,item["category"].toString(),item["provider"].toString()),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.secondary) }
                                Text(stringResource(R.string.price_per_hour,item.money("price")),color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
                            }
                            Text(item["description"].toString(),maxLines=2)
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                                Column(verticalArrangement=Arrangement.spacedBy(AppSpacing.xxs)) {
                                    Text(stringResource(R.string.rating_review_count,item.dec("rating").oneDecimal(),item.lng("review_count")),style=MaterialTheme.typography.labelMedium)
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
        val reviewCountValue=provider["review_count"]?:item["review_count"]
        val reviewCount=(reviewCountValue as? Number)?.toLong()?:reviewCountValue?.toString()?.toDoubleOrNull()?.toLong()?:0L
        Text(stringResource(R.string.rating_review_count,provider["avg_rating"]?:item.dec("rating").oneDecimal(),reviewCount))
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

@Composable private fun ColumnScope.BookingList(s:AppState,vm:AppViewModel,onReview:(Map<String,Any>)->Unit,onOpen:(Long)->Unit,onExplore:()->Unit) {
    val role=s.session?.user?.get("role").toString()
    if(role=="CUSTOMER") {
        CustomerBookingList(s,vm,onReview,onOpen,onExplore)
        return
    }
    var filter by remember { mutableStateOf("All") }
    var date by remember { mutableStateOf(s.bookingDate.orEmpty()) }
    var cancelTarget by remember{mutableStateOf<Map<String,Any>?>(null)}
    Text(stringResource(R.string.your_bookings),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=10.dp))
    Row(verticalAlignment=Alignment.CenterVertically){ OutlinedTextField(date,{date=it},modifier=Modifier.weight(1f),label={Text(stringResource(R.string.date_filter_yyyy_mm_dd))},singleLine=true); TextButton(onClick={vm.filterBookings(date)}){Text(stringResource(R.string.apply))} }
    LazyRow(contentPadding=PaddingValues(horizontal=4.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)) { items(listOf("All","PENDING","ACCEPTED","COMPLETED","CANCELLED","REJECTED")){ f->FilterChip(selected=filter==f,onClick={filter=f},label={Text(if(f=="All")stringResource(R.string.all) else statusLabel(f))}) } }
    val items=s.bookings.filter{filter=="All"||it["status"]==filter}
    if(items.isEmpty()) EmptyState(stringResource(R.string.no_bookings_yet),stringResource(R.string.provider_booking_empty))
    LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(bottom=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) { items(items){ b-> GlassCard(onClick={onOpen(b.lng("id"))},modifier=Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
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

@Composable private fun CustomerBookingList(s:AppState,vm:AppViewModel,onReview:(Map<String,Any>)->Unit,onOpen:(Long)->Unit,onExplore:()->Unit) {
    var section by remember { mutableStateOf("UPCOMING") }
    var query by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(s.bookingDate.orEmpty()) }
    var showDateFilter by remember { mutableStateOf(false) }
    var cancelTarget by remember { mutableStateOf<Map<String,Any>?>(null) }
    val firstName=s.session?.user?.get("name")?.toString()?.substringBefore(' ').orEmpty()
    val sections=listOf("UPCOMING" to R.string.booking_tab_upcoming,"HISTORY" to R.string.booking_tab_history,"CANCELLED" to R.string.booking_tab_cancelled)
    val sectionBookings=s.bookings.filter { booking ->
        val status=booking["status"]?.toString()?.uppercase().orEmpty()
        when(section) {
            "UPCOMING" -> status=="PENDING"||status=="ACCEPTED"
            "HISTORY" -> status=="COMPLETED"||status=="REJECTED"
            else -> status=="CANCELLED"
        }
    }.filter { booking ->
        val searchable=listOf("service","provider","status","address").joinToString(" "){booking[it]?.toString().orEmpty()}
        query.isBlank()||searchable.contains(query.trim(),ignoreCase=true)
    }
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
        Row(Modifier.fillMaxWidth().padding(top=AppSpacing.sm),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
            Surface(Modifier.size(48.dp),shape=CircleShape,color=MaterialTheme.colorScheme.primaryContainer) {
                Box(contentAlignment=Alignment.Center){Text(firstName.take(1).uppercase().ifBlank{"?"},color=MaterialTheme.colorScheme.onPrimaryContainer,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)}
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(AppSpacing.xxs)) {
                Text(stringResource(R.string.greeting_hi,firstName),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                Text(stringResource(R.string.booking_tab_subtitle),style=MaterialTheme.typography.bodySmall,color=AuthMuted)
            }
            IconButton(onClick=vm::refresh){Icon(Icons.Outlined.Refresh,contentDescription=stringResource(R.string.refresh),tint=AuthMuted)}
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)) {
            OutlinedTextField(query,{query=it},modifier=Modifier.weight(1f),label={Text(stringResource(R.string.search_my_bookings))},singleLine=true,shape=MaterialTheme.shapes.medium,leadingIcon={Icon(Icons.Outlined.Search,contentDescription=null)},trailingIcon={if(query.isNotBlank())IconButton(onClick={query=""}){Icon(Icons.Outlined.Close,contentDescription=stringResource(R.string.clear_search))}})
            FilledTonalIconButton(onClick={showDateFilter=!showDateFilter},modifier=Modifier.size(54.dp)){Icon(Icons.Outlined.Tune,contentDescription=stringResource(R.string.booking_date_filter))}
        }
        if(showDateFilter) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)) {
            OutlinedTextField(date,{date=it},modifier=Modifier.weight(1f),label={Text(stringResource(R.string.date_filter_yyyy_mm_dd))},singleLine=true,shape=MaterialTheme.shapes.medium)
            TextButton(onClick={vm.filterBookings(date)}){Text(stringResource(R.string.apply))}
            if(s.bookingDate!=null) TextButton(onClick={date="";vm.filterBookings(null)}){Text(stringResource(R.string.clear_search))}
        }
        Text(stringResource(R.string.my_bookings_title),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=AppSpacing.xs))
        Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(AuthFieldSurface).padding(4.dp)) {
            sections.forEach { (key,label) ->
                val selected=section==key
                Box(Modifier.weight(1f).clip(MaterialTheme.shapes.small).background(if(selected)AuthCardSurface else Color.Transparent).clickable { section=key }.padding(vertical=11.dp),contentAlignment=Alignment.Center) {
                    Text(stringResource(label),color=if(selected)AuthText else AuthMuted,style=MaterialTheme.typography.labelLarge,fontWeight=if(selected)FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
        if(sectionBookings.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
                EmptyState(stringResource(R.string.no_bookings_yet),stringResource(R.string.no_bookings_in_section))
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),contentPadding=PaddingValues(top=AppSpacing.xs,bottom=AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
                items(sectionBookings,key={it["id"]?.toString()?:it.hashCode().toString()}) { booking ->
                    CustomerBookingCard(booking,section,onOpen,{onReview(booking)},onExplore,{cancelTarget=booking})
                }
            }
        }
    }
    cancelTarget?.let { booking ->
        AlertDialog(onDismissRequest={cancelTarget=null},title={Text(stringResource(R.string.cancel_booking))},text={Text(stringResource(R.string.confirm_cancel_booking))},confirmButton={Button(onClick={cancelTarget=null;vm.cancelBooking(booking.lng("id"))},colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.error)){Text(stringResource(R.string.cancel_booking))}},dismissButton={TextButton(onClick={cancelTarget=null}){Text(stringResource(R.string.close))}})
    }
}

@Composable private fun CustomerBookingCard(booking:Map<String,Any>,section:String,onOpen:(Long)->Unit,onReview:()->Unit,onExplore:()->Unit,onCancel:()->Unit) {
    val status=booking["status"]?.toString().orEmpty()
    val providerName=booking["provider"]?.toString()?.takeIf{it.isNotBlank()}?:stringResource(R.string.service_provider)
    val canCancel=canCustomerCancel(status,booking["scheduled_at"])
    GlassCard(onClick={onOpen(booking.lng("id"))},modifier=Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.large,border=BorderStroke(1.dp,AuthOutline.copy(alpha=.38f)),colors=CardDefaults.cardColors(containerColor=AuthCardSurface)) {
        Column(Modifier.padding(AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.Top,horizontalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(AppSpacing.xxs)) {
                    Text(booking["service"]?.toString().orEmpty(),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,color=AuthText)
                    Text(stringResource(R.string.booking_reference,booking.lng("id")),style=MaterialTheme.typography.labelMedium,color=AuthMuted)
                }
                StatusBadge(status)
            }
            HorizontalDivider(color=AuthOutline.copy(alpha=.22f))
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
                Surface(Modifier.size(44.dp),shape=MaterialTheme.shapes.small,color=AuthFieldSurface) {
                    Box(contentAlignment=Alignment.Center){Icon(Icons.Outlined.Category,contentDescription=null,tint=AuthAccent,modifier=Modifier.size(23.dp))}
                }
                ProviderAvatar(booking["provider_photo_url"]?.toString(),providerName,42.dp)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(AppSpacing.xxs)) {
                    Text(providerName,style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold,color=AuthText)
                    Text(stringResource(R.string.local_service_professional),style=MaterialTheme.typography.labelSmall,color=AuthMuted)
                }
                Text(stringResource(R.string.price_total_value,booking.money("total_price")),style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
            }
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)) {
                Icon(Icons.AutoMirrored.Outlined.EventNote,contentDescription=null,tint=AuthAccent,modifier=Modifier.size(18.dp))
                Text(formatDateTime(booking["scheduled_at"]),style=MaterialTheme.typography.bodyMedium,color=AuthText)
            }
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)) {
                Icon(Icons.Outlined.Home,contentDescription=null,tint=AuthMuted,modifier=Modifier.size(18.dp))
                Text(booking["address"]?.toString().orEmpty(),style=MaterialTheme.typography.bodySmall,color=AuthMuted,maxLines=1)
            }
            HorizontalDivider(color=AuthOutline.copy(alpha=.22f))
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.End) {
                when(section) {
                    "UPCOMING" -> {
                        TextButton(onClick={onOpen(booking.lng("id"))}){Text(stringResource(R.string.track_professional))}
                        if(canCancel) TextButton(onClick=onCancel){Text(stringResource(R.string.cancel_booking),color=MaterialTheme.colorScheme.error)}
                    }
                    "HISTORY" -> {
                        if(status=="COMPLETED"&&booking["reviewed"]!=true) TextButton(onClick=onReview){Text(stringResource(R.string.rate_and_review))}
                        TextButton(onClick=onExplore){Text(stringResource(R.string.book_again))}
                    }
                    else -> TextButton(onClick={onOpen(booking.lng("id"))}){Text(stringResource(R.string.view_booking_details))}
                }
            }
        }
    }
}

@Composable private fun InboxScreen(s:AppState,vm:AppViewModel,onBookings:()->Unit) {
    val active=s.activeConversation
    if(active!=null) {
        BackHandler { vm.closeConversation() }
        ConversationThread(s,vm,active)
        return
    }
    var query by remember { mutableStateOf("") }
    var unreadOnly by remember { mutableStateOf(false) }
    val firstName=s.session?.user?.get("name")?.toString()?.substringBefore(' ').orEmpty()
    val conversations=s.conversations.filter { conversation ->
        val searchText=listOf("other_name","service","last_message").joinToString(" "){conversation[it]?.toString().orEmpty()}
        (query.isBlank()||searchText.contains(query.trim(),ignoreCase=true))&&(!unreadOnly||((conversation["unread_count"] as? Number)?.toInt()?:0)>0)
    }
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
        Row(Modifier.fillMaxWidth().padding(top=AppSpacing.sm),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
            ProviderAvatar(s.session?.user?.get("photo_url")?.toString(),firstName,48.dp)
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(AppSpacing.xxs)) {
                Text(stringResource(R.string.greeting_hi,firstName),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                Text(stringResource(R.string.inbox_subtitle),style=MaterialTheme.typography.bodySmall,color=AuthMuted)
            }
            IconButton(onClick=vm::refresh){Icon(Icons.Outlined.Refresh,contentDescription=stringResource(R.string.refresh),tint=AuthMuted)}
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)) {
            OutlinedTextField(query,{query=it},modifier=Modifier.weight(1f),label={Text(stringResource(R.string.search_inbox))},singleLine=true,shape=MaterialTheme.shapes.medium,leadingIcon={Icon(Icons.Outlined.Search,contentDescription=null)},trailingIcon={if(query.isNotBlank())IconButton(onClick={query=""}){Icon(Icons.Outlined.Close,contentDescription=stringResource(R.string.clear_search))}})
            FilledTonalIconButton(onClick={unreadOnly=!unreadOnly},modifier=Modifier.size(54.dp),colors=IconButtonDefaults.filledTonalIconButtonColors(containerColor=if(unreadOnly)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,contentColor=if(unreadOnly)MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer)){Icon(Icons.Outlined.Tune,contentDescription=stringResource(if(unreadOnly)R.string.show_all_conversations else R.string.filter_unread_conversations))}
        }
        Text(stringResource(R.string.inbox),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=AppSpacing.xs))
        if(conversations.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
                Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
                    Surface(Modifier.size(72.dp),shape=CircleShape,color=AuthFieldSurface) { Box(contentAlignment=Alignment.Center){Icon(Icons.Outlined.Email,contentDescription=null,tint=AuthAccent,modifier=Modifier.size(34.dp))} }
                    Text(stringResource(if(s.conversations.isEmpty())R.string.no_conversations_title else R.string.no_conversations_found),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,color=AuthText)
                    Text(stringResource(if(s.conversations.isEmpty())R.string.no_conversations_detail else R.string.conversations_not_found_detail),style=MaterialTheme.typography.bodyMedium,color=AuthMuted,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                    if(s.conversations.isEmpty())OutlinedButton(onClick=onBookings){Text(stringResource(R.string.go_to_bookings))}
                    else TextButton(onClick={query="";unreadOnly=false}){Text(stringResource(R.string.clear_filters))}
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),contentPadding=PaddingValues(top=AppSpacing.xs,bottom=AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
                items(conversations,key={it["id"]?.toString()?:it.hashCode().toString()}) { conversation ->
                    InboxConversationCard(conversation){vm.openConversation(conversation)}
                }
            }
        }
    }
}

@Composable private fun InboxConversationCard(conversation:Map<String,Any>,onClick:()->Unit) {
    val name=conversation["other_name"]?.toString().orEmpty().ifBlank { stringResource(R.string.service_provider) }
    val preview=conversation["last_message"]?.toString()?.ifBlank { null }
        ?: stringResource(R.string.start_conversation_about,conversation["service"]?.toString().orEmpty())
    val unread=(conversation["unread_count"] as? Number)?.toInt()?:0
    GlassCard(onClick=onClick,modifier=Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.medium,border=BorderStroke(1.dp,AuthOutline.copy(alpha=.35f)),colors=CardDefaults.cardColors(containerColor=AuthCardSurface)) {
        Row(Modifier.fillMaxWidth().padding(AppSpacing.md),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.md)) {
            ProviderAvatar(conversation["other_photo_url"]?.toString(),name,58.dp)
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    Text(name,style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold,color=AuthText,maxLines=1)
                    Text(chatTime(conversation["last_message_at"]),style=MaterialTheme.typography.labelMedium,color=AuthMuted,maxLines=1)
                }
                Text(preview,style=MaterialTheme.typography.bodyMedium,color=AuthMuted,maxLines=1)
                Text(conversation["service"]?.toString().orEmpty(),style=MaterialTheme.typography.labelSmall,color=AuthAccent,maxLines=1)
            }
            if(unread>0) Surface(Modifier.size(11.dp),shape=CircleShape,color=AuthAccent){}
        }
    }
}

@Composable private fun ConversationThread(s:AppState,vm:AppViewModel,conversation:Map<String,Any>) {
    var draft by remember(conversation["id"]) { mutableStateOf("") }
    val listState=rememberLazyListState()
    val currentUser=s.session?.user?.get("id")?.toString()
    val name=conversation["other_name"]?.toString().orEmpty()
    LaunchedEffect(s.conversationMessages.size) { if(s.conversationMessages.isNotEmpty())listState.animateScrollToItem(s.conversationMessages.lastIndex) }
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
        Row(Modifier.fillMaxWidth().padding(top=AppSpacing.sm,bottom=AppSpacing.xs),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
            IconButton(onClick=vm::closeConversation){Icon(Icons.Outlined.ArrowBack,contentDescription=stringResource(R.string.back_to_inbox),tint=AuthText)}
            ProviderAvatar(conversation["other_photo_url"]?.toString(),name,44.dp)
            Column(Modifier.weight(1f)) {
                Text(name,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,color=AuthText,maxLines=1)
                Text(conversation["service"]?.toString().orEmpty(),style=MaterialTheme.typography.labelMedium,color=AuthMuted,maxLines=1)
            }
        }
        HorizontalDivider(color=AuthOutline.copy(alpha=.35f))
        if(s.conversationMessages.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
                Text(stringResource(R.string.start_conversation_detail,conversation["service"]?.toString().orEmpty()),style=MaterialTheme.typography.bodyLarge,color=AuthMuted,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),state=listState,contentPadding=PaddingValues(vertical=AppSpacing.sm),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
                items(s.conversationMessages,key={it["id"]?.toString()?:it.hashCode().toString()}) { message ->
                    val mine=message["sender_id"]?.toString()==currentUser
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=if(mine)Arrangement.End else Arrangement.Start) {
                        Surface(shape=MaterialTheme.shapes.medium,color=if(mine)MaterialTheme.colorScheme.primaryContainer else AuthCardSurface,border=if(mine)null else BorderStroke(1.dp,AuthOutline.copy(alpha=.28f)),modifier=Modifier.widthIn(max=300.dp)) {
                            Column(Modifier.padding(horizontal=AppSpacing.md,vertical=AppSpacing.sm),verticalArrangement=Arrangement.spacedBy(AppSpacing.xxs)) {
                                Text(message["body"]?.toString().orEmpty(),color=if(mine)MaterialTheme.colorScheme.onPrimaryContainer else AuthText,style=MaterialTheme.typography.bodyLarge)
                                Text(chatTime(message["created_at"]),color=if(mine)MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha=.72f) else AuthMuted,style=MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom=AppSpacing.xs),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)) {
            OutlinedTextField(draft,{draft=it},modifier=Modifier.weight(1f),label={Text(stringResource(R.string.write_message))},shape=MaterialTheme.shapes.medium,maxLines=4)
            Button(onClick={val message=draft.trim();if(message.isNotEmpty()){vm.sendMessage(message);draft=""}},enabled=draft.isNotBlank()&&!s.loading,modifier=Modifier.height(54.dp)){Text(stringResource(R.string.send_message))}
        }
    }
}

private fun chatTime(value:Any?):String {
    val time=runCatching{Instant.parse(value?.toString().orEmpty())}.getOrNull()?:return ""
    val minutes=Duration.between(time,Instant.now()).toMinutes().coerceAtLeast(0)
    return when {
        minutes<1 -> "now"
        minutes<60 -> "$minutes min ago"
        minutes<1440 -> "${minutes/60} h ago"
        minutes<10080 -> "${minutes/1440} d ago"
        else -> DateTimeFormatter.ofPattern("MMM d",Locale.getDefault()).withZone(ZoneId.systemDefault()).format(time)
    }
}

@Composable private fun BookingDetailDialog(item:Map<String,Any>,role:String,vm:AppViewModel,close:()->Unit,onReview:()->Unit,onMessage:(Long)->Unit){
    val history=item["history"] as? List<*> ?: emptyList<Any>()
    var confirmCancel by remember{mutableStateOf(false)}
    AlertDialog(onDismissRequest=close,title={Text(stringResource(R.string.booking_details))},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
        Text(item["service"].toString(),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold);Text(stringResource(R.string.service_by_provider,item["category"].toString(),item["provider"].toString()));Text(stringResource(R.string.customer_name,item["customer"].toString()));Text(formatDateTime(item["scheduled_at"]));Text(stringResource(R.string.duration_total_price,item["duration_hours"].toString(),item.money("total_price")));Text(stringResource(R.string.address_value,item["address"].toString()));if(!item["notes"].toString().isNullOrBlank())Text(stringResource(R.string.notes_value,item["notes"].toString()));StatusBadge(item["status"].toString());Text(stringResource(R.string.status_history),fontWeight=FontWeight.Bold);history.filterIsInstance<Map<String,Any>>().forEach{Text(stringResource(R.string.status_history_entry,statusLabel(it["status"].toString()),formatDateTime(it["changed_at"]))) }
    }},confirmButton={Column(horizontalAlignment=Alignment.End){if(role=="CUSTOMER"||role=="PROVIDER")TextButton(onClick={onMessage(item.lng("id"))}){Text(stringResource(R.string.message_professional))};Row{if(role=="CUSTOMER"&&canCustomerCancel(item["status"].toString(),item["scheduled_at"]))TextButton(onClick={confirmCancel=true}){Text(stringResource(R.string.cancel))};if(role=="PROVIDER"&&item["status"]=="PENDING"){TextButton(onClick={vm.bookingStatus(item.lng("id"),"REJECTED");close()}){Text(stringResource(R.string.decline))};Button(onClick={vm.bookingStatus(item.lng("id"),"ACCEPTED");close()}){Text(stringResource(R.string.accept))}};if(role=="PROVIDER"&&item["status"]=="ACCEPTED")Button(onClick={vm.bookingStatus(item.lng("id"),"COMPLETED");close()}){Text(stringResource(R.string.complete))};if(role=="CUSTOMER"&&item["status"]=="COMPLETED"&&item["reviewed"]!=true)TextButton(onClick=onReview){Text(stringResource(R.string.review))};TextButton(onClick=close){Text(stringResource(R.string.close))}}}})
    if(confirmCancel)AlertDialog(onDismissRequest={confirmCancel=false},title={Text(stringResource(R.string.cancel_booking))},text={Text(stringResource(R.string.confirm_cancel_booking))},confirmButton={Button(onClick={confirmCancel=false;vm.cancelBooking(item.lng("id"));close()},colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.error)){Text(stringResource(R.string.cancel_booking))}},dismissButton={TextButton(onClick={confirmCancel=false}){Text(stringResource(R.string.close))}})
}

@Composable private fun ProviderServices(s:AppState,vm:AppViewModel,onEdit:(Map<String,Any>)->Unit,onAdd:()->Unit) {
    var removeTarget by remember{mutableStateOf<Map<String,Any>?>(null)}
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){Text(stringResource(R.string.my_services),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Button(onClick=onAdd){Text(stringResource(R.string.add_service))}}
        val providerServices=s.services.filter{it.lng("provider_id")==s.session?.user?.lng("id")}
        if(providerServices.isEmpty()) EmptyState(stringResource(R.string.your_business_starts_here),stringResource(R.string.no_service_empty_detail))
        providerServices.forEach { item->GlassCard(Modifier.fillMaxWidth()){Column(Modifier.padding(AppSpacing.md)){Text(item["title"].toString(),fontWeight=FontWeight.Bold);Text(stringResource(R.string.category_and_price,item["category"].toString(),item.money("price")));Row{TextButton(onClick={onEdit(item)}){Text(stringResource(R.string.edit))};TextButton(onClick={removeTarget=item}){Text(stringResource(R.string.remove))}}}}}
    }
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
            items(upcoming.filterIsInstance<Map<String,Any>>()){b->GlassCard(Modifier.fillMaxWidth()){Column(Modifier.padding(AppSpacing.md)){Text(b["service"].toString(),fontWeight=FontWeight.Bold);Text(stringResource(R.string.customer_and_datetime,b["customer"].toString(),formatDateTime(b["scheduled_at"])));StatusBadge(b["status"].toString())}}}
            item{Text(stringResource(R.string.profile_reviews),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=AppSpacing.md))}
            if(s.providerReviews.isEmpty())item{Text(stringResource(R.string.no_reviews_yet),color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(vertical=AppSpacing.sm))}
            items(s.providerReviews){review->GlassCard(Modifier.fillMaxWidth()){Column(Modifier.padding(AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.xxs)){
                Text(stringResource(R.string.review_rating_and_customer,review["rating"]?:"",review["customer"]?:""),fontWeight=FontWeight.SemiBold)
                review["comment"]?.toString()?.takeIf{it.isNotBlank()}?.let{Text(it)}
                review["created_at"]?.let{Text(formatDateTime(it),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
            }}}
        }
    }
}

@Composable private fun Account(s:AppState,vm:AppViewModel,onBookings:()->Unit,onInbox:()->Unit){
    val user=s.session?.user.orEmpty()
    val displayName=user["name"]?.toString().orEmpty()
    var name by remember(user["name"]){mutableStateOf(displayName)}
    var phone by remember(user["phone"]){mutableStateOf(user["phone"]?.toString().orEmpty())}
    var editing by remember{mutableStateOf(false)}
    var showingHelp by remember{mutableStateOf(false)}
    var confirmSignOut by remember{mutableStateOf(false)}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top=AppSpacing.sm,bottom=AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)){
        GlassCard(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.large,border=BorderStroke(1.dp,AuthOutline.copy(alpha=.4f)),colors=CardDefaults.cardColors(containerColor=AuthCardSurface)) {
            Column(Modifier.fillMaxWidth().padding(AppSpacing.md),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
                ProviderAvatar(null,displayName,88.dp)
                Text(displayName,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,color=AuthText)
                AssistChip(onClick={},label={Text(roleLabel(user["role"]?.toString().orEmpty()))})
                HorizontalDivider(color=AuthOutline.copy(alpha=.3f))
                ProfileInfoRow(Icons.Outlined.Phone,stringResource(R.string.phone),phone.ifBlank{stringResource(R.string.not_added)})
                ProfileInfoRow(Icons.Outlined.Email,stringResource(R.string.email),user["email"]?.toString().orEmpty())
                ProfileInfoRow(Icons.Outlined.AccountCircle,stringResource(R.string.username),user["username"]?.toString()?.let{"@$it"}?:stringResource(R.string.not_added))
                OutlinedButton(onClick={editing=true},modifier=Modifier.fillMaxWidth()) { Text(stringResource(R.string.edit_profile)) }
            }
        }
        GlassCard(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.large,border=BorderStroke(1.dp,AuthOutline.copy(alpha=.4f)),colors=CardDefaults.cardColors(containerColor=AuthCardSurface)) {
            Column {
                ProfileMenuRow(Icons.AutoMirrored.Outlined.EventNote,stringResource(R.string.my_bookings_title),onBookings)
                HorizontalDivider(Modifier.padding(start=58.dp),color=AuthOutline.copy(alpha=.22f))
                ProfileMenuRow(Icons.Outlined.Email,stringResource(R.string.inbox),onInbox)
                HorizontalDivider(Modifier.padding(start=58.dp),color=AuthOutline.copy(alpha=.22f))
                ProfileMenuRow(Icons.Outlined.Settings,stringResource(R.string.account_settings),{editing=true})
                HorizontalDivider(Modifier.padding(start=58.dp),color=AuthOutline.copy(alpha=.22f))
                ProfileMenuRow(Icons.Outlined.HelpOutline,stringResource(R.string.help_and_support),{showingHelp=true})
            }
        }
        Button(onClick={confirmSignOut=true},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(stringResource(R.string.sign_out))}
    }
    if(editing) AlertDialog(onDismissRequest={editing=false},title={Text(stringResource(R.string.edit_profile))},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
        Field(stringResource(R.string.full_name),name,{name=it})
        Field(stringResource(R.string.phone),phone,{phone=it})
        Text(stringResource(R.string.email_cannot_be_changed),style=MaterialTheme.typography.bodySmall,color=AuthMuted)
    }},confirmButton={Button(onClick={editing=false;vm.updateAccount(name.trim(),phone.trim())},enabled=name.isNotBlank()&&!s.loading){Text(stringResource(if(s.loading)R.string.saving else R.string.save_changes))}},dismissButton={TextButton(onClick={editing=false}){Text(stringResource(R.string.cancel))}})
    if(showingHelp) AlertDialog(onDismissRequest={showingHelp=false},title={Text(stringResource(R.string.help_and_support))},text={Text(stringResource(R.string.profile_help_detail))},confirmButton={TextButton(onClick={showingHelp=false}){Text(stringResource(R.string.close))}})
    if(confirmSignOut)AlertDialog(onDismissRequest={confirmSignOut=false},title={Text(stringResource(R.string.confirm_sign_out_title))},text={Text(stringResource(R.string.confirm_sign_out_message))},confirmButton={Button(onClick={confirmSignOut=false;vm.logout()}){Text(stringResource(R.string.sign_out))}},dismissButton={TextButton(onClick={confirmSignOut=false}){Text(stringResource(R.string.cancel))}})
}

@Composable private fun ProfileInfoRow(icon:ImageVector,label:String,value:String){
    Row(Modifier.fillMaxWidth().padding(vertical=AppSpacing.xs),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
        Icon(icon,contentDescription=null,tint=AuthAccent,modifier=Modifier.size(22.dp))
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(AppSpacing.xxs)) {
            Text(label,style=MaterialTheme.typography.labelMedium,color=AuthMuted)
            Text(value,style=MaterialTheme.typography.bodyLarge,color=AuthText,maxLines=1)
        }
    }
}

@Composable private fun ProfileMenuRow(icon:ImageVector,title:String,onClick:()->Unit){
    Row(Modifier.fillMaxWidth().clickable(onClick=onClick).padding(horizontal=AppSpacing.md,vertical=AppSpacing.xs),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.sm)) {
        Icon(icon,contentDescription=null,tint=AuthMuted,modifier=Modifier.size(24.dp))
        Text(title,style=MaterialTheme.typography.titleSmall,color=AuthText,modifier=Modifier.weight(1f))
        Icon(Icons.Outlined.ChevronRight,contentDescription=null,tint=AuthMuted)
    }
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
        GlassCard(Modifier.fillMaxWidth()){Column(Modifier.padding(AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
            Text(stringResource(R.string.bookings_by_category),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
            val max=categories.maxOfOrNull{it["bookings"].toIntValue()}?:0
            if(categories.isEmpty())Text(stringResource(R.string.no_report_data),color=MaterialTheme.colorScheme.onSurfaceVariant)
            categories.forEach{ReportBar(it["name"].toString(),it["bookings"].toIntValue(),max,MaterialTheme.colorScheme.primary)}
        }}
        GlassCard(Modifier.fillMaxWidth()){Column(Modifier.padding(AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
            Text(stringResource(R.string.bookings_by_status),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
            val max=statuses.maxOfOrNull{it["count"].toIntValue()}?:0
            if(statuses.isEmpty())Text(stringResource(R.string.no_report_data),color=MaterialTheme.colorScheme.onSurfaceVariant)
            statuses.forEach{ReportBar(statusLabel(it["status"].toString()),it["count"].toIntValue(),max,MaterialTheme.colorScheme.tertiary)}
        }}
        Text(stringResource(R.string.top_rated_providers),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=AppSpacing.xs))
        if(top.isEmpty())Text(stringResource(R.string.no_report_data),color=MaterialTheme.colorScheme.onSurfaceVariant)
        top.forEach{provider->GlassCard(Modifier.fillMaxWidth()){Row(Modifier.padding(AppSpacing.md),horizontalArrangement=Arrangement.SpaceBetween){Text(provider["name"].toString(),fontWeight=FontWeight.SemiBold);Text(stringResource(R.string.rating_and_reviews,provider["rating"].toString(),provider["reviews"].toString()))}}}
        Text(stringResource(R.string.recent_bookings),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=AppSpacing.xs))
        if(recent.isEmpty())Text(stringResource(R.string.no_recent_bookings),color=MaterialTheme.colorScheme.onSurfaceVariant)
        recent.forEach{booking->GlassCard(Modifier.fillMaxWidth()){Column(Modifier.padding(AppSpacing.md),verticalArrangement=Arrangement.spacedBy(AppSpacing.xxs)){Text(booking["service"].toString(),fontWeight=FontWeight.SemiBold);Text(stringResource(R.string.customer_and_datetime,booking["customer"].toString(),formatDateTime(booking["scheduled_at"])));StatusBadge(booking["status"].toString())}}}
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
@Composable private fun Metric(label:String,value:Any?,modifier:Modifier=Modifier) { GlassCard(modifier){Column(Modifier.padding(14.dp)){Text(value?.toString()?:"0",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary);Text(label,style=MaterialTheme.typography.labelMedium)}} }
@Composable private fun ColumnScope.AdminUsers(s:AppState,vm:AppViewModel,onAdd:()->Unit,onEdit:(Map<String,Any>)->Unit){
    var search by remember{mutableStateOf("")};var role by remember{mutableStateOf("ALL")}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text(stringResource(R.string.user_accounts),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Button(onClick=onAdd){Text(stringResource(R.string.add))}}
    OutlinedTextField(search,{search=it},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text(stringResource(R.string.search_users))},trailingIcon={if(search.isNotEmpty())IconButton(onClick={search=""}){Icon(Icons.Outlined.Close,contentDescription=stringResource(R.string.clear_search))}})
    LazyRow(horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs),contentPadding=PaddingValues(vertical=AppSpacing.xs)){
        items(listOf("ALL","CUSTOMER","PROVIDER","ADMIN")){filter->FilterChip(selected=role==filter,onClick={role=filter},label={Text(when(filter){"ALL"->stringResource(R.string.all_roles);else->roleLabel(filter)})})}
    }
    val visible=s.users.filter{u->(role=="ALL"||u["role"]==role)&&(search.isBlank()||listOf("name","email","username").any{u[it]?.toString()?.contains(search,true)==true})}
    LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(AppSpacing.xs),contentPadding=PaddingValues(bottom=AppSpacing.md)){
        items(visible){u->GlassCard(Modifier.fillMaxWidth()){Row(Modifier.padding(AppSpacing.md).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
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
        items(s.adminCategories){c->GlassCard(Modifier.fillMaxWidth()){Row(Modifier.padding(AppSpacing.md).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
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
@Composable private fun Field(label:String,value:String,onValue:(String)->Unit,singleLine:Boolean=true,password:Boolean=false,authStyle:Boolean=false){
    var passwordVisible by remember { mutableStateOf(false) }
    OutlinedTextField(value=value,onValueChange=onValue,label={Text(label)},singleLine=singleLine,modifier=Modifier.fillMaxWidth(),
        visualTransformation=if(password&&!passwordVisible)PasswordVisualTransformation() else VisualTransformation.None,
        colors=if(authStyle)OutlinedTextFieldDefaults.colors(focusedTextColor=AuthText,unfocusedTextColor=AuthText,focusedContainerColor=AuthFieldSurface,unfocusedContainerColor=AuthFieldSurface,focusedBorderColor=AuthAccent,unfocusedBorderColor=AuthOutline.copy(alpha=.7f),focusedLabelColor=AuthAccent,unfocusedLabelColor=AuthMuted,cursorColor=AuthAccent,focusedTrailingIconColor=AuthAccent,unfocusedTrailingIconColor=AuthMuted) else OutlinedTextFieldDefaults.colors(),
        trailingIcon=if(password)({IconButton(onClick={passwordVisible=!passwordVisible}){Icon(if(passwordVisible)Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,contentDescription=stringResource(if(passwordVisible)R.string.hide_password else R.string.show_password))}}) else null)
}
private fun canCustomerCancel(status:String,scheduled:Any?):Boolean=when(status){
    "PENDING"->true
    "ACCEPTED"->runCatching{OffsetDateTime.parse(scheduled.toString()).isAfter(OffsetDateTime.now().plusHours(24))}.getOrDefault(false)
    else->false
}
@Composable private fun GlassCard(
    modifier:Modifier=Modifier,
    shape:androidx.compose.ui.graphics.Shape=MaterialTheme.shapes.medium,
    elevation:CardElevation=CardDefaults.cardElevation(defaultElevation=4.dp),
    border:BorderStroke?=BorderStroke(1.dp,GlassBorder),
    colors:CardColors=CardDefaults.cardColors(containerColor=GlassSurface),
    onClick:(()->Unit)?=null,
    content:@Composable ColumnScope.()->Unit
) {
    if(onClick==null) Card(modifier=modifier,shape=shape,colors=colors,elevation=elevation,border=border,content=content)
    else Card(onClick=onClick,modifier=modifier,shape=shape,colors=colors,elevation=elevation,border=border,content=content)
}
@Composable private fun ErrorCard(message:String){GlassCard(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.errorContainer),modifier=Modifier.fillMaxWidth().padding(vertical=4.dp)){Text(message,Modifier.padding(10.dp),color=MaterialTheme.colorScheme.onErrorContainer)} }
@Composable private fun EmptyState(title:String,detail:String,actionLabel:String?=null,onAction:(()->Unit)?=null){
    Column(Modifier.fillMaxWidth().padding(vertical=AppSpacing.xxl),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(AppSpacing.xs)){
        Text(title,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
        Text(detail,color=MaterialTheme.colorScheme.onSurfaceVariant,style=MaterialTheme.typography.bodyMedium)
        if(actionLabel!=null && onAction!=null) OutlinedButton(onClick=onAction,modifier=Modifier.padding(top=AppSpacing.xs)){Text(actionLabel)}
    }
}

@Composable private fun LoadingPlaceholder(){
    GlassCard(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.medium,colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceVariant)){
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
@Composable private fun OfflineBanner(){GlassCard(Modifier.fillMaxWidth().padding(vertical=AppSpacing.xxs),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.tertiaryContainer)){Text(stringResource(R.string.offline_banner),Modifier.padding(horizontal=AppSpacing.md,vertical=AppSpacing.xs),color=MaterialTheme.colorScheme.onTertiaryContainer,style=MaterialTheme.typography.labelLarge)}}
private fun Map<String,Any>.lng(key:String):Long=(this[key] as? Number)?.toLong()?:this[key]?.toString()?.toDoubleOrNull()?.toLong()?:0L
private fun Map<String,Any>.dec(key:String):Double=(this[key] as? Number)?.toDouble()?:this[key]?.toString()?.toDoubleOrNull()?:0.0
private fun Map<String,Any>.money(key:String):String="%.2f".format(dec(key))
private fun Double.oneDecimal()="%.1f".format(this)
private fun formatDateTime(value:Any?):String=runCatching{OffsetDateTime.parse(value.toString()).atZoneSameInstant(ZoneId.of("Africa/Nairobi")).format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a",Locale.getDefault()))}.getOrDefault(value?.toString().orEmpty())
