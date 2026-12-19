# Shaxsiy Pleyer: Yandex Music ulanishi va qidiruvi

## Nega ulanishdan keyin faqat yurakchali treklar ko‘rindi?

Hisobga ulanish va butun katalogni qidirish alohida amallar. Eski ilova ulanishni tekshirgach foydalanuvchining UID qiymatini oladi, saqlangan pleylistlarni va **ko‘pi bilan 40 ta** yoqtirilgan trekni yuklaydi. Treklarning nomi va ijrochisi ID ro‘yxatidan keyin alohida olinadi. Shu sababli shaxsiy pleylist topilmasa yoki olinmasa, asosiy ro‘yxatda faqat sevimlilar qoladi.

Eski qidiruv alohida tarmoq so‘rovini yuborar edi. Muvaffaqiyatsiz HTTP javobi yoki aloqa xatosi so‘rov ustida tutib qolinib, **bo‘sh ro‘yxat** sifatida ko‘rsatilgan. Bu “topilmadi” bilan “so‘rov bajarilmadi”ni ajratmagan. Koddagi kamchilik tasdiqlangan; ayrim hisoblarda aynan qaysi HTTP xato bo‘lganini jonli tekshiruvsiz aytib bo‘lmaydi.

## Yangilangan qidiruv kodi

- [YandexCatalog.java](../app/src/main/java/com/shaxsiy/player/data/yandex/YandexCatalog.java): qidiruv matnini URL qiymatiga xavfsiz aylantiradi va yuklangan sevimlilarni nom yoki ijrochi bo‘yicha saralaydi.
- [YandexMusicScreen.kt](../app/src/main/java/com/shaxsiy/player/ui/screens/YandexMusicScreen.kt): **Yandex katalogida qidirish** yozilgan so‘rovni Yandex Music ilovasi yoki brauzerga uzatadi. Pleyerga hisob ulash yoki token yuborish shart emas. Mavjud sevimlilar ilovaning o‘zida filtrlanadi.
- [YandexMusicManager.kt](../app/src/main/java/com/shaxsiy/player/data/yandex/YandexMusicManager.kt): mavjud hisob va shaxsiy kutubxona kodining joyi. Tarmoqdagi o‘zgarishlarga bog‘liq eski integratsiya to‘liq katalog uchun barqaror rasmiy SDK sifatida tasdiqlanmagan.

Rasmiy katalogga yo‘naltirish uchun Android misoli:

```kotlin
val url = YandexCatalog.searchUrl("Yoring boʻlay") ?: return
val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
context.startActivity(intent)
```

Butun katalog natijalari va u yerdagi ijro bu pleyerga ko‘chirilmaydi. Yandex Music ilovasi yoki saytining o‘zida ishlaydi. Hisob ulanishi, hududiy mavjudlik va tinglash cheklovlari Yandex Music’da amalda qoladi. Shaxsiy OAuth tokenini chatga, GitHub’ga yoki boshqa odamga yubormang. Yandex ID tokeni xizmatning berilgan ruxsatlari bilan cheklanadi.

Rasmiy manbalar: [Yandex Music kutubxonasi va qidiruvi](https://yandex.ru/support/music/ru/library#search), [Yandex ID token ruxsatlari](https://yandex.ru/dev/id/doc/ru/access).
