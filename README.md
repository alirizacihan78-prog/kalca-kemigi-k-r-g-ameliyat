# İlaç Saati

`site/`: Telefona uygulama gibi eklenen, saati gelince bildirim gönderen sade ilaç takip sitesi (PHP, veritabanı gerekmez).

- Paket: `sh site/hazirla.sh <gizli-klasör> <yeni-dizin> [ilaclar.json]`, çıkan zip sitenin kök klasörüne açılır.
- Uygulama kapalıyken bildirim için sunucu `api.php?cron=1` adresini dakikada bir çağırmalı.
- İlaç listesi ve gizli klasör adı kişiseldir, bu depoya konmaz.
