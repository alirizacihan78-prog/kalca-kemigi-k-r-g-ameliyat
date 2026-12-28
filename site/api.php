<?php
// İlaç Saati sunucusu (PHP 7.3+; openssl ve curl). Kayıtlar veri/ klasöründe, tarayıcıdan okunamayan PHP dosyasında durur.
date_default_timezone_set('Europe/Istanbul');
const KLASOR = __DIR__ . '/veri';
const KORUMA = "<?php http_response_code(404); exit; ?>\n";
const PENCERE = 3600; // saati geldikten sonra bir saat boyunca uyarır
class Hata extends Exception {}

function simdi() { return defined('TEST_ZAMAN') ? TEST_ZAMAN : time(); }
function metin($v, $n) { $v = is_string($v) ? trim($v) : ''; return preg_match('/^.{0,' . $n . '}/us', $v, $m) ? $m[0] : ''; }
function oku($dosya) {
  if (!file_exists($dosya)) return null;
  $d = json_decode(substr(file_get_contents($dosya), strlen(KORUMA)), true);
  if (!is_array($d)) throw new Hata('Kayıt dosyası okunamadı');
  return $d;
}
/** Kilit altında oku, değiştir, yaz. $fn true dönerse kaydeder. */
function islem($fn) {
  if (!is_dir(KLASOR)) mkdir(KLASOR, 0750, true);
  $k = fopen(KLASOR . '/kilit.php', 'c'); flock($k, LOCK_EX);
  try {
    $dosya = KLASOR . '/veri.php'; $d = oku($dosya); $yeni = $d === null;
    if ($yeni) { $d = ['ilaclar' => ilk_liste(), 'log' => [], 'abone' => [], 'son' => [], 'cron' => 0, 'vapid' => vapid_uret()]; }
    if ($fn($d) || $yeni) {
      $yedek = KLASOR . '/yedek-' . date('Y-m-d', simdi()) . '.php';
      if (!$yeni && !file_exists($yedek)) { copy($dosya, $yedek); $h = glob(KLASOR . '/yedek-*.php'); sort($h); while (count($h) > 30) unlink(array_shift($h)); }
      $g = $dosya . '.yeni';
      if (file_put_contents($g, KORUMA . json_encode($d, JSON_UNESCAPED_UNICODE)) === false || !rename($g, $dosya)) throw new Hata('Kaydedilemedi');
    }
    return $d;
  } finally { flock($k, LOCK_UN); fclose($k); }
}
function ilk_liste() {
  $l = oku(__DIR__ . '/baslangic.php') ?: [];
  foreach ($l as &$m) foreach ($m['saatler'] as &$s) $s['from'] = simdi();
  return $l;
}

// ---------- Hangi ilaç ne zaman ----------
function gunluk($d, $ek) {
  $g = date('Y-m-d', strtotime(date('Y-m-d', simdi()) . " 12:00 $ek day")); $r = [];
  foreach ($d['ilaclar'] as $m) {
    if (!empty($m['bitis']) && $g > $m['bitis']) continue;
    foreach ($m['saatler'] as $s) {
      $at = strtotime("$g {$s['t']}"); $k = "{$g}_{$m['id']}_{$s['id']}";
      if ($at < $s['from'] && !isset($d['log'][$k])) continue;
      $r[] = ['key' => $k, 'at' => $at, 'saat' => $s['t'], 'ad' => $m['ad'], 'doz' => $m['doz'], 'not' => $m['not'], 'verildi' => isset($d['log'][$k]) ? date('H:i', $d['log'][$k]) : null];
    }
  }
  usort($r, function ($a, $b) { return $a['at'] - $b['at']; });
  return $r;
}
function bekleyen($d) {
  $n = simdi();
  return array_values(array_filter(array_merge(gunluk($d, '-1'), gunluk($d, '+0')), function ($z) use ($n) { return !$z['verildi'] && $z['at'] <= $n && $n - $z['at'] <= PENCERE; }));
}
function durum($d) {
  $n = simdi(); $bas = strtotime(date('Y-m-d', $n));
  $dun = array_values(array_filter(bekleyen($d), function ($z) use ($bas) { return $z['at'] < $bas; }));
  return ['simdi' => $n, 'bugun' => array_merge($dun, gunluk($d, '+0')), 'yarin' => gunluk($d, '+1'), 'ilaclar' => $d['ilaclar'], 'vapid' => $d['vapid']['acik'], 'kontrol' => $n - $d['cron'] < 600, 'abone' => count($d['abone'])];
}

