# Politique de Confidentialité — PlateMargin

**Date d'entrée en vigueur :** 27 décembre 2026  
**Développeur :** Northfield Software LTD (Maani Singh)  
**Adresse :** 89 Queens Head Road, Birmingham, Royaume-Uni  
**E-mail de contact :** maanindersinghsidhu@gmail.com  
**Téléphone :** +447821354276

## 1. Stockage Local Hors Ligne
PlateMargin stocke vos ingrédients fournisseurs, sous-recettes, plats et préférences localement sur votre appareil via Android Room et DataStore. Aucun compte n'est requis pour utiliser les fonctions principales de chiffrage, calcul de rendement ou export CSV.

## 2. Synchronisation Cloud et Connexion Google (Optionnelle)
Si vous choisissez de vous connecter avec Google dans les réglages du Studio pour la sauvegarde Pro, votre adresse e-mail et votre identifiant Firebase servent uniquement à authentifier votre session isolée et à stocker votre catalogue dans Cloud Firestore (`fleet-02-maani` / base `plate-margin`) sous `/users/{uid}/`.

## 3. Analyseur de Factures Gemini 2.5 Flash (Pro)
Lorsque vous soumettez explicitement une photo de facture ou du texte à l'outil OCR Pro, le contenu est envoyé à Firebase AI Logic (`gemini-2.5-flash`) uniquement pour extraire les conditionnements et prix des ingrédients. PlateMargin n'accède pas à votre appareil photo ni à votre photothèque en arrière-plan et ne demande aucune permission sensible (il utilise le sélecteur de photos Android sans permission).

## 4. Facturation Google Play
Les abonnements et achats à vie sont traités de manière sécurisée par Google Play Billing. Northfield Software LTD ne reçoit ni ne stocke jamais vos coordonnées bancaires.

## 5. Suppression des Données et Assistance
Vous pouvez supprimer les données locales à tout moment dans l'application ou demander la suppression des données cloud par e-mail à `maanindersinghsidhu@gmail.com`.
