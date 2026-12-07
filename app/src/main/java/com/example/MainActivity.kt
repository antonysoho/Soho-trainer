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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CatchingPokemon
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Science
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.PokeGameCatalog
import com.example.services.WeatherService
import com.example.ui.PixelWidgetsViewModel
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
        SohoPokemonRoot(viewModel = viewModel, initialTabKey = startTab)
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshAll()
    viewModel.refreshNotificationPermissionState()
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SohoPokemonRoot(
  viewModel: PixelWidgetsViewModel,
  initialTabKey: String?,
) {
  val navController = rememberNavController()
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  val pokeState by viewModel.pokeState.collectAsStateWithLifecycle()
  val condition by viewModel.conditionSnapshot.collectAsStateWithLifecycle()
  val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val hasNotificationPermission by viewModel.hasNotificationPermission.collectAsStateWithLifecycle()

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
      TrainerNavTab(RouteCompanion, "companion", "Напарник", Icons.Rounded.CatchingPokemon, Icons.Outlined.CatchingPokemon),
      TrainerNavTab(RoutePokedex, "pokedex", "Покедекс", Icons.Rounded.GridView, Icons.Outlined.GridView),
      TrainerNavTab(RouteEvolution, "evolution", "Эволюция", Icons.Rounded.Science, Icons.Outlined.Science, evolutionBadge),
      TrainerNavTab(RouteActivity, "activity", "Награды", Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents, activityBadge),
    )

  val navigateToTabKey: (String) -> Unit = { key ->
    val targetRoute: Any =
      when (key) {
        "pokedex", "poke" -> RoutePokedex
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

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        CenterAlignedTopAppBar(
          title = {
            Text(
              text = "SOHO POKEMON",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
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
                Icon(Icons.Rounded.Notifications, contentDescription = "Уведомления и награды")
              }
            }
          },
        )
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar {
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
              isBusy = isBusy,
              onTapStage = viewModel::tapCompanionOrCatch,
              onPinCircularWidget = viewModel::pinCircularWidgetToHomeScreen,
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
              onExportBackup = { exportBackupLauncher.launch("soho-pokemon-backup.json") },
              onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
              onOpenInstagram = openCreatorInstagram,
            )
          }
        }
      }
    }
  }

  pokeState.pendingEvolutionRevealDex?.let { newDex ->
    val evolved = PokeGameCatalog.findByDex(newDex)
    AlertDialog(
      onDismissRequest = viewModel::dismissEvolutionReveal,
      title = { Text("Эволюция открыла новую форму!", fontWeight = FontWeight.Bold) },
      text = {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
          PokemonSpriteThumb(newDex, 92)
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "#${newDex.toString().padStart(3, '0')} ${evolved.nameRu}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "24-часовая эволюция успешно завершилась! Теперь эту форму можно вывести на круглый скринсейвер.",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      },
      confirmButton = {
        Button(
          onClick = { viewModel.setScreensaver(newDex) },
          colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
        ) {
          Text("На скринсейвер")
        }
      },
      dismissButton = {
        TextButton(onClick = viewModel::dismissEvolutionReveal) {
          Text("Отлично")
        }
      },
    )
  }
}
