# MC Skin Creator — Mod değişiklik günlüğü

## Sonraki sürüm

### Yenilikler
- Sitedeki dört stil, kitaplığın üstüne ve *Modeller* bölümüne eklendi: *Klasik*, *Bare Bones*, *Gradyan* ve *Gradyan +*. Ögeler, kıyafetler, modeller ve arama seçtiğiniz stile uyar.
- PNG dosyasından görünüm içe aktarma eklendi: düzenleyici açıkken dosyayı oyun penceresine bırakın ya da içe aktarma klasörüne koyun. *Görünümlerim* içinde yeni bir görünüm olarak açılır ya da mevcut görünümün üzerine katman olarak eklenir.
- İçe aktarılan görünümler 64'e 64, eski 64'e 32 biçiminde ya da bunlardan birinin büyütülmüş hâli olabilir. Düzenleyici kolların klasik mi ince mi olduğunu anlar, siz de bunu değiştirebilirsiniz.
- Katmanların üstüne, seçtiğiniz stilde bir karakteri rastgele giydiren *Rastgele* düğmesi eklendi. Düzenlediğiniz görünüm *Görünümlerim* içinde kalır, dokunmadığınız rastgele görünümün yerini ise bir sonraki alır.
- *Avatar kaydet* eklendi: görünümünüzün on altı stilde, düz ya da 3B, saydam, düz renkli ya da gradyan arka planlı kare profil resmi. İkisi hareketli GIF olarak kaydedilebilir.
- *Render kaydet* eklendi: seçtiğiniz pozda ve açıda, 1536'ya 2048 piksele kadar PNG olarak karakterin tamamı.
- *Dönen GIF kaydet* eklendi: karakteriniz olduğu yerde, döngü hâlinde döner.
- *Dönüş sayfası kaydet* eklendi: dönüşün bütün kareleri tek bir PNG'de.
- Başka bir oyuncunun görünümünü bulma eklendi: içe aktarma penceresine adını, UUID'sini ya da bir görünüm resminin adresini yazın. Görünüm *Görünümlerim* içinde yeni bir görünüm olarak açılır ya da mevcut görünümün üzerine katman olarak eklenir. Minecraft hesabınızı asla kendiliğinden değiştirmez.
- Genişliği ayarlanabilen paneller eklendi: *Kitaplık* ya da *Katmanlar* panelinin iç kenarını sürükleyerek genişliğini değiştirin, ilk genişliği için kenara çift tıklayın. *Kitaplık* satır başına daha çok ya da daha az öge gösterir ve genişlikler yeniden başlattıktan sonra korunur.
- Sitenin dokuz manzarası sahnenin *Arka plan* seçeneğine eklendi: çayır, kar, kiraz ağaçları, yağmur ormanı, kanyon, lagün, mağara, bataklık ve cehennem.
- Düz renkli *Arka plan* için renk seçici eklendi.
- Düzenleyiciye, oyun içi görünüme ve dışa aktarılan resimlere iki poz eklendi: *El sallama* ve *T pozu*.
- *Görünümlerim* içine, düzenlenen görünümü katmanları, renkleri ve ayarlarıyla proje dosyası olarak kaydeden *.json* düğmesi eklendi. Site de bu dosyayı açar.
- Burada ya da sitede kaydedilmiş bir `.json` projesini oyun penceresine bırakarak ya da içe aktarma klasöründen açma eklendi. *Görünümlerim* içinde yeni bir görünüm olur ve ögelerinden biri artık kitaplıkta yoksa size bildirilir.
- Görünümün dokusuna çizim eklendi: kalem, silgi, boya kovası, damlalık, çizgiler, dikdörtgenler ve gölgelendirme aracı; fırça boyutları, sol/sağ yansıtma ve son kullandığınız renklerle birlikte. Görünüm olarak *Doku* ya da *İkisi* seçin ve fare tekerleğiyle yakınlaştırın.
- *İkisi* görünümünde, doğrudan 3B karakterin üzerine boyama eklendi. *Yalnızca dış* ve *Yalnızca iç*, fırçayı kıyafetlerle ya da altlarındaki tenle sınırlar.
- Ögelerin, fırçanın ve *Arka plan* seçeneğinin renkleri için renk seçici eklendi: tonu göz kararı seçmek için bir kare, ana rengi değiştirmek için bir çubuk ve son kullandığınız renkler. Karakterin yanında açılır, böylece seçerken rengin görünümünüzde değiştiğini görürsünüz.
- Üst çubuğa, oyunun Arayüz Ölçeği'ne dokunmadan düzenleyiciyi büyütüp küçülten *Boyut* menüsü eklendi. *Otomatik* pencerenize uyar.
- Üst çubuğun soluna, Esc gibi düzenleyiciden çıkan *Geri* düğmesi eklendi.
- *Yeni* ile açılan *Yeni görünüm* paneli eklendi: boş bir bedenle, adını, UUID'sini ya da bir görünüm resminin adresini yazarak bir oyuncunun görünümüyle ya da *Modeller* arasından biriyle başlayın. Bir başlangıcın üzerine gelince karakterde görünür, yüklediğiniz oyuncular listede kalır. Düzenlediğiniz görünüm *Görünümlerim* içinde kalır.

