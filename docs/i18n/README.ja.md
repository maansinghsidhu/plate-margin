# PlateMargin — レシピ原価計算＆メニューエンジニアリング

**PlateMargin**（`com.northfield.platemargin`）は、シェフ、ビストロ、ベーカリー、外食事業者向けに **Northfield Software LTD** が開発したオフライン優先のAndroid原価計算・メニュー分析アプリです。

## 主な機能
- **AP/EP 歩留まりエンジン**: 仕入単位（`kg`, `g`, `lb`, `oz`, `L`, `mL`, `case`, `ea`）をトリミングロス・加熱減量率から可食部正味原価（EP）へ変換します。
- **再帰サブレシピ原価ツリー**: 生地・出汁・ソースなどの仕込みレシピを入れ子で合算し、Qファクターロスや人件費・諸経費を反映します。
- **4象限メニューマトリクス**: タップ可能な料理バブルを備えた Kasavana-Smith 散布図（人気度 vs 限界利益）で価格見直しを支援します。
- **仕入CSV＆Gemini 2.5 Flash 請求書OCR**: Android共有シート経由のCSV更新や、Pro版の請求書写真・テキスト解析に対応します。
- **ブランドPDF＆クラウド同期（Pro）**: シェフ・ケータリング向けPDF出力、任意のGoogleサインインおよびCloud Firestore同期を利用できます。

## ライセンス
[MIT License](../../LICENSE) の下で公開されています。データ取り扱いの詳細は [PRIVACY_POLICY.ja.md](PRIVACY_POLICY.ja.md) をご覧ください。
