package tr.ilac.takip;
import android.app.*;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;
/** Tek ilacı ekleme ve değiştirme. */
public class Duzenle extends Ekran {
  JSONObject m; EditText ad, doz, not; boolean yeni;
  protected void onCreate(Bundle b) {
    super.onCreate(b); String id = getIntent().getStringExtra("id"); if (id == null) id = "";
    try {
      JSONArray a = Veri.ilaclar(this); for (int i = 0; i < a.length(); i++) if (a.getJSONObject(i).getString("id").equals(id)) m = a.getJSONObject(i);
      yeni = m == null; if (yeni) m = new JSONObject().put("id", "i" + Veri.simdi()).put("saatler", new JSONArray());
      if (b != null) m = new JSONObject(b.getString("m"));
    } catch (JSONException e) { finish(); return; }
    ciz();
  }
  protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); al(); b.putString("m", m.toString()); }
  void koy(String k, Object v) { try { m.put(k, v); } catch (JSONException e) { } }
  void al() { if (ad == null) return; koy("ad", ad.getText().toString().trim()); koy("doz", doz.getText().toString().trim()); koy("not", not.getText().toString().trim()); }
  EditText alan(String e, String ipucu, String k) { yazi(kok, e, 22, YAZI, true); EditText t = new EditText(this); t.setTextSize(24); t.setHint(ipucu); t.setText(m.optString(k)); t.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES); t.setMinHeight(dp(60)); kok.addView(t, lp(0)); return t; }
  void ciz() {
    sayfa(yeni ? "Yeni ilaç" : "İlacı değiştir"); kok.setFocusableInTouchMode(true);
    ad = alan("İlacın adı", "Kutudaki ad", "ad"); doz = alan("Ne kadar?", "Reçetede yazan miktar", "doz"); not = alan("Not (boş olabilir)", "Aç, tok...", "not");
    yazi(kok, "Saatler (değiştirmek için basın)", 22, YAZI, true); final JSONArray s = m.optJSONArray("saatler");
    for (int i = 0; i < s.length(); i++) { final int n = i;
      dugme(kok, s.optJSONObject(i).optString("t"), 0xfffff3d1, YAZI, new View.OnClickListener() { public void onClick(View v) { saat(n); } }).setTextSize(32);
      if (s.length() > 1) dugme(kok, s.optJSONObject(i).optString("t") + " saatini sil", GRI, KIRMIZI, new View.OnClickListener() { public void onClick(View v) { sor(s.optJSONObject(n).optString("t") + " silinsin mi?", "Sil", new Runnable() { public void run() { al(); s.remove(n); ciz(); } }); } });
    }
    dugme(kok, "+ Saat ekle", GRI, YAZI, new View.OnClickListener() { public void onClick(View v) { saat(-1); } });
    yazi(kok, "Son gün", 22, YAZI, true); String b = m.optString("bitis");
    dugme(kok, b.length() > 0 ? b.substring(8) + "." + b.substring(5, 7) + "." + b.substring(0, 4) : "Bitiş yok, her gün", GRI, YAZI, new View.OnClickListener() { public void onClick(View v) { bitis(); } });
    LinearLayout bos = kutu(0); dugme(bos, "KAYDET", YESIL, -1, new View.OnClickListener() { public void onClick(View v) { kaydet(false); } });
    dugme(bos, "Vazgeç", GRI, YAZI, new View.OnClickListener() { public void onClick(View v) { finish(); } });
    if (!yeni) dugme(bos, "Bu ilacı sil", 0xfffde4e9, KIRMIZI, new View.OnClickListener() { public void onClick(View v) { sor(m.optString("ad") + " tamamen silinsin mi?", "Sil", new Runnable() { public void run() { kaydet(true); } }); } });
  }
  void saat(final int n) {
    final JSONArray s = m.optJSONArray("saatler"); String t = n < 0 ? "09:00" : s.optJSONObject(n).optString("t");
    new TimePickerDialog(this, android.R.style.Theme_Holo_Light_Dialog, new TimePickerDialog.OnTimeSetListener() { public void onTimeSet(TimePicker p, int h, int d) {
      al(); String y = String.format(Locale.US, "%02d:%02d", h, d);
      for (int i = 0; i < s.length(); i++) if (i != n && s.optJSONObject(i).optString("t").equals(y)) { uyar("Bu saat zaten var."); return; }
      try { if (n < 0) s.put(new JSONObject().put("id", "s" + Veri.simdi()).put("t", y).put("from", Veri.simdi())); else s.getJSONObject(n).put("t", y); } catch (JSONException e) { }
      ciz(); } }, Integer.parseInt(t.substring(0, 2)), Integer.parseInt(t.substring(3)), true).show();
  }
  void bitis() {
    Calendar c = Calendar.getInstance(); String b = m.optString("bitis"); if (b.length() > 0) c.set(Integer.parseInt(b.substring(0, 4)), Integer.parseInt(b.substring(5, 7)) - 1, Integer.parseInt(b.substring(8)));
    DatePickerDialog d = new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() { public void onDateSet(DatePicker p, int y, int a, int g) { al(); koy("bitis", String.format(Locale.US, "%04d-%02d-%02d", y, a + 1, g)); ciz(); } }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DATE));
    d.setButton(android.content.DialogInterface.BUTTON_NEUTRAL, "Bitiş yok", new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface x, int w) { al(); m.remove("bitis"); ciz(); } }); d.show();
  }
  void uyar(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
  void kaydet(boolean sil) {
    al(); if (!sil && m.optString("ad").length() == 0) { uyar("İlacın adını yazın."); return; } if (!sil && m.optJSONArray("saatler").length() == 0) { uyar("Saat ekleyin."); return; }
    JSONArray a = Veri.ilaclar(this), r = new JSONArray(); boolean var = false;
    for (int i = 0; i < a.length(); i++) { JSONObject x = a.optJSONObject(i); if (!x.optString("id").equals(m.optString("id"))) r.put(x); else { var = true; if (!sil) r.put(m); } }
    if (!var && !sil) r.put(m); Veri.ilacYaz(this, r); uyar(sil ? "Silindi" : "Kaydedildi"); finish();
  }
}
