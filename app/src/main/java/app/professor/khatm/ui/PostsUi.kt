package app.professor.khatm.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.data.*
import app.professor.khatm.service.KhatmService
import app.professor.khatm.service.PostListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

private fun isVideo(l: String) = Regex("youtu|tiktok|vimeo|facebook\\.com/.*video|fb\\.watch|instagram\\.com/(reel|tv)|\\.mp4", RegexOption.IGNORE_CASE).containsMatchIn(l)

/** Opens the post's link in the app that handles it (YouTube, browser, …). */
fun openLink(ctx: android.content.Context, link: String) {
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fixLink(link))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    catch (_: Exception) { Toast.makeText(ctx, "ئەم لینکە ناکرێتەوە", Toast.LENGTH_LONG).show() }
}

private fun postTime(t: Long) = Ku.str(SimpleDateFormat("yyyy/MM/dd · HH:mm", Locale.US).format(Date(t)))

/** Full-screen page that opens by itself the moment a post arrives (also over the lock screen). */
class PostActivity : ComponentActivity() {
    private var id by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Prefs.init(this)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        @Suppress("DEPRECATION")
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        id = intent.getStringExtra("id")
        setContent { KhatmTheme(forceDark = true) { PostFull(id) { finish() } } }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); id = intent.getStringExtra("id") }
}

