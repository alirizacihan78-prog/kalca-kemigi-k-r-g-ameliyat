package tr.ilac.takip;
import android.app.*;
import android.content.*;
import java.io.*;
import java.util.*;
import org.json.*;
/** Kayıtlar (yalnız bu telefonda) ve alarm kurma. */
class Veri {
  static long kayma = 0; // yalnız deneme için
  static long simdi() { return System.currentTimeMillis() + kayma; }
  static SharedPreferences p(Context c) { return c.createDeviceProtectedStorageContext().getSharedPreferences("ilac", 0); }
  static JSONObject nesne(Context c, String k) { try { return new JSONObject(p(c).getString(k, "{}")); } catch (JSONException e) { return new JSONObject(); } }
  static JSONArray ilaclar(Context c) {
    String s = p(c).getString("ilaclar", null);
    if (s == null) { s = ilk(c); p(c).edit().putString("ilaclar", s).commit(); }
    try { return new JSONArray(s); } catch (JSONException e) { return new JSONArray(); }
  }
  /** İlk açılışta varsa hazır listeyi yükler; geçmiş saatler için uyarmaz. */
  static String ilk(Context c) {
    try {
      InputStream in = c.getAssets().open("ilaclar.json"); ByteArrayOutputStream b = new ByteArrayOutputStream(); int n; byte[] t = new byte[4096];
      while ((n = in.read(t)) > 0) b.write(t, 0, n); in.close();
      JSONArray a = new JSONArray(b.toString("UTF-8")); long now = Veri.simdi();
      for (int i = 0; i < a.length(); i++) { JSONArray s = a.getJSONObject(i).getJSONArray("saatler"); for (int j = 0; j < s.length(); j++) s.getJSONObject(j).put("from", now); }
      return a.toString();
    } catch (Exception e) { return "[]"; }
  }
  static void ilacYaz(Context c, JSONArray a) { p(c).edit().putString("ilaclar", a.toString()).commit(); kur(c); }
  static void isaretle(Context c, String key, boolean verildi) {
    JSONObject l = nesne(c, "log");
    try { if (verildi) l.put(key, Veri.simdi()); else l.remove(key); } catch (JSONException e) { }
    eskiSil(l, 60); p(c).edit().putString("log", l.toString()).commit(); kur(c);
  }
  static void eskiSil(JSONObject o, int gun) {
    String sinir = Plan.tarih(Plan.gun(Veri.simdi(), -gun)); List<String> sil = new ArrayList<String>();
    for (Iterator<String> i = o.keys(); i.hasNext();) { String k = i.next(); if (k.compareTo(sinir) < 0) sil.add(k); }
    for (String k : sil) o.remove(k);
  }
  static List<Plan.Doz> bekleyen(Context c) { return Plan.bekleyen(ilaclar(c), nesne(c, "log"), Veri.simdi()); }
  static void ertele(Context c) {
    JSONObject e = nesne(c, "ertele"); eskiSil(e, 3);
    try { for (Plan.Doz z : bekleyen(c)) e.put(z.key, Veri.simdi() + Plan.TEKRAR); } catch (JSONException x) { }
    p(c).edit().putString("ertele", e.toString()).commit(); kur(c);
  }
  static void kur(Context c) {
    AlarmManager am = c.getSystemService(AlarmManager.class);
    PendingIntent pi = PendingIntent.getBroadcast(c, 1, new Intent(c, Alarm.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    long t = Plan.sonraki(ilaclar(c), nesne(c, "log"), nesne(c, "ertele"), Veri.simdi());
    am.cancel(pi); if (t == 0) return;
    PendingIntent ac = PendingIntent.getActivity(c, 2, new Intent(c, Main.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    try { am.setAlarmClock(new AlarmManager.AlarmClockInfo(t, ac), pi); }
    catch (SecurityException e) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi); }
  }
}
