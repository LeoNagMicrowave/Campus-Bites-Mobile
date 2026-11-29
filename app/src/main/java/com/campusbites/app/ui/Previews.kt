package com.campusbites.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.campusbites.app.data.*
import com.campusbites.app.domain.*
import com.campusbites.app.config.SchoolConfig
import com.campusbites.app.marketplace.Marketplace
import com.campusbites.app.admin.AdminDashboard

private val demoWorld=World(ready=true,settings=Settings(adminId="admin",campus=SchoolConfig.NAME,domain=SchoolConfig.STUDENT_EMAIL_DOMAIN),
    me=Person("buyer","Alex","","ST-1","Student",true,"",0),
    people=listOf(Person("seller","Sam Reyes","",null,"Student",true,"",0)),
    sellers=listOf(Seller("seller","Sam's Kitchen",0,"admin","application")),
    products=listOf(
        Product("rice","seller","Chicken rice bowl","Fresh chicken with rice and vegetables.","Meals",6500,12,pickup="Cafeteria",instructions="",createdAt=0,updatedAt=0),
        Product("bread","seller","Banana bread","Freshly baked banana bread.","Snacks",3500,8,pickup="Cafeteria",instructions="",createdAt=0,updatedAt=0)
    ))
@Preview(name="Phone menu",widthDp=400,heightDp=850,showBackground=true)
@Preview(name="Tablet menu",widthDp=900,heightDp=850,showBackground=true)
@Preview(name="Large font menu",widthDp=400,heightDp=850,fontScale=1.5f,showBackground=true)
@Composable
fun MarketplacePreview() {CampusTheme {Marketplace(demoWorld){}}}
@Preview(name="Admin",widthDp=400,heightDp=850,showBackground=true)
@Composable
fun DashboardPreview() {CampusTheme {AdminDashboard(demoWorld){}}}
