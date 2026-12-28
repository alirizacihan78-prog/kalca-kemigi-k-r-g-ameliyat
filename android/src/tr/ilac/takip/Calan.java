package tr.ilac.takip;
import android.content.*;
import android.os.*;
import android.view.*;
import java.util.*;
/** Alarm çalarken açılan ekran. */
public class Calan extends Ekran {
  protected void onCreate(Bundle b) { super.onCreate(b); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); if (Build.VERSION.SDK_INT < 27) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON); }
  protected void onResume() { super.onResume(); ciz(); }
  void sustur() { stopService(new Intent(this, Zil.class)); }
  void ciz() {
    List<Plan.Doz> l = Veri.bekleyen(this); if (l.isEmpty()) { sustur(); finish(); return; }
    sayfa("İLAÇ SAATİ");
    for (final Plan.Doz z : l) { ViewGroup k = kutu(0xfffff3d1); yazi(k, "Saat " + z.saat, 23, YAZI, true); ilac(k, z);
      dugme(k, "✓  VERDİM", YESIL, -1, new View.OnClickListener() { public void onClick(View v) { sustur(); Veri.isaretle(Calan.this, z.key, true); ciz(); } }); }
    dugme(kok, "SUSTUR, 10 dakika sonra yine çal", GRI, YAZI, new View.OnClickListener() { public void onClick(View v) { sonra(); } });
  }
  void sonra() { sustur(); Veri.ertele(this); finish(); }
  public void onBackPressed() { sonra(); }
}
