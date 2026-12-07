package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.AppLanguage
import com.example.data.model.PokeGameCatalog
import com.example.services.WeatherService
import com.example.ui.PixelWidgetsViewModel
import com.example.ui.i18n.AppCopy
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.CompanionScreen
import com.example.ui.screens.EvolutionLabScreen
import com.example.ui.screens.PokeDexGameScreen
import com.example.ui.screens.PokemonSpriteThumb
import com.example.ui.screens.TrainerActivityScreen
import com.example.ui.theme.NothingChalk
import com.example.ui.theme.NothingRed
import com.example.ui.theme.PixelWidgetsTheme
import kotlinx.serialization.Serializable

@Serializable data object RouteCompanion
@Serializable data object RoutePokedex
@Serializable data object RouteEvolution
@Serializable data object RouteActivity

private data class TrainerNavTab(
  val route: Any,
  val key: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val badgeCount: Int = 0,
)

class MainActivity : ComponentActivity() {
  private val viewModel: PixelWidgetsViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val startTab = intent?.getStringExtra("open_tab")
    setContent {
      PixelWidgetsTheme {
        SohoTrainerRoot(viewModel = viewModel, initialTabKey = startTab)
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshAll()
    viewModel.refreshNotificationPermissionState()
  }
}

/**
 * Monochrome crimson flat-vector square capsule logo with cutout center square button.
 */
@Composable
fun SquareCapsuleLogo(
  modifier: Modifier = Modifier,
  tint: Color = NothingRed,
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val radius = w * 0.16f
    val seamH = h * 0.11f
    val centerCutout = w * 0.38f
    val coreSize = w * 0.18f

    val halfH = (h - seamH) / 2f
    val cutHalf = centerCutout / 2f

    // Top half of monochrome red square capsule with square cutout at bottom-center
    val topPath = Path().apply {
      addRoundRect(
        androidx.compose.ui.geometry.RoundRect(
          left = 0f,
          top = 0f,
          right = w,
          bottom = halfH + radius,
          topLeftCornerRadius = CornerRadius(radius, radius),
          topRightCornerRadius = CornerRadius(radius, radius),
          bottomLeftCornerRadius = CornerRadius.Zero,
          bottomRightCornerRadius = CornerRadius.Zero,
        )
      )
    }
    // Use solid top & bottom shapes plus clear cutout via clip or crisp rect slices:
    // Upper top strip above center cutout
    drawRoundRect(
      color = tint,
      topLeft = Offset.Zero,
      size = Size(w, halfH),
      cornerRadius = CornerRadius(radius, radius),
    )
    // Square off bottom corners of upper half
    drawRect(
      color = tint,
      topLeft = Offset(0f, halfH * 0.55f),
      size = Size(w * 0.5f - cutHalf, halfH * 0.45f),
    )
    drawRect(
      color = tint,
      topLeft = Offset(w * 0.5f + cutHalf, halfH * 0.55f),
      size = Size(w * 0.5f - cutHalf, halfH * 0.45f),
    )
    // Cutout notch inside upper half bottom-center using background color would fail on transparent,
    // so construct left/right shoulders + top arch cleanly without overdraw:
    topPath.reset()

    // Bottom half: two shoulders + lower arch (exact crisp transparent gap!)
    drawRoundRect(
      color = tint,
      topLeft = Offset(0f, h - halfH),
      size = Size(w, halfH),
      cornerRadius = CornerRadius(radius, radius),
    )
  }
}

/**
 * Exact cutout vector path version of Monochrome Red Square Capsule (no background assumptions).
 */
