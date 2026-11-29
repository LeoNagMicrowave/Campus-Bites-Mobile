package com.campusbites.app.auth

import com.campusbites.app.ui.*
import com.campusbites.app.config.SchoolConfig

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.*
import com.campusbites.app.domain.*
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(vm: CampusViewModel,setup: Boolean) {
    var register by rememberSaveable { mutableStateOf(false) }
    Screen {
        Surface(color=Yellow,shape=MaterialTheme.shapes.medium) {
            Icon(Icons.Outlined.Restaurant,null,Modifier.padding(18.dp).size(36.dp))
        }
        Heading(if(setup) "Welcome to Campus Bites" else if(register) "Join your campus" else "Good food, right on campus",
            if(setup) "Create your administrator account for "+SchoolConfig.NAME+"." else "Discover food from "+SchoolConfig.NAME+" student sellers.")
        if(setup) Info("Create the administrator account first. Students can register once setup is complete.")
        else if(register) Info("Use your @"+SchoolConfig.STUDENT_EMAIL_DOMAIN+" email to join "+SchoolConfig.NAME+". You can apply to become a seller from Sell Food.")
        Panel(if(setup) "Administrator details" else if(register) "Create your account" else "Welcome back") {
        key(setup,register) {
            if(setup) Form(listOf(Input("Administrator name"),Input("Login email",type=KeyboardType.Email),Input("Password",password=true),Input("Confirm password",password=true)),"Create administrator") {v->
                vm.auth("Administrator created. Log in to continue.") { setup(v[0],v[1],v[2],v[3]) }
            }
            else if(register) Form(listOf(Input("Full name"),Input("Student ID"),Input("School email",type=KeyboardType.Email),Input("Password",password=true),Input("Confirm password",password=true)),"Register as a buyer") {v->
                vm.auth("Account created. Log in to continue.",{ register=false }) {register(v[0],v[1],v[2],v[3],v[4])}
            }
            else Form(listOf(Input("Email",type=KeyboardType.Email),Input("Password",password=true)),"Login") {v->
                vm.auth("Welcome back") {login(v[0],v[1])}
            }
        }
        }
        if(!setup) Secondary(if(register) "Back to login" else "Create student account") {register=!register}
        Text("Campus pickup · Cash on pickup",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
