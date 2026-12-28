package tr.ilac.takip;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
/** Ortak büyük yazılı görünüm parçaları. */
abstract class Ekran extends Activity {
  static final int YESIL = 0xff17683f, MOR = 0xff4b2465, KIRMIZI = 0xffb3213f, GRI = 0xffeeeaf1, YAZI = 0xff20142b, SOLUK = 0xff5f5368;
  LinearLayout kok;
  int dp(int x) { return Math.round(x * getResources().getDisplayMetrics().density); }
  void sayfa(String baslik) {
    ScrollView s = new ScrollView(this); s.setFillViewport(true); s.setBackgroundColor(Color.WHITE);
    LinearLayout d = new LinearLayout(this); d.setOrientation(LinearLayout.VERTICAL);
    TextView b = new TextView(this); b.setText(baslik); b.setTextSize(28); b.setTypeface(Typeface.DEFAULT_BOLD); b.setTextColor(Color.WHITE); b.setBackgroundColor(MOR); b.setPadding(dp(18), dp(18), dp(18), dp(18));
    kok = new LinearLayout(this); kok.setOrientation(LinearLayout.VERTICAL); kok.setPadding(dp(16), dp(6), dp(16), dp(28));
    d.addView(b); d.addView(kok); s.addView(d); setContentView(s);
  }
  LinearLayout.LayoutParams lp(int ust) { LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2); l.topMargin = dp(ust); return l; }
  TextView yazi(ViewGroup g, String s, int sp, int renk, boolean kalin) {
    TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(renk); if (kalin) t.setTypeface(Typeface.DEFAULT_BOLD); g.addView(t, lp(6)); return t;
  }
  Button dugme(ViewGroup g, String s, int zemin, int renk, View.OnClickListener o) {
    Button b = new Button(this); b.setText(s); b.setAllCaps(false); b.setTextSize(23); b.setTypeface(Typeface.DEFAULT_BOLD); b.setTextColor(renk); b.setMinHeight(dp(68)); b.setStateListAnimator(null); b.setPadding(dp(12), dp(10), dp(12), dp(10));
    GradientDrawable z = new GradientDrawable(); z.setColor(zemin); z.setCornerRadius(dp(14)); b.setBackground(z); b.setOnClickListener(o); g.addView(b, lp(10)); return b;
  }
  LinearLayout kutu(int zemin) {
    LinearLayout k = new LinearLayout(this); k.setOrientation(LinearLayout.VERTICAL); k.setPadding(dp(16), dp(10), dp(16), dp(16));
    GradientDrawable z = new GradientDrawable(); z.setColor(zemin); z.setCornerRadius(dp(18)); k.setBackground(z); kok.addView(k, lp(12)); return k;
  }
  void sor(String soru, String evet, final Runnable r) {
    AlertDialog a = new AlertDialog.Builder(this).setMessage(soru).setPositiveButton(evet, new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) { r.run(); } }).setNegativeButton("Hayır", null).create();
    a.show(); TextView m = a.findViewById(android.R.id.message); if (m != null) m.setTextSize(23);
    a.getButton(-1).setTextSize(22); a.getButton(-2).setTextSize(22);
  }
  void ilac(ViewGroup k, Plan.Doz z) {
    yazi(k, z.ad, 27, YAZI, true); yazi(k, z.doz.length() > 0 ? z.doz : "Miktarı reçeteden bakın", 21, YAZI, false);
    if (z.not.length() > 0) yazi(k, z.not, 21, KIRMIZI, true);
  }
}
