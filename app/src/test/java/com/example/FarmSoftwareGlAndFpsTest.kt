package com.example

import com.example.data.model.GraphicsQuality
import com.example.ui.farm3d.Farm3DRenderer
import com.example.ui.farm3d.Farm3DShaders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FarmSoftwareGlAndFpsTest {

    @Test
    fun detectsSoftwareAndEmulatorRenderersAccurately() {
        assertTrue(Farm3DShaders.isSoftwareRendererName("Android Emulator OpenGL ES Translator (SwiftShader)"))
        assertTrue(Farm3DShaders.isSoftwareRendererName("Google SwiftShader"))
        assertTrue(Farm3DShaders.isSoftwareRendererName("llvmpipe (LLVM 15.0.7, 256 bits)"))
        assertTrue(Farm3DShaders.isSoftwareRendererName("Android Emulator (goldfish)"))

        assertFalse(Farm3DShaders.isSoftwareRendererName("Adreno (TM) 740"))
        assertFalse(Farm3DShaders.isSoftwareRendererName("Mali-G715 MC11"))
        assertFalse(Farm3DShaders.isSoftwareRendererName(null))
        assertFalse(Farm3DShaders.isSoftwareRendererName(""))
    }

    @Test
    fun capsIdleAndSoftwareGlFrameRatesAppropriately() {
        assertEquals(60, Farm3DRenderer.targetFpsFor(GraphicsQuality.AUTO, isActive = true))
        assertEquals(30, Farm3DRenderer.targetFpsFor(GraphicsQuality.AUTO, isActive = false))

        assertEquals(60, Farm3DRenderer.targetFpsFor(GraphicsQuality.HIGH, isActive = true))
        assertEquals(60, Farm3DRenderer.targetFpsFor(GraphicsQuality.HIGH, isActive = false))

        assertEquals(60, Farm3DRenderer.targetFpsFor(GraphicsQuality.BALANCED, isActive = true))
        assertEquals(30, Farm3DRenderer.targetFpsFor(GraphicsQuality.BALANCED, isActive = false))

        assertEquals(30, Farm3DRenderer.targetFpsFor(GraphicsQuality.LOW, isActive = true))
        assertEquals(20, Farm3DRenderer.targetFpsFor(GraphicsQuality.LOW, isActive = false))
    }
}
