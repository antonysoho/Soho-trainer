package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokemonHat
import com.example.services.HatAndAuraRenderer
import com.example.services.PokemonHeadAnatomy
import com.example.services.PokemonSpriteService
import com.example.services.WidgetBitmapHelper
import com.example.ui.i18n.AppCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches Soho trainer`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Soho trainer", appName)
  }

  @Test
  fun `integerPixelUpscale and enhancePixelSprite preserve sharp square pixels`() {
    val src = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
    src.eraseColor(Color.TRANSPARENT)
    for (y in 12..36) {
      for (x in 10..38) {
        src.setPixel(x, y, Color.GREEN)
      }
    }
    val upscaled = PokemonSpriteService.integerPixelUpscale(src, scale = 4)
    assertEquals(192, upscaled.width)
    assertEquals(192, upscaled.height)

    val enhanced = PokemonSpriteService.enhancePixelSprite(src)
    assertTrue("Trimmed + upscaled sprite should be integer multiple of 4", enhanced.width % 4 == 0)
    assertTrue("Enhanced sprite should be at least 96px", enhanced.width >= 96)
  }

  @Test
  fun `circular widget safe inner radius stays strictly inside battery ring`() {
    val size = 220f
    val safeInner = WidgetBitmapHelper.computeSafeInnerRadius(size)
    assertTrue("Safe inner radius must stay cleanly inside half-size 110f", safeInner in 75f..96f)
  }

  @Test
  fun `localization provides RU Bestiary and EN Bestiary copy`() {
    val ru = AppCopy.forLanguage(AppLanguage.RU)
    val en = AppCopy.forLanguage(AppLanguage.EN)
    assertEquals("Бестиарий", ru.tabBestiary)
    assertEquals("Bestiary", en.tabBestiary)
    assertEquals("Soho trainer", ru.appTitle)
    assertEquals("Soho trainer", en.appTitle)
  }

  @Test
  fun `pixel hats fit individualized head anchors per companion`() {
    val starter = PokeGameCatalog.findByDex(1)
    val pikachu = PokeGameCatalog.findByDex(25)
    val orb = PokeGameCatalog.findByDex(100)

    val starterAnchor = PokemonHeadAnatomy.anchorFor(starter)
    val pikaAnchor = PokemonHeadAnatomy.anchorFor(pikachu)
    val orbAnchor = PokemonHeadAnatomy.anchorFor(orb)

    assertTrue("Bulbasaur head is shifted left clear of bulb", starterAnchor.normX <= -0.15f)
    assertTrue("Pikachu marks tall ears for ear-slotted cap", pikaAnchor.hasTallEars)
    assertNotEquals(starterAnchor.normX, orbAnchor.normX)

    val sprite = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).apply {
      for (y in 28..88) {
        for (x in 16..80) setPixel(x, y, Color.CYAN)
      }
    }
    val target = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(target)
    PokemonHat.entries.filter { it != PokemonHat.NONE }.forEach { hat ->
      canvas.save()
      canvas.translate(64f, 64f)
      HatAndAuraRenderer.drawIndividualPixelHat(canvas, starter, sprite, 44f, hat)
      HatAndAuraRenderer.drawIndividualPixelHat(canvas, pikachu, sprite, 44f, hat)
      canvas.restore()
    }
  }

  @Test
  fun `visual hat thumbnails and animated weather music companion badges render cleanly`() {
    val starter = PokeGameCatalog.findByDex(1)
    assertTrue("Expected at least 15 collectible hats plus NONE", PokemonHat.entries.size >= 16)
    PokemonHat.entries.forEach { hat ->
      val thumb = HatAndAuraRenderer.renderHatThumbnailBitmap(hat)
      assertEquals(80, thumb.width)
      assertEquals(80, thumb.height)
    }
    val frames =
      WidgetBitmapHelper.renderCompanionBadgeFrames(
        pokemon = starter,
        spriteBitmap = null,
        aura = com.example.data.model.PokemonAura.CHAMPION_GOLD,
        hat = PokemonHat.VIKING_HELM,
        weather = com.example.data.model.WeatherCondition.SNOW,
        isMusicActive = true,
        sizePx = 72,
      )
    assertEquals(8, frames.size)
    assertEquals(72, frames.first().width)
    assertEquals(72, frames.first().height)
  }

  @Test
  fun `music player helper broadcasts live song title and artist`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    com.example.services.MusicPlayerHelper.updateTrackMetadata(
      context = context,
      title = "Lavender Town Synth",
      artist = "Soho Beats",
      isPlaying = true,
    )
    val snap = com.example.services.MusicPlayerHelper.readSnapshot(context, AppLanguage.RU)
    assertTrue(snap.hasKnownTrack)
    assertEquals("Lavender Town Synth", snap.trackTitle)
    assertEquals("Soho Beats", snap.artistName)
  }
}
