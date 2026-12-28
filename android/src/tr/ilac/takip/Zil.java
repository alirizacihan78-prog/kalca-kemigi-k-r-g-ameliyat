package tr.ilac.takip;
import android.app.*;
import android.content.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
/** Zili çalar: alarm sesi, titreşim ve tam ekran bildirim. 3 dakika sonra susar. */
public class Zil extends Service {
  MediaPlayer mp; Vibrator v; PowerManager.WakeLock wl; int eskiSes = -1; final Handler h = new Handler(Looper.getMainLooper());
  final Runnable sus = new Runnable() { public void run() { stopSelf(); } };
  public IBinder onBind(Intent i) { return null; }
  public int onStartCommand(Intent i, int f, int id) {
    NotificationManager nm = getSystemService(NotificationManager.class);
    NotificationChannel k = new NotificationChannel("alarm", "İlaç alarmı", NotificationManager.IMPORTANCE_HIGH);
    k.setSound(null, null); k.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC); nm.createNotificationChannel(k);
    PendingIntent pi = PendingIntent.getActivity(this, 3, new Intent(this, Calan.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    StringBuilder s = new StringBuilder(); for (Plan.Doz z : Veri.bekleyen(this)) s.append(s.length() > 0 ? ", " : "").append(z.ad);
    startForeground(7, new Notification.Builder(this, "alarm").setSmallIcon(R.drawable.bildirim).setContentTitle("İLAÇ SAATİ - buraya basın").setContentText(s).setCategory(Notification.CATEGORY_ALARM).setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(true).setContentIntent(pi).setFullScreenIntent(pi, true).build());
    h.removeCallbacks(sus); h.postDelayed(sus, 3 * Plan.DK);
    if (mp != null) return START_NOT_STICKY;
    wl = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ilac:zil"); wl.acquire(4 * Plan.DK);
    AudioManager am = getSystemService(AudioManager.class);
    try { eskiSes = am.getStreamVolume(AudioManager.STREAM_ALARM); am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0); } catch (SecurityException e) { eskiSes = -1; }
    AudioAttributes a = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
    Uri[] u = { RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM), Settings.System.DEFAULT_ALARM_ALERT_URI, Settings.System.DEFAULT_RINGTONE_URI, Settings.System.DEFAULT_NOTIFICATION_URI };
    for (Uri x : u) { if (x == null) continue; MediaPlayer m = new MediaPlayer();
      try { m.setAudioAttributes(a); m.setDataSource(this, x); m.setLooping(true); m.prepare(); m.start(); mp = m; break; } catch (Exception e) { m.release(); } }
    v = getSystemService(Vibrator.class); if (v != null) v.vibrate(VibrationEffect.createWaveform(new long[]{0, 800, 600}, 0), a);
    return START_NOT_STICKY;
  }
  public void onDestroy() {
    h.removeCallbacks(sus); if (mp != null) { mp.release(); mp = null; } if (v != null) v.cancel();
    if (eskiSes >= 0) try { getSystemService(AudioManager.class).setStreamVolume(AudioManager.STREAM_ALARM, eskiSes, 0); } catch (SecurityException e) { }
    if (wl != null && wl.isHeld()) wl.release(); super.onDestroy();
  }
}
