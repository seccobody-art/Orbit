package dev.orbit;

import java.util.List;

public final class OrbitMenuData {

    private OrbitMenuData() {}

    public record Group(String name, List<OrbitPage> pages) {}

    private static OrbitPage soon(String id, String title, String... planned) {
        return new SoonPage(id, title, planned);
    }

    public static final List<Group> GROUPS = List.of(
        new Group("Gardirop", List.of(
            new SkinsPage(),
            soon("outfits", "Outfit",
                "Outfit olusturma", "Kombinasyon kaydetme",
                "Kayitli outfit degistirme", "Hizli outfit gecisi"),
            soon("cosmetics", "Kozmetik",
                "Bas, yuz, govde, sirt", "Kanat, sapka, aura, parcacik",
                "Aksesuar", "Animasyonlu kozmetik",
                "Secme / takma / cikarma", "Renk secenekleri",
                "Kozmetik kombinasyonlari", "Karakter onizleme"),
            soon("capes", "Pelerin",
                "Pelerin secme", "Mojang pelerini gorme", "Pelerin onizleme"),
            soon("emotes", "Emote",
                "Emote listesi", "Emote onizleme", "Emote wheel",
                "Slotlara emote atama", "Emote animasyonlari",
                "Ucretsiz emote'lar", "Emote koleksiyonu",
                "Oyunda emote gosterimi", "Diger oyuncularin emote'lari")
        )),
        new Group("Sosyal", List.of(
            soon("friends", "Arkadaslar",
                "Arkadas listesi", "Arkadas ekleme / silme",
                "Gelen ve giden istekler", "Online / offline / oyunda",
                "Oynadigi sunucu veya dunya", "Arkadas profili",
                "Arkadasin dunyasina katilma", "Arkadas davetleri"),
            soon("chat", "Sohbet",
                "Birebir mesajlasma", "Sohbet gecmisi", "Mesaj gonderme",
                "Gorsel / screenshot paylasimi", "Oyun, dunya, sunucu daveti",
                "Mesajdan davete katilma", "Komut otomatik tamamlama"),
            soon("groups", "Gruplar",
                "Grup olusturma", "Arkadaslari davet etme", "Grup uyeleri",
                "Grup sohbeti", "Grup oyun davetleri"),
            soon("notifs", "Bildirimler",
                "Arkadaslik istegi", "Arkadas cevrimici oldu",
                "Oyun / dunya / sunucu daveti", "Mesaj bildirimleri",
                "Guncelleme bildirimleri", "Satin alma bildirimleri")
        )),
        new Group("Dunya", List.of(
            soon("host", "Host Paneli",
                "Hosting baslatma / durdurma", "Hosting durumu",
                "Oyunculari davet etme", "Dunya klasorunu acma",
                "Uyeler sekmesi", "Genel dunya ayarlari"),
            soon("rules", "Kurallar",
                "Kurallari kategoriye ayirma", "Kural acma / kapatma",
                "Cheats secenegi", "Oyun modu ve zorluk"),
            soon("players", "Oyuncular",
                "Katilanlari gorme", "Oyuncu yonetimi", "Oyuncu izinleri",
                "Dunya uyeleri", "Oyuncu limiti"),
            soon("worldrp", "Paket",
                "Dunyaya ozel resource pack", "Paket secme", "Paylasimi ac / kapat")
        )),
        new Group("Galeri", List.of(
            soon("shots", "Goruntuler",
                "Screenshot listesi", "Onizleme", "Tarihe gore gosterim",
                "Dunya / sunucu filtresi", "Favorileme",
                "Paylasma ve link olusturma", "Kopyalama",
                "Hizli islemler: yukle, kopyala, duzenle"),
            soon("editor", "Editor",
                "Kirpma", "Cizim", "Duzenlenen goruntuyu kaydetme")
        )),
        new Group("Hesap", List.of(
            soon("accounts", "Hesaplar",
                "Hesap goruntuleme", "Hesap degistirme",
                "Hesap secim penceresi", "Degistirirken yukleme ekrani"),
            soon("session", "Oturum",
                "Oturum yenileme", "Gecersiz oturumda yenileme")
        )),
        new Group("Ayarlar", List.of(
            soon("s_general", "Genel",
                "Ozellikleri acma / kapatma", "Otomatik guncelleme",
                "Otomatik oturum yenileme", "Saat bicimi (12 / 24)"),
            soon("s_social", "Sosyal",
                "Sosyal panel ayarlari", "Arkadas sistemi", "Sohbet ayarlari",
                "Davet ayarlari", "Online durum secenekleri"),
            soon("s_look", "Gorunum",
                "Menu gorunumu", "Buton tasarimi", "Vanilla buton kullanma",
                "Arayuz duzeni", "Menu konumuna uyum"),
            soon("s_notif", "Bildirim",
                "Arkadaslik istegi", "Online bildirimi", "Davetler",
                "Mesajlar", "Guncelleme bildirimleri"),
            soon("s_privacy", "Gizlilik",
                "Veri paylasimi tercihi", "Guvenlik ayarlari",
                "Sohbet guvenligi", "Dil filtresi"),
            soon("s_vis", "Gorunurluk",
                "Orbit butonlari", "Kozmetik gorunurlugu", "Emote gorunurlugu")
        )),
        new Group("Araclar", List.of(
            soon("zoom", "Zoom",
                "Kamera yakinlastirma", "Zoom tusu", "Zoom kontrolu", "Tus atamasi"),
            soon("peek", "Chat Peek",
                "Sohbeti hizli goruntuleme", "Acip kapatmadan kontrol"),
            soon("cosvis", "Gizle",
                "Kozmetikleri gizle / goster", "Oyuncu kozmetiklerini ac / kapat")
        )),
        new Group("Sistem", List.of(
            soon("about", "Hakkinda",
                "Orbit surumu", "Yasal bilgiler", "Minecraft klasorunu ac"),
            soon("changelog", "Degisiklik",
                "Surum notlari", "Yeni ozellikler"),
            soon("updates", "Guncelleme",
                "Guncelleme kontrolu", "Guncelleme sistemi"),
            soon("integration", "Entegrasyon",
                "Title screen butonlari", "Pause menu butonlari",
                "Options ekrani", "Sunucu listesinde arkadaslar",
                "FancyMenu uyumu: buton tasima / boyut / texture"),
            soon("compat", "Uyumluluk",
                "Sodium", "Iris", "OptiFine", "FancyMenu", "Voice chat modlari",
                "Resource pack sistemleri", "Modpack uyumu", "Animasyon modlari"),
            soon("logs", "Kayitlar",
                "Debug loglari", "Hata mesajlari", "Ag hatasi ekranlari",
                "Uyumsuz mod bilgisi")
        ))
    );
                 }
