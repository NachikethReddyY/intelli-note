package com.intellinote.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.intellinote.app.settings.AppSettings
import com.intellinote.app.ui.editor.EditorScreen
import com.intellinote.app.ui.editor.EditorViewModel
import com.intellinote.app.ui.home.HomeScreen
import com.intellinote.app.ui.home.HomeViewModel
import com.intellinote.app.ui.settings.SettingsScreen
import com.intellinote.app.ui.settings.SettingsViewModel
import com.intellinote.app.ui.theme.IntelliNoteTheme
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

private const val PUSH_MS = 380
private val IosEase = androidx.compose.animation.core.CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

/** How often an open app looks for a newer release. */
private const val UPDATE_CHECK_EVERY_MS = 60L * 60 * 1000

class MainActivity : ComponentActivity() {

    /** Pads created from share intents, to open once navigation is ready. */
    private val openRequests = Channel<Long>(Channel.BUFFERED)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val c = container

        lifecycleScope.launch {
            if (c.settingsRepository.settings.first().autoUpdateRates) c.ratesRepository.refreshIfStale()
        }
        if (savedInstanceState == null) handleIntent(intent)

        setContent {
            val settings by c.settingsRepository.settings.collectAsStateWithLifecycle(AppSettings())
            IntelliNoteTheme(themeMode = settings.themeMode, dynamicColor = settings.dynamicColor) {
                val nav = rememberNavController()
                LaunchedEffect(nav) {
                    openRequests.receiveAsFlow().collect { id -> nav.openPad(id, newPad = false) }
                }
                AppNavHost(nav)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Look for a newer release each time the app comes forward (throttled to every few hours).
        // Debug builds have their own package id, so an update would install beside them: skip.
        if (BuildConfig.DEBUG) return
        // Checks now, then about hourly for as long as the app stays in the foreground.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    if (container.settingsRepository.settings.first().autoCheckUpdates) {
                        container.updateRepository.checkIfStale(maxAgeMillis = UPDATE_CHECK_EVERY_MS)
                    }
                    delay(UPDATE_CHECK_EVERY_MS)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || intent.type != "text/plain") return
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() } ?: return
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
        val body = if (subject.isNullOrBlank()) text else "# $subject\n$text"
        lifecycleScope.launch {
            val id = container.padRepository.createPad(body)
            openRequests.send(id)
        }
    }

    private fun NavHostController.openPad(id: Long, newPad: Boolean) {
        navigate("pad/$id?new=$newPad") { launchSingleTop = true }
    }

    @androidx.compose.runtime.Composable
    private fun AppNavHost(nav: NavHostController) {
        val c = container
        val scope = rememberCoroutineScope()
        NavHost(
            navController = nav,
            startDestination = "home",
            // UINavigationController push/pop: incoming slides fully, outgoing parallaxes 30%.
            enterTransition = { slideInHorizontally(tween(PUSH_MS, easing = IosEase)) { it } },
            exitTransition = { slideOutHorizontally(tween(PUSH_MS, easing = IosEase)) { -it / 3 } + fadeOut(tween(PUSH_MS), 0.85f) },
            popEnterTransition = { slideInHorizontally(tween(PUSH_MS, easing = IosEase)) { -it / 3 } + fadeIn(tween(PUSH_MS), 0.85f) },
            popExitTransition = { slideOutHorizontally(tween(PUSH_MS, easing = IosEase)) { it } },
        ) {
            composable("home") {
                val vm: HomeViewModel = viewModel(factory = HomeViewModel.factory(c.padRepository))
                val update by c.updateRepository.state.collectAsStateWithLifecycle()
                HomeScreen(
                    viewModel = vm,
                    update = update,
                    onUpdate = c.updateRepository::update,
                    onDismissUpdate = c.updateRepository::dismiss,
                    onOpenPad = { nav.openPad(it, newPad = false) },
                    onNewPad = { scope.launch { nav.openPad(vm.createPad(), newPad = true) } },
                    onOpenSettings = { nav.navigate("settings") { launchSingleTop = true } },
                )
            }
            composable(
                "pad/{id}?new={new}",
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType },
                    navArgument("new") { type = NavType.BoolType; defaultValue = false },
                ),
            ) { entry ->
                val id = entry.arguments!!.getLong("id")
                val isNew = entry.arguments!!.getBoolean("new")
                val vm: EditorViewModel = viewModel(
                    factory = EditorViewModel.factory(
                        padId = id,
                        repo = c.padRepository,
                        settings = c.settingsRepository.settings,
                        rates = c.ratesRepository.rates,
                        appScope = c.appScope,
                    ),
                )
                EditorScreen(
                    viewModel = vm,
                    autoFocus = isNew,
                    onBack = { nav.popBackStack() },
                    onNewPad = { newId ->
                        nav.navigate("pad/$newId?new=true") { popUpTo("home") }
                    },
                    onOpenPad = { newId ->
                        nav.navigate("pad/$newId?new=false") { popUpTo("home") }
                    },
                )
            }
            composable("settings") {
                val vm: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.factory(c.settingsRepository, c.ratesRepository, c.updateRepository),
                )
                SettingsScreen(viewModel = vm, onBack = { nav.popBackStack() })
            }
        }
    }
}
