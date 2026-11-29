package com.campusbites.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.campusbites.app.CampusApplication
import com.campusbites.app.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

val Ink=Color(0xFF26231E)
val Cream=Color(0xFFF7F2D3)
val Yellow=Color(0xFFFFCF3D)
val Red=Color(0xFFA72C1C)
val LocalBusy=staticCompositionLocalOf { false }
val LocalNotice=staticCompositionLocalOf<String?> { null }
val LocalBackInterceptor=staticCompositionLocalOf<((()->Unit)?)->Unit> { {} }

@Composable
fun CampusTheme(content: @Composable ()->Unit) {
    MaterialTheme(
        colorScheme=lightColorScheme(primary=Ink,onPrimary=Cream,primaryContainer=Color(0xFFFFE9A1),
            onPrimaryContainer=Ink,secondary=Color(0xFF346939),onSecondary=Color.White,
            secondaryContainer=Color(0xFFE4EFDE),onSecondaryContainer=Ink,outlineVariant=Color(0xFFD7D1BE),
            background=Cream,onBackground=Ink,surface=Color(0xFFFFFDFD),onSurface=Ink,
            surfaceVariant=Color(0xFFEAE4D5),onSurfaceVariant=Color(0xFF5D584F),
            error=Red,outline=Color(0xFF827B6B)),
        shapes=Shapes(extraSmall=RoundedCornerShape(12.dp),small=RoundedCornerShape(12.dp),medium=RoundedCornerShape(20.dp),large=RoundedCornerShape(24.dp)),
        content={Surface(Modifier.fillMaxSize(),color=Cream,contentColor=Ink,content=content)}
    )
}
@Composable
fun Screen(content: @Composable ColumnScope.()->Unit) {
    Box(Modifier.fillMaxSize(),contentAlignment=Alignment.TopCenter) {
        Column(Modifier.widthIn(max=760.dp).fillMaxWidth().fillMaxHeight().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement=Arrangement.spacedBy(16.dp),content=content)
    }
}
@Composable
fun Heading(title: String,subtitle: String="") {
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text(title,modifier=Modifier.semantics {heading()},style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
        if(subtitle.isNotBlank()) Text(subtitle,style=MaterialTheme.typography.bodyMedium)
    }
}
@Composable
fun Panel(title: String="", onClick: (() -> Unit)?=null, modifier: Modifier = Modifier, titleMinLines: Int = 1, content: @Composable ColumnScope.()->Unit) {
    val m = Modifier.fillMaxWidth().then(modifier)
    Card(modifier = if (onClick != null) m.clickable(role=Role.Button,onClick = onClick) else m,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Ink.copy(alpha = .2f))) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (title.isNotEmpty()) Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, minLines = titleMinLines)
            content()
        }
    }
}
@Composable
fun Info(text: String) {
    Surface(color=Color(0xFFE8F1FF),contentColor=Color(0xFF17365D),shape=RoundedCornerShape(12.dp)) {
        Text(text,Modifier.fillMaxWidth().padding(14.dp),style=MaterialTheme.typography.bodyMedium)
    }
}
@Composable
fun Empty(title: String="Nothing here yet",detail: String="Saved records will appear here.") {
    Panel {
        Surface(color=MaterialTheme.colorScheme.primaryContainer,shape=RoundedCornerShape(12.dp)) {
            Icon(Icons.Outlined.Restaurant,null,Modifier.padding(12.dp).size(24.dp))
        }
        Text(title,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
        Text(detail,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable
fun Status(value: String) {
    val color=when(value) {
        "Completed","Approved","Approved seller","Active","Ready for Pickup" -> Color(0xFF245C2D)
        "Pending" -> Color(0xFF705000)
        "Accepted","Preparing","Buyer" -> Color(0xFF17365D)
        "Rejected","Cancelled","Hidden","Suspended" -> Red
        else -> Color(0xFF5D584F)
    }
    Surface(color=color.copy(alpha=.09f),contentColor=color,shape=RoundedCornerShape(8.dp)) {
        Text(value,Modifier.padding(horizontal=10.dp,vertical=6.dp),style=MaterialTheme.typography.labelLarge)
    }
}
@Composable
fun Action(label: String,enabled: Boolean=true,onClick: ()->Unit) {
    Button(onClick=onClick,enabled=enabled && !LocalBusy.current,colors=ButtonDefaults.buttonColors(containerColor=Yellow,contentColor=Ink),modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) { Text(label) }
}
@Composable
fun Secondary(label: String,enabled: Boolean=true,onClick: ()->Unit) {
    OutlinedButton(onClick=onClick,enabled=enabled && !LocalBusy.current,colors=ButtonDefaults.outlinedButtonColors(contentColor=Ink),modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) { Text(label) }
}
data class Input(val label: String,val initial: String="",val password: Boolean=false,val type: KeyboardType=KeyboardType.Text,val multiline: Boolean=false)
@Composable
fun Field(input: Input,onState: (String)->Unit): String {
    var saved by rememberSaveable(input.label) { mutableStateOf(input.initial) }
    var secret by remember(input.label) { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    val value=if(input.password) secret else saved
    OutlinedTextField(value,{ if(input.password) secret=it else saved=it; onState(it) },
        label={ Text(input.label) },modifier=Modifier.fillMaxWidth(),enabled=!LocalBusy.current,
        singleLine=!input.multiline,minLines=if(input.multiline) 3 else 1,
        keyboardOptions=KeyboardOptions(keyboardType=if(input.password) KeyboardType.Password else input.type,imeAction=if(input.multiline) ImeAction.Default else ImeAction.Next),
        visualTransformation=if(input.password && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon=if(input.password) { { TextButton({ visible=!visible }) { Text(if(visible) "Hide" else "Show") } } } else null)
    return value
}
@Composable
fun Form(inputs: List<Input>,submit: String,onSubmit: (List<String>)->Unit) {
    val values=inputs.map { Field(it,{}) }
    Action(submit) { onSubmit(values) }
}
@Composable
fun Choices(label: String,values: List<String>,selected: String,onSelect: (String)->Unit) {
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text(label,style=MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            values.forEach { FilterChip(selected==it,{ onSelect(it) },label={ Text(it) },enabled=!LocalBusy.current) }
        }
    }
}
@Composable
fun ConfirmAction(label: String,detail: String,reasonRequired: Boolean=false,enabled: Boolean=true,onConfirm: (String,()->Unit)->Unit) {
    val busy=LocalBusy.current
    var open by rememberSaveable { mutableStateOf(false) }
    Secondary(label,enabled) { open=true }
    if(open) {
        var reason by rememberSaveable { mutableStateOf("") }
        AlertDialog(onDismissRequest={ if(!busy) open=false },
            title={ Text(label) },text={
                Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Text(detail)
                    if(reasonRequired) OutlinedTextField(reason,{ reason=it },enabled=!busy,label={ Text("Reason (5–1000 characters)") },isError=reason.isNotEmpty() && reason.trim().length !in 5..1000,modifier=Modifier.fillMaxWidth())
                    LocalNotice.current?.let { Text(it,color=Red) }
                }
            },confirmButton={ TextButton({ onConfirm(reason,{open=false}) },enabled=!LocalBusy.current && (!reasonRequired || reason.trim().length in 5..1000)) { Text("Confirm",color=Ink) } },
            dismissButton={ TextButton({ open=false },enabled=!LocalBusy.current) { Text("Keep current",color=Ink) } })
    }
}
@Composable
fun FoodImage(reference: String?,modifier: Modifier=Modifier) {
    val app=LocalContext.current.applicationContext as? CampusApplication
    val bitmap by produceState<android.graphics.Bitmap?>(null,reference) {
        value=withContext(Dispatchers.IO) { reference?.let { runCatching { app?.images?.file(it)?.path?.let(BitmapFactory::decodeFile) }.getOrNull() } }
    }
    Box(modifier.fillMaxWidth().aspectRatio(1.65f).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFE8AC)),contentAlignment=Alignment.Center) {
        val image=bitmap
        if(image!=null) Image(image.asImageBitmap(),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        else Column(horizontalAlignment=Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.Restaurant,null,Modifier.size(42.dp),tint=Ink)
            Text("Campus Bites",style=MaterialTheme.typography.labelLarge)
        }
    }
}
fun date(value: Long): String = DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(value))
