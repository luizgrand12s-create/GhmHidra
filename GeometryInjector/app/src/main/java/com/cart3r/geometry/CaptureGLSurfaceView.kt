package com.cart3r.geometry

import android.content.Context
import android.opengl.GLSurfaceView

class CaptureGLSurfaceView(context: Context, val capture: MeshCapture) : GLSurfaceView(context) {
    val sceneRenderer = CaptureRenderer(capture)
    init {
        setEGLContextClientVersion(2)
        setRenderer(sceneRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }
}
