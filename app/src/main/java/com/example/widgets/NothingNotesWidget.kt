package com.example.widgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.NothingNotesState

class NothingNotesWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = NothingNotesWidget()
}

class ToggleNoteWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val noteId = parameters[KEY_NOTE_ID] ?: return
    WidgetSuiteRepository(context).updateNothingNotes { state ->
      state.copy(
        notes = state.notes.map { n -> if (n.id == noteId) n.copy(isDone = !n.isDone) else n }
      )
    }
    NothingNotesWidget().update(context, glanceId)
  }

  companion object {
    val KEY_NOTE_ID = ActionParameters.Key<String>("note_id")
  }
}

class NothingNotesWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val state = WidgetSuiteRepository(context).getNothingNotesState()
    provideContent {
      GlanceTheme {
        NothingNotesContent(context = context, state = state)
      }
    }
  }

  override fun onCompositionError(
    context: Context,
    glanceId: GlanceId,
    appWidgetId: Int,
    throwable: Throwable,
  ) {
    val fallback =
      RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
        setTextViewText(android.R.id.text1, "NOTHING // ЗАМЕТКИ")
      }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }

  companion object {
    private val RESPONSIVE_BUCKETS =
      setOf(
        DpSize(110.dp, 110.dp),
        DpSize(240.dp, 110.dp),
        DpSize(240.dp, 200.dp),
      )
  }
}

@Composable
private fun NothingNotesContent(
  context: Context,
  state: NothingNotesState,
) {
  val size = LocalSize.current
  val maxNotes = if (size.height >= 180.dp) 5 else 3
  val launchIntent =
    Intent(context, MainActivity::class.java).apply { putExtra("open_tab", "nothing") }

  Column(
    modifier =
      GlanceModifier
        .fillMaxSize()
        .background(ColorProvider(Color(0xFF0E0F11)))
        .cornerRadius(24.dp)
        .padding(12.dp)
        .clickable(actionStartActivity(launchIntent)),
  ) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Box(modifier = GlanceModifier.size(7.dp).background(ColorProvider(Color(0xFFD71921))).cornerRadius(4.dp)) {}
      Spacer(modifier = GlanceModifier.width(6.dp))
      Text(
        text = state.title.uppercase(),
        style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold),
        modifier = GlanceModifier.defaultWeight(),
      )
      Text(
        text = "${state.notes.count { it.isDone }}/${state.notes.size}",
        style = TextStyle(color = ColorProvider(Color(0xFF9A9CA2)), fontFamily = FontFamily.Monospace, fontSize = 10.sp),
      )
    }

    Spacer(modifier = GlanceModifier.height(8.dp))

    state.notes.take(maxNotes).forEach { note ->
      Row(
        modifier =
          GlanceModifier
            .fillMaxWidth()
            .background(ColorProvider(Color(0xFF191A1D)))
            .cornerRadius(12.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .clickable(actionRunCallback<ToggleNoteWidgetAction>(actionParametersOf(ToggleNoteWidgetAction.KEY_NOTE_ID to note.id))),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            GlanceModifier
              .size(12.dp)
              .background(ColorProvider(if (note.isDone) Color(0xFFD71921) else Color(0xFF34363D)))
              .cornerRadius(6.dp),
        ) {}
        Spacer(modifier = GlanceModifier.width(8.dp))
        Text(
          text = note.text,
          maxLines = 1,
          style =
            TextStyle(
              color = ColorProvider(if (note.isDone) Color(0xFF6B6D73) else Color(0xFFF3F3F1)),
              fontFamily = FontFamily.Monospace,
              fontSize = 11.sp,
              textDecoration = if (note.isDone) TextDecoration.LineThrough else TextDecoration.None,
            ),
        )
      }
      Spacer(modifier = GlanceModifier.height(5.dp))
    }
  }
}
