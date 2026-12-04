package com.cart3r.geometry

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
        require(positions.isNotEmpty() && positions.size % 3 == 0)
        require(indices.isNotEmpty() && indices.size % 3 == 0)
        require(indices.all { it >= 0 && it < positions.size / 3 })
        require(normals == null || normals.size == positions.size)
        require(uvs == null || uvs.size == (positions.size / 3) * 2)
        require(modelMatrix.size == 16)
    }

    fun deepCopy() = copy(
        positions = positions.copyOf(),
        indices = indices.copyOf(),
        normals = normals?.copyOf(),
        uvs = uvs?.copyOf(),
        modelMatrix = modelMatrix.copyOf(),
        boneNames = boneNames.toList()
    )
}

fun identityMatrix() = floatArrayOf(
    1f, 0f, 0f, 0f,
    0f, 1f, 0f, 0f,
    0f, 0f, 1f, 0f,
    0f, 0f, 0f, 1f
)
