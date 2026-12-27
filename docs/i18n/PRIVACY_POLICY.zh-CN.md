# 隐私政策 — PlateMargin

**生效日期：** 2026 年 12 月 27 日  
**开发者：** Northfield Software LTD (Maani Singh)  
**地址：** 89 Queens Head Road, Birmingham, UK  
**联系邮箱：** maanindersinghsidhu@gmail.com  
**电话：** +447821354276

## 1. 离线优先本地存储
PlateMargin 使用 Android Room 和 DataStore 将您的供应商原料、子配方、菜单菜品和偏好设置存储在您的设备本地。使用核心菜品成本核算、出成率计算或 CSV 导出功能无需登录账号。

## 2. 可选云端同步与 Google 登录
如果您在工作室设置中选择使用 Google 登录以启用 Pro 云备份，您的电子邮箱和 Firebase 用户 ID 仅用于验证您的多租户隔离会话，并将您的厨房数据目录存储于 Cloud Firestore（`fleet-02-maani` / 数据库 `plate-margin`）的 `/users/{uid}/` 路径下。

## 3. Gemini 2.5 Flash 发票解析器（Pro）
仅当您主动向 Pro 发票 OCR 工具提交发票照片或明细文本时，相关内容才会被发送至 Firebase AI Logic（`gemini-2.5-flash`）以提取包装规格和原料单价。PlateMargin 不会在后台访问您的相机或相册，且不申请任何敏感运行时权限（使用免权限的 Android Photo Picker）。

## 4. Google Play 计费
应用内订阅和终身解锁均由 Google Play Billing 安全处理。Northfield Software LTD 从不接收或存储您的支付卡信息。

## 5. 数据删除与支持
您随时可以在应用内删除本地记录，或发送邮件至 `maanindersinghsidhu@gmail.com` 请求删除云端数据。
