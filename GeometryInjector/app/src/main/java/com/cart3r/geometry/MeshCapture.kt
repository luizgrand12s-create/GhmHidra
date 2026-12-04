package com.cart3r.geometry

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Capture hook for an application's OWN renderer.
 * Human-only mode keeps meshes classified as human by MeshClassifier.
 */
class MeshCapture {
    val enabled = AtomicBoolean(false)
    val humanOnly = AtomicBoolean(false)
    private val meshes = ConcurrentHashMap<String, MeshData>()

    fun submit(mesh: MeshData) {
        if (!enabled.get()) return
        if (humanOnly.get() && !MeshClassifier.classify(mesh).isHuman) return
        meshes[mesh.name] = mesh.deepCopy()
    }

    fun snapshot(): List<MeshData> = meshes.values.map { it.deepCopy() }
    fun clear() = meshes.clear()
    fun meshCount(): Int = meshes.size
}
