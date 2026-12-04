package com.cart3r.geometry

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

object GlbExporter {
    private const val GLB_MAGIC = 0x46546C67
    private const val JSON_CHUNK = 0x4E4F534A
    private const val BIN_CHUNK = 0x004E4942
    private data class View(val offset: Int, val length: Int, val target: Int)
    private data class Accessor(val view: Int, val componentType: Int, val count: Int, val type: String, val min: List<Float>? = null, val max: List<Float>? = null)

    fun write(meshes: List<MeshData>, output: File) {
        require(meshes.isNotEmpty()) { "No meshes captured." }
        val binary = ByteArrayOutputStream()
        val views = mutableListOf<View>()
        val accessors = mutableListOf<Accessor>()
        val meshJson = mutableListOf<String>()
        val nodeJson = mutableListOf<String>()
        fun align4() { while (binary.size() % 4 != 0) binary.write(0) }
        fun addFloatArray(values: FloatArray, target: Int): Int {
            align4()
            val offset = binary.size()
            val bb = ByteBuffer.allocate(values.size * 4).order(ByteOrder.LITTLE_ENDIAN)
            values.forEach { bb.putFloat(it) }
            binary.write(bb.array())
            views += View(offset, values.size * 4, target)
            return views.lastIndex
        }
        fun addIndexArray(values: IntArray): Int {
            align4()
            val offset = binary.size()
            val bb = ByteBuffer.allocate(values.size * 4).order(ByteOrder.LITTLE_ENDIAN)
            values.forEach { bb.putInt(it) }
            binary.write(bb.array())
            views += View(offset, values.size * 4, 34963)
            return views.lastIndex
        }
        meshes.forEachIndexed { meshIndex, mesh ->
            val vertexCount = mesh.positions.size / 3
            val pView = addFloatArray(mesh.positions, 34962)
            val pMin = (0..2).map { axis -> mesh.positions.filterIndexed { i, _ -> i % 3 == axis }.minOrNull()!! }
            val pMax = (0..2).map { axis -> mesh.positions.filterIndexed { i, _ -> i % 3 == axis }.maxOrNull()!! }
            accessors += Accessor(pView, 5126, vertexCount, "VEC3", pMin, pMax)
            val positionAccessor = accessors.lastIndex
            var normalAccessor: Int? = null
            mesh.normals?.let { val v = addFloatArray(it, 34962); accessors += Accessor(v, 5126, vertexCount, "VEC3"); normalAccessor = accessors.lastIndex }
            var uvAccessor: Int? = null
            mesh.uvs?.let { val v = addFloatArray(it, 34962); accessors += Accessor(v, 5126, vertexCount, "VEC2"); uvAccessor = accessors.lastIndex }
            val iView = addIndexArray(mesh.indices)
            accessors += Accessor(iView, 5125, mesh.indices.size, "SCALAR")
            val indexAccessor = accessors.lastIndex
            val attributes = mutableListOf("\"POSITION\":$positionAccessor")
            normalAccessor?.let { attributes += "\"NORMAL\":$it" }
            uvAccessor?.let { attributes += "\"TEXCOORD_0\":$it" }
            meshJson += """{"name":${quote(mesh.name)},"primitives":[{"attributes":{${attributes.joinToString(",")}},"indices":$indexAccessor,"mode":4}]}"""
            nodeJson += """{"name":${quote(mesh.name)},"mesh":$meshIndex,"matrix":[${mesh.modelMatrix.joinToString(",")}]}"""
        }
        align4()
        val bin = binary.toByteArray()
        val viewsJson = views.joinToString(",") { """{"buffer":0,"byteOffset":${it.offset},"byteLength":${it.length},"target":${it.target}}""" }
        val accessorsJson = accessors.joinToString(",") { a ->
            val bounds = buildString {
                a.min?.let { append(""","min":[${it.joinToString(",")}]""") }
                a.max?.let { append(""","max":[${it.joinToString(",")}]""") }
            }
            """{"bufferView":${a.view},"componentType":${a.componentType},"count":${a.count},"type":${quote(a.type)}$bounds}"""
        }
        val sceneNodes = meshes.indices.joinToString(",")
        val json = """
            {
              "asset":{"version":"2.0","generator":"CART3R Geometry Injector 0.1"},
              "scene":0,
              "scenes":[{"nodes":[$sceneNodes]}],
              "nodes":[${nodeJson.joinToString(",")}],
              "meshes":[${meshJson.joinToString(",")}],
              "buffers":[{"byteLength":${bin.size}}],
              "bufferViews":[$viewsJson],
              "accessors":[$accessorsJson]
            }
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
        val jsonPadded = pad4(json, 0x20)
        val binPadded = pad4(bin, 0)
        val totalLength = 12 + 8 + jsonPadded.size + 8 + binPadded.size
        output.parentFile?.mkdirs()
        output.outputStream().buffered().use { stream ->
            stream.write(ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN).putInt(GLB_MAGIC).putInt(2).putInt(totalLength).array())
            stream.write(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(jsonPadded.size).putInt(JSON_CHUNK).array())
            stream.write(jsonPadded)
            stream.write(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(binPadded.size).putInt(BIN_CHUNK).array())
            stream.write(binPadded)
        }
    }
    private fun pad4(data: ByteArray, padding: Int): ByteArray {
        val extra = (4 - data.size % 4) % 4
        return data + ByteArray(extra) { padding.toByte() }
    }
    private fun quote(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\""
}
