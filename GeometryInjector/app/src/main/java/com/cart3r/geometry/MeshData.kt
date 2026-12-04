package com.cart3r.geometry

/**
 * CPU-side mesh snapshot. Positions are XYZ, normals XYZ, UVs UV.
 * Indices are unsigned 32-bit values represented by non-negative Longs.
 * Model matrix uses glTF column-major layout.
 */
data class MeshData(
    val name: String,
    val positions: FloatArray,
    val indices: IntArray,
    val normals: FloatArray? = null,
    val uvs: FloatArray? = null,
    val modelMatrix: FloatArray = identityMatrix(),
    val semanticHint: String? = null,
    val boneNames: List<String> = emptyList(),
    val hasSkinWeights: Boolean = false
) {
    init {
        require(positions.isNotEmpty() && positions.size % 3 == 0) { "Positions must contain XYZ triples." }
        require(indices.isNotEmpty() && indices.size % 3 == 0) { "Indices must contain triangles." }
        require(indices.all { it >= 0 && it < positions.size / 3 }) { "An index references a vertex outside the position array." }
        require(normals == null || normals.size == positions.size) { "Normals must have the same XYZ count as positions." }
        require(uvs == null || uvs.size == (positions.size / 3) * 2) { "UV array must contain two values per vertex." }
        require(modelMatrix.size == 16) { "Model matrix must contain 16 values." }
    }
    fun deepCopy() = copy(
        positions = positions.copyOf(), indices = indices.copyOf(),
        normals = normals?.copyOf(), uvs = uvs?.copyOf(),
        modelMatrix = modelMatrix.copyOf(), boneNames = boneNames.toList()
    )
}
fun identityMatrix() = floatArrayOf(
    1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f,
    0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f
)
