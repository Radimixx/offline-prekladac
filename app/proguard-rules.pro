# ML Kit, Room i Compose dodávají vlastní consumer ProGuard pravidla,
# proto zde nejsou potřeba žádná další pravidla.

# Zachování názvů entit Room (pro čitelnější chybová hlášení)
-keep class cz.offline.prekladac.data.db.** { *; }
