package com.ugocalc.app.util

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.ugocalc.app.MainActivity
import com.ugocalc.app.UgoCalcApplication
import java.util.concurrent.atomic.AtomicInteger

/**
 * Foreground Service leggero attivo solo per la durata di una chiamata AI in corso.
 *
 * Scopo: impedire ad Android (App Standby / Doze / Samsung Sleeping Apps) di revocare rete e DNS
 * (`UnknownHostException: Unable to resolve host "generativelanguage.googleapis.com"`) quando
 * l'utente passa a un'altra app o spegne lo schermo mentre un modello reasoning impiega 1-4 minuti.
 */
class AnalysisForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val label = intent?.getStringExtra(EXTRA_LABEL)
            ?.takeIf { it.isNotBlank() }
            ?: "Analisi pasto in corso…"

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(this, UgoCalcApplication.ANALYSIS_IN_PROGRESS_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_sync)
            .setContentTitle(label)
            .setContentText("Connessione attiva in background finché il modello risponde")
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setProgress(0, 0, true)
            .setContentIntent(pendingIntent)
            .build()

        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }

        // Android 8+ richiede startForeground() anche se l'analisi è già terminata prima
        // della consegna di onStartCommand, altrimenti lancia ForegroundServiceDidNotStartInTimeException.
        try {
            ServiceCompat.startForeground(this, FOREGROUND_NOTIFICATION_ID, notification, serviceType)
        } catch (t: Throwable) {
            Log.w(TAG, "Impossibile promuovere AnalysisForegroundService in foreground: ${t.message}")
            stopSelf(startId)
            return START_NOT_STICKY
        }

        if (activeCount.get() <= 0) {
            stopSelf(startId)
        }

        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        Log.w(TAG, "AnalysisForegroundService raggiunto limite FGS OS, arresto pulito.")
        stopSelf(startId)
    }

    override fun onDestroy() {
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AnalysisFGS"
        private const val FOREGROUND_NOTIFICATION_ID = 1002
        private const val EXTRA_LABEL = "extra_label"

        private val activeCount = AtomicInteger(0)

        fun acquire(context: Context, label: String = "Analisi pasto in corso…") {
            val count = activeCount.incrementAndGet()
            if (count == 1) {
                val appCtx = context.applicationContext
                val intent = Intent(appCtx, AnalysisForegroundService::class.java).apply {
                    putExtra(EXTRA_LABEL, label)
                }
                runCatching {
                    ContextCompat.startForegroundService(appCtx, intent)
                }.onFailure { t ->
                    Log.w(TAG, "Avvio AnalysisForegroundService saltato: ${t.message}")
                }
            }
        }

        fun release(context: Context) {
            val remaining = activeCount.updateAndGet { current -> (current - 1).coerceAtLeast(0) }
            if (remaining == 0) {
                val appCtx = context.applicationContext
                runCatching {
                    appCtx.stopService(Intent(appCtx, AnalysisForegroundService::class.java))
                }.onFailure { t ->
                    Log.w(TAG, "Arresto AnalysisForegroundService fallito: ${t.message}")
                }
            }
        }
    }
}
