package com.cart3r.geometry

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class CaptureRenderer(
    private val capture: MeshCapture,
    private val onMeshCaptured: ((Int) -> Unit)? = null
) : GLSurfaceView.Renderer {
    private val positions = floatArrayOf(-0.75f, -0.60f, 0f, 0.75f, -0.60f, 0f, 0f, 0.70f, 0f)
    private val normals = floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f)
    private val uvs = floatArrayOf(0f, 0f, 1f, 0f, 0.5f, 1f)
    private val indices = intArrayOf(0, 1, 2)
    private val shortIndices = shortArrayOf(0, 1, 2)
    private lateinit var vertexBuffer: FloatBuffer
    private lateinit var uvBuffer: FloatBuffer
    private lateinit var indexBuffer: ShortBuffer
    private var program = 0
    private var positionHandle = 0
    private var uvHandle = 0

    private val vertexShader = """
        attribute vec4 aPosition;
        attribute vec2 aUv;
        varying vec2 vUv;
        void main() { gl_Position = aPosition; vUv = aUv; }
    """.trimIndent()

    private val fragmentShader = """
        precision mediump float;
        varying vec2 vUv;
        void main() { gl_FragColor = vec4(0.85, 0.12 + 0.25 * vUv.y, 0.22, 1.0); }
    """.trimIndent()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.035f, 0.035f, 0.045f, 1f)
        vertexBuffer = floatBuffer(positions)
        uvBuffer = floatBuffer(uvs)
        indexBuffer = shortBuffer(shortIndices)
        program = linkProgram(vertexShader, fragmentShader)
        positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        uvHandle = GLES20.glGetAttribLocation(program, "aUv")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)
        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, vertexBuffer)
        uvBuffer.position(0)
        GLES20.glEnableVertexAttribArray(uvHandle)
        GLES20.glVertexAttribPointer(uvHandle, 2, GLES20.GL_FLOAT, false, 0, uvBuffer)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, shortIndices.size, GLES20.GL_UNSIGNED_SHORT, indexBuffer)
        if (capture.enabled.get()) {
            val prev = capture.meshCount()
            capture.submit(MeshData("DemoTriangle", positions, normals = normals, uvs = uvs, indices = indices))
            val now = capture.meshCount()
            if (now != prev) {
                onMeshCaptured?.invoke(now)
            }
        }
    }

    private fun floatBuffer(v: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(v.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(v)
            position(0)
        }

    private fun shortBuffer(v: ShortArray): ShortBuffer =
        ByteBuffer.allocateDirect(v.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().apply {
            put(v)
            position(0)
        }

    private fun compile(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            error("Shader compilation failed: $log")
        }
        return shader
    }

    private fun linkProgram(vertex: String, fragment: String): Int {
        val vs = compile(GLES20.GL_VERTEX_SHADER, vertex)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, fragment)
        val p = GLES20.glCreateProgram()
        GLES20.glAttachShader(p, vs)
        GLES20.glAttachShader(p, fs)
        GLES20.glLinkProgram(p)
        val status = IntArray(1)
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) error("Program link failed: ${GLES20.glGetProgramInfoLog(p)}")
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return p
    }
}
