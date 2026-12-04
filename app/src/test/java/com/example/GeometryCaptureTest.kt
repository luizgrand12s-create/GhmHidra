package com.example

import com.cart3r.geometry.GlbExporter
import com.cart3r.geometry.MeshCapture
import com.cart3r.geometry.MeshClassifier
import com.cart3r.geometry.MeshData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.ByteBuffer
import java.nio.ByteOrder

class GeometryCaptureTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun sampleTriangle(
        name: String = "DemoTriangle",
        semanticHint: String? = null,
        boneNames: List<String> = emptyList(),
        hasSkinWeights: Boolean = false,
    ) = MeshData(
        name = name,
        positions = floatArrayOf(-0.75f, -0.60f, 0f, 0.75f, -0.60f, 0f, 0f, 0.70f, 0f),
        indices = intArrayOf(0, 1, 2),
        normals = floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f),
        uvs = floatArrayOf(0f, 0f, 1f, 0f, 0.5f, 1f),
        semanticHint = semanticHint,
        boneNames = boneNames,
        hasSkinWeights = hasSkinWeights,
    )

    @Test
    fun `capture stores meshes only when enabled and exports valid glb header`() {
        val capture = MeshCapture()
        capture.submit(sampleTriangle())
        assertEquals(0, capture.meshCount())

        capture.enabled.set(true)
        capture.submit(sampleTriangle())
        assertEquals(1, capture.meshCount())

        val outFile = tempFolder.newFile("test_export.glb")
        GlbExporter.write(capture.snapshot(), outFile)
        val bytes = outFile.readBytes()
        assertTrue(bytes.size > 20)

        val header = ByteBuffer.wrap(bytes, 0, 12).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(0x46546C67, header.int)
        assertEquals(2, header.int)
        assertEquals(bytes.size, header.int)
    }

    @Test
    fun `human only filter accepts humanoid meshes and rejects environment`() {
        val human = sampleTriangle(
            name = "PlayerCharacter",
            semanticHint = "human",
            boneNames = listOf("Hips", "Spine", "Head", "LeftArm"),
            hasSkinWeights = true,
        )
        val terrain = sampleTriangle(
            name = "TerrainFloor",
            semanticHint = "environment",
        )
        assertTrue(MeshClassifier.classify(human).isHuman)
        assertFalse(MeshClassifier.classify(terrain).isHuman)

        val capture = MeshCapture()
        capture.enabled.set(true)
        capture.humanOnly.set(true)
        capture.submit(terrain)
        capture.submit(human)
        assertEquals(1, capture.meshCount())
        assertEquals("PlayerCharacter", capture.snapshot().single().name)
    }
}
