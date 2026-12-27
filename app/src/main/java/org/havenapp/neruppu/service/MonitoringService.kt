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

package org.havenapp.neruppu.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.Process
import android.util.Log
import org.havenapp.neruppu.BuildConfig
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleService
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.havenapp.neruppu.R
import org.havenapp.neruppu.data.audio.AudioRecorder
import org.havenapp.neruppu.data.camera.CameraManager
import org.havenapp.neruppu.data.sensors.*
import org.havenapp.neruppu.domain.model.Event
import org.havenapp.neruppu.domain.model.SensorType
import org.havenapp.neruppu.domain.model.SensorEvent
import org.havenapp.neruppu.domain.model.AlertTarget
import org.havenapp.neruppu.domain.repository.AlertTargetRepository
import org.havenapp.neruppu.domain.repository.MediaStorageRepository
import org.havenapp.neruppu.domain.repository.MediaUploadRepository
import org.havenapp.neruppu.domain.repository.SensorRepository
import org.havenapp.neruppu.domain.usecase.HandleSensorEventUseCase
import org.havenapp.neruppu.domain.usecase.AttachAudioToEventUseCase
import org.havenapp.neruppu.domain.util.VideoCapturePolicy
import org.havenapp.neruppu.domain.util.VideoCaptureScope
import org.havenapp.neruppu.domain.util.VideoDuration
import org.havenapp.neruppu.domain.util.MediaStorageLimit
import org.havenapp.neruppu.worker.EventNotificationWorker
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@AndroidEntryPoint
class MonitoringService : LifecycleService() {

    @Inject
    lateinit var sensorRepository: SensorRepository

    @Inject
    lateinit var handleSensorEventUseCase: HandleSensorEventUseCase

    @Inject
    lateinit var attachAudioToEventUseCase: AttachAudioToEventUseCase

    @Inject
    lateinit var alertTargetRepository: AlertTargetRepository

    @Inject
    lateinit var mediaUploadRepository: MediaUploadRepository

    @Inject
    lateinit var mediaStorageRepository: MediaStorageRepository

    @Inject
    lateinit var cameraManager: CameraManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var wakeLockRefreshJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var sensorsJob: Job? = null
    private var heartbeatJob: Job? = null
    
    private lateinit var accelerometerDriver: AccelerometerDriver
    private lateinit var microphoneDriver: MicrophoneDriver
    private lateinit var lightSensorDriver: LightSensorDriver
    private lateinit var significantMotionDriver: SignificantMotionDriver
    private lateinit var audioRecorder: AudioRecorder

    private val _motionLevel = MutableStateFlow(0.0)
    val motionLevel: StateFlow<Double> = _motionLevel

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel

    private val _soundPausedReason = MutableStateFlow<String?>(null)
    val soundPausedReason: StateFlow<String?> = _soundPausedReason

    private val _lightLevel = MutableStateFlow(0f)
    val lightLevel: StateFlow<Float> = _lightLevel

    private val _isMonitoring = MutableStateFlow(false)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring

    private val _sessionStartTime = MutableStateFlow(0L)
    val sessionStartTime: StateFlow<Long> = _sessionStartTime

    private val _lastGuardedTime = MutableStateFlow(0L)
    val lastGuardedTime: StateFlow<Long> = _lastGuardedTime

    private val notificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    inner class LocalBinder : Binder() {
        fun getService(): MonitoringService = this@MonitoringService
    }

    private val binder = LocalBinder()

