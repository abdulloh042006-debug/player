# Shaxsiy Pleyer

Oflayn musiqa pleyeri: izolyatsiyalangan **Guruhlar**, **-10s / +10s**, uyqu taymeri, ijro tezligi, JSON zaxira nusxa va **Yandex Music** (Media3 orqali).
Tablar: Guruhlar · Musiqalar · Yandex. (Spotify olib tashlangan.)

## APK olish (Android Studio'siz)
1. Bu papkani GitHub'dagi yangi repo'ga yuklang (`.github` papkasi ham bilan).
2. Repo → **Actions** → **Build APK** → ish tugagach **Artifacts** ichidan `ShaxsiyPlayer-debug-apk` ni yuklab oling.
3. Ichidagi `app-debug.apk` ni telefonga o‘rnating.

Lokal: `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`

## Yandex Music ulash
1. Ilovada **Yandex** tabini oching → **Brauzerda Token olish**.
2. Yandex hisobiga kiring; manzil satridagi to‘liq havolani (yoki `access_token=...`) nusxalang.
3. Ilovadagi maydonga joylab, **Yandex Music ulash** ni bosing.

### Mening to‘lqinim (1.1.1)
Yandex tabidagi **Mening to‘lqinim → Yandex Music’ni ochish** tugmasi
rasmiy Android ilovasini ochadi; ilova mavjud bo‘lmasa rasmiy veb-saytga
o‘tadi. U yerda «Mening to‘lqinim»ni o‘zingiz bosing. Buning uchun Player’da
token kiritish shart emas. Yandex hisobingiz, tarifingiz va qo‘shiqlarni ijro
etish Yandex’ning o‘z ilovasida boshqariladi. Bu Player ichidagi avtomatik
tavsiya algoritmi yoki oqimni qayta ijro etish emas; rasmiy ochiq integratsiya
tasdiqlanmagan. Android orqali tashqi ilovaga o‘tish mikrofon marshrutini
global boshqarmaydi.

## Audio Splitter / Mic Switcher (Android 8+)

Player → yuqoridagi **Sozlamalar** tugmasi. Split ON simli/USB quloqchinni
chiqish, telefon mikrofonini kirish sifatida tanlaydi. OFF holatida kanallarni
mustaqil tanlang yoki Avtomatik qoldiring. Tanlangan chiqish mahalliy Media3
ijrosi va diktofon sinoviga tatbiq etiladi; Spotify/Yandex tashqi ilovalariga emas.
Android preferred device'ni rad qilishi yoki boshqasiga yo‘naltirishi mumkin.

1. Simli quloqchinni ulang. Split ON → **Mic Test**. Birinchi foydalanishda
   mikrofon ruxsatini bering. Telefon mikrofoniga 5 soniya gapiring.
2. Haqiqiy mikrofon/chiqish yo‘li diagnostikada ko‘rsatiladi. Tanlangan
   mikrofon mos kelmasa yozuv saqlanmaydi; chiqish mos kelmasa ijro to‘xtaydi.
3. **Ovoz yozish** (60 soniyagacha) → Tugatish → Eshitish/Yuborish.
   WAV fayli lokal keshda, faqat Android ulashish oynasi orqali yuboriladi.
   Telegram uni ovoz fayli deb qabul qilishi mumkin, native voice-note kafolatlanmaydi.
4. Android 12+ qurilmada aloqa rejimi tajribasini faqat qisqa Mic Test uchun
   yoqish mumkin. Android aloqa chiqishi bilan mos kirishni o‘zi tanlaydi;
   rejim sinovdan keyin tiklanadi. Android 8–11 per-stream routing ishlatadi.
5. Tezkor sozlamalardagi Edit tugmasidan "Mikrofon sozlamalari" plitkasini qo‘shing.
   U sozlamalarni ochadi; fonda mikrofonni ishlatmaydi.

**Cheklovlar:** root-siz boshqa ilovalarning yozish qurilmasini global majburlash
imkoni yo‘q. ADB/Shizuku oddiy, modeldan mustaqil audio API bermaydi; maxsus
tizim vakolatlari va OEM audio policy talab qilishi mumkin, bu versiyada
qo‘llanmaydi. Yozuv faqat ko‘rinadigan sozlamalar oynasida ishlaydi; oynadan
chiqilganda bekor qilinadi. Shuning uchun mikrofon foreground service
ruxsati so‘ralmaydi (mavjud media playback service saqlanadi). Sozlamalarda
tizim, yorug‘ va qorong‘i mavzu mavjud. Fon mikrofon yozuvi yo‘q.

Android Studio: JDK 17, SDK 35; `./gradlew testDebugUnitTest assembleDebug`.
Fizik qurilmada simli, USB, uzilgan quloqchin, ruxsat rad etish, fon rejimiga
o‘tish, chiqish va mikrofonning haqiqiy route holati tekshirilishi kerak.
