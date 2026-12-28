package tr.ilac.takip;
import android.content.*;
import android.view.*;
import org.json.*;
/** Ayar ekranı: ilaç listesi. */
public class Ayar extends Ekran {
  protected void onResume() {
    super.onResume(); sayfa("İlaç ve saat ayarları"); JSONArray a = Veri.ilaclar(this);
    dugme(kok, "< İlaç ekranına dön", GRI, YAZI, new View.OnClickListener() { public void onClick(View v) { finish(); } });
    for (int i = 0; i < a.length(); i++) {
      final JSONObject m = a.optJSONObject(i); JSONArray s = m.optJSONArray("saatler"); String t = ""; for (int j = 0; j < s.length(); j++) t += (j > 0 ? "  ve  " : "") + s.optJSONObject(j).optString("t");
      ViewGroup k = kutu(GRI); yazi(k, m.optString("ad"), 24, YAZI, true); yazi(k, "Saat " + t, 23, YAZI, false); yazi(k, m.optString("doz").length() > 0 ? m.optString("doz") : "Miktar yazılmadı", 20, m.optString("doz").length() > 0 ? YAZI : KIRMIZI, false);
      dugme(k, "Değiştir", MOR, -1, new View.OnClickListener() { public void onClick(View v) { git(m.optString("id")); } });
    }
    dugme(kok, "+ Yeni ilaç ekle", YESIL, -1, new View.OnClickListener() { public void onClick(View v) { git(""); } });
  }
  void git(String id) { startActivity(new Intent(this, Duzenle.class).putExtra("id", id)); }
}
