package com.umsa.cotizador.app.workers;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.SesionManager;
import com.umsa.cotizador.app.ui.auth.AuthActivity;

import java.util.concurrent.TimeUnit;

/**
 * Worker de WorkManager (sin servidor) que muestra una notificación local
 * invitando a iniciar sesión al alcanzar 3 cotizaciones anónimas o tras 24 horas.
 */
public final class RecordatorioWorker extends Worker {
    /** Canal de notificaciones para recordatorios de inicio de sesión. */
    public static final String CHANNEL_ID = "recordatorio_login_mod06";
    private static final String WORK_24H = "recordatorio_cotizacion_24h";
    private static final String WORK_LIMITE = "recordatorio_cotizacion_limite";
    private static final String EXTRA_INMEDIATO = "inmediato";
    private static final int NOTIFICATION_ID = 2001;
    private static final long HORAS_RECORDATORIO = 24L;

    /** Constructor estándar requerido por WorkManager. */
    public RecordatorioWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    /** Programa el recordatorio único a las 24 horas de la primera cotización anónima. */
    public static void programar24Horas(@NonNull Context context) {
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(RecordatorioWorker.class)
                .setInitialDelay(HORAS_RECORDATORIO, TimeUnit.HOURS)
                .setInputData(new Data.Builder().putBoolean(EXTRA_INMEDIATO, false).build())
                .build();
        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork(WORK_24H, ExistingWorkPolicy.KEEP, request);
    }

    /** Dispara la notificación local al llegar a la 3ª cotización anónima. */
    public static void notificarLimiteAlcanzado(@NonNull Context context) {
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(RecordatorioWorker.class)
                .setInputData(new Data.Builder().putBoolean(EXTRA_INMEDIATO, true).build())
                .build();
        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork(WORK_LIMITE, ExistingWorkPolicy.REPLACE, request);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        if (SesionManager.estaAutenticado(context)) {
            return Result.success();
        }
        mostrarNotificacion(context, getInputData().getBoolean(EXTRA_INMEDIATO, false));
        return Result.success();
    }

    private static void mostrarNotificacion(Context context, boolean porLimite) {
        NotificationManager manager = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.deseos_notif_canal),
                    NotificationManager.IMPORTANCE_DEFAULT));
        }
        Intent intent = new Intent(context, AuthActivity.class);
        intent.putExtra(AuthActivity.EXTRA_DESTINO, AuthActivity.DESTINO_BUSCAR);
        PendingIntent pending = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String cuerpo = porLimite
                ? context.getString(R.string.deseos_notif_texto_limite)
                : context.getString(R.string.deseos_notif_texto_24h);
        manager.notify(NOTIFICATION_ID, new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_recordatorio)
                .setContentTitle(context.getString(R.string.deseos_notif_titulo))
                .setContentText(cuerpo)
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build());
    }
}
