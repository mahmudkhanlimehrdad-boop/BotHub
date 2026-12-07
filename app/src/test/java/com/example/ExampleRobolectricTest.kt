package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.gl.ParticleGenerators
import com.example.model.BotFormContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("BotForm", appName)
  }

  @Test
  fun `particle generators produce valid finite 3d geometries`() {
    val face = ParticleGenerators.generateFace()
    assertTrue(face.count > 5000)
    assertTrue(face.restPositions.all { it.isFinite() })

    val brain = ParticleGenerators.generateBrain()
    assertEquals(21000, brain.points.count)
    assertEquals(280, brain.synapses.count)
    assertTrue(brain.linePairs.isNotEmpty())
    assertTrue(brain.points.restPositions.all { it.isFinite() })

    val bone = ParticleGenerators.generateBone()
    assertEquals(12000, bone.points.count)
    assertEquals(180, bone.synapses.count)
    assertTrue(bone.linePairs.isNotEmpty())
    assertTrue(bone.points.restPositions.all { it.isFinite() })

    val skull = ParticleGenerators.generateSkull()
    assertTrue(skull.points.count > 8000)
    assertEquals(220, skull.synapses.count)
    assertTrue(skull.linePairs.isNotEmpty())
    assertTrue(skull.points.restPositions.all { it.isFinite() })

    val dust = ParticleGenerators.generateDust()
    assertEquals(14000, dust.count)
    assertEquals(4, dust.colorSets.size)
    assertTrue(dust.basePositions.all { it.isFinite() })
  }

  @Test
  fun `bilingual content and portfolio items are complete`() {
    assertEquals(8, BotFormContent.portfolioItems.size)
    assertTrue(BotFormContent.portfolioItems.any { it.url == "https://quotepro.ir/" })
    assertTrue(BotFormContent.portfolioItems.any { it.url == "https://nerkhnama.ai.studio/" })
    assertTrue(BotFormContent.en.panelATitle.isNotEmpty())
    assertTrue(BotFormContent.fa.panelATitle.isNotEmpty())
  }
}
