package com.campusbites.app.messaging

import com.campusbites.app.ui.*

import androidx.compose.foundation.layout.*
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
    val c=w.conversations.firstOrNull {it.id==id}
    if(c==null) {Screen {Empty("Conversation unavailable")};return}
    val me=w.me ?: return
    val partner=w.person(if(c.first==me.id) c.second else c.first)
    var text by rememberSaveable(id) {mutableStateOf("")}
    var token by rememberSaveable(id) {mutableStateOf(newId())}
    Screen {
        Heading(partner?.name ?: "Conversation","Ask about food or arrange your pickup.")
        if(partner?.active==false) Info("This student is suspended. You can read this conversation, but sending is paused.")
        val messages=w.messages.filter {it.conversationId==id}
        if(messages.isEmpty()) Empty("Say hello","No messages yet.")
        messages.forEach {m->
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
        OutlinedTextField(text,{text=it;token=newId()},label={Text("Write a message")},supportingText={Text(text.length.toString()+" / 2000")},modifier=Modifier.fillMaxWidth(),minLines=2,enabled=!LocalBusy.current)
        Action("Send",partner?.active==true && text.trim().length in 1..2000) {
            vm.action("Message saved",{text="";token=newId()}) {send(it,id,text,token)}
        }
        Secondary("Refresh",onClick=vm::retry)
    }
}
