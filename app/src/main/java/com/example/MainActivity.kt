package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CatchingPokemon
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.PhotoSourceType
import com.example.ui.PixelWidgetsViewModel
import com.example.ui.screens.BatteryMediaScreen
import com.example.ui.screens.HealthFitbitScreen
import com.example.ui.screens.NothingExtrasScreen
import com.example.ui.screens.PhotoFrameScreen
import com.example.ui.screens.PokeDexGameScreen
import com.example.ui.screens.StudioHubScreen
import com.example.ui.theme.PixelWidgetsTheme
import kotlinx.serialization.Serializable

@Serializable data object RouteStudio
@Serializable data object RoutePhotos
@Serializable data object RouteDevices
@Serializable data object RouteHealth
@Serializable data object RoutePoke
@Serializable data object RouteNothing

private data class NavTabItem(
  val route: Any,
  val key: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

class MainActivity : ComponentActivity() {
  private val viewModel: PixelWidgetsViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val startTab = intent?.getStringExtra("open_tab")
    setContent {
      PixelWidgetsTheme {
        PixelWidgetsRoot(viewModel = viewModel, initialTabKey = startTab)
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshAllTelemetry()
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PixelWidgetsRoot(
  viewModel: PixelWidgetsViewModel,
  initialTabKey: String?,
) {
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }

  val previewSize by viewModel.previewSize.collectAsStateWithLifecycle()
  val photoState by viewModel.photoState.collectAsStateWithLifecycle()
  val batteryState by viewModel.batteryState.collectAsStateWithLifecycle()
  val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
  val healthState by viewModel.healthState.collectAsStateWithLifecycle()
  val pokeState by viewModel.pokeState.collectAsStateWithLifecycle()
  val notesState by viewModel.notesState.collectAsStateWithLifecycle()
  val progressState by viewModel.progressState.collectAsStateWithLifecycle()
  val quickState by viewModel.quickState.collectAsStateWithLifecycle()
  val clockState by viewModel.clockState.collectAsStateWithLifecycle()
  val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  LaunchedEffect(statusBanner) {
    statusBanner?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearBanner()
    }
  }

  val tabs =
    remember {
      listOf(
        NavTabItem(RouteStudio, "studio", "Студия", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
        NavTabItem(RoutePhotos, "photos", "Фото", Icons.Rounded.PhotoLibrary, Icons.Outlined.PhotoLibrary),
        NavTabItem(RouteDevices, "devices", "Медиа", Icons.Rounded.BatteryChargingFull, Icons.Outlined.BatteryChargingFull),
        NavTabItem(RouteHealth, "health", "Fitbit", Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
        NavTabItem(RoutePoke, "poke", "Поке", Icons.Rounded.CatchingPokemon, Icons.Outlined.CatchingPokemon),
        NavTabItem(RouteNothing, "nothing", "Nothing", Icons.Rounded.Widgets, Icons.Outlined.Widgets),
      )
    }

  val navigateToTabKey: (String) -> Unit = { key ->
    val targetRoute: Any =
      when (key) {
        "photos" -> RoutePhotos
        "devices", "battery", "media" -> RouteDevices
        "health" -> RouteHealth
        "poke" -> RoutePoke
        "nothing" -> RouteNothing
        else -> RouteStudio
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

  val galleryPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)) { uris ->
      viewModel.importGalleryPhotos(uris, PhotoSourceType.LOCAL_GALLERY)
    }

  val cloudDocLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
      viewModel.importGalleryPhotos(uris, PhotoSourceType.CLOUD_DOCUMENT)
    }

  val bluetoothPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
      viewModel.refreshBattery()
    }

  val healthPermissionLauncher =
    rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
      viewModel.refreshHealth()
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
              text = "NOTHING // PIXEL WIDGETS",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
          }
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
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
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
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("rail_${tab.key}"),
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = RouteStudio,
          modifier = Modifier.weight(1f).fillMaxSize(),
        ) {
          composable<RouteStudio> {
            StudioHubScreen(
              previewSize = previewSize,
              photoState = photoState,
              batteryState = batteryState,
              mediaState = mediaState,
              healthState = healthState,
              pokeState = pokeState,
              clockState = clockState,
              notesState = notesState,
              progressState = progressState,
              quickState = quickState,
              onSelectPreviewSize = viewModel::setPreviewSize,
              onPinWidget = viewModel::pinWidgetToHomeScreen,
              onNavigateTab = navigateToTabKey,
              onStepPhoto = viewModel::stepPhoto,
              onMediaPlayPause = viewModel::mediaPlayPause,
              onMediaPrev = viewModel::mediaPrevious,
              onMediaNext = viewModel::mediaNext,
              onPokeTap = viewModel::pokeWidgetTap,
              onPokeSpawnWild = viewModel::pokeTriggerWildSpawn,
              onToggleNote = viewModel::toggleNothingNote,
              onCycleProgressMode = viewModel::cycleNothingProgressMode,
            )
          }

          composable<RoutePhotos> {
            PhotoFrameScreen(
              state = photoState,
              isBusy = isBusy,
              onPickGallery = {
                galleryPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              onPickCloudDrive = {
                cloudDocLauncher.launch(arrayOf("image/*"))
              },
              onAddCloudUrl = viewModel::importCloudUrl,
              onSyncCloudNow = viewModel::syncCloudPhotosNow,
              onSelectInterval = viewModel::setRotationInterval,
              onToggleShuffle = viewModel::setShuffle,
              onSelectStyle = viewModel::setFrameStyle,
              onSelectPhotoIndex = viewModel::selectPhotoIndex,
              onRemovePhoto = viewModel::removePhoto,
            )
          }

          composable<RouteDevices> {
            BatteryMediaScreen(
              batteryState = batteryState,
              mediaState = mediaState,
              isBusy = isBusy,
              onRequestBluetoothPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                  bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                } else {
                  viewModel.refreshBattery()
                }
              },
              onRefreshBattery = viewModel::refreshBattery,
              onToggleDevicePinned = viewModel::toggleDevicePinned,
              onChangeDeviceCategory = viewModel::updateDeviceCategory,
              onOpenNotificationAccess = viewModel::openNotificationAccessSettings,
              onRefreshMedia = viewModel::refreshMedia,
              onPlayPause = viewModel::mediaPlayPause,
              onNext = viewModel::mediaNext,
              onPrev = viewModel::mediaPrevious,
              onAddSpotifyPlaylist = viewModel::addSpotifyPlaylist,
              onLaunchPlaylist = viewModel::launchSpotifyPlaylist,
              onTogglePlaylistPinned = viewModel::togglePlaylistPinned,
            )
          }

          composable<RouteHealth> {
            HealthFitbitScreen(
              state = healthState,
              onConnectPermissions = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                  healthPermissionLauncher.launch(viewModel.healthBridge.requiredPermissions)
                } else {
                  viewModel.refreshHealth()
                }
              },
              onRefreshHealth = viewModel::refreshHealth,
              onOpenFitbit = viewModel::openFitbitApp,
              onOpenHealthConnect = viewModel::openHealthConnect,
            )
          }

          composable<RoutePoke> {
            PokeDexGameScreen(
              state = pokeState,
              onTriggerWildSpawn = viewModel::pokeTriggerWildSpawn,
              onCatchWild = viewModel::pokeCatchWild,
              onAcknowledgeCaught = viewModel::pokeAcknowledgeCaught,
              onSetScreensaver = viewModel::pokeSetScreensaver,
              onSelectHabitat = viewModel::pokeSetHabitat,
            )
          }

          composable<RouteNothing> {
            NothingExtrasScreen(
              clockState = clockState,
              notesState = notesState,
              progressState = progressState,
              quickState = quickState,
              onUpdateClock = viewModel::updateClockSettings,
              onToggleNote = viewModel::toggleNothingNote,
              onAddNote = viewModel::addNothingNote,
              onDeleteNote = viewModel::deleteNothingNote,
              onSelectProgressMode = viewModel::setNothingProgressMode,
              onUpdateCustomProgress = viewModel::updateCustomProgress,
              onToggleQuickAction = viewModel::toggleQuickAction,
              onPinWidget = viewModel::pinWidgetToHomeScreen,
            )
          }
        }
      }
    }
  }
}
