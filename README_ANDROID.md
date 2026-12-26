# القرآن الكريم — مشروع أندرويد أصلي (Kotlin & Jetpack Compose)

- **اسم الحزمة:** `com.abdulrahmandawood.quran`
- **المعمارية:** MVVM + Clean Architecture (Room + DataStore + OkHttp + Media3 ExoPlayer + WorkManager)
- **التخزين:** محلي 100% (Offline-First) بدون أي سيرفر خاص

## البناء التلقائي ونشر صفحة التحميل عبر GitHub

1. ارفع جميع ملفات هذا المشروع إلى مستودع GitHub جديد على فرع `main`.
2. من إعدادات المستودع، افتح **Settings → Pages** واختر **Source: GitHub Actions**.
3. عند كل `push` إلى فرع `main` (أو يدوياً من تبويب **Actions**)، سيقوم ملف `.github/workflows/build-and-deploy.yml` بما يلي:
   - إعداد Java 17 و Android SDK.
   - توليد `gradle-wrapper.jar` تلقائياً إن لم يكن موجوداً، وتشغيل `./gradlew assembleDebug`.
   - نسخ `app-debug.apk` إلى `public/downloads/AlQuranAlKareem.apk`.
   - رفع الـ APK كـ Artifact ونشر `public/index.html` على GitHub Pages.

## تم تطويره صدقة جارية من قبل ABDULRAHMAN DAWOOD
