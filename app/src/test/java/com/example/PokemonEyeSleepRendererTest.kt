package com.example

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.model.PokeGameCatalog
import com.example.services.PokemonEyeSleepRenderer
import com.example.services.PokemonSpriteService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PokemonEyeSleepRendererTest {

  @Test
  fun `bulbasaur style eyes close in place on face without touching center chest or teeth`() {
    val grid = Bitmap.createBitmap(40, 40, Bitmap.Config.ARGB_8888)
    grid.eraseColor(Color.TRANSPARENT)

    val outline = Color.rgb(18, 22, 26)
    val teal = Color.rgb(88, 186, 172)
    val bulbGreen = Color.rgb(122, 198, 72)
    val sclera = Color.rgb(250, 250, 252)
    val redIris = Color.rgb(218, 36, 54)

    // Bulb on top-right
    for (y in 4..20) {
      for (x in 18..35) grid.setPixel(x, y, bulbGreen)
    }

    // Head on lower-left + body center
    for (y in 13..34) {
      for (x in 4..28) grid.setPixel(x, y, teal)
    }
    // Outer dark border around head so eyes sit strictly inside silhouette
    for (x in 4..28) {
      grid.setPixel(x, 13, outline)
      grid.setPixel(x, 34, outline)
    }
    for (y in 13..34) {
      grid.setPixel(4, y, outline)
    }

    // Left eye (far): white sclera + red iris at y=20..22, x=7..8
    for (y in 20..22) {
      grid.setPixel(7, y, sclera)
      grid.setPixel(8, y, redIris)
    }
    // Right eye (near): white sclera + red iris at y=20..22, x=14..16
    for (y in 20..22) {
      grid.setPixel(14, y, sclera)
      grid.setPixel(15, y, redIris)
      grid.setPixel(16, y, redIris)
    }

    // Teeth pixels low on mouth at y=32 (outside upper eye socket)
    grid.setPixel(10, 32, sclera)
    grid.setPixel(15, 32, sclera)

    val upscaled = PokemonSpriteService.integerPixelUpscale(grid, scale = 4)
    val bulba = PokeGameCatalog.findByDex(1)
    val sleeping = PokemonEyeSleepRenderer.createSleepingSpriteBitmap(bulba, upscaled)

    // 1. Open red/white pixels on the eyes should all be replaced with eyelid skin / dark crease
    val rightEyeTopPixel = sleeping.getPixel(14 * 4 + 2, 20 * 4 + 2)
    assertNotEquals("White sclera should be covered when sleeping", sclera, rightEyeTopPixel)

    val rightEyeMidPixel = sleeping.getPixel(15 * 4 + 2, 21 * 4 + 2)
    assertNotEquals("Red iris should be covered when sleeping", redIris, rightEyeMidPixel)

    // At least one dark closed eyelid crease pixel must appear inside right eye bounds y=20..22, x=14..16
    var hasClosedLidDarkPixel = false
    for (gy in 20..22) {
      for (gx in 14..16) {
        val c = sleeping.getPixel(gx * 4 + 2, gy * 4 + 2)
        if (Color.red(c) < 70 && Color.green(c) < 70 && Color.blue(c) < 70) {
          hasClosedLidDarkPixel = true
        }
      }
    }
    assertTrue("Closed dark pixel eyelid crease must render at right eye", hasClosedLidDarkPixel)

    // 2. Center chest pixel (gx=20, gy=20 -> widget center!) must NOT get fake arcs
    assertEquals("Center of widget/body must stay untouched teal", teal, sleeping.getPixel(20 * 4 + 2, 20 * 4 + 2))

    // 3. Mouth teeth must stay intact white
    assertEquals("Teeth below mouth must remain white", sclera, sleeping.getPixel(10 * 4 + 2, 32 * 4 + 2))
  }

  @Test
  fun `snorlax naturally closed eyes sprite returns unchanged`() {
    val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
    bmp.eraseColor(Color.DKGRAY)
    val snorlax = PokeGameCatalog.findByDex(143)
    val res = PokemonEyeSleepRenderer.createSleepingSpriteBitmap(snorlax, bmp)
    assertSame(bmp, res)
  }
}
