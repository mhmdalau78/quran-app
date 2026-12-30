# تطبيق أندرويد (WebView) — المصحف 1.0.3

تطبيق مستقل بذاته، من غير كروم ومن غير Custom Tab:
- `MainActivity` بيفتح الموقع جوه `WebView` خاص بالتطبيق.
- مفيش أي intent للـ BROWSER، والتنقل العادي كله جوه التطبيق.
- زر الرجوع بيرجع في تاريخ التطبيق، والتحميلات بتمشي على `DownloadManager`.
- شاشة بداية بلون التطبيق الغامق وأيقونته.

بناء وتوقيع:
```
JAVA_HOME=/path/jdk17 ANDROID_HOME=/path/sdk ./gradlew assembleRelease
apksigner sign --ks mushaf-release.keystore --ks-key-alias mushaf ...
```
