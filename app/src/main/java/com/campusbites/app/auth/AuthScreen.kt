package com.campusbites.app.auth

import com.campusbites.app.ui.*
import com.campusbites.app.config.SchoolConfig

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AuthScreen(vm: CampusViewModel,setup: Boolean) {
    var register by rememberSaveable { mutableStateOf(false) }
    Screen {
        Spacer(Modifier.height(12.dp))
        Brand(if(setup) "First-time setup" else if(register) "Create your account" else "Your campus. Your cravings.")
        Panel(padding=22.dp) {
            Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(if(setup) "Create the administrator" else if(register) "Join your campus" else "Welcome back",
                    style=MaterialTheme.typography.headlineSmall.copy(fontSize=24.sp))
                Text(if(setup) "This account approves sellers and manages the marketplace on this phone. You can only create one."
                    else if(register) "Use your @"+SchoolConfig.STUDENT_EMAIL_DOMAIN+" email to join "+SchoolConfig.NAME+". You can apply to sell from Sell."
                    else "Log in to reserve food from "+SchoolConfig.NAME+" student sellers.",
                    style=MaterialTheme.typography.bodyMedium,color=Muted)
            }
            key(setup,register) {
                if(setup) {
                    val v=listOf(Input("Full name",placeholder="e.g. Maria Santos"),
                        Input("Email",type=KeyboardType.Email,placeholder="name@"+SchoolConfig.STUDENT_EMAIL_DOMAIN),
                        Input("Password",password=true,hint="At least 8 characters"),Input("Confirm password",password=true)).map { Field(it,{}) }
                    Info("There's no default password and no password recovery. Write these details down somewhere safe before you continue.",Icons.Outlined.Lock)
                    Action("Create administrator") { vm.auth("Administrator created. Log in to continue.") { setup(v[0],v[1],v[2],v[3]) } }
                }
                else if(register) Form(listOf(Input("Full name",placeholder="e.g. Juan Dela Cruz"),Input("Student ID",placeholder="e.g. 2024-00117"),
                    Input("School email",type=KeyboardType.Email,placeholder="name@"+SchoolConfig.STUDENT_EMAIL_DOMAIN),
                    Input("Password",password=true,hint="At least 8 characters"),Input("Confirm password",password=true)),"Create account") {v->
                    vm.auth("Account created. Log in to continue.",{ register=false }) {register(v[0],v[1],v[2],v[3],v[4])}
                }
                else Form(listOf(Input("Email",type=KeyboardType.Email,placeholder="name@"+SchoolConfig.STUDENT_EMAIL_DOMAIN),Input("Password",password=true)),"Login") {v->
                    vm.auth("Welcome back") {login(v[0],v[1])}
                }
            }
        }
        if(!setup) Secondary(if(register) "Back to login" else "Create student account") {register=!register}
        Text(if(setup) "Only shown while this phone has no administrator" else "Campus pickup · Cash on pickup",
            Modifier.fillMaxWidth(),style=MaterialTheme.typography.bodySmall,color=Muted,textAlign=TextAlign.Center)
    }
}
