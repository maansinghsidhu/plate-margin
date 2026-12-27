# プライバシーポリシー — PlateMargin

**発効日:** 2026年12月27日  
**開発者:** Northfield Software LTD (Maani Singh)  
**所在地:** 89 Queens Head Road, Birmingham, UK  
**連絡先メール:** maanindersinghsidhu@gmail.com  
**電話番号:** +447821354276

## 1. オフライン優先のローカル保存
PlateMargin は、仕入食材、サブレシピ、メニュー料理、および設定を Android Room と DataStore を用いて端末内にローカル保存します。基本的な原価計算、歩留まり計算、CSV出力にアカウント登録は不要です。

## 2. 任意のクラウド同期と Google ログイン
Studio 設定で Pro クラウドバックアップのために Google ログインを選択した場合、メールアドレスと Firebase ユーザー ID はテナント分離されたセッション認証および Cloud Firestore（`fleet-02-maani` / データベース `plate-margin`）上の `/users/{uid}/` へのカタログ保存にのみ使用されます。

## 3. Gemini 2.5 Flash 請求書パーサー（Pro）
Pro 請求書 OCR ツールに請求書の写真または明細テキストを明示的に送信した場合のみ、荷姿と単価を抽出する目的で Firebase AI Logic（`gemini-2.5-flash`）へ送信されます。PlateMargin はバックグラウンドでカメラや写真ライブラリにアクセスせず、危険な実行時権限を一切要求しません（権限不要の Android Photo Picker を使用）。

## 4. Google Play 課金
アプリ内サブスクリプションおよび買い切りアンロックは Google Play Billing により安全に処理されます。Northfield Software LTD が決済カード情報を取得・保存することはありません。

## 5. データ削除とサポート
ローカルデータはアプリ内からいつでも削除でき、クラウドデータの削除依頼は `maanindersinghsidhu@gmail.com` までご連絡ください。