// ---------- Bildirim (Web Push, içeriksiz: ilaç adı dışarıdaki sunuculara gitmez) ----------
function b64u($s) { return rtrim(strtr(base64_encode($s), '+/', '-_'), '='); }
function vapid_uret() {
  $k = openssl_pkey_new(['private_key_type' => OPENSSL_KEYTYPE_EC, 'curve_name' => 'prime256v1']);
  if (!$k || !openssl_pkey_export($k, $pem)) throw new Hata('Bildirim anahtarı üretilemedi');
  $e = openssl_pkey_get_details($k)['ec'];
  return ['gizli' => $pem, 'acik' => b64u("\x04" . str_pad($e['x'], 32, "\0", STR_PAD_LEFT) . str_pad($e['y'], 32, "\0", STR_PAD_LEFT))];
}
function jwt($pem, $aud) {
  $s = b64u('{"typ":"JWT","alg":"ES256"}') . '.' . b64u(json_encode(['aud' => $aud, 'exp' => time() + 43200, 'sub' => 'https://dostlarligi.com'], JSON_UNESCAPED_SLASHES));
  openssl_sign($s, $der, $pem, OPENSSL_ALGO_SHA256);
  $p = 3; $h = '';
  foreach ([0, 1] as $_) { $u = ord($der[$p]); $h .= str_pad(ltrim(substr($der, $p + 1, $u), "\0"), 32, "\0", STR_PAD_LEFT); $p += $u + 2; }
  return $s . '.' . b64u($h);
}
function adres_uygun($u) {
  if (!is_string($u) || strlen($u) > 1000) return false; $p = parse_url($u);
  return $p && ($p['scheme'] ?? '') === 'https' && !isset($p['port']) && !isset($p['user']) && preg_match('/^(fcm\.googleapis\.com|([a-z0-9-]+\.)*push\.services\.mozilla\.com|([a-z0-9-]+\.)*push\.apple\.com|([a-z0-9-]+\.)*notify\.windows\.com)$/', $p['host'] ?? '');
}
/** Gönderir; artık geçersiz olan adresleri döndürür. */
function gonder($d, $adresler) {
  $mh = curl_multi_init(); $l = []; $sil = [];
  foreach ($adresler as $u) {
    $c = curl_init($u);
    curl_setopt_array($c, [CURLOPT_POST => true, CURLOPT_POSTFIELDS => '', CURLOPT_RETURNTRANSFER => true, CURLOPT_TIMEOUT => 15,
      CURLOPT_HTTPHEADER => ['TTL: 900', 'Urgency: high', 'Content-Length: 0', 'Authorization: vapid t=' . jwt($d['vapid']['gizli'], 'https://' . parse_url($u, PHP_URL_HOST)) . ', k=' . $d['vapid']['acik']]]);
    curl_multi_add_handle($mh, $c); $l[$u] = $c;
  }
  do { curl_multi_exec($mh, $a); if ($a) curl_multi_select($mh, 1); } while ($a);
  foreach ($l as $u => $c) { if (in_array(curl_getinfo($c, CURLINFO_HTTP_CODE), [404, 410])) $sil[] = $u; curl_multi_remove_handle($mh, $c); }
  return $sil;
}
/** İlk 5 dakika her dakika, sonra 10 dakikada bir. $once: son gönderilen dakika. */
function calsin($once, $dk) { for ($i = $once + 1; $i <= $dk; $i++) if ($i < 5 || $i % 10 === 0) return true; return false; }
function cron() {
  $gerek = false;
  $d = islem(function (&$d) use (&$gerek) {
    $son = [];
    foreach (bekleyen($d) as $z) { $dk = intdiv(simdi() - $z['at'], 60); $o = $d['son'][$z['key']] ?? -1; if (calsin($o, $dk)) { $gerek = true; $o = $dk; } $son[$z['key']] = $o; }
    $yaz = $son != $d['son'] || simdi() - $d['cron'] >= 50; $d['son'] = $son; $d['cron'] = simdi(); return $yaz;
  });
  if ($gerek && $d['abone']) { $sil = gonder($d, $d['abone']); if ($sil) islem(function (&$d) use ($sil) { $d['abone'] = array_values(array_diff($d['abone'], $sil)); return true; }); }
  return $gerek;
}

