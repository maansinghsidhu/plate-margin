# PlateMargin — 레시피 원가 계산 및 메뉴 엔지니어링

**PlateMargin**(`com.northfield.platemargin`)은 셰프, 비스트로, 베이커리 및 외식업체를 위해 **Northfield Software LTD**가 개발한 오프라인 우선 Android 원가 계산 및 메뉴 엔지니어링 앱입니다.

## 핵심 기능
- **AP-EP 수율 엔진**: 대량 구매 단위(`kg`, `g`, `lb`, `oz`, `L`, `mL`, `case`, `ea`)를 손질 로스 및 조리 감량률을 반영해 가식부(EP) 접시 원가로 변환합니다.
- **재귀형 하위 레시피 원가 트리**: 반죽, 육수, 소스를 최종 메뉴 원가에 합산하며 Q-팩터 손실률과 인건비/간접비를 설정할 수 있습니다.
- **인터랙티브 4사분면 메뉴 매트릭스**: 메뉴 버블을 탭하여 가격 가이드를 확인하는 Kasavana-Smith 차트(인기도 vs 공헌이익)를 제공합니다.
- **거래처 CSV 및 Gemini 2.5 Flash 명세서 OCR**: Android 공유 시트 CSV로 단가를 갱신하거나 Pro 명세서 사진/텍스트 추출을 사용하세요.
- **브랜드 PDF 및 클라우드 동기화(Pro)**: 셰프/케이터링 PDF 리포트를 내보내고 선택적으로 Google 로그인 및 Cloud Firestore로 여러 주방을 동기화합니다.

## 라이선스
[MIT 라이선스](../../LICENSE)로 배포됩니다. 데이터 처리 세부 사항은 [PRIVACY_POLICY.ko.md](PRIVACY_POLICY.ko.md)를 참고하세요.
