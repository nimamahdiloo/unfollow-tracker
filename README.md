# UnfollowTracker (آنفالو یاب هوشمند)

پروژه آماده اندروید (Capacitor) با پشتیبانی از دو زبان فارسی و انگلیسی، تحلیل فایل ZIP اینستاگرام، حالت دمو و خروجی CSV.

## روش ساخت خودکار فایل APK با GitHub (بدون نیاز به کامپیوتر و Android Studio)
1. وارد سایت [github.com](https://github.com) شوید و یک مخزن (Repository) جدید بسازید.
2. محتویات این فایل ZIP را در مخزن خود آپلود کنید (مطمئن شوید پوشه `.github` هم آپلود شود).
3. به تب **Actions** در بالای صفحه مخزن بروید.
4. روی ورک‌فلو **Build Android APK** کلیک کنید (اگر خودکار شروع نشد، دکمه **Run workflow** را بزنید).
5. پس از ۳ تا ۵ دقیقه، در پایین صفحه بخش **Artifacts** فایل `UnfollowTracker-APK` آماده دانلود است.

## روش ساخت روی کامپیوتر (ویندوز/مک)
```bash
npm install
npx cap add android
npx cap sync android
npx cap open android
```
سپس در Android Studio از منوی `Build > Build Bundle(s) / APK(s) > Build APK(s)` خروجی بگیرید.
