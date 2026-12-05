package com.campusbites.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusbites.app.CampusApplication
import com.campusbites.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// Palette from the Campus Bites desktop design: warm cream page, white cards, dark ink accents.
val Ink=Color(0xFF2E2925)          // text, dark buttons, selected pills
val Muted=Color(0xFF6B5E52)        // supporting text
val Cream=Color(0xFFF6F3ED)        // page background
val Sidebar=Color(0xFFEFEAE2)      // navigation bar, quiet fills
val Soft=Color(0xFFEDE5D8)         // soft tags, avatars, disabled buttons
val Quiet=Color(0xFFF6F2EA)        // inset boxes inside cards
val Line=Color(0xFFE8E2D9)         // card and divider hairlines
val LineStrong=Color(0xFFDAD3C8)   // field and button borders
val Yellow=Color(0xFFE9B949)       // low stock, unread dots
val YellowSoft=Color(0xFFF3E9D2)   // pending tag
val AmberInk=Color(0xFF6B5210)
val Green=Color(0xFF2F5A35)
val GreenSoft=Color(0xFFE3ECDF)
val Red=Color(0xFF8A3324)
val RedSoft=Color(0xFFF4E1DC)
val BlueInk=Color(0xFF2E4A5C)
val BlueSoft=Color(0xFFE2EBEE)
val LocalBusy=staticCompositionLocalOf { false }
val LocalNotice=staticCompositionLocalOf<String?> { null }
val LocalBackInterceptor=staticCompositionLocalOf<((()->Unit)?)->Unit> { {} }

// Instrument Sans throughout; semibold for headings, like the desktop design.
val BodyFont=FontFamily(Font(R.font.instrument_sans_regular,FontWeight.Normal),
    Font(R.font.instrument_sans_medium,FontWeight.Medium),Font(R.font.instrument_sans_semibold,FontWeight.SemiBold),
    Font(R.font.instrument_sans_semibold,FontWeight.Bold))
val DisplayFont=BodyFont

private fun campusType(): Typography {
    val t=Typography()
    fun body(x: TextStyle)=x.copy(fontFamily=BodyFont)
    fun display(x: TextStyle)=x.copy(fontFamily=DisplayFont,fontWeight=FontWeight.SemiBold,letterSpacing=(-0.3).sp)
    return Typography(displayLarge=display(t.displayLarge),displayMedium=display(t.displayMedium),displaySmall=display(t.displaySmall),
        headlineLarge=display(t.headlineLarge),headlineMedium=display(t.headlineMedium),headlineSmall=display(t.headlineSmall),
        titleLarge=display(t.titleLarge),titleMedium=body(t.titleMedium).copy(fontWeight=FontWeight.SemiBold),titleSmall=body(t.titleSmall).copy(fontWeight=FontWeight.SemiBold),
        bodyLarge=body(t.bodyLarge),bodyMedium=body(t.bodyMedium),bodySmall=body(t.bodySmall),
        labelLarge=body(t.labelLarge).copy(fontWeight=FontWeight.Medium),labelMedium=body(t.labelMedium),labelSmall=body(t.labelSmall))
}

@Composable
fun CampusTheme(content: @Composable ()->Unit) {
    MaterialTheme(
        colorScheme=lightColorScheme(primary=Ink,onPrimary=Color.White,primaryContainer=YellowSoft,
            onPrimaryContainer=Ink,secondary=Green,onSecondary=Color.White,
            secondaryContainer=GreenSoft,onSecondaryContainer=Green,outlineVariant=Line,
            background=Cream,onBackground=Ink,surface=Color.White,onSurface=Ink,
            surfaceVariant=Sidebar,onSurfaceVariant=Muted,surfaceContainer=Color.White,
            surfaceContainerLow=Color.White,surfaceContainerHigh=Color.White,surfaceContainerHighest=Sidebar,
            error=Red,errorContainer=RedSoft,outline=LineStrong),
        typography=campusType(),
        shapes=Shapes(extraSmall=RoundedCornerShape(8.dp),small=RoundedCornerShape(12.dp),medium=RoundedCornerShape(16.dp),large=RoundedCornerShape(20.dp)),
        content={Surface(Modifier.fillMaxSize(),color=Cream,contentColor=Ink,content=content)}
    )
}

