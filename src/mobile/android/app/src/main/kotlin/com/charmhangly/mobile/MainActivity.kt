package com.charmhangly.mobile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    private val CHANNEL = "hangly/overlay"

    /**
     * When Hangly comes to the foreground (Activity.onResume), immediately hide
     * any system overlay so it never overlaps with the in-app charm canvas.
     * This is the native-side guard against the "two charms" bug.
     */
    override fun onResume() {
        super.onResume()
        val hideIntent = Intent(this, HanglyOverlayService::class.java).apply {
            action = HanglyOverlayService.ACTION_HIDE_OVERLAY
        }
        try { startService(hideIntent) } catch (_: Exception) {}
    }

    /**
     * When Hangly goes to the background (Activity.onPause), the Flutter
     * lifecycle will separately fire didChangeAppLifecycleState(paused).
     * We don't start the overlay here — that's Flutter's job — so the
     * charm parameters (color, bitmap, size) are properly forwarded.
     */
    override fun onPause() {
        super.onPause()
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL).setMethodCallHandler { call, result ->
            when (call.method) {
                "checkOverlayPermission" -> {
                    val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        Settings.canDrawOverlays(this)
                    } else {
                        true
                    }
                    result.success(hasPermission)
                }

                "requestOverlayPermission" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        try {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")
                            ).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            startActivity(intent)
                        } catch (e: Exception) {
                            try {
                                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                startActivity(intent)
                            } catch (_: Exception) {}
                        }
                    }
                    result.success(null)
                }

                "startOverlayService" -> {
                    val charmBytes = call.argument<ByteArray>("charmBytes")
                    val ropeColor = call.argument<String>("ropeColor") ?: "#FFD700"
                    val ropeLength = (call.argument<Double>("ropeLength") ?: 135.0).toFloat()
                    val charmRadius = (call.argument<Double>("charmRadius") ?: 25.0).toFloat()
                    val hapticsEnabled = call.argument<Boolean>("hapticsEnabled") ?: true
                    val deviceMotionEnabled = call.argument<Boolean>("deviceMotionEnabled") ?: true
                    val excludeFromScreenshots = call.argument<Boolean>("excludeFromScreenshots") ?: true

                    val serviceIntent = Intent(this, HanglyOverlayService::class.java).apply {
                        action = HanglyOverlayService.ACTION_SHOW_OVERLAY
                        putExtra("charmBytes", charmBytes)
                        putExtra("ropeColor", ropeColor)
                        putExtra("ropeLength", ropeLength)
                        putExtra("charmRadius", charmRadius)
                        putExtra("hapticsEnabled", hapticsEnabled)
                        putExtra("deviceMotionEnabled", deviceMotionEnabled)
                        putExtra("excludeFromScreenshots", excludeFromScreenshots)
                    }

                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            startForegroundService(serviceIntent)
                        } else {
                            startService(serviceIntent)
                        }
                    } catch (e: Exception) {
                        try {
                            startService(serviceIntent)
                        } catch (_: Exception) {}
                    }
                    result.success(true)
                }

                "stopOverlayService" -> {
                    val serviceIntent = Intent(this, HanglyOverlayService::class.java).apply {
                        action = HanglyOverlayService.ACTION_HIDE_OVERLAY
                    }
                    try {
                        startService(serviceIntent)
                    } catch (_: Exception) {}
                    result.success(true)
                }

                "killOverlayService" -> {
                    val serviceIntent = Intent(this, HanglyOverlayService::class.java).apply {
                        action = HanglyOverlayService.ACTION_STOP_OVERLAY
                    }
                    try {
                        startService(serviceIntent)
                    } catch (_: Exception) {}
                    result.success(true)
                }

                "isOverlayRunning" -> {
                    result.success(HanglyOverlayService.isRunning)
                }

                "requestNotificationPermission" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            ActivityCompat.requestPermissions(
                                this,
                                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                                2027
                            )
                        }
                        result.success(granted)
                    } else {
                        result.success(true)
                    }
                }

                "openUrl" -> {
                    val url = call.argument<String>("url")
                    if (url != null) {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            startActivity(intent)
                            result.success(true)
                        } catch (_: Exception) {
                            result.success(false)
                        }
                    } else {
                        result.success(false)
                    }
                }

                else -> {
                    result.notImplemented()
                }
            }
        }
    }
}
