# PlateMargin — 菜品成本计算与菜单工程

**PlateMargin**（`com.northfield.platemargin`）是由 **Northfield Software LTD** 为厨师、餐厅、烘焙坊与餐饮运营商打造的离线优先商用 Android 成本核算与菜单工程应用。

## 核心功能
- **AP 转 EP 出成率引擎**：通过修整损耗和烹调缩水百分比，将毛料采购包装（`kg`, `g`, `lb`, `oz`, `L`, `mL`, `case`, `ea`）精准换算为可食部分（EP）单盘成本。
- **递归子配方成本树**：将面团、高汤和酱汁等子配方嵌套汇总至成品菜成本，支持可配置的 Q 系数损耗与人工/管理费用。
- **交互式四象限菜单矩阵**：Kasavana-Smith 散点画布（销量人气 vs 边际贡献），支持点击菜品气泡并获得定价建议。
- **供应商 CSV 与 Gemini 2.5 Flash 发票 OCR**：通过 Android 系统分享的 CSV 更新原料价格，或使用 Pro 版从发票照片/文本中提取单价。
- **品牌 PDF 与云端同步（Pro）**：导出厨师与宴会报价 PDF 报告，并可选使用 Google Credential Manager 登录及 Cloud Firestore 多门店同步。

## 开源协议
基于 [MIT License](../../LICENSE) 发布。数据处理详情请查看 [PRIVACY_POLICY.zh-CN.md](PRIVACY_POLICY.zh-CN.md)。
