# Task 2 — Eksik veya Sorunlu Görülen Noktalar

Aşağıdaki tespitler `task2.txt` gereksinimlerine ve `task2-documents/` klasörünün
tüm dosyalarının incelenmesine dayanmaktadır.
Hiçbir dosyada değişiklik yapılmamıştır.

---

## KRİTİK — Puan kaybına yol açabilir

---

### 1. Part B tamamen eksik

**Task2.txt'in istediği:**
> "Part B: Repeat the same experiments from Task 1 Part B for your **refactored** application.
> Compare the results with those in Task 1 Part B.
> **Plot both sets of results on one graph.**
> Analyze in terms of: performance and scalability, Impact of refactoring, bottlenecks.
> Report Part B: Analysis with respect to original and refactored architectures,
> What would you do differently, Lessons Learned."

**Mevcut durum:**
- `SENG326_Task2_FINAL_REPORT.md` (1405 satır, 16 bölüm) içinde Part B ile ilgili **hiçbir bölüm yok**.
- `SENG326_Task2_StrictLayered_Report.md` içinde de Part B yok.
- `partB/partB_results.csv` sadece **Task 1** ölçümlerini içeriyor (orijinal Checkstyle + 4 proje).
  Refactored Checkstyle üzerinde çalıştırılmış ölçüm hiç yok.
- `diagrams/partB_performance.png` ve `partB_performance_final.png` de Task 1 verisi.
- ATAM bölümünde "NR-04: Zero runtime performance change — confirmed by prior benchmarking
  in Task 1 Part B" yazıyor — bu bir iddia, gerçek deney değil.
- Hoca aynı deneyin **refactored uygulama** üzerinde tekrar yapılmasını, Task 1 ile
  **tek grafikte** karşılaştırılmasını istiyor. Bu tamamen yapılmamış.

---

### 2. Pre/Post Checkstyle çalıştırma kanıtı eksik

**Task2.txt'in istediği:**
> "You must show an execution of **pre and post refactoring** using a file with multiple
> violations including **all metrics and size violations**."

**Mevcut durum:**
- `evidence/` klasörünün tüm dosyaları ArchUnit test çıktısı veya `jdeps` bağımlılık analizi.
  Bunlar mimari analiz araçları; Checkstyle'ın kendi violation çıktısı değil.
- `java -jar checkstyle.jar -c config.xml TestFile.java` gibi bir komutla, metrics+sizes
  ihlalleri içeren bir Java dosyasına uygulanmış Checkstyle çıktısı **yok**.
- `evidence/baseline/02_archunit_test.txt` zaten bir JaCoCo hatası içeriyor — başarılı
  bir pre-refactoring Checkstyle çalıştırması değil.
- Task, testing bölümünde ayrıca şunu istiyor:
  > "Demonstrate that all Metrics and Size Violations checks execute correctly and that
  > violations match the original Checkstyle output."
  Bunun için de somut çıktı kanıtı yok.

---

### 3. Sequence diagram yok

**Task2.txt'in istediği:**
> "How the metrics and size violation checks were implemented in the **original architecture
> (sequence diagrams)** in comparison to the refactored architecture."
> Ayrıca: "Show how the metrics and size violation checks are implemented in the refactored
> architecture: ... **Sequence diagrams**"

**Mevcut durum:**
- Final raporda "sequence" kelimesi hiç geçmiyor.
- `diagrams/` klasöründe `Pipe_Filter_Sequence.png` var ama bu Task 1'e ait ve genel akışı
  gösteriyor; metrics/sizes için öncesi/sonrası karşılaştırmalı sequence diagram değil.
- PlantUML, Mermaid veya başka formatta sequence diagram dosyası da yok.

---

## ÖNEMLİ — Submission / format sorunları

---

### 4. Ekran görüntüleri rapora eklenmemiş; 2 screenshot eksik

