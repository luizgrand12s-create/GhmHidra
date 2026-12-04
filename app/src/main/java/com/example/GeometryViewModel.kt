package com.example

import android.content.Context
import android.os.Environment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cart3r.geometry.GlbExporter
import com.cart3r.geometry.MeshCapture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class GeometryUiState(
    val statusLabel: String = "READY",
    val meshCount: Int = 0,
    val isCapturing: Boolean = false,
    val humanOnly: Boolean = false,
    val isExporting: Boolean = false,
    val exportedFileName: String? = null,
    val exportedBytes: Long? = null,
    val exportError: String? = null,
)

sealed interface GeometryEvent {
    data class ShowMessage(val message: String, val isLong: Boolean = false) : GeometryEvent
}

class GeometryViewModel : ViewModel() {
    val capture = MeshCapture()

    private val _uiState = MutableStateFlow(GeometryUiState())
    val uiState: StateFlow<GeometryUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<GeometryEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    fun startCapture() {
        capture.clear()
        capture.enabled.set(true)
        _uiState.update {
            it.copy(
                statusLabel = "CAPTURING",
                meshCount = 0,
                isCapturing = true,
                exportedFileName = null,
                exportedBytes = null,
                exportError = null,
            )
        }
    }

    fun toggleHumanOnly() {
        val next = !capture.humanOnly.get()
        capture.humanOnly.set(next)
        _uiState.update {
            it.copy(
                humanOnly = next,
                statusLabel = if (next) "HUMAN FILTER ON" else "ALL MESHES",
                exportedFileName = null,
                exportedBytes = null,
                exportError = null,
            )
        }
    }

    fun stopCapture() {
        capture.enabled.set(false)
        _uiState.update {
            it.copy(
                isCapturing = false,
                statusLabel = "STOPPED",
                meshCount = capture.meshCount(),
                exportedFileName = null,
                exportedBytes = null,
                exportError = null,
            )
        }
    }

    fun onMeshCountUpdated(count: Int) {
        _uiState.update {
            if (it.meshCount == count) it else it.copy(meshCount = count)
        }
    }

    fun exportGlb(context: Context) {
        capture.enabled.set(false)
        val meshes = capture.snapshot()
        if (meshes.isEmpty()) {
            _uiState.update {
                it.copy(
                    isCapturing = false,
                    statusLabel = "NO DATA",
                    meshCount = 0,
                    exportedFileName = null,
                    exportedBytes = null,
                    exportError = null,
                )
            }
            _events.tryEmit(GeometryEvent.ShowMessage(context.getString(R.string.msg_no_geometry)))
            return
        }

        _uiState.update { it.copy(isCapturing = false, isExporting = true, exportError = null) }
        val appContext = context.applicationContext
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: appContext.filesDir
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                    val file = File(dir, "geometry_$stamp.glb")
                    GlbExporter.write(meshes, file)
                    file
                }
            }
            result.onSuccess { file ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        meshCount = meshes.size,
                        exportedFileName = file.name,
                        exportedBytes = file.length(),
                        exportError = null,
                    )
                }
                _events.tryEmit(
                    GeometryEvent.ShowMessage(
                        appContext.getString(R.string.msg_glb_saved, file.absolutePath),
                        isLong = true,
                    )
                )
            }.onFailure { error ->
                val message = error.message ?: "Unknown error"
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        exportedFileName = null,
                        exportedBytes = null,
                        exportError = message,
                    )
                }
                _events.tryEmit(
                    GeometryEvent.ShowMessage(
                        appContext.getString(R.string.msg_export_failed, message),
                        isLong = true,
                    )
                )
            }
        }
    }
}
