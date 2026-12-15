# 日常記帳 Android App

此 Android Studio 專案把目前的完整記帳工具包裝成 Android App，並保留以下功能：

- 文字記帳與 Android 系統語音辨識輸入
- 日期、品項、金額的新增及過去年度支出修改／刪除
- 每月小結、年度總結與月份圖表
- CSV 匯出至裝置「下載 / DailyBookkeeping」
- 本機保存記帳資料，不需要帳戶或網路權限

## Play 上架檔案

已產生並簽署的 App Bundle：`../release/DailyBookkeeping-1.0.0.aab`。Google Play 新 App 使用 `.aab` 格式；本專案 target API 36。發布前請先在 Play Console 確認套件名稱可用，並完成商店頁面、測試、資料安全問卷與開發者驗證。

套件名稱目前設為 `com.bookkeeping.dailyledger`。Google Play 的 application ID 必須唯一；若需更改，請在第一次上傳前同步修改 `app/build.gradle.kts` 的 `applicationId`、`namespace`，以及 `MainActivity.java` 的 package 宣告／路徑，然後重新建置並簽署。

## 簽署金鑰

此工作區建立了專用上傳金鑰，位於 `release-signing/upload-key.jks`；密碼在 `release-signing/UPLOAD_KEY_PASSWORD.txt`。憑證公開檔為 `release-signing/upload-certificate.pem`。請將金鑰和密碼分開備份並妥善保管，兩者不要上傳至版本控制或分享給他人。Android 專案 ZIP 不包含這些私密檔案。

在 Play Console 首次建立 App 時啟用 Play App Signing，使用此 upload key 上傳。後續每次更新都必須使用同一把 upload key 簽署。若遺失 upload key，需依 Play Console 程序重設。

## 自行建置

- Android Studio
- JDK 17
- Android SDK Platform 36、Build Tools 36.0.0
- Android Gradle Plugin 9.0.1、Gradle 9.1.0

在 Android Studio 開啟本資料夾並同步 Gradle。使用 Android Studio 的 **Build > Generate Signed Bundle / APK > Android App Bundle**，選擇 `release-signing/upload-key.jks` 與上述 alias `dailybookkeeping-upload` 來簽署更新版。每次發布前遞增 `versionCode`。

## Play Console 商店資料

尚需在 Play Console 補上商店截圖、512 × 512 商店圖示、1024 × 500 宣傳圖、公開隱私權政策網址、內容分級及資料安全問卷。隱私權政策草稿在 `privacy-policy.html`；上架前請補上開發者聯絡方式並發布到公開網址。

語音輸入會呼叫 Android 系統辨識服務。裝置第一次使用時會詢問麥克風權限；辨識服務是否需要網路，依裝置與服務提供者設定而定。App 本身沒有網路權限、廣告或分析 SDK。
