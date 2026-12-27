# Privacy Policy — PlateMargin

**Effective Date:** December 27, 2026  
**Developer:** Northfield Software LTD (Maani Singh)  
**Address:** 89 Queens Head Road, Birmingham, UK  
**Contact Email:** maanindersinghsidhu@gmail.com  
**Phone:** +447821354276

## 1. Offline-First Local Storage
PlateMargin stores your vendor ingredients, sub-recipes, menu dishes, and preferences locally on your device using Android Room and DataStore. No account is required to use core recipe costing, yield calculation, or CSV export features.

## 2. Optional Cloud Sync & Google Sign-In
If you choose to sign in with Google in Studio settings for Pro cloud backup, your email address and Firebase user ID are used solely to authenticate your tenant-isolated session and store your encrypted kitchen catalog in Cloud Firestore (`fleet-02-maani` / database `plate-margin`) under `/users/{uid}/`.

## 3. Gemini 2.5 Flash Invoice Parser (Pro)
When you explicitly submit an invoice photo or line-item text to the Pro Invoice OCR tool, the content is sent to Firebase AI Logic (`gemini-2.5-flash`) solely to extract ingredient pack sizes and prices. PlateMargin does not access your camera or photo library in the background and requests zero dangerous runtime permissions (using the zero-permission Android Photo Picker).

## 4. Google Play Billing
In-app subscriptions and lifetime unlocks are processed securely by Google Play Billing. Northfield Software LTD never receives or stores your payment card details.

## 5. Data Deletion & Support
You can delete local records anytime inside the app or request cloud data deletion by emailing `maanindersinghsidhu@gmail.com`.
