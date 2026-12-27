# PlateMargin — Recipe Cost Calculator & Menu Engineering

**PlateMargin** (`com.northfield.platemargin`) is a commercial offline-first Android culinary costing and menu-engineering app built by **Northfield Software LTD** for chefs, bistros, bakeries, and foodservice operators.

## Core Features
- **AP-to-EP Yield Engine**: Converts As-Purchased bulk pack sizes (`kg`, `g`, `lb`, `oz`, `L`, `mL`, `case`, `ea`) into Edible-Portion plate costs using trim and cooking shrinkage percentages.
- **Recursive Sub-Recipe Cost Tree**: Roll nested doughs, stocks, and sauces into final dish costs with configurable Q-factor waste buffers and prep labor/overhead.
- **Interactive 4-Quadrant Menu Matrix**: Kasavana-Smith scatter canvas (Popularity vs Contribution Margin) with tappable dish bubbles and chef pricing guidance.
- **Vendor CSV & Gemini 2.5 Flash Invoice OCR**: Update ingredient prices via Android Share Sheet CSVs or Pro Gemini 2.5 Flash invoice photo/text extraction.
- **Branded PDF & Cloud Sync (Pro)**: Export chef/catering PDF reports, optionally sign in with Google Credential Manager, and sync across kitchens with Cloud Firestore.

## License
Released under the [MIT License](LICENSE). See [PRIVACY_POLICY.md](PRIVACY_POLICY.md) for data-handling details.