### İyileştirmeler
- Katmanlar artık istediğiniz sırada durabilir, örneğin saçın altında bir şapka: artık vücut bölümüne göre gruplanmıyorlar. Kayıtlı görünümleriniz tıpatıp aynı kalır.
- Yeni bir öge ya da kıyafet artık hep en üste değil, seçili katmanın hemen üstüne gelir. Seçili katman yoksa yine en üste gelir.
- *Modeller* arasından birini seçmek artık *Görünümlerim* içinde modelin adıyla yeni bir görünüm oluşturur. Düzenlediğiniz görünüm olduğu gibi kalır.
- Katlanmış bir panel artık adını ince bir çubuk boyunca gösterir. Yeniden açmak için çubuğun herhangi bir yerine tıklayın.
- Kitaplık her ögeyi dört kez yerine bir kez gösterir ve *Modeller* açıkken düzenleyici çok daha az bellek kullanır.
- *Modeller* ya da *Görünümlerim* içinde bir görünümün üzerine gelmek artık onu katmanları yanında olacak şekilde karakterde gösterir. İkisi de artık karakterin üzerinde değil solda açılır; karakteri yine döndürüp yakınlaştırabilirsiniz.
- Metin alanları artık yapıştırılan metni kabul eder.
- Düzenleyici artık *Arka plan* seçiminizi hatırlar ve onu ana menüden de seçmenizi sağlar.
- Düzenleyiciyi okumak daha kolay: adlar, kategoriler ve ayarlar artık iki kata kadar daha büyük yazılır ve düzenleyici pencerenizle birlikte büyür.
- Kitaplığın bütün kategorileri artık iki menü yerine ögelerin yanındaki tek bir listede, bir tık uzakta.
- Opaklık, renk tonu, doygunluk ve parlaklık çubukları artık birer satır kaplar, bu da katmanlara daha çok yer bırakır. Sıfırlamak için çubuğa sağ tıklayın.
- *Kitaplık* ve *Katmanlar* panellerini boyutlandırmak için sürüklediğiniz kenarlarda artık küçük bir tutamak var. İmlecin altında büyür ve imleç çift oka dönüşür.

### Düzeltmeler
- Düzenleyicinin metin alanlarının yazdığınız her şeyi yok sayması düzeltildi: kitaplık araması, görünüm ya da dışa aktarım adı ve renk kodu. (Minecraft 26.3 ve sonrası.)
- Kitaplık aramasının sunucu yanıt verene kadar aksanlı adları bulamaması düzeltildi: `chatains` yazmak "Châtains" sonucunu hemen bulur.
- *Geri al* ve *Yinele* işlemlerinin *Katmanlar* panelini olduğu gibi bırakması düzeltildi: hemen ardından değiştirilen ayarlar ya da renkler kaybolabiliyordu.
- Bir katmanı gizledikten ya da bir kaydırıcıyı oynattıktan sonra *Geri al* düğmesinin gri kalması düzeltildi.
- Cadılar Bayramı, Noel ve Deep freeze koleksiyonlarının parçalarında, renk ayarlarındaki dokuz rengin etiket yerine `icing` ya da `web` gibi dahili bir ad göstermesi düzeltildi.
- Minecraft'ın Steve ve Alex gibi varsayılan görünümlerinin künyesinde burada yayımlanmadıklarının yazması düzeltildi.
- 500'den fazla sonuç olduğunda kitaplık aramasının bazılarını dışarıda bırakması düzeltildi.
- Fareyi bir öncekine geri götürdüğünüzde bir ögenin ya da kıyafetin ön izlemesinin kaybolması düzeltildi.
- Kitaplıkta üzerine geldiğinizde ten renginin kıyafetleri gizlemesi düzeltildi.
- Küçük pencerelerde ön izlemenin çevresindeki denetimlerin üst üste binmesi ya da eksik olması düzeltildi.
- Düzenleyici açıkken pencere yeniden boyutlandırıldığında yanlış Arayüz Ölçeği'nin geri gelmesi düzeltildi.
- Düzenleyicideki metinlerin pencerelerinin arkasından görünmesi düzeltildi, örneğin *Avatar kaydet* üzerinde *Arka plan*. (Minecraft 1.21.5 ve öncesi.)
- *Kitaplık* zaten açıkken *Katmanlar* panelindeki *+* düğmesinin hiçbir şey yapmaması düzeltildi: artık seçili katmanın üstüne boş bir çizim katmanı ekler ve üzerine çizilecek dokuyu gösterir.

