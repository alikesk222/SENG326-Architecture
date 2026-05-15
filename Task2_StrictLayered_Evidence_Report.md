# SENG 326 Task 2 Raporu (Kanıt Odaklı)

## 1) Kapsam ve Güvenilirlik İlkesi

Bu çalışma Checkstyle 13.2.0 üzerinde yapılmıştır.

Kapsam:
- Hedef alan: checks.metrics ve checks.sizes
- Hedef stil: Strict Layered Architecture
- Kanıt yöntemi: Doğrudan komut çıktıları, test logları, jdeps çıktıları, dosya hash manifesti

Uydurma veri kullanılmamıştır.
Bu rapordaki tüm sayılar ve bulgular, bu çalışma sırasında üretilen dosyalardan alınmıştır.

## 2) Adım Adım Yapılanlar

### Adım 1: Repo ve hedef paketlerin doğrulanması

Çıkarılan temel bilgiler:
- Repo yolu doğrulandı
- Commit kısa kimliği: 4dd3be899e
- Hedef paket sınıfları listelendi
- Mimari test sınıfı bulundu: SENG326LayeredArchitectureTest.java

Kanıt kaynakları:
- evidence klasörü dışı terminal çıktıları (oturum logu)

### Adım 2: İlk baseline denemesi ve gerçek blokajın tespiti

Aşağıdaki komutlar ilk denemede başarısız oldu:
- mvnw -q -DskipTests test-compile
- mvnw -q -Dtest=com.puppycrawl.tools.checkstyle.internal.SENG326LayeredArchitectureTest test

Gerçek hata:
- exec-maven-plugin çalışırken org.jacoco.agent.rt.internal_29a6edd.Offline sınıfı bulunamadı

Kanıt dosyaları:
- /Users/aldn/Desktop/architecture/evidence_task2/01_test_compile.txt
- /Users/aldn/Desktop/architecture/evidence_task2/02_archunit_test.txt

### Adım 3: Blokajın çözülmesi (kanıtlı)

Aşağıdaki sırayla tekrar çalıştırıldı:
1. mvnw -q -Djacoco.skip=true clean
2. mvnw -q -Djacoco.skip=true -DskipTests test-compile

Sonuç:
- clean: başarılı
- test-compile: başarılı

Kanıt dosyaları:
- /Users/aldn/Desktop/architecture/evidence_task2/05_clean_jacoco_skip.txt
- /Users/aldn/Desktop/architecture/evidence_task2/06_test_compile_after_clean.txt

### Adım 4: Mimari testlerin çalıştırılması

Komut:
- mvnw -q -Djacoco.skip=true -Dtest=com.puppycrawl.tools.checkstyle.internal.SENG326LayeredArchitectureTest test

Sonuç:
- Komut başarılı (exit code 0)
- Mimari ihlal raporları üretildi

Önemli bulgular:
- api -> utils ihlali: 8
- utils -> checks ihlali: 24

Kanıt dosyası:
- /Users/aldn/Desktop/architecture/evidence_task2/07_archunit_after_clean.txt

### Adım 5: Hedef paket bağımlılıklarının jdeps ile çıkarılması

Komut:
- jdeps -verbose:package target/checkstyle-13.2.0.jar

Hedef filtre bulguları:
- checks.metrics -> root, api, utils
- checks.sizes -> root, api, checks.naming, utils

Kanıt dosyaları:
- /Users/aldn/Desktop/architecture/evidence_task2/03_jdeps_metrics_sizes.txt
- /Users/aldn/Desktop/architecture/evidence_task2/03a_jdeps_full_head.txt

### Adım 6: Kod değişikliği (kanıtı güçlendirmek için)

Dosya:
- src/test/java/com/puppycrawl/tools/checkstyle/internal/SENG326LayeredArchitectureTest.java

Eklenen yeni testler:
- SENG326-10: checks.metrics -> root bağımlılıklarını sayısal raporlama
- SENG326-11: checks.sizes -> root bağımlılıklarını sayısal raporlama

