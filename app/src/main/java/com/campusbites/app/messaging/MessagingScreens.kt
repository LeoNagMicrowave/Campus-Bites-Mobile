package com.campusbites.app.messaging

import com.campusbites.app.ui.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.campusbites.app.data.*
import com.campusbites.app.domain.*

@Composable
fun ConversationsScreen(w: World,go: (String)->Unit) {
    Screen {
        Heading("Messages","Food questions and pickup details, all in one place.")
        if(w.conversations.isEmpty()) Empty("No conversations yet","Open a food listing and choose Message seller.")
        w.conversations.forEach {c->
            val partner=w.person(if(c.first==w.me?.id) c.second else c.first)
            Panel(partner?.name ?: "Student",{go("chat/"+c.id)}) {
                Text(c.preview.ifEmpty {"No messages yet"})
                Text(date(c.latestAt))
                if(partner?.active==false) Text("Sending paused",color=Red)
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
internal fun ChatContent(w: World,id: String,onRefresh: ()->Unit,onSend: (String,String,()->Unit)->Unit) {
    val c=w.conversations.firstOrNull {it.id==id}
    if(c==null) {Screen {Empty("Conversation unavailable")};return}
    val me=w.me ?: return
    val partner=w.person(if(c.first==me.id) c.second else c.first)
    var text by rememberSaveable(id) {mutableStateOf("")}
    var token by rememberSaveable(id) {mutableStateOf(newId())}
    val messages=w.messages.filter {it.conversationId==id}
    val listState=rememberLazyListState()
    LaunchedEffect(id,messages.lastOrNull()?.id) {
        if(messages.isNotEmpty()) listState.scrollToItem(messages.lastIndex)
    }
    Box(Modifier.fillMaxSize(),contentAlignment=Alignment.TopCenter) {
    Column(Modifier.widthIn(max=760.dp).fillMaxSize().padding(horizontal=16.dp),
        verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Heading(partner?.name ?: "Conversation")
        if(partner?.active==false) Info("This student is suspended. You can read this conversation, but sending is paused.")
        LazyColumn(state=listState,modifier=Modifier.weight(1f).fillMaxWidth(),
            contentPadding=PaddingValues(vertical=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        if(messages.isEmpty()) item {Empty("Say hello","No messages yet.")}
        items(messages,key={it.id}) {m->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=if(m.senderId==me.id) Arrangement.End else Arrangement.Start) {
                Surface(color=if(m.senderId==me.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    shape=MaterialTheme.shapes.medium,modifier=Modifier.widthIn(max=500.dp).fillMaxWidth(.88f)) {
                    Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Text(if(m.senderId==me.id) "You" else partner?.name.orEmpty(),style=MaterialTheme.typography.labelMedium)
                        Text(m.text)
                        Text(date(m.at),style=MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        }
        OutlinedTextField(text,{text=it;token=newId()},label={Text("Write a message")},
            supportingText={Text(text.length.toString()+" / 2000")},isError=text.trim().length>2000,
            modifier=Modifier.fillMaxWidth(),minLines=1,maxLines=3,enabled=!LocalBusy.current && partner?.active==true)
        Row(Modifier.fillMaxWidth().padding(bottom=8.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Box(Modifier.weight(1f)) {Secondary("Refresh",onClick=onRefresh)}
            Box(Modifier.weight(1f)) {
                Action("Send",partner?.active==true && text.trim().length in 1..2000) {
                    onSend(text,token) {text="";token=newId()}
                }
            }
        }
    }
    }
}
