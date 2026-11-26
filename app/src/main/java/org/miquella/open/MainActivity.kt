package org.miquella.open

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class MainActivity:ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState);setContent { Miquella() } }
}

@Composable fun Miquella() {
    val context=LocalContext.current
    val packs=remember { Packs(context) };val dictionary=remember { Dictionary(packs) };val cards=remember { Cards(context) }
    val scope=rememberCoroutineScope()
    var tab by rememberSaveable { mutableIntStateOf(0) };var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf(if(packs.current("dictionary")!=null) "Your library is ready. Search a word or Pinyin." else "Ready. Install a dictionary pack to start looking up words.") }
    var revision by remember { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") };var entries by remember { mutableStateOf(emptyList<Entry>()) }
    var selected by remember { mutableStateOf<Entry?>(null) };var draft by remember { mutableStateOf<Entry?>(null) }
    var studyCards by remember { mutableStateOf(emptyList<Card>()) };var answer by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var visibleCards by remember { mutableIntStateOf(50) }
    var pendingBackup by remember { mutableStateOf<String?>(null) }
    var editCard by remember { mutableStateOf<Card?>(null) };var deleteCard by remember { mutableStateOf<Card?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    val tts=remember { TextToSpeech(context) { status -> ttsReady=status==TextToSpeech.SUCCESS } }
    DisposableEffect(Unit) { onDispose { tts.stop();tts.shutdown();cards.close() } }
    fun work(block:suspend ()->String) {
        if(busy) return
        busy=true
        scope.launch {
            try { notice=block();revision++ } catch(e:Exception) { notice=e.message ?: "The operation failed. Please try again." }
            finally { busy=false }
        }
    }
    fun lookup(text:String) {
        query=text;tab=0
        work {
            val found=withContext(Dispatchers.IO) { dictionary.search(text) };entries=found
            when {
                packs.current("dictionary")==null -> "Install a dictionary pack in Data first."
                found.isEmpty() -> "No matching readings. Try a shorter word or Pinyin without tones."
                else -> "${found.size} readings found. Select a reading to view its source."
            }
        }
    }
    val packPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) work { val msg=withContext(Dispatchers.IO) { packs.install(context.contentResolver.openInputStream(uri) ?: error("Cannot read pack")) };entries=emptyList();selected=null;msg }
    }
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if(uri!=null) work { withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(cards.export()) } ?: error("Cannot write backup") };"Cards exported. Store the file somewhere safe." }
    }
    val import=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) work {
            pendingBackup=withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.use { input ->
                val output=java.io.ByteArrayOutputStream();val buffer=ByteArray(65536)
                while(true) {val n=input.read(buffer);if(n<0)break;require(output.size()+n<=20_000_000) {"Backup too large"};output.write(buffer,0,n)}
                output.toString("UTF-8")
            } ?: error("Cannot read backup") };"Backup ready to review."
        }
    }
    LaunchedEffect(revision) { studyCards=withContext(Dispatchers.IO) { cards.all() } }
    LaunchedEffect(Unit) { while(true) { delay(30000);now=System.currentTimeMillis() } }
    MaterialTheme(colorScheme=lightColorScheme(primary=Color(0xFF176268),secondary=Color(0xFF876430),background=Color(0xFFF6F7F2),surface=Color(0xFFF6F7F2))) {
        Scaffold(topBar={ Column(Modifier.statusBarsPadding().padding(20.dp,12.dp)) {
            Text("Miquella Open",style=MaterialTheme.typography.headlineMedium)
            Text("Traditional Chinese · your independent learning library",style=MaterialTheme.typography.bodySmall)
        } },bottomBar={ NavigationBar { listOf("Dictionary","Scan","Review","Data").forEachIndexed { i,title ->
            NavigationBarItem(selected=tab==i,onClick={tab=i},enabled=!busy,icon={Text(listOf("字","◎","↻","↓")[i],fontSize=22.sp)},label={Text(title,maxLines=1)})
        } } }) { padding ->
            Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(notice,style=MaterialTheme.typography.bodySmall)
                when(tab) {
                    0 -> {
                        Text("Look up a word",style=MaterialTheme.typography.headlineSmall)
                        OutlinedTextField(query,{query=it},label={Text("Traditional Chinese or Pinyin")},supportingText={Text("Try 學習, xue2 xi2, or xuéxí. Each reading remains separate.")},modifier=Modifier.fillMaxWidth())
                        Button(onClick={lookup(query)},enabled=!busy) { Text("Search") }
                        if(packs.current("dictionary")==null) EmptyCard("Build your library","Open Data, then install a dictionary pack. The APK contains no dictionary, recorded audio, or model weights.")
                        entries.forEach { e -> Card(onClick={selected=e},modifier=Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) {
                            Text(e.hanzi,fontSize=26.sp);Text("${e.pinyin}  ${e.zhuyin}");Text(e.english.ifBlank { e.original.take(120) },maxLines=3)
                        } } }
                    }
                    1 -> {
                        Text("Scan",style=MaterialTheme.typography.headlineSmall)
                        EmptyCard("OCR is not integrated yet", "Image recognition will be added in a future contribution. For now, type or paste Traditional Chinese into Dictionary to look up words and create cards.")
                        Button(onClick={tab=0}) { Text("Open dictionary") }
                    }
                    2 -> {
                        Text("Your study cards",style=MaterialTheme.typography.headlineSmall)
                        val due=studyCards.filter { it.due<=maxOf(now,System.currentTimeMillis()) }
                        Text("${studyCards.size} saved · ${due.size} due now")
                        val card=due.firstOrNull()
                        if(card==null) EmptyCard("All caught up","Save a dictionary reading or create your own card to begin. Again schedules a short retry; the other ratings schedule days ahead.")
                        else Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                            Text(card.hanzi,fontSize=40.sp)
                            if(answer) {
                                Text(card.pinyin,style=MaterialTheme.typography.titleLarge)
                                Text(card.english.ifBlank {"No English meaning added."});if(card.notes.isNotBlank()) Text(card.notes)
                                if(card.original.isNotBlank()) {Text("MOE source snapshot",style=MaterialTheme.typography.labelLarge);SelectionContainer {Text(card.original)} }
                                listOf("Again · 10 minutes","Hard","Good","Easy").forEachIndexed { grade,label ->
                                    OutlinedButton(onClick={work {withContext(Dispatchers.IO){cards.rate(card,grade)};answer=false;"Review saved."}},enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text(label)}
                                }
                            } else Button(onClick={answer=true}) {Text("Show answer")}
                            TextButton(onClick={editCard=card},enabled=!busy) {Text("Edit card")}
                        } }
                        OutlinedButton(onClick={draft=Entry("","","","","","")},enabled=!busy) {Text("Create a card")}
                        studyCards.take(visibleCards).forEach { c ->
                            ListItem(headlineContent={Text(c.hanzi)},supportingContent={Text(c.pinyin)},trailingContent={
                                Row {
                                    TextButton(onClick={editCard=c},enabled=!busy){Text("Edit")}
                                    TextButton(onClick={deleteCard=c},enabled=!busy){Text("Delete")}
                                }
                            })
                        }
                        if(visibleCards<studyCards.size) TextButton(onClick={visibleCards+=50}) {Text("Show more cards")}
                    }
                    3 -> {
                        Text("Your data, installed separately",style=MaterialTheme.typography.headlineSmall)
                        Text("Download a .miquella.zip pack from a trusted publisher, then select it below. Installation verifies every file before switching libraries. Your study cards are stored separately.")
                        Button(onClick={packPicker.launch(arrayOf("application/zip","application/octet-stream","*/*"))},enabled=!busy) {Text("Install a dictionary pack")}
                        val dm=packs.manifest("dictionary")
                        EmptyCard(dm?.optString("title") ?: "No dictionary installed",dm?.let {"${it.getInt("entries")} readings · pack ${it.getString("id")}"} ?: "A starter pack and full MOE pack can be built with the repository tools.")
                        Text("Pronunciation",style=MaterialTheme.typography.titleLarge)
                        Text("No recorded audio is included. Listen uses a Taiwan Chinese voice installed through your device's text-to-speech settings. Generated recordings and example packs can be added later as separate content.")
                        OutlinedButton(onClick={runCatching {context.startActivity(android.content.Intent("com.android.settings.TTS_SETTINGS"))}.onFailure {notice="Open your device settings to manage text-to-speech voices."}}) {Text("Device voice settings")}
                        Text("Study backup",style=MaterialTheme.typography.titleLarge)
                        OutlinedButton(onClick={export.launch("miquella-open-cards.json")},enabled=!busy) {Text("Export study cards")}
                        OutlinedButton(onClick={import.launch(arrayOf("application/json","text/plain","application/octet-stream"))},enabled=!busy) {Text("Import study cards")}
                        Text("Sources & licenses",style=MaterialTheme.typography.titleLarge)
                        listOf("dictionary").forEach { kind -> packs.manifest(kind)?.let { m ->
                            val sources=m.getJSONArray("sources")
                            for(i in 0 until sources.length()) {val s=sources.getJSONObject(i);SelectionContainer {Text("${s.getString("name")}\n${s.getString("attribution")}\n${s.getString("license")}\n${s.getString("url")}")}}
                        } }
                        Text("Code: Apache-2.0. MOE text and stroke data retain their own licenses. English notes written by learners are separate from the original MOE text. No Vietnamese enrichment or MOE audio is carried into this edition.",style=MaterialTheme.typography.bodySmall)
                        Text("Translation models and generated English examples are not yet included in this first build. Original MOE definitions remain in Traditional Chinese; you can add English meanings to your own cards.",style=MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        selected?.let { e -> AlertDialog(onDismissRequest={selected=null},title={Text(e.hanzi,fontSize=30.sp)},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            SelectionContainer {Text("${e.pinyin}\n${e.zhuyin}")}
            if(e.english.isNotBlank()) {Text("English · separate enrichment");Text(e.english)} else Text("English meaning not supplied. Add your own when saving a card.")
            Text("MOE Taiwan · original definition",style=MaterialTheme.typography.labelLarge)
            SelectionContainer {Text(e.original)}
            Text("Original examples embedded in the MOE definition belong to the source. They are not newly generated examples.",style=MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick={
                if(ttsReady) {
                    val voice=tts.voices?.firstOrNull {it.locale.language=="zh" && it.locale.country=="TW" && !it.isNetworkConnectionRequired}
                    if(voice!=null) {tts.voice=voice;tts.speak(e.hanzi,TextToSpeech.QUEUE_FLUSH,null,"word")}
                    else notice="Install an offline Taiwan Chinese voice in device settings."
                }
            },enabled=ttsReady) {Text("Listen · device voice")}
            e.hanzi.codePoints().toArray().distinct().take(12).forEach { cp -> StrokePanel(cp,packs,revision) }
        }},confirmButton={TextButton(onClick={selected=null;draft=e}) {Text("Create my card")}},dismissButton={TextButton(onClick={selected=null}) {Text("Close")}}) }
        draft?.let { e -> CardEditor(e.hanzi,e.pinyin,e.english,"",onDismiss={draft=null}) { h,p,en,notes ->
            work {withContext(Dispatchers.IO){cards.create(e.copy(hanzi=h,pinyin=p),en,notes)};draft=null;"Card saved to your independent study library."}
        } }
        editCard?.let { c -> CardEditor(c.hanzi,c.pinyin,c.english,c.notes,onDismiss={editCard=null}) { h,p,en,notes ->
            work {withContext(Dispatchers.IO){cards.save(c.copy(hanzi=h,pinyin=p,english=en,notes=notes))};editCard=null;"Card updated."}
        } }
        deleteCard?.let { c -> AlertDialog(onDismissRequest={deleteCard=null},title={Text("Delete this card?")},text={Text(c.hanzi)},confirmButton={TextButton(onClick={work {withContext(Dispatchers.IO){cards.delete(c.id)};deleteCard=null;"Card deleted."}}){Text("Delete")}},dismissButton={TextButton(onClick={deleteCard=null}){Text("Cancel")}}) }
        pendingBackup?.let { text -> AlertDialog(onDismissRequest={pendingBackup=null},title={Text("Merge study backup?")},text={Text("Cards with matching IDs will be updated. Other cards will remain. Export your current cards first if you want a recovery copy.")},confirmButton={TextButton(onClick={work {val n=withContext(Dispatchers.IO){cards.import(text)};pendingBackup=null;"Imported $n cards."}}){Text("Merge")}},dismissButton={TextButton(onClick={pendingBackup=null}){Text("Cancel")}}) }
    }
}

