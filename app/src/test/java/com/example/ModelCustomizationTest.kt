package com.example

import com.example.data.model.CameraPoseSnapshot
import com.example.data.model.CustomizeAxis
import com.example.data.model.CustomizeSession
import com.example.data.model.GardenDecor
import com.example.data.model.HouseWallSegment
import com.example.data.model.MaterialRegion
import com.example.data.model.ModelCustomSpec
import com.example.data.model.ModelCustomizationCatalog
import com.example.data.model.WallOpening
import com.example.ui.farm3d.Farm3DWorld
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelCustomizationTest {

    @Test
    fun defaultSpecEncodesToEmptyString() {
        assertEquals("", ModelCustomSpec.DEFAULT.encode())
        assertTrue(ModelCustomSpec.decode("").isDefault)
        assertTrue(ModelCustomSpec.decode(null).isDefault)
    }

    @Test
    fun specEncodeDecodeRoundTripAndDelimiterSafety() {
        val spec = ModelCustomSpec(
            widthScale = 1.25f,
            heightScale = 0.85f,
            depthScale = 1.1f,
            legHeightScale = 1.3f,
            materials = mapOf("wood" to "walnut", "fabric" to "sage_linen")
        )
        val encoded = spec.encode()
        assertFalse(encoded.contains('|'))
        assertFalse(encoded.contains(','))
        assertFalse(encoded.contains(':'))

        val decoded = ModelCustomSpec.decode(encoded)
        assertEquals(1.25f, decoded.widthScale, 0.01f)
        assertEquals(0.85f, decoded.heightScale, 0.01f)
        assertEquals(1.1f, decoded.depthScale, 0.01f)
        assertEquals(1.3f, decoded.legHeightScale, 0.01f)
        assertEquals("walnut", decoded.materials["wood"])
        assertEquals("sage_linen", decoded.materials["fabric"])
    }

    @Test
    fun specClampsToCapabilityAxesAndRegions() {
        val cap = ModelCustomizationCatalog.capabilityForDecor("coffee_table")
        val raw = ModelCustomSpec(
            widthScale = 9.0f,
            heightScale = 1.4f, // not allowed for coffee_table (tableWDL)
            depthScale = 0.1f,
            legHeightScale = 1.5f,
            materials = mapOf(
                "wood" to "oak",
                "glass" to "frosted", // not a valid region on coffee_table
                "metal" to "bad;token" // unsafe delimiter
            )
        )
        val clamped = raw.clampedTo(cap)
        assertEquals(cap.maxScale, clamped.widthScale, 1e-4f)
        assertEquals(1f, clamped.heightScale, 1e-4f)
        assertEquals(cap.minScale, clamped.depthScale, 1e-4f)
        assertEquals(1.5f, clamped.legHeightScale, 1e-4f)
        assertEquals(mapOf("wood" to "oak"), clamped.materials)
        assertTrue(CustomizeAxis.LEG_HEIGHT in cap.allowedAxes)
        assertTrue(MaterialRegion.WOOD in cap.materialRegions)
    }

    @Test
    fun houseWallSegmentPreservesSingleDoorCustomSpec() {
        val doorSpec = "v1;w=1.20;h=1.10;m.wood=oak"
        val seg = HouseWallSegment(
            id = "hw_south_door",
            x0 = -4f,
            z0 = -3f,
            x1 = -2f,
            z1 = -3f,
            opening = "door",
            openingOffset = 0.48f,
            openings = listOf(WallOpening(kind = "door", offset = 0.48f, sillHeight = 0f, customSpec = doorSpec))
        )
        val encoded = seg.encode()
        val decoded = HouseWallSegment.decode(encoded)
        assertNotNull(decoded)
        assertEquals(1, decoded!!.effectiveOpenings.size)
        val op = decoded.effectiveOpenings.single()
        assertEquals("door", op.kind)
        assertEquals(0.48f, op.offset, 0.001f)
        assertEquals(doorSpec, op.customSpec)
    }

    @Test
    fun houseWallSegmentPreservesSingleWindowCustomSpecAtDefaultSill() {
        val winSpec = "v1;w=1.35;m.frame=cream"
        val seg = HouseWallSegment(
            id = "cw_test_1",
            x0 = 0f,
            z0 = 0f,
            x1 = 4f,
            z1 = 0f,
            opening = "window",
            openingOffset = 0.50f,
            openings = listOf(WallOpening(kind = "window", offset = 0.50f, sillHeight = 1.15f, customSpec = winSpec))
        )
        val decoded = HouseWallSegment.decode(seg.encode())
        assertNotNull(decoded)
        val op = decoded!!.effectiveOpenings.single()
        assertEquals("window", op.kind)
        assertEquals(1.15f, op.sillHeight, 0.001f)
        assertEquals(winSpec, op.customSpec)
    }

    @Test
    fun houseWallSegmentPreservesMultiOpeningAndLegacyDecode() {
        val multi = HouseWallSegment(
            id = "cw_multi",
            x0 = 0f,
            z0 = 0f,
            x1 = 8f,
            z1 = 0f,
            openings = listOf(
                WallOpening("door", 0.25f, 0f, "v1;m.wood=walnut"),
                WallOpening("window", 0.72f, 0.90f, ""),
                WallOpening("window", 0.88f, 1.40f, "v1;h=0.80")
            )
        )
        val decoded = HouseWallSegment.decode(multi.encode())
        assertNotNull(decoded)
        assertEquals(3, decoded!!.effectiveOpenings.size)
        assertEquals("v1;m.wood=walnut", decoded.effectiveOpenings[0].customSpec)
        assertEquals("", decoded.effectiveOpenings[1].customSpec)
        assertEquals("v1;h=0.80", decoded.effectiveOpenings[2].customSpec)

        // Legacy 2-part and 3-part format without customSpec
        val legacyEncoded = "cw_leg|0|0|6|0|door|cream|1|0.25|door:0.25,window:0.75:1.10"
        val legacyDecoded = HouseWallSegment.decode(legacyEncoded)
        assertNotNull(legacyDecoded)
        assertEquals(2, legacyDecoded!!.effectiveOpenings.size)
        assertEquals("", legacyDecoded.effectiveOpenings[0].customSpec)
        assertEquals("", legacyDecoded.effectiveOpenings[1].customSpec)
        assertEquals(1.10f, legacyDecoded.effectiveOpenings[1].sillHeight, 0.001f)
    }

    @Test
    fun kitchenChairAndLightSwitchAllowedInHouse() {
        assertTrue(Farm3DWorld.isZoneAllowedForProp("kitchen_chair", "house"))
        assertTrue(Farm3DWorld.isZoneAllowedForProp("light_switch", "house"))
        assertFalse(Farm3DWorld.isZoneAllowedForProp("kitchen_chair", "garden"))
        assertFalse(Farm3DWorld.isZoneAllowedForProp("light_switch", "garden"))
    }

    @Test
    fun customizeFramingAdaptsForWallRugIndoorAndOutdoor() {
        val artDecor = GardenDecor(id = "d1", accessoryId = "wall_art_botanical")
        val artCap = ModelCustomizationCatalog.capabilityForDecor(artDecor.accessoryId)
        val artDims = ModelCustomizationCatalog.resolvedDecorDimensions(artDecor)
        val wallFraming = ModelCustomizationCatalog.computeCustomizeFraming(
            worldX = -2f, floorY = 1.6f, worldZ = -6f,
            dims = artDims, cap = artCap, objectFrontYawDeg = 0f,
            isIndoor = true, focusWallId = "hw_north_bed"
        )
        assertEquals(14f, wallFraming.pitchDeg, 0.01f)
        assertEquals(20f, wallFraming.yawDeg, 0.01f)
        assertTrue(wallFraming.hideRoofs)
        assertEquals("hw_north_bed", wallFraming.focusWallId)
        assertTrue(wallFraming.distance in wallFraming.minDistance..wallFraming.maxDistance)

        val rugDecor = GardenDecor(id = "d2", accessoryId = "rug_living")
        val rugCap = ModelCustomizationCatalog.capabilityForDecor(rugDecor.accessoryId)
        val rugFraming = ModelCustomizationCatalog.computeCustomizeFraming(
            worldX = -5f, floorY = 0.16f, worldZ = -5f,
            dims = ModelCustomizationCatalog.resolvedDecorDimensions(rugDecor),
            cap = rugCap, objectFrontYawDeg = 0f, isIndoor = true
        )
        assertEquals(44f, rugFraming.pitchDeg, 0.01f)
        assertEquals(28f, rugFraming.yawDeg, 0.01f)
        assertTrue(rugFraming.hideRoofs)
        assertTrue(rugFraming.distance in rugFraming.minDistance..rugFraming.maxDistance)

        val wellDecor = GardenDecor(id = "d3", accessoryId = "wishing_well")
        val wellCap = ModelCustomizationCatalog.capabilityForDecor(wellDecor.accessoryId)
        val wellFraming = ModelCustomizationCatalog.computeCustomizeFraming(
            worldX = 2f, floorY = 0f, worldZ = 4f,
            dims = ModelCustomizationCatalog.resolvedDecorDimensions(wellDecor),
            cap = wellCap, objectFrontYawDeg = 180f, isIndoor = false
        )
        assertEquals(28f, wellFraming.pitchDeg, 0.01f)
        assertFalse(wellFraming.hideRoofs)
        assertTrue(wellFraming.distance in wellFraming.minDistance..wellFraming.maxDistance)
    }

    @Test
    fun customizeSessionDetectsNormalizedChanges() {
        val pose = CameraPoseSnapshot(0f, 0.7f, 1.6f, 1f, 0f, 34f)
        val framing = ModelCustomizationCatalog.computeCustomizeFraming(
            0f, 0f, 0f,
            ModelCustomizationCatalog.resolvedDecorDimensions(GardenDecor(accessoryId = "coffee_table")),
            ModelCustomizationCatalog.capabilityForDecor("coffee_table"),
            0f, isIndoor = true
        )
        val unchanged = CustomizeSession.Decor(
            original = GardenDecor(id = "t1", accessoryId = "coffee_table"),
            label = "Sehpa",
            initialSpecRaw = "",
            draftSpecRaw = "v1;w=1.00",
            savedCamera = pose,
            framing = framing
        )
        assertFalse(unchanged.hasChanges)

        val changed = unchanged.copy(draftSpecRaw = "v1;w=1.25")
        assertTrue(changed.hasChanges)
    }

    @Test
    fun customizeFramingScalesUnboundedlyBeyond28mAndRespectsBottomOverlay() {
        val giantWallArtCap = ModelCustomizationCatalog.capabilityForDecor("wall_art_botanical")
        val giantDims = com.example.data.model.ResolvedModelDimensions(
            width = 14.0f,
            height = 2.6f,
            depth = 0.08f,
            legHeightScale = 1f,
            centerYOffset = 0f
        )
        val portraitSmallBar = ModelCustomizationCatalog.computeCustomizeFraming(
            worldX = -2f, floorY = 1.6f, worldZ = -6f,
            dims = giantDims, cap = giantWallArtCap,
            objectFrontYawDeg = 0f, isIndoor = true, focusWallId = "hw_north_bed",
            aspectRatio = 0.48f, bottomOverlayFraction = 0.16f
        )
        val portraitTallBar = ModelCustomizationCatalog.computeCustomizeFraming(
            worldX = -2f, floorY = 1.6f, worldZ = -6f,
            dims = giantDims, cap = giantWallArtCap,
            objectFrontYawDeg = 0f, isIndoor = true, focusWallId = "hw_north_bed",
            aspectRatio = 0.48f, bottomOverlayFraction = 0.42f
        )
        assertTrue("Expected camera distance > 28m for 14m wide portrait art, got ${portraitSmallBar.distance}", portraitSmallBar.distance > 28f)
        assertTrue("Max distance should stay proportionally above distance", portraitSmallBar.maxDistance > portraitSmallBar.distance)
        assertTrue(
            "Taller bottom bar should shift look target downward so bottom gizmos remain uncovered",
            portraitTallBar.targetY < portraitSmallBar.targetY
        )

        val headOn = ModelCustomizationCatalog.computeCustomizeFraming(
            worldX = 0f, floorY = 0f, worldZ = 0f,
            dims = giantDims, cap = giantWallArtCap,
            objectFrontYawDeg = 0f, isIndoor = true, focusWallId = "hw_north_bed",
            aspectRatio = 0.56f, bottomOverlayFraction = 0.24f, currentCameraYawDeg = 0f
        )
        val oblique = ModelCustomizationCatalog.computeCustomizeFraming(
            worldX = 0f, floorY = 0f, worldZ = 0f,
            dims = giantDims, cap = giantWallArtCap,
            objectFrontYawDeg = 0f, isIndoor = true, focusWallId = "hw_north_bed",
            aspectRatio = 0.56f, bottomOverlayFraction = 0.24f, currentCameraYawDeg = 75f
        )
        assertTrue(headOn.distance > oblique.distance)
    }
}
