package app.professor.khatm.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.professor.khatm.data.Prefs
import app.professor.khatm.service.KhatmService
import app.professor.khatm.service.Scheduler

sealed class Screen {
    data class Reader(val surah: Int, val ayah: Int = 1) : Screen()
    data class AdhkarList(val key: String) : Screen()
    data object Tasbih : Screen()
    data object Qibla : Screen()
    data class Recite(val from: Int, val to: Int) : Screen()
    data object Names : Screen()
    data object Hifz : Screen()
    data object Zakat : Screen()
    data object Stats : Screen()
    data object Posts : Screen()
    data object Quiz : Screen()
    data class Mushaf(val page: Int) : Screen()
}

class Nav {
    val tab = mutableIntStateOf(0)
    val stack = mutableStateListOf<Screen>()
    fun push(s: Screen) { stack.add(s) }
    fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    fun openReaderAt(index: Int) {
        val s = app.professor.khatm.data.Quran.surahOf(index)
        push(Screen.Reader(s, app.professor.khatm.data.Quran.ayahOf(index)))
    }
    fun handle(open: String?) {
        when {
            open == null -> {}
            open == "mulk" -> { Prefs.mulkDone = Prefs.today(); push(Screen.Reader(67)) }
            open == "kahf" -> { Prefs.kahfDone = Prefs.today(); push(Screen.Reader(18)) }
            open == "prayer" -> { stack.clear(); tab.intValue = 3 }
            open == "read" -> openReaderAt(Prefs.position)
            open == "hifz" -> push(Screen.Hifz)
            open == "posts" -> push(Screen.Posts)
            open.startsWith("adhkar:") -> push(Screen.AdhkarList(open.removePrefix("adhkar:")))
        }
    }
}

/** Permission status, refreshed on resume */
class Perms(val notif: Boolean, val overlay: Boolean, val battery: Boolean, val exact: Boolean, val fullScreen: Boolean = true) {
    val allCore get() = notif && overlay
    companion object {
        fun read(ctx: Context): Perms {
            val notif = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
            val overlay = Settings.canDrawOverlays(ctx)
            val battery = ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)
            val exact = Build.VERSION.SDK_INT < 31 || ctx.getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms()
            val fsi = Build.VERSION.SDK_INT < 34 || ctx.getSystemService(android.app.NotificationManager::class.java).canUseFullScreenIntent()
            return Perms(notif, overlay, battery, exact, fsi)
        }
    }
}

object PermActions {
    fun overlay(ctx: Context) = tryStart(ctx, Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
    fun battery(ctx: Context) = tryStart(ctx, Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
    fun exact(ctx: Context) { if (Build.VERSION.SDK_INT >= 31) tryStart(ctx, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))) }
    fun fullScreen(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 34) tryStart(ctx, Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${ctx.packageName}")))
    }
    fun details(ctx: Context) {
        // Xiaomi: "show on lock screen" & "display pop-up windows while running in background"
        val miui = Intent("miui.intent.action.APP_PERM_EDITOR").apply {
            setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
            putExtra("extra_pkgname", ctx.packageName)
        }
        if (!tryStart(ctx, miui)) tryStart(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
    }
    fun tryStart(ctx: Context, i: Intent): Boolean = try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true } catch (_: Exception) { false }
}

class MainActivity : ComponentActivity() {
    private val nav = Nav()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Prefs.init(this)
        nav.handle(intent?.getStringExtra("open"))
        setContent { KhatmTheme { AppRoot(nav) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        nav.handle(intent.getStringExtra("open"))
    }
}

@Composable
fun rememberPerms(): State<Perms> {
    val ctx = LocalContext.current
    val st = remember { mutableStateOf(Perms.read(ctx)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                st.value = Perms.read(ctx)
                if (Prefs.serviceNeeded) KhatmService.start(ctx)
                Scheduler.scheduleAll(ctx)
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    return st
}

private class Tab(val title: String, val icon: ImageVector)

@Composable
fun AppRoot(nav: Nav) {
    val perms by rememberPerms()
    val tabs = listOf(
        Tab("سەرەکی", Icons.Rounded.Home),
        Tab("قورئان", Icons.AutoMirrored.Rounded.MenuBook),
        Tab("زیکر", Icons.Rounded.Spa),
        Tab("کاتەکان", Icons.Rounded.Schedule),
        Tab("ڕێکخستن", Icons.Rounded.Settings),
    )
    BackHandler(enabled = nav.stack.isNotEmpty() || nav.tab.intValue != 0) {
        if (nav.stack.isNotEmpty()) nav.pop() else nav.tab.intValue = 0
    }
    val top = nav.stack.lastOrNull()
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AnimatedContent(targetState = top, transitionSpec = {
            (fadeIn() + slideInHorizontally { -it / 6 }) togetherWith fadeOut()
        }, label = "nav") { screen ->
            when (screen) {
                null -> Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0),
                    bottomBar = {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                            tabs.forEachIndexed { i, t ->
                                NavigationBarItem(
                                    selected = nav.tab.intValue == i, onClick = { nav.tab.intValue = i },
                                    icon = { Icon(t.icon, t.title) }, label = { Text(t.title) },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                    )
                                )
                            }
                        }
                    }
                ) { pad ->
                    Box(Modifier.padding(pad).fillMaxSize()) {
                        when (nav.tab.intValue) {
                            0 -> HomeScreen(nav, perms)
                            1 -> QuranScreen(nav)
                            2 -> AdhkarScreen(nav)
                            3 -> PrayerScreen(nav)
                            else -> SettingsScreen(nav, perms)
                        }
                    }
                }
                is Screen.Reader -> ReaderScreen(screen.surah, screen.ayah, onBack = { nav.pop() }, onOpenSurah = { nav.pop(); nav.push(Screen.Reader(it)) },
                    onRecite = { a, b -> nav.push(Screen.Recite(a, b)) }, onMushaf = { nav.push(Screen.Mushaf(it)) })
                is Screen.Recite -> ReciteScreen(screen.from, screen.to, onBack = { nav.pop() })
                Screen.Names -> NamesScreen(onBack = { nav.pop() })
                Screen.Hifz -> HifzScreen(nav, onBack = { nav.pop() })
                Screen.Zakat -> ZakatScreen(onBack = { nav.pop() })
                Screen.Stats -> StatsScreen(onBack = { nav.pop() })
                Screen.Posts -> PostsScreen(onBack = { nav.pop() })
                Screen.Quiz -> QuizScreen(onBack = { nav.pop() })
                is Screen.Mushaf -> MushafScreen(screen.page, onBack = { nav.pop() })
                is Screen.AdhkarList -> AdhkarListScreen(screen.key, onBack = { nav.pop() })
                Screen.Tasbih -> TasbihScreen(onBack = { nav.pop() })
                Screen.Qibla -> QiblaScreen(onBack = { nav.pop() })
            }
        }
    }
}

