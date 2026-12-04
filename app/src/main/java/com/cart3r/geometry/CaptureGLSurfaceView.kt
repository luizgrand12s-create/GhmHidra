package com.cart3r.geometry

import android.content.Context
import android.opengl.GLSurfaceView

class CaptureGLSurfaceView(
    context: Context,
    val capture: MeshCapture,
    onMeshCaptured: ((Int) -> Unit)? = null
) : GLSurfaceView(context) {
    val sceneRenderer = CaptureRenderer(capture, onMeshCaptured)

    init {
        setEGLContextClientVersion(2)
        setRenderer(sceneRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }
}
