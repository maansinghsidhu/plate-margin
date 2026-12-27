# PlateMargin (`plate-margin`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #8 of 150 (Wave 1 · Position #8/30)
- **Package ID:** `com.northfield.platemargin`
- **Google Play Title (`<= 30` chars):** `PlateMargin: Recipe Cost Calc`
- **Cluster & Pillar:** `A4` — Artisan Production, Culinary Business, CNC/Shop & Micro-Ag Operations (Pillar A — Field Trade & Solo-Business Estimators/Inspectors)
- **Research Rubric Score:** **95/100**
- **Firebase Blaze Project:** `fleet-02-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `plate-margin-a0ohi`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `plate-margin`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#plate-margin`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Sub-recipe yield, plate-cost % & menu engineering built for chefs and bakeries.
- **Competitor Gap Verified:** Restaurant recipe-cost apps on Play Store either lock basic sub-recipe nesting behind pricey SaaS seats ($30+/mo web tools) or act as simple spreadsheet calculators lacking yield/trim loss (AP vs EP weight), Q-factor waste buffers, and menu-engineering profitability matrices.
- **Primary ASO Keyword:** `recipe cost calculator`
- **Secondary ASO Keywords:** `food cost percentage app`, `restaurant menu pricing`, `bakery batch cost calculator`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Hierarchical Drill-Down Cost Tree & Menu Quadrant Matrix**
- **Design Archetype:** Bistro Kitchen Ticket & Brushed Steel
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#F8F9FA` · Dark Surface: `#14171A`
  - Primary Accent: `#1F5E4B` · Secondary Accent: `#D95D39`
- **Typography Pairing:** DM Serif Display (Headers) + Inter (UI) + JetBrains Mono (Costs & Yields) (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Interactive 4-Quadrant Menu Engineering Scatter Canvas (Popularity vs Contribution Margin) with tappable dish bubbles
- **Native Android Superpower:** Dynamic App Shortcuts & Share-Sheet target to send vendor CSV/invoice files straight into ingredient price updates
- **Permissions Policy:** None (zero sensitive runtime permissions; use zero-permission Android Photo Picker where image import is needed)

## 3. Core Pure-Kotlin Domain Engine
Recursive sub-ingredient yield & menu-engineering engine: converts As-Purchased (AP) bulk pack units (case/lb/L) to Edible-Portion (EP) net weights via trim/cooking shrinkage %, rolls nested prep sauces/doughs into final dish plate cost with configurable Q-factor % and labor/overhead burden, computes real-time food-cost % vs target margin, and classifies dishes into the Kasavana-Smith 4-quadrant matrix (Stars, Plowhorses, Puzzles, Dogs).

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline kitchen recipe costing with zero account wall and zero ads
- AP-to-EP trim yield converter & nested sub-recipe cost tree for full active dish builds
- Live plate-cost % slider & suggested menu price target calculator
- Kitchen prep ticket & ingredient cost summary text/CSV export

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`platemargin_pro_monthly`): `$5.99/mo`
  - Annual Subscription (`platemargin_pro_yearly`): `$39.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`platemargin_pro_lifetime`): `$69.99`
- **Pro Features:**
- Gemini 2.5 Flash vendor invoice photo/PDF line-item OCR & price-spike alert parser
- Multi-kitchen team sync & cloud backup via Google Sign-In & Cloud Firestore
- Branded chef/owner menu-engineering & catering quote PDF report exporter
- Historical vendor price inflation tracker & multi-menu theoretical vs actual margin matrix
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  Multimodal distributor invoice photo / PDF parser via Gemini 2.5 Flash that extracts line-item pack sizes, unit prices, and inflation deltas into structured JSON to auto-update recipe plate costs.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`menu_dishes`, `sub_recipes`, `vendor_ingredients`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `backend-resilience`
- `android-qa-testing`
- `release-readiness-gate`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-subrecipe-yield-cost.yaml`
- `.maestro/02-menu-quadrant-analysis.yaml`
- `.maestro/03-pro-invoice-import-pdf.yaml`
