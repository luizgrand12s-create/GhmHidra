package com.cart3r.geometry

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

object GlbExporter {
    private data class View(val offset: Int, val length: Int, val target: Int)
    private data class Accessor(
        val view: Int,
        val component: Int,
        val count: Int,
        val type: String,
        val min: List<Float>? = null,
        val max: List<Float>? = null
    )

    fun write(meshes: List<MeshData>, output: File) {
        require(meshes.isNotEmpty()) { "No meshes captured." }
        val bin = ByteArrayOutputStream()
        val views = mutableListOf<View>()
        val accessors = mutableListOf<Accessor>()
        val meshJson = mutableListOf<String>()
        val nodeJson = mutableListOf<String>()

        fun align() {
            while (bin.size() % 4 != 0) bin.write(0)
        }

        fun floats(values: FloatArray, target: Int): Int {
            align()
            val offset = bin.size()
            val buffer = ByteBuffer.allocate(values.size * 4).order(ByteOrder.LITTLE_ENDIAN)
            values.forEach { buffer.putFloat(it) }
            bin.write(buffer.array())
            views += View(offset, values.size * 4, target)
            return views.lastIndex
        }

        fun ints(values: IntArray): Int {
            align()
            val offset = bin.size()
            val buffer = ByteBuffer.allocate(values.size * 4).order(ByteOrder.LITTLE_ENDIAN)
            values.forEach { buffer.putInt(it) }
            bin.write(buffer.array())
            views += View(offset, values.size * 4, 34963)
            return views.lastIndex
        }

        meshes.forEachIndexed { meshIndex, mesh ->
            val count = mesh.positions.size / 3
            val pView = floats(mesh.positions, 34962)
            val min = (0..2).map { axis -> mesh.positions.filterIndexed { i, _ -> i % 3 == axis }.minOrNull()!! }
            val max = (0..2).map { axis -> mesh.positions.filterIndexed { i, _ -> i % 3 == axis }.maxOrNull()!! }
            accessors += Accessor(pView, 5126, count, "VEC3", min, max)
            val p = accessors.lastIndex
            var n: Int? = null
            mesh.normals?.let {
                accessors += Accessor(floats(it, 34962), 5126, count, "VEC3")
                n = accessors.lastIndex
            }
            var uv: Int? = null
            mesh.uvs?.let {
                accessors += Accessor(floats(it, 34962), 5126, count, "VEC2")
                uv = accessors.lastIndex
            }
            accessors += Accessor(ints(mesh.indices), 5125, mesh.indices.size, "SCALAR")
            val index = accessors.lastIndex
            val attrs = mutableListOf("\"POSITION\":$p")
            n?.let { attrs += "\"NORMAL\":$it" }
            uv?.let { attrs += "\"TEXCOORD_0\":$it" }
            meshJson += """{"name":${quote(mesh.name)},"primitives":[{"attributes":{${attrs.joinToString(",")}},"indices":$index,"mode":4}]}"""
            nodeJson += """{"name":${quote(mesh.name)},"mesh":$meshIndex,"matrix":[${mesh.modelMatrix.joinToString(",")}]}"""
        }

        align()
        val binary = bin.toByteArray()
        val viewJson = views.joinToString(",") {
            """{"buffer":0,"byteOffset":${it.offset},"byteLength":${it.length},"target":${it.target}}"""
        }
        val accessorJson = accessors.joinToString(",") { a ->
            val bounds = buildString {
                a.min?.let { append(""","min":[${it.joinToString(",")}]""") }
                a.max?.let { append(""","max":[${it.joinToString(",")}]""") }
            }
            """{"bufferView":${a.view},"componentType":${a.component},"count":${a.count},"type":${quote(a.type)}$bounds}"""
        }
        val sceneNodes = meshes.indices.joinToString(",")
        val json = """
            {"asset":{"version":"2.0","generator":"CART3R Geometry Injector"},
             "scene":0,"scenes":[{"nodes":[$sceneNodes]}],
             "nodes":[${nodeJson.joinToString(",")}],"meshes":[${meshJson.joinToString(",")}],
             "buffers":[{"byteLength":${binary.size}}],"bufferViews":[$viewJson],"accessors":[$accessorJson]}
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)

        val jsonChunk = pad(json, 0x20)
        val binChunk = pad(binary, 0)
        val total = 12 + 8 + jsonChunk.size + 8 + binChunk.size
        output.parentFile?.mkdirs()
        output.outputStream().buffered().use { stream ->
            stream.write(
                ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
                    .putInt(0x46546C67).putInt(2).putInt(total).array()
            )
            stream.write(
                ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
                    .putInt(jsonChunk.size).putInt(0x4E4F534A).array()
            )
            stream.write(jsonChunk)
            stream.write(
                ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
                    .putInt(binChunk.size).putInt(0x004E4942).array()
            )
            stream.write(binChunk)
        }
    }

    private fun pad(data: ByteArray, value: Int): ByteArray {
        val extra = (4 - data.size % 4) % 4
        return data + ByteArray(extra) { value.toByte() }
    }

    private fun quote(value: String): String =
        "\"" + value.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r") + "\""
}