@Composable
private fun PostFull(id: String?, onClose: () -> Unit) {
    val p = remember(id) { Posts.all().firstOrNull { it.id == id } ?: Posts.all().firstOrNull() }
    LaunchedEffect(p) { p?.let { Posts.markRead(it.id) } }
    if (p == null) { onClose(); return }
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0C3B2E), Color(0xFF061A15), Color(0xFF030B08))))
            .islamicPattern(K.Gold.copy(alpha = 0.06f), 64.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.systemBarsPadding().padding(18.dp).fillMaxSize()
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(K.Emerald, K.EmeraldDeep, K.EmeraldNight)))
                .border(1.5.dp, Brush.verticalGradient(listOf(K.Gold, K.Gold.copy(alpha = 0.3f), K.Gold)), RoundedCornerShape(30.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("📨", fontSize = 40.sp)
            Text(p.title.ifBlank { "پۆستی نوێ" }, color = K.Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(postTime(p.time), color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
            Spacer(Modifier.height(14.dp))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                SelectionContainer(Modifier.verticalScroll(rememberScrollState())) {
                    Text(p.body, color = Color.White, fontSize = 19.sp, lineHeight = 34.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.height(14.dp))
            val ctx = LocalContext.current
            if (p.link.isNotBlank()) {
                Button(onClick = { openLink(ctx, p.link) }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5), contentColor = Color.White)) {
                    Icon(if (isVideo(p.link)) Icons.Rounded.PlayCircle else Icons.Rounded.OpenInNew, null); Spacer(Modifier.width(8.dp))
                    Text(if (isVideo(p.link)) "سەیرکردنی ڤیدیۆکە" else "کردنەوەی لینکەکە", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                Spacer(Modifier.height(10.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(onClick = { Khatm.share(ctx, (if (p.title.isNotBlank()) p.title + "\n\n" else "") + p.body + (if (p.link.isNotBlank()) "\n" + p.link else "")) },
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.1f))) {
                    Icon(Icons.Rounded.Share, "ناردن", tint = Color.White)
                }
                Button(onClick = onClose, modifier = Modifier.weight(1f).height(56.dp), shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = K.Gold, contentColor = K.EmeraldNight)) {
                    Icon(Icons.Rounded.Check, null); Spacer(Modifier.width(6.dp)); Text("تێگەیشتم", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
    }
}

/** Posts screen: the list of posts, plus the send box on the admin's phone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    val scope = rememberCoroutineScope()
    var posts by remember { mutableStateOf(Posts.all()) }
    LaunchedEffect(Prefs.postsList, Prefs.postsRead) { posts = Posts.all() }
    var adminDialog by remember { mutableStateOf(false) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("پۆستەکان") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "گەڕانەوە") } },
            actions = {
                if (Posts.unreadCount() > 0) TextButton(onClick = { Posts.markAllRead() }) { Text("هەمووی خوێندرایەوە") }
                IconButton(onClick = { adminDialog = true }) { Icon(Icons.Rounded.AdminPanelSettings, "بەڕێوەبەر") }
            }
        )
    }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                KCard {
                    SwitchRow(Icons.Rounded.Campaign, "وەرگرتنی پۆست (یەکسەر لەسەر شاشە دەردەکەوێت)", Prefs.postsEnabled) {
                        Prefs.postsEnabled = it
                        if (it) KhatmService.start(ctx) else { PostListener.stop(); if (!Prefs.serviceNeeded) KhatmService.stop(ctx) }
                    }
                    if (Prefs.postsEnabled && !Settings.canDrawOverlays(ctx)) {
                        Text("بۆ ئەوەی پۆست خۆی بێتە سەر شاشە، ڕێگە بدە بە «پیشاندان لەسەر ئەپەکانی تر».",
                            color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                        TextButton(onClick = {
                            ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }) { Text("ڕێگەدان") }
                    }
                }
            }
            if (Posts.isAdmin) item { AdminComposer() }
            if (posts.isEmpty()) item {
                Text("هێشتا هیچ پۆستێک نییە. کاتێک پۆستێک بنێردرێت، یەکسەر لەسەر شاشەت دەردەکەوێت.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp))
            }
            items(posts, key = { it.id }) { p ->
                KCard(Modifier.clickable {
                    ctx.startActivity(Intent(ctx, PostActivity::class.java).putExtra("id", p.id))
                }) {
                    val read = Posts.isRead(p.id) && Prefs.postsRead.isNotEmpty()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!read) Text("● نوێ", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.error).padding(horizontal = 8.dp, vertical = 2.dp))
                        else Text("✓ خوێندراوە", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        Spacer(Modifier.width(8.dp))
                        if (p.title.isNotBlank()) Text(p.title, color = ex.gold, fontWeight = if (read) FontWeight.Medium else FontWeight.Bold, fontSize = 16.sp)
                    }
                    Text(p.body, fontSize = 15.sp, lineHeight = 26.sp, maxLines = 6)
                    if (p.link.isNotBlank()) TextButton(onClick = { openLink(ctx, p.link) }) {
                        Icon(if (isVideo(p.link)) Icons.Rounded.PlayCircle else Icons.Rounded.Link, null); Spacer(Modifier.width(6.dp))
                        Text(if (isVideo(p.link)) "سەیرکردنی ڤیدیۆکە" else "کردنەوەی لینکەکە")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(postTime(p.time), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { Posts.delete(p.id); posts = Posts.all() }) { Icon(Icons.Rounded.DeleteOutline, "سڕینەوە") }
                    }
                }
            }
        }
    }

    if (adminDialog) {
        var key by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adminDialog = false },
            title = { Text(if (Posts.isAdmin) "بەڕێوەبەر" else "چوونەژوورەوەی بەڕێوەبەر") },
            text = {
                if (Posts.isAdmin) Text("ئەم مۆبایلە دەتوانێت پۆست بۆ هەمووان بنێرێت.")
                else Column {
                    Text("کۆدی بەڕێوەبەر لێرە دابنێ. تەنها خاوەنی ئەپەکە ئەم کۆدەی هەیە.", fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(key, { key = it.filterNot { c -> c.isWhitespace() } }, singleLine = true, label = { Text("کۆدی بەڕێوەبەر") })
                }
            },
            confirmButton = {
                if (Posts.isAdmin) TextButton(onClick = { Prefs.adminKey = ""; adminDialog = false }) { Text("دەرچوون") }
                else TextButton(onClick = {
                    if (Posts.isValidAdminKey(key)) { Prefs.adminKey = key.trim(); adminDialog = false; Toast.makeText(ctx, "✓ بوویت بە بەڕێوەبەر", Toast.LENGTH_SHORT).show() }
                    else Toast.makeText(ctx, "کۆدەکە هەڵەیە", Toast.LENGTH_LONG).show()
                }) { Text("چوونەژوورەوە") }
            },
            dismissButton = { TextButton(onClick = { adminDialog = false }) { Text("داخستن") } }
        )
    }
}

@Composable
private fun AdminComposer() {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var askPin by remember { mutableStateOf(false) }
    KCard {
        Text("📨 پۆستی نوێ بۆ هەموو بەکارهێنەران", color = ex.gold, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("سەردێڕ (ئارەزوومەندانە)") })
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(body, { body = it }, Modifier.fillMaxWidth().heightIn(min = 120.dp), label = { Text("پۆستەکە") })
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(link, { link = it.trim() }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("لینک (ئارەزوومەندانە) — یوتیوب، ماڵپەڕ…") }, leadingIcon = { Icon(Icons.Rounded.Link, null) },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri))
        Spacer(Modifier.height(8.dp))
        Button(
            enabled = !sending && (body.isNotBlank() || link.isNotBlank()),
            onClick = { askPin = true },
            modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(16.dp)
        ) {
            if (sending) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else { Icon(Icons.AutoMirrored.Rounded.Send, null); Spacer(Modifier.width(6.dp)); Text("ناردن بۆ هەمووان", fontWeight = FontWeight.Bold) }
        }
    }
    if (askPin) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { askPin = false },
            title = { Text("🔒 وشەی نهێنی") },
            text = {
                Column {
                    Text("بۆ ناردنی پۆست وشەی نهێنی بنووسە.", fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(pin, { pin = it.filter { c -> c.isLetterOrDigit() } }, singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword))
                }
            },
            confirmButton = { TextButton(onClick = {
                askPin = false
                if (!Posts.checkPin(Ku.latin(pin))) { Toast.makeText(ctx, "❌ وشەی نهێنی هەڵەیە — پۆستەکە نەنێردرا", Toast.LENGTH_LONG).show(); return@TextButton }
                sending = true
                scope.launch {
                    val err = withContext(Dispatchers.IO) { try { Posts.send(title.trim(), body.trim(), fixLink(link)); null } catch (e: Exception) { e.message ?: "هەڵە" } }
                    sending = false
                    if (err == null) { title = ""; body = ""; link = ""; Toast.makeText(ctx, "✓ نێردرا بۆ هەمووان", Toast.LENGTH_SHORT).show() }
                    else Toast.makeText(ctx, "نەنێردرا: $err — ئینتەرنێت بپشکنە", Toast.LENGTH_LONG).show()
                }
            }) { Text("ناردن") } },
            dismissButton = { TextButton(onClick = { askPin = false }) { Text("پاشگەزبوونەوە") } }
        )
    }
}