/* ---------- Brand and page structure ---------- */

@Composable
fun BearLogo(size: Dp=36.dp) = Image(painterResource(R.drawable.bear),null,Modifier.size(size))

/** The bear logo with the app name, as on the desktop setup screen. */
@Composable
fun Brand(subtitle: String="") {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        BearLogo(38.dp)
        Column {
            Text("Campus Bites",style=MaterialTheme.typography.titleLarge.copy(fontSize=18.sp))
            if(subtitle.isNotBlank()) Text(subtitle,style=MaterialTheme.typography.labelMedium,color=Muted)
        }
    }
}

@Composable
fun Screen(content: @Composable ColumnScope.()->Unit) {
    Box(Modifier.fillMaxSize(),contentAlignment=Alignment.TopCenter) {
        Column(Modifier.widthIn(max=640.dp).fillMaxWidth().fillMaxHeight().verticalScroll(rememberScrollState())
            .padding(start=20.dp,end=20.dp,top=4.dp,bottom=28.dp),
            verticalArrangement=Arrangement.spacedBy(16.dp),content=content)
    }
}

/** Page title and subtitle, e.g. "Browse food / Fresh from classmates…". */
@Composable
fun Heading(title: String,subtitle: String="") {
    Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
        Text(title,modifier=Modifier.semantics {heading()},style=MaterialTheme.typography.headlineMedium.copy(fontSize=28.sp,lineHeight=34.sp))
        if(subtitle.isNotBlank()) Text(subtitle,style=MaterialTheme.typography.bodyMedium,color=Muted)
    }
}

/** A white card with a hairline border. */
@Composable
fun Panel(title: String="",onClick: (()->Unit)?=null,modifier: Modifier=Modifier,titleMinLines: Int=1,
          trailing: (@Composable ()->Unit)?=null,padding: Dp=18.dp,content: @Composable ColumnScope.()->Unit) {
    val m=Modifier.fillMaxWidth().then(modifier).clip(RoundedCornerShape(18.dp))
    Surface(modifier=if(onClick!=null) m.clickable(role=Role.Button,onClick=onClick) else m,
        shape=RoundedCornerShape(18.dp),color=Color.White,contentColor=Ink,border=BorderStroke(1.dp,Line)) {
        Column(Modifier.padding(padding),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            if(title.isNotEmpty() || trailing!=null) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text(title,Modifier.weight(1f),style=MaterialTheme.typography.titleLarge.copy(fontSize=19.sp),minLines=titleMinLines)
                trailing?.invoke()
            }
            content()
        }
    }
}

/** Quiet beige box used inside cards (student details, notes, quotes). */
@Composable
fun Inset(modifier: Modifier=Modifier,content: @Composable ColumnScope.()->Unit) {
    Surface(modifier.fillMaxWidth(),color=Quiet,contentColor=Ink,shape=RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp),content=content)
    }
}

