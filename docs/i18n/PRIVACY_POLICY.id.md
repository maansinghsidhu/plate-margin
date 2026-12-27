# Kebijakan Privasi — PlateMargin

**Tanggal Berlaku:** 27 Desember 2026  
**Pengembang:** Northfield Software LTD (Maani Singh)  
**Alamat:** 89 Queens Head Road, Birmingham, Inggris  
**Email Kontak:** maanindersinghsidhu@gmail.com  
**Telepon:** +447821354276

## 1. Penyimpanan Lokal Offline-First
PlateMargin menyimpan data bahan pemasok, sub-resep, menu hidangan, dan preferensi Anda secara lokal di perangkat menggunakan Android Room dan DataStore. Tidak diperlukan akun untuk memakai fitur inti perhitungan biaya, rendemen, atau ekspor CSV.

## 2. Sinkronisasi Cloud & Login Google Opsional
Jika Anda memilih masuk dengan Google di pengaturan Studio untuk cadangan cloud Pro, alamat email dan ID pengguna Firebase Anda hanya digunakan untuk mengautentikasi sesi terisolasi Anda serta menyimpan katalog dapur di Cloud Firestore (`fleet-02-maani` / database `plate-margin`) pada `/users/{uid}/`.

## 3. Pemindai Faktur Gemini 2.5 Flash (Pro)
Ketika Anda secara eksplisit mengirimkan foto faktur atau teks baris item ke alat OCR Faktur Pro, konten dikirim ke Firebase AI Logic (`gemini-2.5-flash`) semata-mata untuk mengekstrak ukuran kemasan dan harga bahan. PlateMargin tidak mengakses kamera maupun galeri di latar belakang dan tidak meminta izin runtime sensitif (menggunakan Android Photo Picker tanpa izin).

## 4. Penagihan Google Play
Langganan dalam aplikasi dan pembelian seumur hidup diproses secara aman oleh Google Play Billing. Northfield Software LTD tidak pernah menerima atau menyimpan detail kartu pembayaran Anda.

## 5. Penghapusan Data & Dukungan
Anda dapat menghapus catatan lokal kapan saja di dalam aplikasi atau meminta penghapusan data cloud melalui email ke `maanindersinghsidhu@gmail.com`.
