package tr.ilac.takip;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import java.text.SimpleDateFormat;
import java.util.*;
import org.json.*;
/** İlaç ekranı: şimdi verilecek, sıradaki, verilen. */
public class Main extends Ekran {
  final Handler h = new Handler(Looper.getMainLooper());
  final Runnable yenile = new Runnable() { public void run() { ciz(); h.postDelayed(this, 20000); } };
  protected void onResume() { super.onResume(); Veri.kur(this); h.post(yenile); }
  protected void onPause() { super.onPause(); h.removeCallbacks(yenile); }
  void ciz() {
    View eski = kok == null ? null : (View) kok.getParent().getParent(); final int y = eski == null ? 0 : eski.getScrollY();
    long now = Veri.simdi(); Locale tr = new Locale("tr"); sayfa(new SimpleDateFormat("d MMMM EEEE", tr).format(new Date(now)));
    if (izin(false)) { ViewGroup k = kutu(0xfffde4e9); yazi(k, "Alarm için izin gerekli", 23, KIRMIZI, true); dugme(k, "İZİN VER", KIRMIZI, -1, new View.OnClickListener() { public void onClick(View v) { izin(true); } }); }
    JSONObject log = Veri.nesne(this, "log"); List<Plan.Doz> L = new ArrayList<Plan.Doz>(); JSONArray il = Veri.ilaclar(this);
    for (Plan.Doz z : Plan.bekleyen(il, log, now)) if (z.at < Plan.gun(now, 0).getTimeInMillis() - 12 * 3600000L) L.add(z);
    L.addAll(Plan.gunluk(il, now, 0));
    List<Plan.Doz> simdi = new ArrayList<Plan.Doz>(), sira = new ArrayList<Plan.Doz>(), tamam = new ArrayList<Plan.Doz>();
    for (Plan.Doz z : L) (log.has(z.key) ? tamam : z.at <= now + 30 * Plan.DK ? simdi : sira).add(z);
    if (il.length() == 0) yazi(kok, "Henüz ilaç yok. Aşağıdaki düğmeden ekleyin.", 24, YAZI, false);
    else if (simdi.isEmpty()) yazi(kok, "Şu an verilecek ilaç yok", 25, YESIL, true);
    else yazi(kok, now - simdi.get(simdi.size() - 1).at > Plan.PENCERE ? "İŞARETLENMEYENLER" : "ŞİMDİ VERİLECEK", 25, KIRMIZI, true);
    for (final Plan.Doz z : simdi) {
      ViewGroup k = kutu(0xfffff3d1); boolean gec = now - z.at > Plan.PENCERE;
      yazi(k, "Saat " + z.saat + (gec ? " - SAATİ GEÇTİ" : ""), 25, gec ? KIRMIZI : YAZI, true); ilac(k, z);
      if (gec) yazi(k, "Verilmediyse önce doktora veya eczacıya sorun. Çift vermeyin.", 20, KIRMIZI, false);
      dugme(k, "✓  VERDİM", YESIL, -1, new View.OnClickListener() { public void onClick(View v) { stopService(new Intent(Main.this, Zil.class)); Veri.isaretle(Main.this, z.key, true); ciz(); } });
    }
    if (sira.isEmpty()) { List<Plan.Doz> yarin = Plan.gunluk(il, now, 1); if (!yarin.isEmpty()) { yazi(kok, "YARIN", 22, SOLUK, true); sirala(yarin); } }
    else { yazi(kok, "SIRADA", 22, SOLUK, true); sirala(sira); }
    if (!tamam.isEmpty()) yazi(kok, "VERİLENLER", 22, SOLUK, true);
    for (final Plan.Doz z : tamam) {
      ViewGroup k = kutu(0xffe2f3e8); yazi(k, "✓ " + z.ad, 23, YESIL, true); yazi(k, "Verildi: " + new SimpleDateFormat("HH:mm", tr).format(new Date(log.optLong(z.key))) + "   (yanlışsa buraya basın)", 18, YAZI, false);
      k.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { sor(z.ad + " verilmedi mi?", "Verilmedi", new Runnable() { public void run() { Veri.isaretle(Main.this, z.key, false); ciz(); } }); } });
    }
    LinearSpace();
    dugme(kok, "İlaç ve saat ayarları", GRI, YAZI, new View.OnClickListener() { public void onClick(View v) { startActivity(new Intent(Main.this, Ayar.class)); } });
    final View s = (View) kok.getParent().getParent(); s.post(new Runnable() { public void run() { s.scrollTo(0, y); } });
  }
  void LinearSpace() { kok.addView(new View(this), new android.widget.LinearLayout.LayoutParams(-1, dp(30))); }
  void sirala(List<Plan.Doz> l) {
    String son = ""; ViewGroup k = null;
    for (Plan.Doz z : l) { if (!z.saat.equals(son)) { k = kutu(GRI); yazi(k, z.saat, 30, YAZI, true); son = z.saat; } yazi(k, z.ad, 22, YAZI, false); }
  }
  /** Eksik izin varsa true; iste=true ise sıradaki eksik izni ister. */
  boolean izin(boolean iste) {
    NotificationManager nm = getSystemService(NotificationManager.class); Uri u = Uri.parse("package:" + getPackageName());
    if (!nm.areNotificationsEnabled()) {
      if (iste) { boolean ilk = !Veri.p(this).getBoolean("soruldu", false); Veri.p(this).edit().putBoolean("soruldu", true).apply();
        if (Build.VERSION.SDK_INT >= 33 && (ilk || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        else ac(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())); }
      return true;
    }
    if (Build.VERSION.SDK_INT >= 31 && !getSystemService(AlarmManager.class).canScheduleExactAlarms()) { if (iste) ac(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, u)); return true; }
    if (Build.VERSION.SDK_INT >= 34 && !nm.canUseFullScreenIntent()) { if (iste) ac(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, u)); return true; }
    if (!getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName())) { if (iste) ac(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, u)); return true; }
    return false;
  }
  void ac(Intent i) { try { startActivity(i); } catch (ActivityNotFoundException e) { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } }
}
