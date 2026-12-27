# 개인정보 처리방침 — PlateMargin

**시행일:** 2026년 12월 27일  
**개발사:** Northfield Software LTD (Maani Singh)  
**주소:** 89 Queens Head Road, Birmingham, UK  
**문의 이메일:** maanindersinghsidhu@gmail.com  
**전화번호:** +447821354276

## 1. 오프라인 우선 로컬 저장
PlateMargin은 거래처 식재료, 하위 레시피, 메뉴 요리 및 환경설정을 Android Room과 DataStore를 사용해 기기 내부에 저장합니다. 기본 원가 계산, 수율 계산 및 CSV 내보내기 기능에는 계정이 필요하지 않습니다.

## 2. 선택적 클라우드 동기화 및 Google 로그인
Pro 클라우드 백업을 위해 스튜디오 설정에서 Google 로그인을 선택하는 경우, 이메일 주소와 Firebase 사용자 ID는 테넌트 격리 세션을 인증하고 Cloud Firestore(`fleet-02-maani` / 데이터베이스 `plate-margin`)의 `/users/{uid}/` 경로에 주방 카탈로그를 저장하는 데에만 사용됩니다.

## 3. Gemini 2.5 Flash 명세서 파서(Pro)
Pro 명세서 OCR 도구에 명세서 사진 또는 품목 텍스트를 직접 제출하는 경우에만 포장 규격과 단가를 추출하기 위해 Firebase AI Logic(`gemini-2.5-flash`)으로 전송됩니다. PlateMargin은 백그라운드에서 카메라나 사진 보관함에 접근하지 않으며 민감한 런타임 권한을 요구하지 않습니다(권한 없는 Android Photo Picker 사용).

## 4. Google Play 결제
인앱 구독 및 평생 이용권 결제는 Google Play Billing에서 안전하게 처리됩니다. Northfield Software LTD는 결제 카드 정보를 수신하거나 저장하지 않습니다.

## 5. 데이터 삭제 및 지원
앱 내에서 언제든 로컬 기록을 삭제할 수 있으며, 클라우드 데이터 삭제 요청은 `maanindersinghsidhu@gmail.com`으로 문의하실 수 있습니다.