Doğrulama:
- Test sınıfı tekrar çalıştırıldı, başarılı
- Yeni ihlal sayıları üretildi:
  - metrics -> root: 5
  - sizes -> root: 10

Kanıt dosyası:
- /Users/aldn/Desktop/architecture/evidence_task2/08_archunit_with_new_tests.txt

Satır kanıtı:
- Yeni test başlangıçları: satır 298 ve 319

### Adım 7: Strict Layered için gerçek kod refactoru (metrics/sizes)

Hedef:
- checks.metrics ve checks.sizes paketlerinden root katmanına olan annotation import bağımlılığını kaldırmak

Yapılan değişiklik:
- metrics/sizes içindeki aşağıdaki importlar api katmanına taşındı:
  - com.puppycrawl.tools.checkstyle.FileStatefulCheck
  - com.puppycrawl.tools.checkstyle.StatelessCheck
- api paketine iki yeni annotation eklendi:
  - com.puppycrawl.tools.checkstyle.api.FileStatefulCheck
  - com.puppycrawl.tools.checkstyle.api.StatelessCheck

Refactor kapsamı (değişen dosya sayısı):
- metrics: 5 dosya
- sizes: 10 dosya

Kanıt dosyası (old/new diff):
- /Users/aldn/Desktop/architecture/evidence_task2/13_refactor_diff_metrics_sizes.txt

Yeni eklenen dosyalar kanıtı:
- /Users/aldn/Desktop/architecture/evidence_task2/14_new_api_stateless_annotation.txt
- /Users/aldn/Desktop/architecture/evidence_task2/15_new_api_filestateful_annotation.txt

### Adım 8: Refactor sonrası doğrulama

Komutlar:
- mvnw -q -Djacoco.skip=true -DskipTests test-compile
- mvnw -q -Djacoco.skip=true -Dtest=com.puppycrawl.tools.checkstyle.internal.SENG326LayeredArchitectureTest test
- jdeps -verbose:package target/classes

Sonuç:
- test-compile: başarılı
- ArchUnit test komutu: başarılı
- jdeps çıktısı: metrics/sizes -> root bağımlılığı kaldırılmış

Refactor sonrası önemli bulgular:
- api -> utils ihlali: 8 (değişmedi)
- utils -> checks ihlali: 24 (değişmedi)
- metrics -> root ihlali: 0 (önce 5)
- sizes -> root ihlali: 0 (önce 10)

Kanıt dosyaları:
- /Users/aldn/Desktop/architecture/evidence_task2/10_test_compile_after_refactor.txt
- /Users/aldn/Desktop/architecture/evidence_task2/11_archunit_after_refactor.txt
- /Users/aldn/Desktop/architecture/evidence_task2/12_jdeps_metrics_sizes_after_refactor.txt

## 3) Eski Kod / Yeni Kod / Neden

### 3.1 Eski hali (özet)

Eski durumda test dosyası task2PackagesUseApiContracts metodundan sonra kapanıyordu.
Yani metrics ve sizes için root pakete doğrudan bağımlılık sayımı yapan ayrı raporlama testleri yoktu.

### 3.2 Yeni hali (özet)

Aynı dosyaya iki yeni test eklendi:
- checksMetricsMustNotDependOnRootPackage_KnownViolation
- checksSizesMustNotDependOnRootPackage_KnownViolation

Bu testler:
- noClasses().should().dependOnClassesThat().resideInAPackage(ROOT_PKG) kuralını evaluate eder
- Assertion ile kırmak yerine EvaluationResult üzerinden ihlal detaylarını yazdırır
- Böylece mimari durum kanıtı log olarak saklanır

### 3.3 Neden değiştirildi

Amaç kodu kozmetik olarak değiştirmek değil, ölçülebilir mimari kanıt üretmekti.