@Composable
fun Info(text: String,icon: ImageVector?=null) {
    Surface(color=Quiet,contentColor=Ink,shape=RoundedCornerShape(12.dp),border=BorderStroke(1.dp,Line)) {
        Row(Modifier.fillMaxWidth().padding(14.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            if(icon!=null) Icon(icon,null,Modifier.size(16.dp).padding(top=2.dp),tint=Muted)
            Text(text,style=MaterialTheme.typography.bodyMedium,color=Muted)
        }
    }
}

/** A small label over a value, e.g. "Student ID / 123456". */
@Composable
fun LabelValue(label: String,value: String,modifier: Modifier=Modifier) {
    Column(modifier,verticalArrangement=Arrangement.spacedBy(2.dp)) {
        Text(label,style=MaterialTheme.typography.labelMedium,color=Muted)
        Text(value,style=MaterialTheme.typography.bodyLarge,fontWeight=FontWeight.Medium)
    }
}

@Composable
fun Empty(title: String="Nothing here yet",detail: String="Saved records will appear here.") {
    Panel {
        Column(Modifier.fillMaxWidth().padding(vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(8.dp)) {
            BearLogo(52.dp)
            Text(title,style=MaterialTheme.typography.titleMedium)
            Text(detail,color=Muted,style=MaterialTheme.typography.bodyMedium,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

/* ---------- Tags, pills, avatars ---------- */

@Composable
fun Tag(text: String,fill: Color=Soft,ink: Color=Muted) {
    Surface(color=fill,contentColor=ink,shape=RoundedCornerShape(6.dp)) {
        Text(text,Modifier.padding(horizontal=8.dp,vertical=3.dp),style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Medium,maxLines=1)
    }
}

/** Status tag in the desktop colours. Order statuses use buyer-friendly wording. */
@Composable
fun Status(value: String) {
    val (fill,ink)=when(value) {
        "Approved","Approved seller","Active","Ready for Pickup","Accepted rules" -> GreenSoft to Green
        "Pending" -> YellowSoft to AmberInk
        "Accepted","Preparing","Buyer" -> BlueSoft to BlueInk
        "Rejected","Cancelled","Hidden","Suspended","Removed" -> RedSoft to Red
        else -> Soft to Muted
    }
    Tag(statusLabel(value),fill,ink)
}
fun statusLabel(value: String)=when(value) {
    "Ready for Pickup" -> "Ready for pickup"
    "Completed" -> "Picked up"
    else -> value
}

/** Rounded filter pill: dark when selected, white with a border otherwise. */
@Composable
fun Pill(label: String,selected: Boolean,count: Int?=null,modifier: Modifier=Modifier,role: Role=Role.Tab,onClick: ()->Unit) {
    val busy=LocalBusy.current
    Surface(modifier.heightIn(min=38.dp).clip(RoundedCornerShape(50))
        .selectable(selected,enabled=!busy,role=role,onClick=onClick),
        color=if(selected) Ink else Color.White,contentColor=if(selected) Color.White else Ink,
        shape=RoundedCornerShape(50),border=if(selected) null else BorderStroke(1.dp,LineStrong)) {
        Row(Modifier.padding(horizontal=15.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(6.dp,Alignment.CenterHorizontally)) {
            Text(label,style=MaterialTheme.typography.labelLarge,maxLines=1)
            if(count!=null) Text(count.toString(),style=MaterialTheme.typography.labelSmall,color=if(selected) Color.White.copy(alpha=.75f) else Muted)
        }
    }
}

/** Multi-select pill (checkbox semantics), used for "What will you sell". */
@Composable
fun TogglePill(label: String,checked: Boolean,onChange: (Boolean)->Unit) {
    val busy=LocalBusy.current
    Surface(Modifier.heightIn(min=38.dp).clip(RoundedCornerShape(50)).toggleable(checked,enabled=!busy,role=Role.Checkbox,onValueChange=onChange),
        color=if(checked) Ink else Color.White,contentColor=if(checked) Color.White else Ink,
        shape=RoundedCornerShape(50),border=if(checked) null else BorderStroke(1.dp,LineStrong)) {
        Row(Modifier.padding(horizontal=15.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            if(checked) Icon(Icons.Outlined.Check,null,Modifier.size(15.dp))
            Text(label,style=MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun Choices(label: String,values: List<String>,selected: String,counts: Map<String,Int> = emptyMap(),onSelect: (String)->Unit) {
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        if(label.isNotBlank()) Text(label,style=MaterialTheme.typography.labelLarge,color=Muted)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            values.forEach { Pill(it,selected==it,counts[it]) { onSelect(it) } }
        }
    }
}

/** A white pill that opens a menu, like the desktop "Status / Sort" selects. */
@Composable
fun MenuPill(label: String,value: String,options: List<String>,onSelect: (String)->Unit) {
    var open by remember { mutableStateOf(false) }
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(label,style=MaterialTheme.typography.labelLarge,color=Muted)
        Box {
            Surface(Modifier.clip(RoundedCornerShape(10.dp)).clickable(role=Role.DropdownList) {open=true},color=Color.White,
                shape=RoundedCornerShape(10.dp),border=BorderStroke(1.dp,LineStrong)) {
                Row(Modifier.padding(start=12.dp,end=8.dp,top=8.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text(value,style=MaterialTheme.typography.labelLarge)
                    Icon(Icons.Outlined.ExpandMore,null,Modifier.size(18.dp))
                }
            }
            DropdownMenu(open,{open=false},containerColor=Color.White,shape=RoundedCornerShape(12.dp)) {
                options.forEach { DropdownMenuItem(text={Text(it)},onClick={onSelect(it);open=false}) }
            }
        }
    }
}

private val avatarTints=listOf(Soft to Ink,RedSoft to Red,BlueSoft to BlueInk,GreenSoft to Green)
fun initials(name: String)=name.split(' ').filter {it.isNotBlank()}.take(2).joinToString("") {it.first().uppercase()}.ifEmpty {"?"}
/** "Bea Marquez" → "Bea M." as in the design. */
fun shortName(name: String): String {
    val parts=name.trim().split(Regex("\\s+")).filter {it.isNotEmpty()}
    return if(parts.size<2) name.trim() else parts.first()+" "+parts.last().first().uppercase()+"."
}

@Composable
fun Avatar(name: String,size: Dp=40.dp,neutral: Boolean=false) {
    val (fill,ink)=if(neutral) Soft to Ink else avatarTints[Math.floorMod(name.hashCode(),avatarTints.size)]
    Box(Modifier.size(size).clip(CircleShape).background(fill),contentAlignment=Alignment.Center) {
        Text(initials(name),color=ink,fontWeight=FontWeight.SemiBold,fontSize=(size.value*0.36f).sp,maxLines=1)
    }
}

/* ---------- Buttons ---------- */

@Composable
fun Action(label: String,enabled: Boolean=true,modifier: Modifier=Modifier.fillMaxWidth(),icon: ImageVector?=null,onClick: ()->Unit) {
    Button(onClick=onClick,enabled=enabled && !LocalBusy.current,shape=RoundedCornerShape(12.dp),
        colors=ButtonDefaults.buttonColors(containerColor=Ink,contentColor=Color.White,disabledContainerColor=Soft,disabledContentColor=Muted),
        contentPadding=PaddingValues(horizontal=18.dp,vertical=12.dp),
        modifier=modifier.heightIn(min=48.dp)) {
        if(icon!=null) { Icon(icon,null,Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(label,style=MaterialTheme.typography.labelLarge,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
@Composable
fun Secondary(label: String,enabled: Boolean=true,modifier: Modifier=Modifier.fillMaxWidth(),danger: Boolean=false,icon: ImageVector?=null,onClick: ()->Unit) {
    OutlinedButton(onClick=onClick,enabled=enabled && !LocalBusy.current,shape=RoundedCornerShape(12.dp),
        border=BorderStroke(1.dp,LineStrong),
        colors=ButtonDefaults.outlinedButtonColors(containerColor=Color.White,contentColor=if(danger) Red else Ink,disabledContainerColor=Quiet,disabledContentColor=Muted),
        contentPadding=PaddingValues(horizontal=18.dp,vertical=12.dp),
        modifier=modifier.heightIn(min=48.dp)) {
        if(icon!=null) { Icon(icon,null,Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(label,style=MaterialTheme.typography.labelLarge,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

/** Square white icon button with a hairline border, like the desktop bell. */
@Composable
fun SquareIconButton(icon: ImageVector,description: String,badge: Int=0,onClick: ()->Unit) {
    Box {
        Surface(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).clickable(role=Role.Button,onClickLabel=description,onClick=onClick),
            color=Color.White,shape=RoundedCornerShape(12.dp),border=BorderStroke(1.dp,Line)) {
            Box(contentAlignment=Alignment.Center) { Icon(icon,description,Modifier.size(19.dp),tint=Ink) }
        }
        if(badge>0) Box(Modifier.align(Alignment.TopEnd).offset(x=5.dp,y=(-5).dp).size(18.dp).clip(CircleShape).background(Ink),
            contentAlignment=Alignment.Center) {
            Text(if(badge>9) "9+" else badge.toString(),color=Color.White,fontSize=10.sp,fontWeight=FontWeight.SemiBold)
        }
    }
}

/* ---------- Fields ---------- */

/** Text fields: white box, soft border, dark border when focused. */
@Composable
fun campusFieldColors()=OutlinedTextFieldDefaults.colors(focusedBorderColor=Ink,unfocusedBorderColor=LineStrong,
    focusedContainerColor=Color.White,unfocusedContainerColor=Color.White,disabledContainerColor=Quiet,
    focusedLabelColor=Ink,unfocusedLabelColor=Ink,cursorColor=Ink,focusedPlaceholderColor=Muted,unfocusedPlaceholderColor=Muted)

data class Input(val label: String,val initial: String="",val password: Boolean=false,val type: KeyboardType=KeyboardType.Text,
                 val multiline: Boolean=false,val placeholder: String="",val hint: String="")

/** A labelled field with the label above the box, as in the design. Passwords are never saved for restore. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Field(input: Input,onState: (String)->Unit,modifier: Modifier=Modifier.fillMaxWidth()): String {
    val state=if(input.password) remember(input.label) {TextFieldState()}
        else rememberSaveable(input.label,saver=TextFieldState.Saver) {TextFieldState(input.initial)}
    val callback by rememberUpdatedState(onState)
    LaunchedEffect(state) { snapshotFlow {state.text.toString()}.drop(1).collect {callback(it)} }
    val label: @Composable TextFieldLabelScope.()->Unit={ Text(input.label,style=MaterialTheme.typography.labelLarge,color=Ink) }
    val placeholder: (@Composable ()->Unit)?=if(input.placeholder.isNotBlank()) {{Text(input.placeholder)}} else null
    val hint: (@Composable ()->Unit)?=if(input.hint.isNotBlank()) {{Text(input.hint,color=Muted)}} else null
    if(input.password) {
        var visible by remember { mutableStateOf(false) }
        OutlinedSecureTextField(state,modifier=modifier,enabled=!LocalBusy.current,
            labelPosition=TextFieldLabelPosition.Above(),label=label,placeholder=placeholder,supportingText=hint,
            textObfuscationMode=if(visible) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
            trailingIcon={ IconButton({visible=!visible}) {
                Icon(if(visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,if(visible) "Hide password" else "Show password",tint=Muted)
            } },
            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password,imeAction=ImeAction.Next),
            shape=RoundedCornerShape(12.dp),colors=campusFieldColors())
    } else {
        OutlinedTextField(state,modifier=modifier,enabled=!LocalBusy.current,
            labelPosition=TextFieldLabelPosition.Above(),label=label,placeholder=placeholder,supportingText=hint,
            lineLimits=if(input.multiline) TextFieldLineLimits.MultiLine(3,6) else TextFieldLineLimits.SingleLine,
            keyboardOptions=KeyboardOptions(keyboardType=input.type,imeAction=if(input.multiline) ImeAction.Default else ImeAction.Next),
            shape=RoundedCornerShape(12.dp),colors=campusFieldColors())
    }
    return state.text.toString()
}

/** Field bound to plain String state, with the label above and an optional counter under it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabeledField(label: String,value: String,onChange: (String)->Unit,modifier: Modifier=Modifier.fillMaxWidth(),placeholder: String="",
                 counter: String="",multiline: Boolean=false,isError: Boolean=false,type: KeyboardType=KeyboardType.Text) {
    val state=rememberSaveable(label,saver=TextFieldState.Saver) {TextFieldState(value)}
    LaunchedEffect(value) { if(state.text.toString()!=value) state.edit { replace(0,length,value) } }
    val callback by rememberUpdatedState(onChange)
    LaunchedEffect(state) { snapshotFlow {state.text.toString()}.drop(1).collect {callback(it)} }
    OutlinedTextField(state,modifier=modifier,enabled=!LocalBusy.current,
        labelPosition=TextFieldLabelPosition.Above(),label={Text(label,style=MaterialTheme.typography.labelLarge,color=Ink)},
        placeholder=if(placeholder.isNotBlank()) {{Text(placeholder)}} else null,
        supportingText=if(counter.isNotBlank()) {{Text(counter,Modifier.fillMaxWidth(),textAlign=androidx.compose.ui.text.style.TextAlign.End,color=Muted)}} else null,
        isError=isError,
        lineLimits=if(multiline) TextFieldLineLimits.MultiLine(4,8) else TextFieldLineLimits.SingleLine,
        keyboardOptions=KeyboardOptions(keyboardType=type),
        shape=RoundedCornerShape(12.dp),colors=campusFieldColors())
}

/** White search box with a magnifier, placeholder only. */
@Composable
fun SearchBox(value: String,onChange: (String)->Unit,placeholder: String,modifier: Modifier=Modifier.fillMaxWidth(),quiet: Boolean=false) {
    OutlinedTextField(value,onChange,modifier=modifier.heightIn(min=48.dp),singleLine=true,
        placeholder={Text(placeholder,color=Muted)},
        leadingIcon={Icon(Icons.Outlined.Search,null,Modifier.size(18.dp),tint=Muted)},
        trailingIcon=if(value.isNotEmpty()) {{ IconButton({onChange("")}) {Icon(Icons.Outlined.Close,"Clear search",Modifier.size(18.dp),tint=Muted)} }} else null,
        shape=RoundedCornerShape(12.dp),
        colors=if(quiet) OutlinedTextFieldDefaults.colors(focusedBorderColor=LineStrong,unfocusedBorderColor=Color.Transparent,
            focusedContainerColor=Quiet,unfocusedContainerColor=Quiet,cursorColor=Ink) else campusFieldColors())
}

@Composable
fun Form(inputs: List<Input>,submit: String,onSubmit: (List<String>)->Unit) {
    val values=inputs.map { Field(it,{}) }
    Action(submit) { onSubmit(values) }
}

@Composable
fun ConfirmAction(label: String,detail: String,reasonRequired: Boolean=false,enabled: Boolean=true,
                  primary: Boolean=false,danger: Boolean=false,icon: ImageVector?=null,modifier: Modifier=Modifier.fillMaxWidth(),
                  onConfirm: (String,()->Unit)->Unit) {
    val busy=LocalBusy.current
    var open by rememberSaveable { mutableStateOf(false) }
    if(primary) Action(label,enabled,modifier,icon) { open=true } else Secondary(label,enabled,modifier,danger,icon) { open=true }
    if(open) {
        var reason by rememberSaveable { mutableStateOf("") }
        AlertDialog(onDismissRequest={ if(!busy) open=false },containerColor=Color.White,shape=RoundedCornerShape(20.dp),
            title={ Text(label,style=MaterialTheme.typography.titleLarge) },text={
                Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Text(detail,color=Muted)
                    if(reasonRequired) OutlinedTextField(reason,{ reason=it },enabled=!busy,shape=RoundedCornerShape(12.dp),colors=campusFieldColors(),
                        label={ Text("Reason (5–1000 characters)") },isError=reason.isNotEmpty() && reason.trim().length !in 5..1000,modifier=Modifier.fillMaxWidth())
                    LocalNotice.current?.let { Text(it,color=Red) }
                }
            },confirmButton={ TextButton({ onConfirm(reason,{open=false}) },enabled=!LocalBusy.current && (!reasonRequired || reason.trim().length in 5..1000)) {
                Text("Confirm",color=if(danger) Red else Ink,fontWeight=FontWeight.SemiBold) } },
            dismissButton={ TextButton({ open=false },enabled=!LocalBusy.current) { Text("Keep current",color=Muted) } })
    }
}

/* ---------- Food visuals ---------- */

fun categoryTint(category: String?)=when(category) {
    "Meals" -> Color(0xFFF0E8D7)
    "Snacks" -> Color(0xFFF3E0DB)
    "Drinks" -> Color(0xFFE2EBEE)
    "Desserts" -> Color(0xFFE4EBE0)
    else -> Sidebar
}
fun categoryIcon(category: String?)=when(category) {
    "Meals" -> Icons.Outlined.RiceBowl
    "Snacks" -> Icons.Outlined.BakeryDining
    "Drinks" -> Icons.Outlined.LocalDrink
    "Desserts" -> Icons.Outlined.Icecream
    else -> Icons.Outlined.Restaurant
}

@Composable
private fun rememberFoodBitmap(reference: String?): android.graphics.Bitmap? {
    val app=LocalContext.current.applicationContext as? CampusApplication
    val bitmap by produceState<android.graphics.Bitmap?>(null,reference) {
        value=withContext(Dispatchers.IO) { reference?.let { runCatching { app?.images?.file(it)?.path?.let(BitmapFactory::decodeFile) }.getOrNull() } }
    }
    return bitmap
}

/** Category-tinted tile with the food photo, or a line icon when there is none. */
@Composable
fun FoodTile(category: String?,image: String?,modifier: Modifier=Modifier,iconSize: Dp=40.dp,corner: Dp=12.dp) {
    val bitmap=rememberFoodBitmap(image)
    Box(modifier.clip(RoundedCornerShape(corner)).background(categoryTint(category)),contentAlignment=Alignment.Center) {
        if(bitmap!=null) Image(bitmap.asImageBitmap(),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        else Icon(categoryIcon(category),null,Modifier.size(iconSize),tint=Ink)
    }
}

@Composable
fun FoodImage(reference: String?,modifier: Modifier=Modifier,category: String?=null) {
    FoodTile(category,reference,modifier.fillMaxWidth().aspectRatio(1.65f),iconSize=48.dp,corner=14.dp)
}

/**
 * The pickup slip: details on the left, a dashed tear line, and the cash amount on the right.
 */
@Composable
fun Ticket(modifier: Modifier=Modifier,amountLabel: String="Cash at pickup",amount: String,compact: Boolean=false,left: @Composable ColumnScope.()->Unit) {
    Surface(modifier.fillMaxWidth(),color=Quiet,shape=RoundedCornerShape(14.dp),border=BorderStroke(1.dp,Line)) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Column(Modifier.weight(1f).padding(if(compact) 12.dp else 16.dp),verticalArrangement=Arrangement.spacedBy(6.dp),content=left)
            Canvas(Modifier.fillMaxHeight().width(1.dp).padding(vertical=8.dp)) {
                drawLine(LineStrong,Offset(0f,0f),Offset(0f,size.height),strokeWidth=1.dp.toPx(),
                    pathEffect=PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(),4.dp.toPx())))
            }
            Column(Modifier.padding(horizontal=if(compact) 12.dp else 16.dp,vertical=12.dp).align(Alignment.CenterVertically),
                horizontalAlignment=Alignment.End) {
                Text(amountLabel,style=MaterialTheme.typography.labelSmall,color=Muted)
                Text(amount,style=MaterialTheme.typography.headlineSmall.copy(fontSize=if(compact) 20.sp else 26.sp))
            }
        }
    }
}

@Composable
fun IconLine(icon: ImageVector,text: String,color: Color=Muted) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Icon(icon,null,Modifier.size(14.dp),tint=color)
        Text(text,style=MaterialTheme.typography.bodySmall,color=color)
    }
}

/* ---------- Formatting ---------- */

/** Peso amounts like the design: "₱65", "₱1,250", "₱35.50". */
fun peso(cents: Long): String {
    val whole=cents/100
    val rest=Math.abs(cents%100)
    return "₱"+String.format(java.util.Locale.US,"%,d",whole)+(if(rest==0L) "" else "."+rest.toString().padStart(2,'0'))
}
fun date(value: Long): String = DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(value))
fun time(value: Long): String = DateTimeFormatter.ofPattern("h:mm a").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(value))
fun shortDate(value: Long): String = DateTimeFormatter.ofPattern("MMM d").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(value))
/** "10:24" today, "Nov 25" otherwise, like the conversation list. */
fun whenLabel(value: Long): String {
    val day=Instant.ofEpochMilli(value).atZone(ZoneId.systemDefault()).toLocalDate()
    return if(day==LocalDate.now()) time(value) else shortDate(value)
}
fun dayLabel(value: Long): String {
    val day=Instant.ofEpochMilli(value).atZone(ZoneId.systemDefault()).toLocalDate()
    val today=LocalDate.now()
    return when(day) { today -> "Today"; today.minusDays(1) -> "Yesterday"; else -> DateTimeFormatter.ofPattern("EEE, MMM d").format(day) }
}
fun pickupWhen(value: Long): String {
    val day=Instant.ofEpochMilli(value).atZone(ZoneId.systemDefault()).toLocalDate()
    return (if(day==LocalDate.now()) "Today, " else shortDate(value)+", ")+time(value)
}
