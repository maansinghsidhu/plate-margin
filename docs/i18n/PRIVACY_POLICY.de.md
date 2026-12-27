# Datenschutzerklärung — PlateMargin

**Gültig ab:** 27. Dezember 2026  
**Entwickler:** Northfield Software LTD (Maani Singh)  
**Adresse:** 89 Queens Head Road, Birmingham, Vereinigtes Königreich  
**Kontakt-E-Mail:** maanindersinghsidhu@gmail.com  
**Telefon:** +447821354276

## 1. Lokale Offline-Speicherung
PlateMargin speichert Lieferantenzutaten, Unterrezepte, Gerichte und Einstellungen lokal auf Ihrem Gerät mit Android Room und DataStore. Für die Kernfunktionen zur Rezeptkalkulation, Ausbeuteberechnung und CSV-Ausgabe ist kein Konto erforderlich.

## 2. Optionale Cloud-Synchronisierung & Google-Anmeldung
Wenn Sie sich in den Studio-Einstellungen optional mit Google für das Pro-Cloud-Backup anmelden, werden Ihre E-Mail-Adresse und Firebase-Nutzer-ID ausschließlich zur Authentifizierung Ihrer mandantenisolierten Sitzung und zur Speicherung Ihres Katalogs in Cloud Firestore (`fleet-02-maani` / Datenbank `plate-margin`) unter `/users/{uid}/` verwendet.

## 3. Gemini 2.5 Flash Rechnungs-OCR (Pro)
Wenn Sie ausdrücklich ein Rechnungsfoto oder Positionstext an das Pro-OCR-Werkzeug senden, wird der Inhalt ausschließlich an Firebase AI Logic (`gemini-2.5-flash`) übermittelt, um Gebindegrößen und Zutatenpreise auszulesen. PlateMargin greift niemals im Hintergrund auf Kamera oder Fotos zu und benötigt keine kritischen Laufzeitberechtigungen (es nutzt den berechtigungsfreien Android Photo Picker).

## 4. Google Play Billing
In-App-Abonnements und Lifetime-Freischaltungen werden sicher über Google Play Billing abgewickelt. Northfield Software LTD erhält oder speichert niemals Ihre Zahlungskartendaten.

## 5. Datenlöschung & Support
Sie können lokale Einträge jederzeit direkt in der App löschen oder die Löschung von Cloud-Daten per E-Mail an `maanindersinghsidhu@gmail.com` anfordern.
