package com.cart3r.geometry

import android.app.Activity
import android.os.Bundle
import android.os.Environment
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var capture: MeshCapture
    private lateinit var glView: CaptureGLSurfaceView
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        capture = MeshCapture()
        glView = CaptureGLSurfaceView(this, capture)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 18)
            setBackgroundColor(0xFF09090C.toInt())
        }
        val title = TextView(this).apply {
            text = "CART3R // GEOMETRY INJECTOR 0.1"
            textSize = 18f
            setTextColor(0xFFFF5362.toInt())
            gravity = Gravity.CENTER
            setPadding(8, 12, 8, 12)
        }
        root.addView(title)
        root.addView(glView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        status = TextView(this).apply {
            text = "STATUS: READY | Captured meshes: 0"
            textSize = 13f
            setTextColor(0xFFE0E0E0.toInt())
            setPadding(8, 12, 8, 12)
        }
        root.addView(status)
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        controls.addView(makeButton("CAPTURE") {
            capture.clear()
            capture.enabled.set(true)
            updateStatus("CAPTURING")
        })
        controls.addView(makeButton("HUMAN ONLY: OFF") {
            val enabled = !capture.humanOnly.get()
            capture.humanOnly.set(enabled)
            text = if (enabled) "HUMAN ONLY: ON" else "HUMAN ONLY: OFF"
            updateStatus(if (enabled) "HUMAN FILTER ON" else "ALL MESHES")
        })
        controls.addView(makeButton("STOP") {
            capture.enabled.set(false)
            updateStatus("STOPPED")
        })
        controls.addView(makeButton("EXPORT GLB") {
            capture.enabled.set(false)
            export()
        })
        root.addView(controls)
        setContentView(root)
    }

    private fun makeButton(label: String, action: () -> Unit) =
        Button(this).apply {
            text = label
            textSize = 11f
            setOnClickListener { action() }
        }

    private fun updateStatus(prefix: String) {
        status.text = "STATUS: $prefix | Captured meshes: ${capture.meshCount()}"
    }

    private fun export() {
        val meshes = capture.snapshot()
        if (meshes.isEmpty()) {
            Toast.makeText(this, "No geometry captured.", Toast.LENGTH_SHORT).show()
            updateStatus("NO DATA")
            return
        }
        try {
            val dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: filesDir
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(dir, "geometry_$stamp.glb")
            GlbExporter.write(meshes, file)
            status.text = "EXPORTED: ${file.name} | ${file.length()} bytes"
            Toast.makeText(this, "GLB saved: ${file.absolutePath}", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
            status.text = "EXPORT ERROR: ${e.message}"
        }
    }

    override fun onPause() {
        super.onPause()
        glView.onPause()
    }
    override fun onResume() {
        super.onResume()
        if (::glView.isInitialized) glView.onResume()
    }
}