## 0.6.0 — 2026-12-26

### Yenilikler
- Fabric, Quilt, NeoForge ve Forge'da Minecraft 26.4 ve 26.4.1 desteği eklendi.

### Düzeltmeler
- Ana menüden önce çıkan uyarı ekranı ile bazı Minecraft sürümlerinde modun metinlerinin ve menü düğmesinin eksik olması düzeltildi. (Forge.)
- Mod yüklenirken oyunun çökmesi düzeltildi. (Minecraft 1.20.6'da Forge.)
- Quilt'in modu yüklemeyi reddetmesi düzeltildi. (Minecraft 26.1 ve sonrası.)

## 0.5.0 — 2026-10-01

### Yenilikler
- Desteklenen her Minecraft sürümünde Quilt desteği eklendi.
- Desteklenen her Minecraft sürümünde Forge desteği eklendi.
- 1.20'den 26.3'e kadar her Minecraft sürümü için destek eklendi.

## 0.4.1 — 2026-09-30

### Yenilikler
- Mod artık CurseForge'da da var: her kararlı sürüm Modrinth'te olduğu gibi orada da yayımlanır.

## 0.4.0 — 2026-09-30

### Yenilikler
- Desteklenen her Minecraft sürümünde NeoForge desteği eklendi.
- Minecraft 1.21.10, 26.1 ve 26.3 desteği eklendi.

### Düzeltmeler
- Düzenleyicinin sol tıklamaları yok sayması düzeltildi. (Minecraft 26.3.)

## 0.3.0 — 2026-09-29

### İyileştirmeler
- Kayıtlı görünümleriniz artık bilgisayarınızda kalır ve makineler arasında paylaşılmaz.

## 0.2.0 — 2026-09-29

### Yenilikler
- Ana menüye ve duraklatma menüsüne *Skin Creator* düğmesi eklendi. Küçük ekranlarda kare olur.
- Otomatik kaydetme eklendi: düzenleyiciyi yeniden açtığınızda üzerinde çalıştığınız proje hâlâ oradadır.
- *Görünümlerim* içine yeniden adlandırma ve çoğaltma eklendi; burada artık proje başına tek bir kayıt tutulur.
- Görünüm künyesine *Kopyala* düğmesi eklendi; künye artık kimin adının anılacağını sade sözlerle açıklar.
- Düzenleyicinin düğmelerine oyunun tıklama sesi eklendi.

### İyileştirmeler
- *Dışa aktar* penceresi artık önce görünümü hesabınıza uygulamayı önerir ve onu arka planda gönderir.
- *Başlangıç modelleri* penceresini açmak artık oyunu takıltmaz.
- Katalog daha hızlı yüklenir, daha az veri kullanır ve oyun açılışları arasında hatırlanır.
- Görünüm artık kamera ve pozun yanında seçilir; oyun içi görünümde kolunuzu sallayan düğme ise kaldırıldı.

### Düzeltmeler
- Kıyafet ön izlemelerinin pembe varsayılan görünümde çıkması düzeltildi. Üzerine gelinen kıyafet artık düzenlediğiniz görünümde belirir.
- *Katmanlar* panelinde katmanların renklerinin değiştirilememesi düzeltildi.
- *Görünümlerim* içindeki silme düğmesinin görünümü silmek yerine açması düzeltildi. Artık önce onay ister.
- İmleç satırından ayrıldıktan sonra bir katmanın karakterde yanıp sönmesi düzeltildi.
- Görünümü düzenledikten sonra *Görünümlerim* içindeki resminin değişmemesi düzeltildi.
- Kitaplıkta tek bir kategorinin üstünde kategori başlığının yinelenmesi düzeltildi.
