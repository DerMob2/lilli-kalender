# Lilli-Kalender

Ein digitaler Planer für das Android-Tablet (Lenovo Idea Tab Plus mit Tab Pen), der den Papierplaner ersetzt:
Wochenansicht und Notizseiten, in die man direkt mit dem Stift schreibt, dazu Termine mit Farben, Aufgaben, Notizen und Stickern.
Alles bleibt offline auf dem Tablet.

## Stand (Version 0.1)

- Wochenansicht 7–21 Uhr, Blättern, „Heute“
- Mit dem Stift direkt in die Woche schreiben (Stift, Textmarker, Radierer, Rückgängig, 6 Farben)
- Finger-Tipp auf einen Termin öffnet die Detailkarte, Tipp auf eine freie Stelle legt einen Termin an
- Detailkarte: Titel, Ort, Zeit, Farbe, wöchentliche Wiederholung, Erledigt-Haken, Aufgaben, Notiz, Sticker, Löschen
- Tagesnotiz
- Notizbuch: freie, linierte Seiten mit Handschrift, Seitenfarbe und Stickern zum Aufkleben

Geplant: Monats- und Tagesansicht, Erinnerungen, Profil, PIN-Sperre, Backup.

## APK

Bei jedem Push auf `main` baut GitHub Actions eine signierte APK und hängt sie unter „Releases“ an.
Dafür braucht das Repository zwei Secrets: `LILLI_KEYSTORE_B64` (Signierschlüssel als Base64) und `LILLI_KEYSTORE_PASSWORD`.

## Technik

Kotlin, Jetpack Compose, androidx.ink (Stift mit niedriger Latenz), kotlinx.serialization (lokale JSON-Dateien).
