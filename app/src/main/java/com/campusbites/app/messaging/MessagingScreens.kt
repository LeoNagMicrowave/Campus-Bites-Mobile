package com.campusbites.app.messaging

import com.campusbites.app.ui.*

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusbites.app.data.*
import com.campusbites.app.domain.*
import java.time.Instant
import java.time.ZoneId

/** The order this chat is most likely about: the newest one between the two people. */
private fun World.orderBetween(a: String,b: String)=orders.filter {setOf(it.buyerId,it.sellerId)==setOf(a,b)}
    .sortedWith(compareBy<FoodOrder> {if(it.status in terminalStatuses) 1 else 0}.thenByDescending {it.placedAt}).firstOrNull()

@Composable
fun ConversationsScreen(w: World,go: (String)->Unit) {
    val me=w.me ?: return
    var query by rememberSaveable {mutableStateOf("")}
    val list=w.conversations.filter {c->
        val partner=w.person(if(c.first==me.id) c.second else c.first)
        listOf(partner?.name.orEmpty(),c.preview).any {it.contains(query.trim(),true)}
    }
    Screen {
        Heading("Messages","Food questions and pickup details, all in one place")
        Panel(padding=10.dp) {
            SearchBox(query,{query=it},"Search",quiet=true)
            if(w.conversations.isEmpty()) Column(Modifier.fillMaxWidth().padding(vertical=24.dp),horizontalAlignment=Alignment.CenterHorizontally,
                verticalArrangement=Arrangement.spacedBy(6.dp)) {
                BearLogo(48.dp)
                Text("No conversations yet",style=MaterialTheme.typography.titleMedium)
                Text("Open a food listing and choose Message seller.",style=MaterialTheme.typography.bodySmall,color=Muted)
            }
            Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
                list.forEach {c->
                    val partnerId=if(c.first==me.id) c.second else c.first
                    val partner=w.person(partnerId)
                    val last=w.messages.lastOrNull {it.conversationId==c.id}
                    val unread=last!=null && last.senderId!=me.id
                    val order=w.orderBetween(me.id,partnerId)
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role=Role.Button) {go("chat/"+c.id)}.padding(10.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        Avatar(partner?.name ?: "Student",42.dp,neutral=true)
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                Text(shortName(partner?.name ?: "Student"),Modifier.weight(1f),style=MaterialTheme.typography.titleSmall,maxLines=1)
                                Text(whenLabel(c.latestAt),style=MaterialTheme.typography.labelSmall,color=Muted)
                            }
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                Text((order?.let {it.title+" · "} ?: "")+c.preview.ifEmpty {"No messages yet"},Modifier.weight(1f),
                                    style=MaterialTheme.typography.bodySmall,color=Muted,maxLines=1,overflow=TextOverflow.Ellipsis)
                                if(unread) Box(Modifier.padding(start=8.dp).size(8.dp).clip(CircleShape).background(Color(0xFFC98A1B)))
                            }
                            if(partner?.active==false) Text("Sending paused",style=MaterialTheme.typography.labelSmall,color=Red)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatScreen(vm: CampusViewModel,w: World,id: String) {
    ChatContent(w,id,onRefresh=vm::retry) {text,token,saved->
        vm.action("Message saved",saved) {send(it,id,text,token)}
    }
}

@Composable
internal fun ChatContent(w: World,id: String,@Suppress("UNUSED_PARAMETER") onRefresh: ()->Unit,onSend: (String,String,()->Unit)->Unit) {
    val c=w.conversations.firstOrNull {it.id==id}
    if(c==null) {Screen {Empty("Conversation unavailable")};return}
    val me=w.me ?: return
    val partnerId=if(c.first==me.id) c.second else c.first
    val partner=w.person(partnerId)
    var text by rememberSaveable(id) {mutableStateOf("")}
    var token by rememberSaveable(id) {mutableStateOf(newId())}
    val messages=w.messages.filter {it.conversationId==id}
    val order=w.orderBetween(me.id,partnerId)
    val listState=rememberLazyListState()
    LaunchedEffect(id,messages.lastOrNull()?.id) {
        if(messages.isNotEmpty()) listState.scrollToItem(messages.lastIndex)
    }
    val canSend=partner?.active==true
    Box(Modifier.fillMaxSize(),contentAlignment=Alignment.TopCenter) {
    Column(Modifier.widthIn(max=640.dp).fillMaxSize()) {
        // Header: who, and which order this is about.
        Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Avatar(partner?.name ?: "Student",42.dp,neutral=true)
            Column(Modifier.weight(1f)) {
                Text(shortName(partner?.name ?: "Conversation"),style=MaterialTheme.typography.titleLarge.copy(fontSize=19.sp))
                val role=when {order==null -> "Student"; order.sellerId==partnerId -> "Seller · "+order.title; else -> "Buyer · "+order.title}
                Text(role,style=MaterialTheme.typography.bodySmall,color=Muted,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
        }
        if(order!=null) Box(Modifier.padding(horizontal=20.dp,vertical=8.dp)) {
            Ticket(amount=peso(order.total),compact=true) {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    FoodTile(w.products.firstOrNull {it.id==order.productId}?.category,order.image,Modifier.size(36.dp),iconSize=18.dp,corner=8.dp)
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                        Text(order.title+" × "+order.quantity,style=MaterialTheme.typography.titleSmall,maxLines=1,overflow=TextOverflow.Ellipsis)
                        Status(order.status)
                    }
                }
                IconLine(Icons.Outlined.Place,order.pickup)
            }
        }
        if(partner?.active==false) Box(Modifier.padding(horizontal=20.dp)) {Info("This student is suspended. You can read this conversation, but sending is paused.")}
        HorizontalDivider(color=Line)
        LazyColumn(state=listState,modifier=Modifier.weight(1f).fillMaxWidth(),
            contentPadding=PaddingValues(horizontal=20.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            if(messages.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(top=32.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    BearLogo(48.dp); Text("Say hello",style=MaterialTheme.typography.titleMedium)
                    Text("Ask about the food or agree on a pickup time.",style=MaterialTheme.typography.bodySmall,color=Muted)
                }
            }
            itemsIndexed(messages,key={_,m->m.id}) {i,m->
                val day=Instant.ofEpochMilli(m.at).atZone(ZoneId.systemDefault()).toLocalDate()
                val prev=messages.getOrNull(i-1)?.let {Instant.ofEpochMilli(it.at).atZone(ZoneId.systemDefault()).toLocalDate()}
                Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    if(prev!=day) Text(dayLabel(m.at),Modifier.fillMaxWidth(),style=MaterialTheme.typography.labelSmall,color=Muted,
                        textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                    Bubble(m,mine=m.senderId==me.id)
                }
            }
            val ready=order?.takeIf {it.status=="Ready for Pickup"}
            if(ready!=null) item {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center) {
                    Surface(color=GreenSoft,contentColor=Green,shape=RoundedCornerShape(8.dp)) {
                        Row(Modifier.padding(horizontal=10.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Check,null,Modifier.size(14.dp))
                            Text(shortName(ready.sellerName).substringBefore(' ')+" marked "+(if(ready.buyerId==me.id) "your" else "the")+" order as ready",
                                style=MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        HorizontalDivider(color=Line)
        Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal=16.dp,vertical=10.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(text,{text=it;token=newId()},placeholder={Text("Write a message",color=Muted)},
                isError=text.trim().length>2000,modifier=Modifier.weight(1f),minLines=1,maxLines=4,
                enabled=!LocalBusy.current && canSend,shape=RoundedCornerShape(14.dp),colors=campusFieldColors())
            val ok=canSend && text.trim().length in 1..2000
            Button({onSend(text,token) {text="";token=newId()}},enabled=ok && !LocalBusy.current,shape=RoundedCornerShape(12.dp),
                colors=ButtonDefaults.buttonColors(containerColor=Ink,contentColor=Color.White,disabledContainerColor=Soft,disabledContentColor=Muted),
                contentPadding=PaddingValues(horizontal=16.dp,vertical=12.dp),modifier=Modifier.heightIn(min=48.dp)) {
                Text("Send",style=MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Outlined.Send,null,Modifier.size(16.dp))
            }
        }
        if(text.trim().length>1800) Text(text.trim().length.toString()+" / 2000",Modifier.fillMaxWidth().background(Color.White).padding(horizontal=20.dp,vertical=4.dp),
            style=MaterialTheme.typography.labelSmall,color=if(text.trim().length>2000) Red else Muted)
    }
    }
}

@Composable
private fun Bubble(m: Message,mine: Boolean) {
    Column(Modifier.fillMaxWidth(),horizontalAlignment=if(mine) Alignment.End else Alignment.Start,verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Surface(color=if(mine) Ink else Quiet,contentColor=if(mine) Color.White else Ink,
            shape=RoundedCornerShape(topStart=14.dp,topEnd=14.dp,bottomStart=if(mine) 14.dp else 4.dp,bottomEnd=if(mine) 4.dp else 14.dp),
            border=if(mine) null else BorderStroke(1.dp,Line),modifier=Modifier.widthIn(max=300.dp)) {
            Text(m.text,Modifier.padding(horizontal=14.dp,vertical=10.dp),style=MaterialTheme.typography.bodyMedium)
        }
        Text(time(m.at),style=MaterialTheme.typography.labelSmall,color=Muted)
    }
}
