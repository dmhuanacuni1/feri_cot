package com.umsa.cotizador.app.data;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.umsa.cotizador.app.MainActivity;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.worker.RecordatorioLoginWorker;

import java.util.concurrent.TimeUnit;

/** Notificación local: invitación a iniciar sesión tras 24 h de la primera cotización. */
public final class Notificador {
    public static final String CHANNEL_ID = "recordatorio_login";
    private static final String WORK_NAME = "recordatorio_login_24h";

    private Notificador() { }

    public static void programarRecordatorio24h(Context c) {
        OneTimeWorkRequest trabajo = new OneTimeWorkRequest.Builder(RecordatorioLoginWorker.class)
                .setConstraints(new Constraints.Builder().build())
                .setInitialDelay(24, TimeUnit.HOURS)
                .build();
        WorkManager.getInstance(c.getApplicationContext())
                .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, trabajo);
    }

    public static void mostrar(Context c) {
        if (SesionManager.estaAutenticado(c)) return;
        NotificationManager manager = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ID, "Recordatorio de acceso", NotificationManager.IMPORTANCE_DEFAULT));
        }
        Intent intent = new Intent(c, MainActivity.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pending = PendingIntent.getActivity(c, 10, intent, flags);
        manager.notify(1001, new NotificationCompat.Builder(c, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_recordatorio)
                .setContentTitle("¿Seguimos cotizando?")
                .setContentText("Inicia sesión para guardar tus cotizaciones y opinar sobre los precios.")
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build());
    }
}
