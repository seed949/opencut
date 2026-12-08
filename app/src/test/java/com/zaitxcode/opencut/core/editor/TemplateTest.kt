package com.zaitxcode.opencut.core.editor

import com.zaitxcode.opencut.core.model.Material
import com.zaitxcode.opencut.core.model.MaterialKind
import com.zaitxcode.opencut.core.model.TrackType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** One-tap templates (Fase 2, 8 Des 2026). */
class TemplateTest {

    @Test
    fun drama60HasSixSlotsAndSixSubtitles() {
        val store = EditorStore(newProject("t"))
        store.applyTemplate("drama60")
        val project = store.project
        assertEquals(60_000_000L, project.durationUs)
        val video = project.tracks.first { it.type == TrackType.VIDEO }
        val text = project.tracks.first { it.type == TrackType.TEXT }
        assertEquals(6, video.segments.size)
        assertEquals(6, text.segments.size)
        video.segments.forEachIndexed { i, segment ->
            assertEquals(i * 10_000_000L, segment.target.start)
            assertEquals(10_000_000L, segment.target.duration)
            val material = project.materials.find(segment.materialId)
            assertEquals("template-slot", material?.category)
            assertEquals("", material?.path)
        }
        text.segments.forEach { segment ->
            val material = project.materials.find(segment.materialId)
            assertEquals("drama", material?.textStyle)
            assertTrue(material?.content?.startsWith("[Dialog") == true)
        }
    }

    @Test
    fun jedagHasEightFastSlotsWithRamp() {
        val store = EditorStore(newProject("t"))
        store.applyTemplate("jedag")
        val project = store.project
        assertEquals(15_000_000L, project.durationUs)
        val video = project.tracks.first { it.type == TrackType.VIDEO }
        assertEquals(8, video.segments.size)
        assertEquals(
            listOf(1_000_000L, 1_000_000L, 1_500_000L, 1_500_000L, 2_000_000L, 2_000_000L, 3_000_000L, 3_000_000L),
            video.segments.map { it.target.duration },
        )
        video.segments.forEach { segment ->
            val material = project.materials.find(segment.materialId)
            assertNotNull(material?.speedSpec)
            assertEquals(0.5f, material?.speedSpec?.curvePoints?.first()?.y)
            assertEquals(2f, material?.speedSpec?.curvePoints?.last()?.y)
        }
    }

    @Test
    fun replaceSlotFillsSlotWithLongVideo() {
        val store = EditorStore(newProject("t"))
        store.applyTemplate("drama60")
        val slot = store.project.tracks.first { it.type == TrackType.VIDEO }.segments.first()
        val video = Material(
            id = "v1",
            kind = MaterialKind.VIDEO,
            path = "/tmp/v.mp4",
            durationUs = 25_000_000L,
            width = 1080,
            height = 1920,
            hasAudio = true,
        )
        store.replaceSlotMaterial(slot.id, video)
        val updated = store.project.segment(slot.id)?.second
        assertNotNull(updated)
        assertEquals("v1", updated?.materialId)
        assertEquals(10_000_000L, updated?.target?.duration)
        assertEquals(0L, updated?.source?.start)
        assertEquals(10_000_000L, updated?.source?.duration)
    }

    @Test
    fun replaceSlotKeepsRampOnJedagSlot() {
        val store = EditorStore(newProject("t"))
        store.applyTemplate("jedag")
        val slot = store.project.tracks.first { it.type == TrackType.VIDEO }.segments.first()
        val video = Material(
            id = "v1",
            kind = MaterialKind.VIDEO,
            path = "/tmp/v.mp4",
            durationUs = 25_000_000L,
            width = 1080,
            height = 1920,
        )
        store.replaceSlotMaterial(slot.id, video)
        val updated = store.project.segment(slot.id)?.second
        // Slot is 1 s; ramp average 1.25 wants 1.25 s of source for a 1 s target.
        assertEquals(1_000_000L, updated?.target?.duration)
        assertEquals(1_250_000L, updated?.source?.duration)
        val material = store.project.materials.find("v1")
        assertNotNull(material?.speedSpec)
    }

    @Test
    fun replaceSlotRefusesNonSlotSegments() {
        val store = EditorStore(newProject("t"))
        val segmentId = store.addText("hello")
        val video = Material(
            id = "v1",
            kind = MaterialKind.VIDEO,
            path = "/tmp/v.mp4",
            durationUs = 5_000_000L,
        )
        store.replaceSlotMaterial(segmentId, video)
        val segment = store.project.segment(segmentId)?.second
        assertNotNull(segment)
        val material = segment?.let { store.project.materials.find(it.materialId) }
        assertEquals("hello", material?.content)
        assertNull(store.project.materials.find("v1"))
    }

    @Test
    fun unknownTemplateChangesNothing() {
        val store = EditorStore(newProject("t"))
        val before = store.project
        store.applyTemplate("nope")
        assertEquals(before, store.project)
    }
}
