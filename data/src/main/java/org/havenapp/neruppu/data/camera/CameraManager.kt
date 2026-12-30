/*
 * Copyright (C) 2026 thamizh-root
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.havenapp.neruppu.data.camera

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.net.Uri
import android.os.Build
import android.util.Log
import android.util.Size
import android.util.SizeF
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.core.*
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.havenapp.neruppu.data.camera.analyzer.MotionAnalyzer
import org.havenapp.neruppu.data.camera.analyzer.ContextBatteryLevelProvider
import org.havenapp.neruppu.domain.model.CameraLensOption
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.math.atan
import kotlin.math.roundToInt

class CameraManager(private val context: Context) {

    private var imageCapture: ImageCapture? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var motionAnalyzer: MotionAnalyzer? = null
     
    private val mutex = Mutex()
    private var cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()
     
    var isBound = false
    var currentCameraSide: Boolean? = null
    var currentLifecycleOwner: LifecycleOwner? = null

    var sensitivityPref = 15f
    private var onMotionDetectedCallback: ((Double) -> Unit)? = null
    private var currentLensMode: String? = null
    private var currentPreviewProvider: Preview.SurfaceProvider? = null
    private var previewSurfaceProvider: Preview.SurfaceProvider? = null
    @Volatile var lensMode: String = CameraLensOption.MODE_AUTO
        private set

    

    fun getCameraProvider(callback: (ProcessCameraProvider) -> Unit) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                callback(cameraProviderFuture.get())
            } catch (e: Exception) {
                Log.e("CameraManager", "Error getting camera provider", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    suspend fun capturePhoto(): Uri? = mutex.withLock {
        val capture = imageCapture ?: run {
            Log.e("CameraManager", "Cannot capture: imageCapture is null. Camera might not be bound to service.")
            return null
        }
        
        return suspendCancellableCoroutine { continuation ->
            val name = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss-SSS", Locale.US)
                .format(System.currentTimeMillis())
            
            val outputDir = File(context.filesDir, "captures").apply { mkdirs() }
            val file = File(outputDir, "$name.jpg")
            val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()

            Log.d("CameraManager", "Taking picture for security event: ${file.name}")
            capture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        Log.i("CameraManager", "PHOTO SAVED: ${file.absolutePath}")
                        if (continuation.isActive) continuation.resume(Uri.fromFile(file))
                    }

                    override fun onError(exception: ImageCaptureException) {
                        Log.e("CameraManager", "CAPTURE FAILED: ${exception.message}", exception)
                        if (continuation.isActive) continuation.resume(null)
                    }
                }
            )
        }
    }

    fun getDifferenceMap(): Nothing? = null

    fun setLensPreference(mode: String) {
        lensMode = when (mode) {
            CameraLensOption.MODE_STANDARD,
            CameraLensOption.MODE_ULTRAWIDE,
            CameraLensOption.MODE_FRONT -> mode
            else -> CameraLensOption.MODE_AUTO
        }
    }

    fun setPreviewSurfaceProvider(provider: Preview.SurfaceProvider?) {
        previewSurfaceProvider = provider
    }

    private data class BackLens(
        val logicalId: String,
        val physicalId: String?,
        val mode: String,
        val focalLengthMm: Float,
        val fieldOfViewDegrees: Int?
    )

    private fun focalLengthOf(chars: CameraCharacteristics): Float? {
        return chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
            ?.filter { it > 0f }
            ?.minOrNull()
    }

    private fun fieldOfViewOf(chars: CameraCharacteristics, focalMm: Float): Int? {
        val sensorSize: SizeF = chars.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE) ?: return null
        val longSide = maxOf(sensorSize.width, sensorSize.height)
        if (longSide <= 0f || focalMm <= 0f) return null
        val degrees = Math.toDegrees((2.0 * atan(longSide / (2.0 * focalMm)))).toFloat()
        return degrees.roundToInt().takeIf { it in 1..179 }
    }

    private fun queryBackLenses(): List<BackLens> {
        val systemCameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? android.hardware.camera2.CameraManager
            ?: return emptyList()
        return try {
            val ids = systemCameraManager.cameraIdList
            val backIds = ids.filter { id ->
                try {
                    systemCameraManager.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                } catch (_: Exception) {
                    false
                }
            }
            if (backIds.isEmpty()) return emptyList()

            var logicalId = backIds.first()
            var logicalChars = systemCameraManager.getCameraCharacteristics(logicalId)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                for (id in backIds) {
                    val chars = systemCameraManager.getCameraCharacteristics(id)
                    if (!chars.physicalCameraIds.isNullOrEmpty()) {
                        logicalId = id
                        logicalChars = chars
                        break
                    }
                }
            }
            val logicalFocal = focalLengthOf(logicalChars) ?: return emptyList()
            val rawLenses = mutableListOf<Triple<String?, CameraCharacteristics, Float>>()
            val physicalIds: Set<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                logicalChars.physicalCameraIds
            } else {
                emptySet()
            }
            for (physicalId in physicalIds) {
                try {
                    val chars = systemCameraManager.getCameraCharacteristics(physicalId)
                    if (chars.get(CameraCharacteristics.LENS_FACING) != CameraCharacteristics.LENS_FACING_BACK) continue
                    val focal = focalLengthOf(chars) ?: continue
                    rawLenses.add(Triple(physicalId, chars, focal))
                } catch (_: Exception) {
                }
            }
            if (rawLenses.isEmpty()) {
                rawLenses.add(Triple(null, logicalChars, logicalFocal))
            }
            val standardFocal = logicalFocal
            val byMode = LinkedHashMap<String, BackLens>()
            for ((physicalId, chars, focal) in rawLenses.sortedBy { it.third }) {
                val mode = if (focal < standardFocal * 0.75f) {
                    CameraLensOption.MODE_ULTRAWIDE
                } else {
                    CameraLensOption.MODE_STANDARD
                }
                if (byMode.containsKey(mode)) continue
                byMode[mode] = BackLens(
                    logicalId = logicalId,
                    physicalId = physicalId,
                    mode = mode,
                    focalLengthMm = focal,
                    fieldOfViewDegrees = fieldOfViewOf(chars, focal)
                )
            }
            val order = listOf(
                CameraLensOption.MODE_ULTRAWIDE,
                CameraLensOption.MODE_STANDARD
            )
            order.mapNotNull { byMode[it] }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to query back camera lenses", e)
            emptyList()
        }
    }

    private fun queryFrontLens(): BackLens? {
        val systemCameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? android.hardware.camera2.CameraManager
            ?: return null
        return try {
            val frontId = systemCameraManager.cameraIdList.firstOrNull { id ->
                runCatching {
                    systemCameraManager.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT
                }.getOrDefault(false)
            } ?: return null
            val chars = systemCameraManager.getCameraCharacteristics(frontId)
            val focal = focalLengthOf(chars) ?: return null
            BackLens(
                logicalId = frontId,
                physicalId = null,
                mode = CameraLensOption.MODE_FRONT,
                focalLengthMm = focal,
                fieldOfViewDegrees = fieldOfViewOf(chars, focal)
            )
        } catch (e: Exception) {
            Log.w(TAG, "Unable to query front camera", e)
            null
        }
    }

    fun availableLensOptions(): List<CameraLensOption> {
        val result = mutableListOf(
            CameraLensOption(CameraLensOption.MODE_AUTO, "Rear — Auto (widest available)")
        )
        val lenses = queryBackLenses()
        for (lens in lenses) {
            val baseLabel = when (lens.mode) {
                CameraLensOption.MODE_ULTRAWIDE -> "Rear — Ultra-wide"
                else -> "Rear — Standard"
            }
            val detail = lens.fieldOfViewDegrees?.let { "~$it°" }
                ?: String.format(Locale.US, "%.1f mm", lens.focalLengthMm)
            result.add(
                CameraLensOption(
                    mode = lens.mode,
                    label = "$baseLabel ($detail)",
                    focalLengthMm = lens.focalLengthMm,
                    fieldOfViewDegrees = lens.fieldOfViewDegrees
                )
            )
        }
        if (lenses.isEmpty()) {
            result.add(
                CameraLensOption(
                    mode = CameraLensOption.MODE_STANDARD,
                    label = "Rear — Standard (default)"
                )
            )
        }
        queryFrontLens()?.let { front ->
            val detail = front.fieldOfViewDegrees?.let { "~$it°" }
                ?: String.format(Locale.US, "%.1f mm", front.focalLengthMm)
            result.add(
                CameraLensOption(
                    mode = CameraLensOption.MODE_FRONT,
                    label = "Front — Selfie ($detail)",
                    focalLengthMm = front.focalLengthMm,
                    fieldOfViewDegrees = front.fieldOfViewDegrees
                )
            )
        }
        return result
    }

    private fun resolveBackLens(): BackLens? {
        val lenses = queryBackLenses()
        if (lenses.isEmpty()) return null
        val preferred = when (lensMode) {
            CameraLensOption.MODE_FRONT -> return null
            CameraLensOption.MODE_ULTRAWIDE -> lenses.firstOrNull { it.mode == CameraLensOption.MODE_ULTRAWIDE }
            CameraLensOption.MODE_STANDARD -> lenses.firstOrNull { it.mode == CameraLensOption.MODE_STANDARD }
            else -> null
        }
        return preferred ?: lenses.minByOrNull { it.focalLengthMm }
    }

    private fun backCameraSelector(lens: BackLens?): CameraSelector {
        return try {
            if (lens == null) return CameraSelector.DEFAULT_BACK_CAMERA
            Log.i(
                TAG,
                "Back camera lens preference=$lensMode -> mode=${lens.mode} " +
                    "logical=${lens.logicalId} physical=${lens.physicalId ?: "logical"} " +
                    "focal=${lens.focalLengthMm}mm fov=${lens.fieldOfViewDegrees ?: "?"}°"
            )
            val builder = CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                .addCameraFilter(CameraFilter { cameraInfos ->
                    val matching = cameraInfos.filter { info ->
                        try {
                            Camera2CameraInfo.from(info).cameraId == lens.logicalId
                        } catch (_: Exception) {
                            false
                        }
                    }
                    matching.ifEmpty { cameraInfos.filter { it.lensFacing == CameraSelector.LENS_FACING_BACK } }
                })
            builder.build()
        } catch (e: Exception) {
            Log.w(TAG, "Lens selector unavailable, using default back camera", e)
            CameraSelector.DEFAULT_BACK_CAMERA
        }
    }

    fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        useFrontCamera: Boolean,
        sensitivity: Int = 15,
        onMotionDetected: (Double) -> Unit
    ) {
        if (isBound &&
            currentCameraSide == useFrontCamera &&
            currentLifecycleOwner == lifecycleOwner &&
            currentLensMode == lensMode &&
            currentPreviewProvider === previewSurfaceProvider
        ) {
            Log.d("CameraManager", "Camera already bound to service lifecycle. Keeping active.")
            return
        }
        
        sensitivityPref = sensitivity.toFloat()
        onMotionDetectedCallback = onMotionDetected
        
        if (cameraExecutor.isShutdown) {
            cameraExecutor = Executors.newSingleThreadExecutor()
        }

        getCameraProvider { cameraProvider ->
            try {
                cameraProvider.unbindAll()
                
                val useCases = mutableListOf<androidx.camera.core.UseCase>()
                val resolvedBackLens = if (useFrontCamera || lensMode == CameraLensOption.MODE_FRONT) null else resolveBackLens()
                val physicalCameraId = resolvedBackLens?.physicalId
                    ?.takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && it.isNotEmpty() && it != resolvedBackLens.logicalId }

                val resolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(640, 480),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER
                        )
                    )
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                    .build()
                
                val analysisResolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(320, 240),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER
                        )
                    )
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                    .build()

                val imageCaptureBuilder = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setResolutionSelector(resolutionSelector)
                if (physicalCameraId != null) {
                    Camera2Interop.Extender(imageCaptureBuilder).setPhysicalCameraId(physicalCameraId)
                }
                imageCapture = imageCaptureBuilder.build()
                useCases.add(imageCapture!!)

                previewSurfaceProvider?.let { provider ->
                    val preview = Preview.Builder().build()
                    preview.setSurfaceProvider(provider)
                    useCases.add(preview)
                }

                motionAnalyzer = MotionAnalyzer(
                    onMotionDetected,
                    sensitivity,
                    ContextBatteryLevelProvider(context)
                )
                val analysisBuilder = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setResolutionSelector(analysisResolutionSelector)
                if (physicalCameraId != null) {
                    Camera2Interop.Extender(analysisBuilder).setPhysicalCameraId(physicalCameraId)
                }
                imageAnalysis = analysisBuilder.build().also {
                    it.setAnalyzer(cameraExecutor, motionAnalyzer!!)
                }
                useCases.add(imageAnalysis!!)

                val cameraSelector = if (useFrontCamera || lensMode == CameraLensOption.MODE_FRONT) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    backCameraSelector(resolvedBackLens)
                }

                try {
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        *useCases.toTypedArray()
                    )
                } catch (firstBindError: Exception) {
                    if (!useFrontCamera && lensMode != CameraLensOption.MODE_FRONT && cameraSelector != CameraSelector.DEFAULT_BACK_CAMERA) {
                        Log.w("CameraManager", "Selected lens bind failed, retrying default back camera", firstBindError)
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            *useCases.toTypedArray()
                        )
                    } else {
                        throw firstBindError
                    }
                }
                
                isBound = true
                currentCameraSide = useFrontCamera
                currentLifecycleOwner = lifecycleOwner
                currentLensMode = lensMode
                currentPreviewProvider = previewSurfaceProvider
                Log.d("CameraManager", "CAMERA SYSTEM INITIALIZED BY SERVICE: Bound to $lifecycleOwner")
            } catch (exc: Exception) {
                Log.e("CameraManager", "CRITICAL: Service-side camera binding failed", exc)
                isBound = false
                currentLensMode = null
            }
        }
    }


    fun unbind() {
        getCameraProvider { cameraProvider ->
            cameraProvider.unbindAll()
            isBound = false
            currentCameraSide = null
            currentLifecycleOwner = null
            currentLensMode = null
            currentPreviewProvider = null
            imageCapture = null
            imageAnalysis?.clearAnalyzer()
            imageAnalysis = null
            motionAnalyzer?.cleanup()
            motionAnalyzer = null
            cameraExecutor.shutdown()
            Log.d("CameraManager", "Camera system released")
        }
    }

    fun release() {
        currentLensMode = null
        if (!cameraExecutor.isShutdown) {
            cameraExecutor.shutdown()
        }
    }

    companion object {
        private const val TAG = "CameraManager"
    }
}
