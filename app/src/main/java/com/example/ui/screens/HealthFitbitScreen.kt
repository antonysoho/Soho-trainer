package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.HealthConnectionStatus
import com.example.data.model.HealthMetricsState
import com.example.ui.theme.FitbitTeal
import java.util.Locale

@Composable
fun HealthFitbitScreen(
  state: HealthMetricsState,
  onConnectPermissions: () -> Unit,
  onRefreshHealth: () -> Unit,
  onOpenFitbit: () -> Unit,
  onOpenHealthConnect: () -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(10.dp), color = FitbitTeal) {
              Text(
                text = if (state.fitbitSourceDetected) "Fitbit Синхр." else "Health Connect",
                color = Color.Black,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            Spacer(modifier = Modifier.weight(1f))
            FilledTonalButton(onClick = onRefreshHealth, modifier = Modifier.testTag("sync_health_btn")) {
              Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Обновить")
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          Text("Google Health & Fitbit", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
          Text(
            text = "Данные шагов, пульса, сна, дистанции и активных калорий поступают напрямую из Health Connect (включая браслеты Fitbit).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          if (state.status != HealthConnectionStatus.CONNECTED) {
            Spacer(modifier = Modifier.height(14.dp))
            Button(
              onClick = onConnectPermissions,
              colors = ButtonDefaults.buttonColors(containerColor = FitbitTeal, contentColor = Color.Black),
              modifier = Modifier.fillMaxWidth().testTag("connect_health_btn"),
            ) {
              Icon(Icons.Rounded.Favorite, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Подключить Google Health Connect")
            }
            if (!state.errorNote.isNullOrBlank()) {
              Spacer(modifier = Modifier.height(8.dp))
              Text(state.errorNote, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    }

    // Telemetry Cards
    item {
      Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.DirectionsWalk, contentDescription = null, tint = FitbitTeal, modifier = Modifier.size(28.dp))
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("Шаги за сегодня", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${state.stepsToday} / ${state.stepsGoal}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
              progress = { (state.stepsToday.toFloat() / state.stepsGoal.coerceAtLeast(1L)).coerceIn(0f, 1f) },
              color = FitbitTeal,
              trackColor = FitbitTeal.copy(alpha = 0.2f),
              modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
            )
          }
        }

        val sleepH = state.sleepMinutesLastNight / 60
        val sleepM = state.sleepMinutesLastNight % 60
        val sleepFormatted = if (state.sleepMinutesLastNight > 0) "${sleepH}ч ${sleepM}м" else "Нет данных"
        val hrFormatted = state.latestHeartRateBpm?.let { "$it уд/м" } ?: "Нет данных"
        val kmFormatted = String.format(Locale.US, "%.2f км", state.distanceMeters / 1000.0)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          HealthStatCard(
            icon = Icons.Rounded.Favorite,
            title = "Пульс",
            value = hrFormatted,
            subtitle = state.restingHeartRateBpm?.let { "Мин: $it уд/м" } ?: "Последний замер",
            accent = Color(0xFFFF6E6E),
            modifier = Modifier.weight(1f),
          )
          HealthStatCard(
            icon = Icons.Rounded.Bedtime,
            title = "Сон",
            value = sleepFormatted,
            subtitle = "Прошлая ночь",
            accent = Color(0xFF9C8CFF),
            modifier = Modifier.weight(1f),
          )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          HealthStatCard(
            icon = Icons.Rounded.LocalFireDepartment,
            title = "Калории",
            value = "${state.activeCaloriesKcal} ккал",
            subtitle = "Активный расход",
            accent = Color(0xFFFFB74D),
            modifier = Modifier.weight(1f),
          )
          HealthStatCard(
            icon = Icons.Rounded.Route,
            title = "Дистанция",
            value = kmFormatted,
            subtitle = "За сегодня",
            accent = FitbitTeal,
            modifier = Modifier.weight(1f),
          )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedButton(onClick = onOpenFitbit, modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.Watch, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Открыть Fitbit")
          }
          OutlinedButton(onClick = onOpenHealthConnect, modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Health Connect")
          }
        }
      }
    }
  }
}

@Composable
private fun HealthStatCard(
  icon: ImageVector,
  title: String,
  value: String,
  subtitle: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
      Spacer(modifier = Modifier.height(8.dp))
      Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}
