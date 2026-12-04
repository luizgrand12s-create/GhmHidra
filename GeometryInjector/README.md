# CART3R Geometry Injector — Android prototype 0.1

An app-owned OpenGL ES 2.0 geometry capture demonstration for Android.

## Requirements
- Android Studio
- JDK 17
- Android SDK 35
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21

## Build
Open this folder in Android Studio and allow Gradle sync. Build and run the `app` configuration.

## Test
1. Run the app; a red triangle is rendered.
2. Press CAPTURE.
3. Press STOP.
4. Press EXPORT GLB.
5. The file is saved under the app-specific Downloads directory:
   `Android/data/com.cart3r.geometry/files/Download/`

## Integrate into your own renderer
At the point where your renderer still has the CPU-side vertex/index arrays, call:

```kotlin
capture.submit(
    MeshData(
        name = "MyMesh",
        positions = vertexPositions,
        indices = triangleIndices,
        normals = vertexNormals,
        uvs = textureCoordinates,
        modelMatrix = modelMatrix
    )
)
```

Enable capture with `capture.enabled.set(true)` and stop with `false`.
Then pass `capture.snapshot()` to `GlbExporter.write()`.

## Important limitations
- This captures CPU-side mesh arrays supplied by your own application. It is not a universal injector.
- It cannot recover data that exists only in GPU memory or automatically inspect arbitrary apps.
- The demo exports geometry, normals, UVs, indices and node transforms. It does not yet export materials, textures, skeletal rigs, animation, morph targets, or multiple UV sets.
- For large scenes, add frame throttling, memory limits, mesh deduplication and background export.
- The GLB writer uses 32-bit index accessors. The sample renderer itself uses 16-bit OpenGL ES indices.

## Human-only capture filter (v0.2)
The UI includes a `HUMAN ONLY` toggle. When enabled, the capture hook filters meshes using `MeshClassifier` before storing them.

For best results, pass metadata from your own asset loader:
- `semanticHint = "human"` or `"environment"`
- `boneNames = listOf("Hips", "Spine", "Neck", "Head", ...)`
- `hasSkinWeights = true` for a skinned character mesh

This is a heuristic filter, not computer vision. A static unrigged human model may be missed unless your asset pipeline supplies a semantic hint. A map mesh named "body" could be misclassified without reliable metadata. The toggle filters future submissions; press CAPTURE to clear and start a fresh filtered capture.
