# Informativa sulla Privacy — PlateMargin

**Data di entrata in vigore:** 27 dicembre 2026  
**Sviluppatore:** Northfield Software LTD (Maani Singh)  
**Indirizzo:** 89 Queens Head Road, Birmingham, Regno Unito  
**Email di contatto:** maanindersinghsidhu@gmail.com  
**Telefono:** +447821354276

## 1. Archiviazione Locale Offline-First
PlateMargin salva ingredienti dei fornitori, sottoricette, piatti e preferenze localmente sul dispositivo tramite Android Room e DataStore. Non è necessario alcun account per usare le funzioni principali di calcolo costi, resa o esportazione CSV.

## 2. Sync Cloud e Accesso Google Opzionale
Se scegli di accedere con Google nelle impostazioni Studio per il backup cloud Pro, il tuo indirizzo email e l'ID utente Firebase vengono utilizzati esclusivamente per autenticare la sessione isolata per tenant e salvare il catalogo su Cloud Firestore (`fleet-02-maani` / database `plate-margin`) sotto `/users/{uid}/`.

## 3. Lettore Fatture Gemini 2.5 Flash (Pro)
Quando invii esplicitamente una foto o il testo di una fattura allo strumento OCR Pro, il contenuto viene inviato a Firebase AI Logic (`gemini-2.5-flash`) solo per estrarre formati e prezzi degli ingredienti. PlateMargin non accede in background a fotocamera o galleria e non richiede permessi di runtime sensibili (utilizza il selettore foto Android senza permessi).

## 4. Fatturazione Google Play
Abbonamenti e sblocchi a vita vengono elaborati in sicurezza da Google Play Billing. Northfield Software LTD non riceve né conserva mai i dati della tua carta di pagamento.

## 5. Cancellazione dei Dati e Supporto
Puoi eliminare i dati locali in qualsiasi momento dentro l'app o richiedere la cancellazione dei dati cloud scrivendo a `maanindersinghsidhu@gmail.com`.
