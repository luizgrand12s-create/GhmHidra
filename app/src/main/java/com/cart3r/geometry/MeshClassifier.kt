package com.cart3r.geometry

object MeshClassifier {
    private val humanTerms = listOf(
        "human", "character", "player", "npc", "ped", "body",
        "head", "arm", "leg", "torso", "person", "citizen"
    )
    private val environmentTerms = listOf(
        "terrain", "landscape", "world", "level", "map", "building",
        "wall", "floor", "road", "rock", "tree", "prop", "environment"
    )
    private val humanBoneTerms = listOf(
        "hips", "pelvis", "spine", "spine1", "spine2", "neck",
        "head", "leftarm", "rightarm", "leftleg", "rightleg", "thigh", "calf"
    )

    data class Result(val isHuman: Boolean, val confidence: Int, val reasons: List<String>)

    fun classify(mesh: MeshData): Result {
        val reasons = mutableListOf<String>()
        var score = 0
        val hint = mesh.semanticHint?.lowercase().orEmpty()
        val name = mesh.name.lowercase()
        if (hint in listOf("human", "character", "person", "npc", "player")) {
            score += 5
            reasons += "Explicit human semantic hint"
        } else if (hint in listOf("environment", "map", "terrain", "building", "prop")) {
            score -= 6
            reasons += "Explicit environment semantic hint"
        }
        if (humanTerms.any { name.contains(it) }) {
            score += 2
            reasons += "Character-related mesh name"
        }
        if (environmentTerms.any { name.contains(it) }) {
            score -= 3
            reasons += "Environment-related mesh name"
        }
        val bones = mesh.boneNames.map { it.lowercase().replace("_", "").replace(" ", "") }
        val matches = bones.count { bone -> humanBoneTerms.any { bone.contains(it) } }
        if (matches >= 3) {
            score += 5
            reasons += "Humanoid skeleton signature ($matches matching bones)"
        } else if (matches > 0) {
            score += 1
            reasons += "Partial humanoid bone signature"
        }
        if (mesh.hasSkinWeights) {
            score += 2
            reasons += "Skinned mesh"
        }
        return Result(score >= 4, (50 + score * 8).coerceIn(0, 99), reasons)
    }
}
