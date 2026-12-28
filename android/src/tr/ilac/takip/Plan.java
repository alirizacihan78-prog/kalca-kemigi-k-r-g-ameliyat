package tr.ilac.takip;
import java.util.*;
import org.json.*;
/** Ne zaman hangi ilaç: Android'e bağlı olmayan hesap. */
public class Plan {
  public static final long DK = 60000L, PENCERE = 60 * DK, TEKRAR = 10 * DK;
  public static class Doz { public String key, ad, doz, not, saat; public long at; }
  static Calendar gun(long now, int ek) {
    Calendar c = Calendar.getInstance(); c.setTimeInMillis(now); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
    c.set(Calendar.HOUR_OF_DAY, 12); c.set(Calendar.MINUTE, 0); c.add(Calendar.DATE, ek); return c;
  }
  public static String tarih(Calendar c) { return String.format(Locale.US, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DATE)); }
  /** Bir günün dozları, saat sırasıyla. "from" öncesindeki dozlar hiç sayılmaz. */
  public static List<Doz> gunluk(JSONArray ilaclar, long now, int ek) {
    List<Doz> r = new ArrayList<Doz>(); Calendar g = gun(now, ek); String d = tarih(g);
    for (int i = 0; i < ilaclar.length(); i++) {
      JSONObject m = ilaclar.optJSONObject(i); String bitis = m.optString("bitis", "");
      if (bitis.length() > 0 && d.compareTo(bitis) > 0) continue;
      JSONArray s = m.optJSONArray("saatler");
      for (int j = 0; s != null && j < s.length(); j++) {
        JSONObject x = s.optJSONObject(j); String t = x.optString("t"); Calendar c = (Calendar) g.clone();
        c.set(Calendar.HOUR_OF_DAY, Integer.parseInt(t.substring(0, 2))); c.set(Calendar.MINUTE, Integer.parseInt(t.substring(3)));
        if (c.getTimeInMillis() < x.optLong("from")) continue;
        Doz z = new Doz(); z.key = d + "_" + m.optString("id") + "_" + x.optString("id"); z.ad = m.optString("ad"); z.doz = m.optString("doz"); z.not = m.optString("not"); z.saat = t; z.at = c.getTimeInMillis(); r.add(z);
      }
    }
    Collections.sort(r, new Comparator<Doz>() { public int compare(Doz a, Doz b) { return a.at < b.at ? -1 : a.at > b.at ? 1 : 0; } });
    return r;
  }
  /** Şu an verilmesi beklenenler: saati gelmiş, bir saati geçmemiş, işaretlenmemiş. */
  public static List<Doz> bekleyen(JSONArray il, JSONObject log, long now) {
    List<Doz> r = new ArrayList<Doz>();
    for (int g = -1; g <= 0; g++) for (Doz z : gunluk(il, now, g)) if (!log.has(z.key) && z.at <= now && now - z.at <= PENCERE) r.add(z);
    return r;
  }
  /** Sıradaki çalma anı; yoksa 0. */
  public static long sonraki(JSONArray il, JSONObject log, JSONObject ertele, long now) {
    long en = 0;
    for (Doz z : bekleyen(il, log, now)) { long t = Math.max(ertele.optLong(z.key, now), now); if (t - z.at <= PENCERE && (en == 0 || t < en)) en = t; }
    for (int g = 0; g <= 8; g++) for (Doz z : gunluk(il, now, g)) if (z.at > now && !log.has(z.key) && (en == 0 || z.at < en)) en = z.at;
    return en;
  }
}
