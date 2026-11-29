package com.campusbites.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.campusbites.app.data.*
import com.campusbites.app.domain.*
import com.campusbites.app.config.SchoolConfig
import com.campusbites.app.marketplace.Marketplace
import com.campusbites.app.admin.AdminDashboard
import com.campusbites.app.messaging.ChatContent

private val demoWorld=World(ready=true,settings=Settings(adminId="admin",campus=SchoolConfig.NAME,domain=SchoolConfig.STUDENT_EMAIL_DOMAIN),
    me=Person("buyer","Alex","","ST-1","Student",true,"",0),
    people=listOf(Person("seller","Sam Reyes","",null,"Student",true,"",0)),
    sellers=listOf(Seller("seller","Sam's Kitchen",0,"admin","application")),
    products=listOf(
        Product("rice","seller","Chicken rice bowl","Fresh chicken with rice and vegetables.","Meals",6500,12,pickup="Cafeteria",instructions="",createdAt=0,updatedAt=0),
        Product("bread","seller","Banana bread","Freshly baked banana bread.","Snacks",3500,8,pickup="Cafeteria",instructions="",createdAt=0,updatedAt=0)
    ))
private val chatWorld=demoWorld.copy(
    conversations=listOf(Conversation("chat","buyer","seller",0,0)),
    messages=(1..20).map {Message("message-$it","token-$it","chat",
        if(it%2==0) "buyer" else "seller",if(it%2==0) "Can I pick up at the cafeteria?" else "Yes, your food will be ready at noon.",0)}
)

@Preview(name="Chat phone",widthDp=400,heightDp=700,showBackground=true)
@Preview(name="Chat large font",widthDp=320,heightDp=600,fontScale=1.5f,showBackground=true)
@Composable
fun ChatPreview() {CampusTheme {ChatContent(chatWorld,"chat",onRefresh={}) {_,_,_->}}}

@Preview(name="Phone menu",widthDp=400,heightDp=850,showBackground=true)
@Preview(name="Tablet menu",widthDp=900,heightDp=850,showBackground=true)
@Preview(name="Large font menu",widthDp=400,heightDp=850,fontScale=1.5f,showBackground=true)
@Composable
fun MarketplacePreview() {CampusTheme {Marketplace(demoWorld){}}}
@Preview(name="Admin",widthDp=400,heightDp=850,showBackground=true)
@Preview(name="Admin narrow",widthDp=320,heightDp=850,showBackground=true)
@Preview(name="Admin large font",widthDp=400,heightDp=850,fontScale=1.5f,showBackground=true)
@Preview(name="Admin tablet",widthDp=900,heightDp=1000,showBackground=true)
@Composable
fun DashboardPreview() {CampusTheme {AdminDashboard(demoWorld){}}}

private val applicant=Person("applicant","Alex Santos","alex@ciit.edu.ph","CIIT-001","Student",true,"",0)
private val pendingApplication=ApplicationRecord("application",applicant.id,applicant.name,applicant.studentId!!,applicant.email,
    "Alex's Kitchen","Meals|Snacks","I would like to offer freshly prepared meals and snacks to other CIIT students.",
    acceptedAt=1796000400000,submittedAt=1796000400000)

@Preview(name="Seller application",widthDp=400,heightDp=1000,showBackground=true)
@Preview(name="Seller application large font",widthDp=400,heightDp=1000,fontScale=1.5f,showBackground=true)
@Composable
fun SellerApplicationPreview() {CampusTheme {com.campusbites.app.seller.SellerApplicationScreen(applicant,null) {_,_,_,_->}}}

@Preview(name="Seller pending review",widthDp=400,heightDp=1000,showBackground=true)
@Composable
fun SellerPendingPreview() {CampusTheme {com.campusbites.app.seller.SellerApplicationScreen(applicant,pendingApplication) {_,_,_,_->}}}
