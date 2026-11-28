package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.FrameStyle
import com.example.data.model.PhotoEntry
import com.example.data.model.PhotoFrameState
import com.example.data.model.PhotoSourceType
import com.example.data.model.RotationInterval
import java.io.File

@Composable
fun PhotoFrameScreen(
  state: PhotoFrameState,
  isBusy: Boolean,
  onPickGallery: () -> Unit,
  onPickCloudDrive: () -> Unit,
  onAddCloudUrl: (url: String, title: String) -> Unit,
  onSyncCloudNow: () -> Unit,
  onSelectInterval: (RotationInterval) -> Unit,
  onToggleShuffle: (Boolean) -> Unit,
  onSelectStyle: (FrameStyle) -> Unit,
  onSelectPhotoIndex: (Int) -> Unit,
  onRemovePhoto: (PhotoEntry) -> Unit,
) {
  var cloudUrl by remember { mutableStateOf("") }
  var cloudTitle by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Sources & Cloud Import Card
    item {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Text("Источники фоторамки", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            "Импорт из системной галереи (Photo Picker), Google Drive / облачных провайдеров (SAF) и по прямой ссылке.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(14.dp))

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = onPickGallery,
              modifier = Modifier.weight(1f).testTag("pick_gallery_button"),
            ) {
              Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Галерея")
            }
            FilledTonalButton(
              onClick = onPickCloudDrive,
              modifier = Modifier.weight(1f).testTag("pick_cloud_drive_button"),
            ) {
              Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Drive / Облако")
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          OutlinedTextField(
            value = cloudUrl,
            onValueChange = { cloudUrl = it },
            label = { Text("Прямая ссылка из облака (https://...)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("cloud_url_input"),
          )
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = cloudTitle,
            onValueChange = { cloudTitle = it },
            label = { Text("Подпись для кадра (необязательно)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(10.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
              onClick = {
                if (cloudUrl.isNotBlank()) {
                  onAddCloudUrl(cloudUrl, cloudTitle)
                  cloudUrl = ""
                  cloudTitle = ""
                }
              },
              enabled = !isBusy && cloudUrl.isNotBlank(),
              modifier = Modifier.testTag("add_cloud_url_button"),
            ) {
              Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Добавить URL")
            }
            OutlinedButton(
              onClick = onSyncCloudNow,
              enabled = !isBusy,
            ) {
              Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Синхр.")
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Статус: ${state.cloudSyncStatus}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    // Schedule & Frame Styling Card
    item {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Text("Расписание смены и стиль", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            RotationInterval.entries.forEach { interval ->
              FilterChip(
                selected = state.interval == interval,
                onClick = { onSelectInterval(interval) },
                label = { Text(interval.label) },
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Случайный порядок", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = state.shuffle, onCheckedChange = onToggleShuffle)
          }
          Spacer(modifier = Modifier.height(10.dp))
          Text("Оформление рамки", style = MaterialTheme.typography.labelLarge)
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FrameStyle.entries.forEach { style ->
              FilterChip(
                selected = state.frameStyle == style,
                onClick = { onSelectStyle(style) },
                label = { Text(style.label) },
              )
            }
          }
        }
      }
    }

    // Active Gallery Cards
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        Text(
          text = "Фотографии в ротации (${state.photos.size})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(10.dp))

        val rows = state.photos.chunked(2)
        rows.forEachIndexed { rIdx, pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            pair.forEachIndexed { cIdx, photo ->
              val globalIdx = rIdx * 2 + cIdx
              val isCurrent = globalIdx == state.currentIndex
              PhotoGalleryItemCard(
                photo = photo,
                isCurrent = isCurrent,
                onSelect = { onSelectPhotoIndex(globalIdx) },
                onRemove = { onRemovePhoto(photo) },
                modifier = Modifier.weight(1f),
              )
            }
            if (pair.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
          Spacer(modifier = Modifier.height(12.dp))
        }
      }
    }
  }
}

@Composable
private fun PhotoGalleryItemCard(
  photo: PhotoEntry,
  isCurrent: Boolean,
  onSelect: () -> Unit,
  onRemove: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier =
      modifier
        .then(
          if (isCurrent) {
            Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
          } else {
            Modifier
          }
        )
        .clickable(onClick = onSelect),
  ) {
    Column {
      Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
        when (photo.sourceType) {
          PhotoSourceType.BUNDLED -> {
            val resId =
              when (photo.drawableName) {
                "img_frame_botanical" -> R.drawable.img_frame_botanical
                "img_frame_cosmos" -> R.drawable.img_frame_cosmos
                else -> R.drawable.img_frame_alpine
              }
            Image(
              painter = painterResource(id = resId),
              contentDescription = photo.title,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
            )
          }
          else -> {
            AsyncImage(
              model = photo.localPath?.let { File(it) } ?: photo.cloudUrl,
              contentDescription = photo.title,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
            )
          }
        }

        if (photo.sourceType == PhotoSourceType.CLOUD_URL || photo.sourceType == PhotoSourceType.CLOUD_DOCUMENT) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
          ) {
            Icon(
              Icons.Rounded.CloudDone,
              contentDescription = "Облако",
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(6.dp).size(14.dp),
            )
          }
        }

        IconButton(
          onClick = onRemove,
          modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(32.dp),
        ) {
          Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)) {
            Icon(Icons.Rounded.Delete, contentDescription = "Удалить", modifier = Modifier.padding(5.dp).size(16.dp))
          }
        }
      }

      Column(modifier = Modifier.padding(10.dp)) {
        Text(photo.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
        Text(
          text = if (isCurrent) "Активно в виджете" else photo.sourceType.name,
          style = MaterialTheme.typography.labelSmall,
          color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
