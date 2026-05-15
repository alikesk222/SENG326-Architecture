# Task 2 — Required Screenshots (Manuel Eklenecekler)

Bu klasöre aşağıdaki ekran görüntülerini kaydet.
Her birinin neden gerekli olduğu ve nasıl alınacağı açıklanmıştır.

---

## SS-01 — IntelliJ: Proje Paket Yapısı (4 Katmanı Gösteriyor)

**Ne göstermeli:**
- Sol panelde (Project view) açık proje ağacı
- Şu paketler görünür olmalı:
  - `com.puppycrawl.tools.checkstyle` (root — L1/L2)
  - `com.puppycrawl.tools.checkstyle.api` (L3)
  - `com.puppycrawl.tools.checkstyle.utils` (L3)
  - `com.puppycrawl.tools.checkstyle.checks.metrics` (L4)
  - `com.puppycrawl.tools.checkstyle.checks.sizes` (L4)
- Yeni dosyalar görünür olmalı: `api/AccessModifierOption.java`, `api/FileStatefulCheck.java`,
  `api/StatelessCheck.java`, `api/ApiUtil.java`

**Nasıl alınır:**
1. IntelliJ'de projeyi aç: `checkstyle-13.2.0/`
2. Sol panelde "Project" sekmesini aç
3. Yukarıdaki paketleri genişlet
4. Screenshot al (Cmd+Shift+4 Mac)

**Dosya adı:** `SS-01_intellij_package_structure.png`
**Raporda kullanım:** Bölüm 2 (Dört Katman Tanımı) yanına

---

## SS-02 — IntelliJ: ArchUnit Test Sonuçları (14/14 Yeşil)

**Ne göstermeli:**
- IntelliJ test runner paneli
- `SENG326LayeredArchitectureTest` sınıfı altında 14 test
- Hepsi yeşil checkmark
- Özellikle `SENG326-12`, `SENG326-13`, `SENG326-14` görünür olmalı
- Sağ alt köşede "Tests passed: 14" yazısı

**Nasıl alınır:**
1. IntelliJ'de `SENG326LayeredArchitectureTest.java` aç
2. Sınıf adının yanındaki yeşil ▶️ butonuna tıkla ve "Run" seç
3. Test runner paneli açılınca screenshot al

**Dosya adı:** `SS-02_intellij_archunit_all_pass.png`
**Raporda kullanım:** Bölüm 6 (ArchUnit Enforcement) altına

---

## SS-03 — Terminal: Maven Build Success Çıktısı

**Ne göstermeli:**
- Terminal ekranı
- Şu komutun çıktısı:
  ```
  ./mvnw -Djacoco.skip=true -Dtest=com.puppycrawl.tools.checkstyle.internal.SENG326LayeredArchitectureTest test
  ```
- `Tests run: 14, Failures: 0, Errors: 0, Skipped: 0` satırı görünür
- `BUILD SUCCESS` satırı görünür

**Nasıl alınır:**
1. Terminal'i aç
2. `cd /Users/aldn/Desktop/architecture/checkstyle-13.2.0`
3. Komutu çalıştır
4. Ekran çıktısını screenshot al (özellikle son 20 satır)

**Dosya adı:** `SS-03_maven_build_success.png`
**Raporda kullanım:** Bölüm 6.2 (Run Command) altına

---

## SS-04 — Terminal: jdeps Final Çıktısı (Önce/Sonra)

**Ne göstermeli (iki ekran):**

**SS-04a — Öncesi (evidence/baseline/03_jdeps_metrics_sizes.txt içeriğini oku):**
```
checks.sizes → com.puppycrawl.tools.checkstyle     ← KÖK BAĞIMLILIĞI
checks.sizes → com.puppycrawl.tools.checkstyle.checks.naming  ← NAMING BAĞIMLILIĞI
```
(Bu eski bağımlılıkları göster — bir text editor veya terminal cat ile)

**SS-04b — Sonrası:**
Terminal'de şu komutu çalıştır:
```bash
jdeps -verbose:package target/classes | grep "checks.metrics\|checks.sizes"
```
Sadece `api` ve `utils` bağımlılıkları görünmeli (naming yok, root yok).

**Dosya adı:** `SS-04a_jdeps_before.png` ve `SS-04b_jdeps_after.png`
**Raporda kullanım:** Bölüm 7 (jdeps Verification) yanına

---

## SS-05 — Structurizr C4 Diyagramı (Container View — 4 Katman)

**Ne göstermeli:**
- Structurizr'de `task2_strict_layered.dsl` yüklü
- "C4_L2_Task2_Containers_StrictLayered" view'ı açık
- 4 kutu görünür: L1, L2, L3, L4
- Oklar yalnızca aşağı yönlü (L1→L2→L3→L4)
- L4 kutusunun altına L3'ten ok çıkıyor (L4 implements L3)

**Nasıl alınır:**
```bash
docker run -it --rm -p 8080:8080 \
  -v /Users/aldn/Desktop/architecture/diagrams:/usr/local/structurizr \
  structurizr/lite
```
Tarayıcıda `http://localhost:8080` aç, Container diyagramını aç, screenshot al.

VEYA structurizr.com'a dosyayı yükle, render et, screenshot al.

**Dosya adı:** `SS-05_structurizr_container_4layers.png`
**Raporda kullanım:** Bölüm 8 (C4 Diagrams) içine

---

## SS-06 — IntelliJ: RecordComponentNumberCheck.java import değişikliği

**Ne göstermeli:**
- `RecordComponentNumberCheck.java` dosyası IntelliJ'de açık
- Satır 28'de: `import com.puppycrawl.tools.checkstyle.api.AccessModifierOption;`
- Yani `api` paketinden import edildiği açıkça görünüyor (naming değil)

**Nasıl alınır:**
1. IntelliJ'de `RecordComponentNumberCheck.java` aç
2. İlk 35 satır görünür halde screenshot al

**Dosya adı:** `SS-06_record_component_import_api.png`
**Raporda kullanım:** R6 refactoring adımı yanına

---

## SS-07 — IntelliJ: api/AccessModifierOption.java yeni dosya

**Ne göstermeli:**
- `api/AccessModifierOption.java` IntelliJ'de açık
- `package com.puppycrawl.tools.checkstyle.api;` satırı görünür
- SENG 326 Task 2 açıklama yorumu görünür

**Dosya adı:** `SS-07_api_access_modifier_option.png`
**Raporda kullanım:** R6 altına

---

## Öncelik Sırası

Notuna en çok katkıda bulunacak ekranlar, öncelik sırasıyla:

1. **SS-02** — IntelliJ yeşil testler (en güçlü kanıt)
2. **SS-03** — Maven BUILD SUCCESS terminal çıktısı
3. **SS-04b** — jdeps final çıktısı (sadece api+utils)
4. **SS-05** — Structurizr C4 4-katman diyagramı
5. **SS-01** — IntelliJ paket yapısı
6. **SS-04a** — jdeps başlangıç çıktısı (ihlalleri gösteren)
7. **SS-06** — RecordComponentNumberCheck import satırı
8. **SS-07** — api/AccessModifierOption.java

---

## Notlar

- Ekran görüntülerini PNG formatında kaydet
- Çözünürlük: en az 1280x800
- Varsa, karanlık tema yerine açık tema kullan (baskıda daha iyi görünür)
- Mac'te tam ekran yerine sadece ilgili pencereyi seç (Cmd+Shift+4, sonra Space ile pencere seç)