Neden gerekli:
- Strict layered değerlendirmesinde hedef paketlerin root bağımlılıkları açıkça sayılmalı
- Önceki test seti daha çok genel ihlalleri raporluyordu
- Task 2 raporu için hedef paket odaklı sayısal kanıt gerekiyordu

## 4) Mevcut Mimari Kanıt Özeti

### 4.1 Hedef paket bağımlılık özeti

checks.metrics bağımlılıkları (iç paket):
- com.puppycrawl.tools.checkstyle.api
- com.puppycrawl.tools.checkstyle.utils

checks.sizes bağımlılıkları (iç paket):
- com.puppycrawl.tools.checkstyle.api
- com.puppycrawl.tools.checkstyle.checks.naming
- com.puppycrawl.tools.checkstyle.utils

### 4.2 Mimari ihlal sayıları

ArchUnit loglarından:
- api -> utils: 8
- utils -> checks: 24
- metrics -> root: 0
- sizes -> root: 0

Not:
- metrics/sizes için root bağımlılığı state annotation importlarından geliyordu ve refactor ile kaldırıldı

## 5) Diyagram Kanıtları (mevcut üretimler)

Aşağıdaki dosyalar çalışma alanında mevcut:
- diagrams/strict_layered_diagram.png
- diagrams/layered_architecture.dot
- diagrams/package_dependency_graph.png
- diagrams/package_deps.dot
- diagrams/dependency_matrix.png
- diagrams/Metrics_Sizes_Detailed.png
- diagrams/Checkstyle_Core_UML.png
- diagrams/System_Context.png
- diagrams/Logical_Grouping.png

## 6) Unutulanlar Kontrol Listesi

Aşağıdakiler genelde unutulur, bu çalışmada özellikle işaretlenmiştir:

- Eski kod / yeni kod / neden üçlüsü
  - Durum: Eklendi

- Başarısız komutların da kanıt olarak saklanması
  - Durum: Eklendi (01, 02, 04)

- Build blokaj kök nedeninin açık yazılması
  - Durum: Eklendi (JaCoCo Offline sınıfı)

- Sadece genel değil hedef paket bazlı ihlal sayıları
  - Durum: Eklendi (SENG326-10 ve SENG326-11)

- Komutların tekrar üretilebilir olması
  - Durum: Eklendi (bu raporda adım adım)

- Ham kanıt bütünlük kontrolü (hash)
  - Durum: Eklendi

## 7) Kanıt Dosyaları Envanteri

Klasör:
- /Users/aldn/Desktop/architecture/evidence_task2

Dosyalar:
- 01_test_compile.txt
- 02_archunit_test.txt
- 03_jdeps_metrics_sizes.txt
- 03a_jdeps_full_head.txt
- 04_test_compile_jacoco_skip.txt
- 05_clean_jacoco_skip.txt
- 06_test_compile_after_clean.txt
- 07_archunit_after_clean.txt
- 08_archunit_with_new_tests.txt
- 10_test_compile_after_refactor.txt
- 11_archunit_after_refactor.txt
- 12_jdeps_metrics_sizes_after_refactor.txt
- 12a_jdeps_head_after_refactor.txt
- 13_refactor_diff_metrics_sizes.txt
- 14_new_api_stateless_annotation.txt
- 15_new_api_filestateful_annotation.txt
- 99_hash_manifest.txt

Hash manifest:
- /Users/aldn/Desktop/architecture/evidence_task2/99_hash_manifest.txt

## 8) Bu Aşamadaki Sonuç

Bu iterasyonda tamamlananlar:
- Kanıt üretim hattı çalıştırıldı
- Blokaj tespit edildi ve çözüldü
- Hedef paketler için ölçülebilir mimari ihlal testleri eklendi
- Hedef paketlerde gerçek kod refactoru uygulandı
- metrics/sizes -> root ihlali 0'a indirildi
- Tüm bulgular ham çıktı dosyalarına kaydedildi

Bir sonraki mantıklı adım:
- Kalan büyük ihlaller (api -> utils ve utils -> checks) için ikinci faz refactor planı çıkarmak