    private var prefChangeJob: Job? = null
    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        prefChangeJob?.cancel()
        prefChangeJob = serviceScope.launch {
            delay(500) // debounce
            when (key) {
                "motion_sensitivity", "use_front_camera" -> {
                    Log.d("MonitoringService", "Prefs changed ($key), re-binding camera...")
                    updatePrefValues()
                    startMonitoring()
                }
                "audio_threshold", "save_photos" -> {
                    Log.d("MonitoringService", "Prefs changed ($key), updating values...")
                    updatePrefValues()
                    if (key == "audio_threshold") startMicrophoneMonitoring()
                }
                "save_videos", "save_videos_scope", "video_duration_seconds", "local_notifications", "push_alerts", "media_storage_limit_mb", "auto_delete_enabled" -> {
                    Log.d("MonitoringService", "Prefs changed ($key), updating values...")
                    updatePrefValues()
                    if ((key == "media_storage_limit_mb" || key == "auto_delete_enabled") && autoDeleteEnabledPref) {
                        enforceStorageLimit()
                    }
                }
            }
        }
    }

    private var savePhotosPref = true
    private var saveVideosPref = true
    private var videoCaptureScopePref = VideoCaptureScope.DEFAULT
    private var localNotificationsEnabledPref = true
    private var videoDurationSecondsPref = VideoDuration.DEFAULT_SECONDS
    private var sensitivityPref = 15f
    private var useFrontCameraPref = false
    private var audioThresholdPref = 200f
    private var mediaStorageLimitMbPref = MediaStorageLimit.DEFAULT_MB
    private var autoDeleteEnabledPref = MediaStorageLimit.DEFAULT_AUTO_DELETE

    private fun updatePrefValues() {
        val prefs = getSharedPreferences("neruppu_prefs", MODE_PRIVATE)
        savePhotosPref = prefs.getBoolean("save_photos", true)
        saveVideosPref = prefs.getBoolean("save_videos", true)
        videoCaptureScopePref = VideoCaptureScope.normalize(
            prefs.getString(VideoCaptureScope.PREF_KEY, VideoCaptureScope.DEFAULT)
        )
        localNotificationsEnabledPref = prefs.getBoolean(
            "local_notifications",
            prefs.getBoolean("push_alerts", true)
        )
        videoDurationSecondsPref = VideoDuration.sanitize(
            prefs.getInt("video_duration_seconds", VideoDuration.DEFAULT_SECONDS)
        )
        sensitivityPref = prefs.getFloat("motion_sensitivity", 15f)
        useFrontCameraPref = prefs.getBoolean("use_front_camera", false)
        audioThresholdPref = prefs.getFloat("audio_threshold", 200f)
        mediaStorageLimitMbPref = MediaStorageLimit.sanitize(
            prefs.getInt("media_storage_limit_mb", MediaStorageLimit.DEFAULT_MB)
        )
        autoDeleteEnabledPref = prefs.getBoolean(
            MediaStorageLimit.PREF_AUTO_DELETE,
            MediaStorageLimit.DEFAULT_AUTO_DELETE
        )
    }

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return binder
    }

    private var isRecordingAudio = AtomicBoolean(false)
    private var lastNoiseTime = 0L
    private var lastEventTime = ConcurrentHashMap<SensorType, Long>()
    private var microphoneJob: Job? = null
    private var uiSensorsJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        Log.d("MonitoringService", "onCreate [PID: ${Process.myPid()}]")
        
        lifecycle.addObserver(object : LifecycleEventObserver {
            override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
                Log.d("MonitoringService", "Lifecycle event: $event")
            }
        })

        createNotificationChannel()
        updateNotification()

        accelerometerDriver = AccelerometerDriver(this)
        microphoneDriver = MicrophoneDriver()
        lightSensorDriver = LightSensorDriver(this)
        significantMotionDriver = SignificantMotionDriver(this)
        audioRecorder = AudioRecorder(this)
        
        updatePrefValues()
        val prefs = getSharedPreferences("neruppu_prefs", MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(prefsListener)
        cleanupMediaStorage()

        _sessionStartTime.value = prefs.getLong("session_start_time", 0L)
        _lastGuardedTime.value = prefs.getLong("last_guarded_time", 0L)

        startHeartbeat()
        // Sensors will be started based on isMonitoring or UI visibility
        startMonitoringIfNeeded()
    }

    private fun cleanupMediaStorage() {
        serviceScope.launch {
            runCatching {
                mediaStorageRepository.cleanupOrphanedMedia()
                if (autoDeleteEnabledPref) {
                    mediaStorageRepository.enforceStorageLimit(
                        MediaStorageLimit.bytesFor(mediaStorageLimitMbPref)
                    )
                }
            }.onFailure { error ->
                Log.w("MonitoringService", "Storage cleanup failed", error)
            }
        }
    }

    private fun enforceStorageLimit() {
        if (!autoDeleteEnabledPref) return
        serviceScope.launch {
            runCatching {
                mediaStorageRepository.enforceStorageLimit(
                    MediaStorageLimit.bytesFor(mediaStorageLimitMbPref)
                )
            }.onFailure { error ->
                Log.w("MonitoringService", "Storage limit enforcement failed", error)
            }
        }
    }

    private fun startHeartbeat() {
        if (!BuildConfig.DEBUG) return
        heartbeatJob?.cancel()
        heartbeatJob = serviceScope.launch {
            while (isActive) {
                Log.v("MonitoringService", "HEARTBEAT - Monitoring: ${_isMonitoring.value}, UI: ${_uiActive.value}, PID: ${Process.myPid()}")
                delay(10000)
            }
        }
    }

    private fun acquireWakeLock() {
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        if (wakeLock == null) {
            wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Neruppu:MonitoringWakeLock")
        }
        if (wakeLock?.isHeld == false) {
            wakeLock?.acquire(10 * 60 * 1000L) // 10-minute timeout
            Log.d("MonitoringService", "WakeLock acquired")
        }
    }

    private fun releaseWakeLock() {
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
            Log.d("MonitoringService", "WakeLock released")
        }
    }

    private fun startWakeLockIfNeeded() {
        if (_isMonitoring.value) {
            acquireWakeLock()
            startWakeLockRefresh()
        }
    }

    private fun stopWakeLockIfNeeded() {
        if (!_isMonitoring.value) {
            wakeLockRefreshJob?.cancel()
            wakeLockRefreshJob = null
            releaseWakeLock()
        }
    }

    private fun startWakeLockRefresh() {
        wakeLockRefreshJob?.cancel()
        wakeLockRefreshJob = serviceScope.launch {
            while (isActive && _isMonitoring.value) {
                delay(480 * 1000L) // Refresh every ~8 minutes (before 10-min timeout)
                if (_isMonitoring.value) {
                    val timeout = calculateWakeLockTimeout()
                    val powerManager = getSystemService(POWER_SERVICE) as PowerManager
                    if (wakeLock?.isHeld == true) {
                        wakeLock?.release()
                        Log.d("MonitoringService", "WakeLock refreshed (adaptive timeout: ${timeout/1000/60}min)")
                    }
                    wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Neruppu:MonitoringWakeLock")
                    wakeLock?.acquire(timeout)
                }
            }
        }
    }

    private fun calculateWakeLockTimeout(): Long {
        val batteryManager = getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager
        val batteryLevel = batteryManager.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val chargingStatus = batteryManager.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_STATUS)
        val isCharging = chargingStatus == android.os.BatteryManager.BATTERY_STATUS_CHARGING ||
                        chargingStatus == android.os.BatteryManager.BATTERY_STATUS_FULL

        return when {
            isCharging -> 10 * 60 * 1000L // 10 minutes when charging
            batteryLevel < 20 -> 5 * 60 * 1000L // 5 minutes when battery low
            batteryLevel < 50 -> 7 * 60 * 1000L // 7 minutes when medium battery
            else -> 10 * 60 * 1000L // 10 minutes when high battery
        }
    }

    private fun startMonitoringIfNeeded() {
        // We need the service to be "active" (startMonitoring) if:
        // 1. We are actually monitoring (background or foreground)
        // 2. The UI is active and needs a preview/sensor levels
        if (_isMonitoring.value || _uiActive.value) {
            startMonitoring()
        } else {
            stopMonitoring()
        }
    }

    private val _uiActive = MutableStateFlow(false)
    fun setUiActive(active: Boolean) {
        _uiActive.value = active
        if (active) {
            startMonitoring()
        } else {
            startMonitoringIfNeeded()
        }
    }


    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        println("Neruppu: onStartCommand action=${intent?.action}")
        Log.d("MonitoringService", "onStartCommand: action=${intent?.action}")
        
        when (intent?.action) {
            ACTION_STOP_SERVICE -> {
                Log.i("MonitoringService", "Stopping service via notification action")
                stopSelf()
            }
            "TRIGGER_MOTION_EVENT" -> {
                val level = intent.getDoubleExtra("motion_level", 0.0)
                serviceScope.launch {
                    handleEvent(SensorType.CAMERA_MOTION, "Camera motion detected: Level ${String.format("%.2f", level)}")
                }
            }
        }
        
        return START_STICKY
    }

    fun toggleMonitoring() {
        val now = System.currentTimeMillis()
        _isMonitoring.value = !_isMonitoring.value
        if (_isMonitoring.value) {
            Log.d("MonitoringService", "Monitoring ACTIVATED")
            _sessionStartTime.value = now
            getSharedPreferences("neruppu_prefs", MODE_PRIVATE)
                .edit()
                .putLong("session_start_time", now)
                .remove("last_guarded_time")
                .apply()
            startWakeLockIfNeeded()
            updateNotification()
        } else {
            Log.d("MonitoringService", "Monitoring DEACTIVATED")
            _lastGuardedTime.value = now
            getSharedPreferences("neruppu_prefs", MODE_PRIVATE)
                .edit()
                .remove("session_start_time")
                .putLong("last_guarded_time", now)
                .apply()
            stopWakeLockIfNeeded()
            updateNotification()
        }
        startMonitoringIfNeeded()
    }

    private fun stopMonitoring() {
        Log.d("MonitoringService", "stopMonitoring() called - Monitoring: ${_isMonitoring.value}, UI: ${_uiActive.value}")
        
        // ONLY unbind camera if NO ONE needs it (not monitoring AND UI is not visible)
        if (!_isMonitoring.value && !_uiActive.value) {
            Log.d("MonitoringService", "Releasing camera system (Idle & UI hidden)")
            cameraManager.unbind()
        } else {
            Log.d("MonitoringService", "Keeping camera bound for Preview/UI")
        }

        microphoneJob?.cancel()
        microphoneJob = null
        uiSensorsJob?.cancel()
        uiSensorsJob = null
        sensorsJob?.cancel()
        sensorsJob = null
        isRecordingAudio.set(false)
        _audioLevel.value = 0f
        _soundPausedReason.value = null
    }


    private fun startMonitoring() {
        Log.d("MonitoringService", "startMonitoring() called - Monitoring: ${_isMonitoring.value}, UI: ${_uiActive.value}")
        
// Always bind camera if we are either Monitoring OR UI is active
        if (_isMonitoring.value || _uiActive.value) {
            cameraManager.bindCamera(
                lifecycleOwner = this,
                useFrontCamera = useFrontCameraPref,
                sensitivity = (sensitivityPref * 30).toInt().coerceIn(5, 30),
                onMotionDetected = { level ->
                    _motionLevel.value = level
                    if (_isMonitoring.value && level > 15.0) {
                        Log.v("MonitoringService", "THRESHOLD EXCEEDED: $level")
                        serviceScope.launch {
                            handleEvent(SensorType.CAMERA_MOTION, "Camera motion detected: Level ${String.format("%.2f", level)}")
                        }
                    }
                }
            )
        }

        if (sensorsJob?.isActive == true) {
            Log.d("MonitoringService", "Sensors already running. Skipping re-initialization.")
            return
        }
        
// Start sensor data flows only if we are monitoring
        // UI preview only needs the camera (handled above)
        if (_isMonitoring.value) {
            sensorsJob = serviceScope.launch {
                Log.v("MonitoringService", "Launching sensor flows...")
                
                val accelerometerFlow = accelerometerDriver.observeMotion()
                    .buffer()
                    .onEach { magnitude ->
                        Log.v("MonitoringService", "Motion event received")
                        serviceScope.launch {
                            handleEvent(SensorType.ACCELEROMETER, "Physical motion detected: Magnitude $magnitude")
                        }
                    }

                val lightFlow = lightSensorDriver.observeLightChanges()
                    .buffer()
                    .onEach { lux ->
                        _lightLevel.value = lux
                        Log.v("MonitoringService", "Light event received")
                        serviceScope.launch {
                            handleEvent(SensorType.LIGHT, "Light change detected: $lux lux")
                        }
                    }

                launch { accelerometerFlow.collect() }
                launch { lightFlow.collect() }
                
                // Significant Motion Monitoring (Ultra-low power wakeups)
                launch {
                    significantMotionDriver.observeSignificantMotion().collect {
                        handleEvent(SensorType.ACCELEROMETER, "Significant motion detected (hardware trigger)")
                    }
                }
                
                startMicrophoneMonitoring()
            }
        } else if (_uiActive.value) {
            // If UI is active but NOT monitoring, we still want to show levels
            // but we can be more conservative or just show camera
            uiSensorsJob?.cancel()
            uiSensorsJob = serviceScope.launch {
                launch {
                    lightSensorDriver.observeLightChanges()
                        .conflate()
                        .collect { _lightLevel.value = it }
                }
                launch {
                    microphoneDriver.observeNoise()
                        .conflate()
                        .collect { _audioLevel.value = it.toFloat() }
                }
            }
        }
    }

    private var fastBaseline = 0f
    private var slowBaseline = 0f

    private fun startMicrophoneMonitoring() {
        microphoneJob?.cancel()
        
        microphoneJob = serviceScope.launch {
            microphoneDriver.observeNoise()
                .conflate()
                .collect { amplitude ->
                    _audioLevel.value = amplitude.toFloat()
                    
                    val amp = amplitude.toFloat()
                    if (fastBaseline == 0f) {
                        fastBaseline = amp
                        slowBaseline = amp
                    }
                    
                    // Dual EMA: Fast adapts in ~0.2s (sensitive), Slow adapts in ~1000s (stable noise floor)
                    fastBaseline = 0.5f * fastBaseline + 0.5f * amp
                    slowBaseline = 0.999f * slowBaseline + 0.001f * amp
                    
                    val spike = fastBaseline - slowBaseline
                    
                    // Adjust sensitivity based on scale. 
                    val threshold = if (audioThresholdPref <= 1.0f) {
                        // Map slider 0.0-1.0 to RMS 50-2000
                        50f + (audioThresholdPref * 1950f)
                    } else {
                        audioThresholdPref
                    }

                    // CRITICAL: Check threshold BEFORE compareAndSet to avoid blocking
                    if (_isMonitoring.value && spike > threshold && isRecordingAudio.compareAndSet(false, true)) {
                        Log.i("MonitoringService", "AUDIO TRIGGER (SPIKE): $spike (Threshold: $threshold, Fast: $fastBaseline, Slow: $slowBaseline)")
                        serviceScope.launch {
                            val eventId = handleEvent(SensorType.MICROPHONE, "Acoustic spike detected: ${spike.toInt()}")
                            startAudioRecording(eventId)
                        }
                    } else if (spike > (threshold * 0.5f)) {
                        // Log near-misses to help user calibrate
                        Log.v("MonitoringService", "Near-miss spike: $spike (Threshold: $threshold)")
                    }
                }
        }
    }

    private fun startAudioRecording(eventId: Long = -1) {
        // isRecordingAudio is already set to true in the trigger block
        
        val captureDuration = (getSharedPreferences("neruppu_prefs", MODE_PRIVATE)
            .getFloat("audio_capture_duration", 5f) * 1000).toLong()

        serviceScope.launch {
            var audioFile: File? = null
            try {
                // STOP microphone monitoring to release the AudioRecord instance
                Log.d("MonitoringService", "Stopping microphone monitoring to allow recording...")
                _soundPausedReason.value = "audio recording"
                microphoneJob?.cancel()
                microphoneJob = null
                // Wait a bit for the driver to close the AudioRecord
                delay(400)

                Log.d("MonitoringService", "Capturing ${captureDuration/1000}s audio clip of the event...")
                audioFile = audioRecorder.startRecording()
                if (audioFile == null) {
                    Log.e("MonitoringService", "Failed to start AudioRecorder")
                    return@launch
                }

                delay(captureDuration)
            } catch (e: Exception) {
                Log.e("MonitoringService", "Audio recording failed", e)
            } finally {
                // stopRecording MUST be called to finalize the file and release MediaRecorder
                val uri = audioRecorder.stopRecording()
                
                // RESUME monitoring ASAP
                isRecordingAudio.set(false)
                _soundPausedReason.value = null
                Log.d("MonitoringService", "Resetting audio recording flag and restarting monitoring.")
                startMicrophoneMonitoring()
                
                // Process the captured file and alerts OUTSIDE the monitoring pause
                if (uri != null && audioFile != null && eventId != -1L) {
                    Log.i("MonitoringService", "AUDIO CLIP CAPTURED: $uri. Attaching to event $eventId in background...")
                    serviceScope.launch {
                        // Clean up temp file first - the attach will copy it to captures dir
                        val tempFile = audioFile
                        attachAudioToEventUseCase.execute(eventId, tempFile, System.currentTimeMillis())
                        // Delete temp file after attach (success or failure - it's copied to permanent storage)
                        try {
                            tempFile.delete()
                            Log.d("MonitoringService", "Temp audio file deleted: ${tempFile.absolutePath}")
                        } catch (e: Exception) {
                            Log.w("MonitoringService", "Failed to delete temp audio file", e)
                        }
                        enforceStorageLimit()
                        if (alertTargetRepository.activeTarget != AlertTarget.NONE) {
                            mediaUploadRepository.enqueueUpload(eventId)
                        }
                    }
                }
            }
        }
    }

    private suspend fun handleEvent(type: SensorType, description: String): Long {
        println("Neruppu: handleEvent type=$type")
        val now = System.currentTimeMillis()
        val lastTime = lastEventTime[type] ?: 0L
        
        // Cooldown: 3 seconds for the same type, unless it's a microphone event which has its own logic
        if (type != SensorType.MICROPHONE && now - lastTime < 3000) {
            Log.d("MonitoringService", "Event suppressed by cooldown: $type")
            return -1
        }
        
        lastEventTime[type] = now

        Log.i("MonitoringService", ">>> TRIGGERING EVENT: $type - $description")
        
        // 1. Capture photo bytes if possible
        val imageBytes: ByteArray? = if (savePhotosPref) {
            try {
                Log.d("MonitoringService", "Attempting to capture photo for event...")
                val uri = cameraManager.capturePhoto()
                try {
                    withContext(Dispatchers.IO) {
                        uri?.let { contentResolver.openInputStream(it)?.use { stream -> stream.readBytes() } }
                    }
                } finally {
                    uri?.path?.let { path ->
                        runCatching { File(path).delete() }
                    }
                }
            } catch (e: Exception) {
                Log.e("MonitoringService", "CRITICAL FAILURE: Photo capture threw exception", e)
                null
            }
        } else null

        // 2. Prepare SensorEvent for Use Case
        val sensorEvent = SensorEvent(
            sensorType = type,
            description = description,
            timestamp = now,
            imageBytes = imageBytes
        )

        // 3. Orchestrate via Use Case (saves locally + logs in DB + sends Matrix alert)
        println("Neruppu: Calling HandleSensorEventUseCase for $type")
        Log.d("MonitoringService", "Calling HandleSensorEventUseCase for $type")
        val result = handleSensorEventUseCase.execute(sensorEvent)
        println("Neruppu: UseCase result=$result")
        val id = result.getOrDefault(-1L)
        
        if (result.isFailure) {
            Log.e("MonitoringService", "UseCase failed", result.exceptionOrNull())
        }

        if (localNotificationsEnabledPref) {
            // Schedule deferred notification via WorkManager (Best Practice)
            val workData = Data.Builder()
                .putString("event_type", type.name)
                .putString("description", description)
                .build()

            val notificationWork = OneTimeWorkRequestBuilder<EventNotificationWorker>()
                .setInputData(workData)
                .build()

            WorkManager.getInstance(this).enqueueUniqueWork(
                "security_notification",
                androidx.work.ExistingWorkPolicy.REPLACE,
                notificationWork
            )
        }

        if (id > 0 && VideoCapturePolicy.shouldCapture(type, saveVideosPref, videoCaptureScopePref)) {
            captureVideoForEvent(id)
        if (id > 0) {
            enforceStorageLimit()
        }
        }

        if (id > 0 && type != SensorType.MICROPHONE && alertTargetRepository.activeTarget != AlertTarget.NONE) {
            serviceScope.launch {
                try {
                    mediaUploadRepository.enqueueUpload(id)
                } catch (e: Exception) {
                    Log.w("MonitoringService", "Failed to enqueue media upload for event $id", e)
                }
            }
        }

        Log.i("MonitoringService", "EVENT PROCESSED: $type (Local ID: $id)")
        return id
    }

    private suspend fun captureVideoForEvent(eventId: Long) {
        val durationMs = VideoDuration.durationMs(videoDurationSecondsPref)
        Log.d(
            "MonitoringService",
            "Recording ${durationMs / 1000}s video clip for event $eventId"
        )
        // Release AudioRecord before MediaRecorder starts capturing audio for the clip.
        _soundPausedReason.value = "video recording"
        microphoneJob?.cancel()
        microphoneJob = null
        try {
            delay(400)
            val videoFile = cameraManager.recordVideo(durationMs)
            if (videoFile != null) {
                sensorRepository.updateEventVideo(eventId, videoFile.absolutePath)
                Log.i("MonitoringService", "VIDEO CLIP CAPTURED: ${videoFile.absolutePath}")
            } else {
                Log.w("MonitoringService", "Video capture failed or unavailable for event $eventId")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("MonitoringService", "Video capture failed for event $eventId", e)
        } finally {
            _soundPausedReason.value = null
            if (_isMonitoring.value) {
                startMicrophoneMonitoring()
            }
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Monitoring Service",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun updateNotification() {
        val notification = createNotification()
        if (_isMonitoring.value) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val type = ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or
                           ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                startForeground(NOTIFICATION_ID, notification, type)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } else {
            stopForeground(STOP_FOREGROUND_REMOVE)
            // Still show a simple notification if UI is active? 
            // Or just remove it. Let's remove it for now when not monitoring.
        }
    }

    private fun createNotification(): Notification {
        val stopIntent = Intent(this, MonitoringService::class.java).apply {
            action = ACTION_STOP_SERVICE
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = if (_isMonitoring.value) {
            "System is active and monitoring sensors"
        } else {
            "System is idle. Tap START to begin monitoring."
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Neruppu Security")
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_stat_security)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Service", stopPendingIntent)
            .build()
    }

    override fun onDestroy() {
        Log.d("MonitoringService", "onDestroy [PID: ${Process.myPid()}]")
        super.onDestroy()
        getSharedPreferences("neruppu_prefs", MODE_PRIVATE)
            .unregisterOnSharedPreferenceChangeListener(prefsListener)
        stopWakeLockIfNeeded()
        heartbeatJob?.cancel()
        sensorsJob?.cancel()
        uiSensorsJob?.cancel()
        serviceScope.cancel()
        cameraManager.release()
    }

    companion object {
        const val NOTIFICATION_ID = 1
        const val CHANNEL_ID = "monitoring_channel"
        const val ACTION_STOP_SERVICE = "org.havenapp.neruppu.STOP_SERVICE"
    }
}
