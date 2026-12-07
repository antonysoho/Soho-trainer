package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokemonHat
import com.example.services.HatAndAuraRenderer
import com.example.services.PokemonHeadAnatomy
import com.example.services.PokemonSpriteService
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
  fun `app name matches Soho pokemon`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Soho pokemon", appName)
  }

  @Test
  fun `scale2x doubles sprite pixel resolution cleanly`() {
    val src = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
    src.eraseColor(Color.TRANSPARENT)
    for (y in 12..36) {
      for (x in 10..38) {
        src.setPixel(x, y, Color.GREEN)
      }
    }
    val upscaled = PokemonSpriteService.scale2x(PokemonSpriteService.scale2x(src))
    assertEquals(192, upscaled.width)
    assertEquals(192, upscaled.height)
  }

  @Test
  fun `pixel hats fit individualized head anchors per pokemon`() {
    val bulbasaur = PokeGameCatalog.findByDex(1)
    val pikachu = PokeGameCatalog.findByDex(25)
    val voltorb = PokeGameCatalog.findByDex(100)

    val bulbAnchor = PokemonHeadAnatomy.anchorFor(bulbasaur)
    val pikaAnchor = PokemonHeadAnatomy.anchorFor(pikachu)
    val voltAnchor = PokemonHeadAnatomy.anchorFor(voltorb)

    assertTrue("Bulbasaur head is shifted left clear of bulb", bulbAnchor.normX <= -0.15f)
    assertTrue("Pikachu marks tall ears for ear-slotted cap", pikaAnchor.hasTallEars)
    assertNotEquals(bulbAnchor.normX, voltAnchor.normX)

    // Render every unlocked hat onto a real Canvas for Bulbasaur and Pikachu cleanly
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
      HatAndAuraRenderer.drawIndividualPixelHat(canvas, bulbasaur, sprite, 44f, hat)
      HatAndAuraRenderer.drawIndividualPixelHat(canvas, pikachu, sprite, 44f, hat)
      canvas.restore()
    }
  }
}
