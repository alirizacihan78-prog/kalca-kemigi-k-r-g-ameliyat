package tr.ilac.takip;
import android.content.*;
public class Alarm extends BroadcastReceiver {
  public void onReceive(Context c, Intent i) {
    if (Veri.bekleyen(c).isEmpty()) { Veri.kur(c); return; }
    c.startForegroundService(new Intent(c, Zil.class));
    Veri.ertele(c); // işaretlenmezse 10 dakika sonra yine çalar
  }
}