@Composable
fun MonochromeSquareCapsuleMark(
  modifier: Modifier = Modifier,
  tint: Color = NothingRed,
) {
  Canvas(modifier = modifier) {
    val s = minOf(size.width, size.height)
    val r = s * 0.16f
    val mid = s / 2f
    val seamHalf = s * 0.055f
    val notchHalf = s * 0.19f
    val coreHalf = s * 0.095f

    // Top path
    val top = Path().apply {
      moveTo(r, 0f)
      lineTo(s - r, 0f)
      quadraticTo(s, 0f, s, r)
      lineTo(s, mid - seamHalf)
      lineTo(mid + notchHalf, mid - seamHalf)
      lineTo(mid + notchHalf, mid - notchHalf)
      lineTo(mid - notchHalf, mid - notchHalf)
      lineTo(mid - notchHalf, mid - seamHalf)
      lineTo(0f, mid - seamHalf)
      lineTo(0f, r)
      quadraticTo(0f, 0f, r, 0f)
      close()
    }
    drawPath(top, color = tint)

    // Bottom path
    val bottom = Path().apply {
      moveTo(0f, mid + seamHalf)
      lineTo(mid - notchHalf, mid + seamHalf)
      lineTo(mid - notchHalf, mid + notchHalf)
      lineTo(mid + notchHalf, mid + notchHalf)
      lineTo(mid + notchHalf, mid + seamHalf)
      lineTo(s, mid + seamHalf)
      lineTo(s, s - r)
      quadraticTo(s, s, s - r, s)
      lineTo(r, s)
      quadraticTo(0f, s, 0f, s - r)
      close()
    }
    drawPath(bottom, color = tint)

    // Center square core
    drawRect(
      color = tint,
      topLeft = Offset(mid - coreHalf, mid - coreHalf),
      size = Size(coreHalf * 2f, coreHalf * 2f),
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SohoTrainerRoot(
  viewModel: PixelWidgetsViewModel,
  initialTabKey: String?,
) {
  val navController = rememberNavController()
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  val pokeState by viewModel.pokeState.collectAsStateWithLifecycle()
  val condition by viewModel.conditionSnapshot.collectAsStateWithLifecycle()
  val musicSnapshot by viewModel.musicSnapshot.collectAsStateWithLifecycle()
  val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val hasNotificationPermission by viewModel.hasNotificationPermission.collectAsStateWithLifecycle()

  val strings = remember(pokeState.language) { AppCopy.forLanguage(pokeState.language) }

  LaunchedEffect(statusBanner) {
    statusBanner?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearBanner()
    }
  }

  val unreadNotifCount = pokeState.notifications.count { !it.isRead }
  val activityBadge = unreadNotifCount + pokeState.pendingSpecialVariantTokens
  val evolutionBadge = pokeState.activeEvolutions.size

  val tabs =
    listOf(
      TrainerNavTab(RouteCompanion, "companion", strings.tabCompanion, Icons.Rounded.Widgets, Icons.Outlined.Widgets),
      TrainerNavTab(RoutePokedex, "bestiary", strings.tabBestiary, Icons.Rounded.GridView, Icons.Outlined.GridView),
      TrainerNavTab(RouteEvolution, "evolution", strings.tabEvolution, Icons.Rounded.Science, Icons.Outlined.Science, evolutionBadge),
      TrainerNavTab(RouteActivity, "activity", strings.tabRewards, Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents, activityBadge),
    )

  val navigateToTabKey: (String) -> Unit = { key ->
    val targetRoute: Any =
      when (key) {
        "bestiary", "pokedex", "poke" -> RoutePokedex
        "evolution" -> RouteEvolution
        "activity" -> RouteActivity
        else -> RouteCompanion
      }
    navController.navigate(targetRoute) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  LaunchedEffect(initialTabKey) {
    if (!initialTabKey.isNullOrBlank()) {
      navigateToTabKey(initialTabKey)
    }
  }

  val locationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        viewModel.fetchWeatherByGps()
      }
    }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      viewModel.refreshNotificationPermissionState()
    }

  val exportBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) {
        viewModel.exportBackup(uri)
      }
    }

  val importBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        viewModel.importBackup(uri)
      }
    }

  val openCreatorInstagram: () -> Unit = {
    runCatching {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/antony.soho/"))
      context.startActivity(intent)
    }
  }

  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = backStackEntry?.destination

  CompositionLocalProvider(LocalAppStrings provides strings) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 600.dp

      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
          CenterAlignedTopAppBar(
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
            ),
            navigationIcon = {
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier =
                  Modifier
                    .padding(start = 14.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable {
                      val nextLang = if (pokeState.language == AppLanguage.RU) AppLanguage.EN else AppLanguage.RU
                      viewModel.setLanguage(nextLang)
                    }
                    .testTag("top_lang_toggle_btn"),
              ) {
                Text(
                  text = if (pokeState.language == AppLanguage.RU) "RU" else "EN",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
              }
            },
            title = {
              Row(verticalAlignment = Alignment.CenterVertically) {
                MonochromeSquareCapsuleMark(modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = strings.appTitle,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            },
            actions = {
              IconButton(onClick = { navigateToTabKey("activity") }) {
                BadgedBox(
                  badge = {
                    if (activityBadge > 0) {
                      Badge(containerColor = NothingRed, contentColor = NothingChalk) {
                        Text(activityBadge.toString())
                      }
                    }
                  }
                ) {
                  Icon(Icons.Rounded.Notifications, contentDescription = strings.tabRewards)
                }
              }
            },
          )
        },
        bottomBar = {
          if (!useRail) {
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.background,
              tonalElevation = 0.dp,
            ) {
              tabs.forEach { tab ->
                val selected = currentDestination?.hasRoute(tab.route::class) == true
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateToTabKey(tab.key) },
                  icon = {
                    BadgedBox(
                      badge = {
                        if (tab.badgeCount > 0) {
                          Badge(containerColor = NothingRed, contentColor = NothingChalk) {
                            Text(tab.badgeCount.toString())
                          }
                        }
                      }
                    ) {
                      Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                      )
                    }
                  },
                  label = { Text(tab.label, maxLines = 1, softWrap = false, fontSize = 10.sp) },
                  modifier = Modifier.testTag("nav_${tab.key}"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (useRail) {
            NavigationRail {
              tabs.forEach { tab ->
                val selected = currentDestination?.hasRoute(tab.route::class) == true
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateToTabKey(tab.key) },
                  icon = {
                    BadgedBox(
                      badge = {
                        if (tab.badgeCount > 0) {
                          Badge(containerColor = NothingRed, contentColor = NothingChalk) {
                            Text(tab.badgeCount.toString())
                          }
                        }
                      }
                    ) {
                      Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                      )
                    }
                  },
                  label = { Text(tab.label) },
                  modifier = Modifier.testTag("rail_${tab.key}"),
                )
              }
            }
          }

          NavHost(
            navController = navController,
            startDestination = RouteCompanion,
            modifier = Modifier.weight(1f).fillMaxSize(),
          ) {
            composable<RouteCompanion> {
              CompanionScreen(
                state = pokeState,
                condition = condition,
                music = musicSnapshot,
                isBusy = isBusy,
                hasNotificationPermission = hasNotificationPermission,
                onRequestNotificationPermission = {
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                },
                onTapStage = viewModel::tapCompanionOrCatch,
                onPinCircularWidget = viewModel::pinCircularWidgetToHomeScreen,
                onPinMusicWidget = viewModel::pinMusicWidgetToHomeScreen,
                onPinWeatherWidget = viewModel::pinWeatherWidgetToHomeScreen,
                onPrevMusic = viewModel::previousMusicTrack,
                onPlayPauseMusic = viewModel::toggleMusicPlayPause,
                onNextMusic = viewModel::nextMusicTrack,
                onOpenMusicApp = viewModel::openMusicPlayerApp,
                onSelectHabitat = viewModel::setHabitat,
                onEquipHat = viewModel::equipHat,
                onRefreshWeather = { viewModel.refreshWeather(silent = false) },
                onSearchCityWeather = viewModel::searchCityWeather,
                onUseGpsWeather = {
                  if (WeatherService(context).hasCoarseLocationPermission()) {
                    viewModel.fetchWeatherByGps()
                  } else {
                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                  }
                },
                onOpenEvolutionTab = { navigateToTabKey("evolution") },
                onOpenAchievementsTab = { navigateToTabKey("activity") },
              )
            }

            composable<RoutePokedex> {
              PokeDexGameScreen(
                state = pokeState,
                condition = condition,
                onSetScreensaver = viewModel::setScreensaver,
                onStartEvolution = viewModel::startEvolution,
                onApplyAura = viewModel::applySpecialAura,
              )
            }

            composable<RouteEvolution> {
              EvolutionLabScreen(
                state = pokeState,
                onStartEvolution = viewModel::startEvolution,
                onReconcileNow = viewModel::reconcileEvolutionsAndSpawns,
              )
            }

            composable<RouteActivity> {
              TrainerActivityScreen(
                state = pokeState,
                hasNotificationPermission = hasNotificationPermission,
                onRequestNotificationPermission = {
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                },
                onApplySpecialAura = viewModel::applySpecialAura,
                onMarkAllRead = viewModel::markAllNotificationsRead,
                onSetScreensaver = viewModel::setScreensaver,
                onExportBackup = { exportBackupLauncher.launch("soho-trainer-backup.json") },
                onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                onSelectLanguage = viewModel::setLanguage,
                onOpenInstagram = openCreatorInstagram,
              )
            }
          }
        }
      }

      // First-launch Minimalist Flagless Language Selector
      if (!pokeState.hasSelectedLanguage) {
        AlertDialog(
          onDismissRequest = {},
          containerColor = MaterialTheme.colorScheme.surfaceContainer,
          title = {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            ) {
              MonochromeSquareCapsuleMark(modifier = Modifier.size(36.dp))
              Spacer(modifier = Modifier.height(14.dp))
              Text(
                text = "Soho trainer",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Language · Язык",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          },
          text = {
            Column(
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            ) {
              Button(
                onClick = { viewModel.setLanguage(AppLanguage.RU) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest, contentColor = MaterialTheme.colorScheme.onSurface),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_lang_ru"),
              ) {
                Text("Русский", fontWeight = FontWeight.SemiBold)
              }
              OutlinedButton(
                onClick = { viewModel.setLanguage(AppLanguage.EN) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_lang_en"),
              ) {
                Text("English", fontWeight = FontWeight.SemiBold)
              }
            }
          },
          confirmButton = {},
        )
      }

      pokeState.pendingEvolutionRevealDex?.let { newDex ->
        val evolved = PokeGameCatalog.findByDex(newDex)
        AlertDialog(
          onDismissRequest = viewModel::dismissEvolutionReveal,
          title = { Text(strings.evoRevealTitle, fontWeight = FontWeight.Bold) },
          text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
              PokemonSpriteThumb(newDex, 92)
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = "#${newDex.toString().padStart(3, '0')} ${evolved.displayName(strings.lang)}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = strings.evoRevealBody,
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          },
          confirmButton = {
            Button(
              onClick = { viewModel.setScreensaver(newDex) },
              colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
            ) {
              Text(strings.toSaverBtn)
            }
          },
          dismissButton = {
            TextButton(onClick = viewModel::dismissEvolutionReveal) {
              Text(strings.awesomeBtn)
            }
          },
        )
      }
    }
  }
}