@Composable private fun EmptyCard(title:String,body:String) { ElevatedCard(Modifier.fillMaxWidth()) {Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(title,style=MaterialTheme.typography.titleMedium);Text(body)}} }
@Composable private fun CardEditor(hanzi:String,pinyin:String,english:String,notes:String,onDismiss:()->Unit,onSave:(String,String,String,String)->Unit) {
    var h by remember {mutableStateOf(hanzi)};var p by remember {mutableStateOf(pinyin)};var en by remember {mutableStateOf(english)};var n by remember {mutableStateOf(notes)}
    AlertDialog(onDismissRequest=onDismiss,title={Text("Your study card")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(h,{h=it.take(500)},label={Text("Traditional Chinese")})
        OutlinedTextField(p,{p=it.take(500)},label={Text("Pinyin")})
        OutlinedTextField(en,{en=it.take(20000)},label={Text("English meaning")},minLines=2)
        OutlinedTextField(n,{n=it.take(20000)},label={Text("Your examples and notes")},minLines=3)
        Text("Your notes are separate from the unchanged MOE source.",style=MaterialTheme.typography.bodySmall)
    }},confirmButton={TextButton(onClick={onSave(h.trim(),p.trim(),en.trim(),n.trim())},enabled=h.isNotBlank()){Text("Save card")}},dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}