// ---------- İstekler ----------
function ilac_dogrula($m, $eski) {
  $r = ['id' => $eski ? $eski['id'] : bin2hex(random_bytes(5)), 'ad' => metin($m['ad'] ?? '', 80), 'doz' => metin($m['doz'] ?? '', 80), 'not' => metin($m['not'] ?? '', 160), 'saatler' => [], 'bitis' => ''];
  if ($r['ad'] === '') throw new Hata('İlacın adını yazın');
  if (!empty($m['bitis'])) { if (!is_string($m['bitis']) || !preg_match('/^\d{4}-\d\d-\d\d$/', $m['bitis'])) throw new Hata('Son gün yanlış'); $r['bitis'] = $m['bitis']; }
  $var = []; $gorulen = []; foreach ($eski['saatler'] ?? [] as $s) $var[$s['id']] = $s;
  foreach (array_slice(is_array($m['saatler'] ?? null) ? $m['saatler'] : [], 0, 12) as $s) {
    $t = $s['t'] ?? ''; if (!is_string($t) || !preg_match('/^([01]\d|2[0-3]):[0-5]\d$/', $t)) throw new Hata('Saat yanlış');
    if (isset($gorulen[$t])) throw new Hata('Aynı saat iki kez yazılmış'); $gorulen[$t] = 1;
    $o = is_string($s['id'] ?? null) ? ($var[$s['id']] ?? null) : null; // saat değişse de "bugün verildi" bilgisi kalır
    $r['saatler'][] = $o ? ['id' => $o['id'], 't' => $t, 'from' => $o['from']] : ['id' => bin2hex(random_bytes(4)), 't' => $t, 'from' => simdi()];
  }
  if (!$r['saatler']) throw new Hata('En az bir saat girin');
  return $r;
}
function istek($i) {
  switch ($i['ad'] ?? '') {
    case 'durum': return durum(islem(function (&$d) { return false; }));
    case 'isaretle':
      return durum(islem(function (&$d) use ($i) {
        $k = $i['key'] ?? ''; $gecerli = false;
        foreach (array_merge(gunluk($d, '-1'), gunluk($d, '+0')) as $z) if ($z['key'] === $k) $gecerli = true;
        if (!$gecerli) throw new Hata('Bu ilaç listede yok, sayfayı yenileyin');
        if (!empty($i['verildi'])) { if (isset($d['log'][$k])) throw new Hata('DİKKAT: Bu ilaç zaten verilmiş, saat ' . date('H:i', $d['log'][$k]) . '. Tekrar vermeyin.'); $d['log'][$k] = simdi(); }
        else unset($d['log'][$k]);
        $sinir = date('Y-m-d', simdi() - 90 * 86400); foreach ($d['log'] as $x => $_) if ($x < $sinir) unset($d['log'][$x]);
        return true;
      }));
    case 'ilac':
      return durum(islem(function (&$d) use ($i) {
        $m = is_array($i['ilac'] ?? null) ? $i['ilac'] : [];
        foreach ($d['ilaclar'] as $n => $x) if ($x['id'] === ($m['id'] ?? null)) { $d['ilaclar'][$n] = ilac_dogrula($m, $x); return true; }
        if (!empty($m['id'])) throw new Hata('Bu ilaç silinmiş');
        if (count($d['ilaclar']) >= 60) throw new Hata('Liste dolu'); $d['ilaclar'][] = ilac_dogrula($m, null); return true;
      }));
    case 'sil':
      return durum(islem(function (&$d) use ($i) { $d['ilaclar'] = array_values(array_filter($d['ilaclar'], function ($x) use ($i) { return $x['id'] !== ($i['id'] ?? null); })); return true; }));
    case 'abone':
      $u = $i['adres'] ?? ''; if (!adres_uygun($u)) throw new Hata('Bu tarayıcı bildirim almıyor');
      return durum(islem(function (&$d) use ($u) { if (in_array($u, $d['abone'], true)) return false; $d['abone'][] = $u; $d['abone'] = array_slice($d['abone'], -30); return true; }));
    case 'dene':
      $u = $i['adres'] ?? ''; $d = islem(function (&$d) { return false; });
      if (!in_array($u, $d['abone'], true)) throw new Hata('Önce alarmı açın'); gonder($d, [$u]); return ['tamam' => true];
  }
  throw new Hata('Bilinmeyen istek');
}
if (defined('TEST')) return;
header('Content-Type: application/json; charset=utf-8'); header('Cache-Control: no-store'); header('X-Robots-Tag: noindex, nofollow');
try {
  if (PHP_SAPI === 'cli' || isset($_GET['cron'])) $r = ['caldi' => cron()];
  elseif (isset($_GET['bekleyen'])) $r = array_map(function ($z) { return $z['saat'] . ' ' . $z['ad']; }, bekleyen(islem(function (&$d) { return false; })));
  elseif ($_SERVER['REQUEST_METHOD'] === 'POST') $r = istek(json_decode(file_get_contents('php://input'), true) ?: []);
  else $r = ['calisiyor' => true];
} catch (Hata $e) { http_response_code(400); $r = ['hata' => $e->getMessage()]; }
catch (Throwable $e) { error_log($e); http_response_code(500); $r = ['hata' => 'Sunucuda sorun oldu, tekrar deneyin']; }
echo json_encode($r, JSON_UNESCAPED_UNICODE);