**Mevcut durum:**
- `screenshots-TO-ADD/` klasöründe 7 PNG dosyası var (`01`–`07`).
- `SENG326_Task2_FINAL_REPORT.md` Appendix D'de bu 8 screenshotun nereye ekleneceği
  belirtilmiş ama sadece placeholder tablo var; görseller rapora gömülmemiş.
- `.docx` dosyasında eklenmiş olabilir — kesin bilinmiyor (boyut 379KB, makul).
- `README_SCREENSHOTS.md`'e göre **8 screenshot** gerekli, ama klasörde sadece 7 var:

| Gerekli | Klasörde Var mı? |
|---------|-----------------|
| SS-01: IntelliJ proje paket yapısı (4 katman görünür) | **YOK** |
| SS-02: IntelliJ 14 test — hepsi yeşil | **YOK** |
| SS-03: Terminal Maven BUILD SUCCESS | ✅ `01_maven_build_success.png` |
| SS-04a: jdeps baseline (ihlaller) | ✅ `03_jdeps_baseline_violations.png` |
| SS-04b: jdeps final (sadece api+utils) | ✅ `02_jdeps_final_clean.png` |
| SS-05: Structurizr 4-katman diyagramı | ✅ `07_strict_layered_architecture_diagram.png` |
| SS-06: RecordComponentNumberCheck import satırı | ✅ `05_record_component_imports.png` |
| SS-07: api/AccessModifierOption.java dosyası | ✅ `06_api_access_modifier_option.png` |
| SS-08: SENG326-12 test kodu IDE'de | ✅ `04_seng326_12_enforcing_test.png` |

Eksik olan 2 screenshot (SS-01, SS-02) README'de "en güçlü kanıt" olarak işaretlenmiş.

---

### 5. PDF rapor yok

**Task2.txt'in istediği:**
> "Submit: a ZIP file containing (1) the final report in **non-protected pdf file**"

- `task2-documents/report/` klasöründe sadece `.docx` ve `.md` var. PDF yok.
- `.docx` dosyası password-korumalı değilse PDF'e export edilmesi gerekiyor.

---

### 6. ZIP dosyası yok

- Teslim için gerekli, grup adıyla isimlendirilmiş ZIP henüz oluşturulmamış.
- ZIP içinde olması gerekenler:
  1. Non-protected PDF rapor
  2. Java kaynak kod dosyaları (refactoring'in nerede yapıldığını gösteren)

---

## KÜÇÜK / DİKKAT EDİLMESİ GEREKEN

---

### 7. Metin formatı zorunluluğu (sadece screenshot kabul edilmiyor)

**Task2.txt (Türkçe bölüm):**
> "Tüm kodlar ve diğer içerikler de metin formatında olmalıdır; yani yalnızca
> resim/ekran görüntüsü kabul edilmeyecektir."

- ArchUnit ve jdeps çıktıları metin dosyası olarak mevcut → bu kısım OK.
- Ancak Pre/Post Checkstyle çalıştırma kanıtı (madde 2) hiç yok — sadece
  screenshot eklenmiş olsa kabul edilmeyeceğinden metin çıktısı da gerekli.

---

## ÖZET TABLO

| # | Sorun | Ağırlık |
|---|-------|---------|
| 1 | Part B (performance karşılaştırması + tek grafik) raporda yok | **KRİTİK** |
| 2 | Pre/Post Checkstyle çalıştırma kanıtı (violation output) yok | **KRİTİK** |
| 3 | Sequence diagram yok (orijinal ve refactored karşılaştırması) | **KRİTİK** |
| 4 | 2 screenshot eksik (SS-01 IntelliJ paket yapısı, SS-02 14 yeşil test); geri 7 screenshot rapora gömülmemiş | **ÖNEMLİ** |
| 5 | PDF rapor yok | **ÖNEMLİ** |
| 6 | ZIP dosyası yok | **ÖNEMLİ** |
| 7 | Pre/Post kanıtı metin formatında da olmalı | KÜÇÜK |