@Composable private fun StrokePanel(cp:Int,packs:Packs,revision:Int) {
    var glyph by remember(cp,revision) { mutableStateOf<StrokeGlyph?>(null) };var count by remember(cp) { mutableIntStateOf(0) };var playing by remember(cp) {mutableStateOf(false)}
    LaunchedEffect(cp,revision) { glyph=withContext(Dispatchers.IO) { runCatching { packs.current("dictionary")?.let { val f=File(it,"strokes/U+${cp.toString(16).uppercase(Locale.ROOT)}.xml");if(f.isFile) loadStrokes(f) else null } }.getOrNull() };count=0 }
    val g=glyph
    if(g!=null) {
        LaunchedEffect(playing) {if(playing) { count=0;while(count<g.paths.size) {delay(450);count++};playing=false} }
        Text("${String(Character.toChars(cp))} · MOE stroke order · $count/${g.paths.size}")
        Canvas(Modifier.fillMaxWidth().height(200.dp)) { drawIntoCanvas { c ->
            val canvas=c.nativeCanvas;val b=g.bounds;val scale=minOf(size.width/(b.width()+100),size.height/(b.height()+100))
            canvas.save();canvas.translate((size.width-b.width()*scale)/2,(size.height-b.height()*scale)/2);canvas.scale(scale,scale);canvas.translate(-b.left,-b.top)
            val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            g.paths.forEachIndexed { i,path ->paint.color=if(i<count) android.graphics.Color.rgb(23,98,104) else android.graphics.Color.LTGRAY;canvas.drawPath(path,paint)};canvas.restore()
        } }
        Row {TextButton(onClick={playing=true},enabled=!playing){Text("Play")};TextButton(onClick={count=(count+1).coerceAtMost(g.paths.size)},enabled=!playing){Text("Next stroke")};TextButton(onClick={playing=false;count=0}){Text("Reset")}}
        Text("中華民國教育部 · CC BY-NC-ND 3.0 TW · original XML",style=MaterialTheme.typography.bodySmall)
    } else Text("${String(Character.toChars(cp))} · no stroke data in this pack",style=MaterialTheme.typography.bodySmall)
}
