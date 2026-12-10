# 非線形タイマー (nonlinear timer)

Android タイマーアプリ。Kotlin + Jetpack Compose、minSdk 26 / targetSdk 35。
パッケージ名は `com.nonlinear.timer`(公開用に確定。旧 com.example.mindialtimer)。

## ビルド方法(重要)

プロジェクトのパスに日本語が含まれるため、このフォルダでは直接 `gradlew` が失敗する
(AGP の non-ASCII パス制限)。ビルドは ASCII 名のフォルダにコピーして行う:

1. `%LOCALAPPDATA%\Temp\nltimer_build` にソース一式をコピー(`.gradle`, `app/build` は除外)
2. `local.properties` はコピーしない。環境変数 `ANDROID_HOME=C:\Users\ecino\AppData\Local\Android\Sdk` をセットして実行
3. `./gradlew.bat assembleDebug` で `app/build/outputs/apk/debug/app-debug.apk` ができる
4. 端末へのインストール: `adb install -r <apk>`

## リリース関連

- 署名: `upload.keystore` + `keystore.properties`(プロジェクトルート)。**両方とも厳重にバックアップすること**
- リリースビルド: `./gradlew.bat bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`
- ストア用アイコン: `store_assets/ic_launcher_512.png`
- デザイン没案のバックアップ: `backup_tape_design/`(縦テープ・蛇行サーキット)

## リリース前に必要な作業

- ~~AdMob ID の差し替え~~ 完了。`app/build.gradle.kts` で debug=テスト用ID / release=本番ID(ca-app-pub-5419101132706357系)に分離済み。開発中は誤タップしても安全
- 公開後に AdMob 側でアプリをストア掲載にリンクさせること(配信制限の解除)
- Play Console でアプリ内商品 `remove_ads`(買い切り)を作成しないと「広告を消す」リンクに価格が出ず購入もできない
- ~~UMP 同意フォーム~~ 実装済み(UMP SDK 3.2.0)。EEA では初回起動時に同意フォーム、ドット列にプライバシー設定リンク。AdMob 側の GDPR メッセージは公開済み。デバッグでは EEA 地理偽装+テストデバイスID登録済み

## デバッグ用の隠し機能

- デバッグビルドでは、ページドット列を長押しすると購入済み状態を切り替えられる(情報バーの確認用)

## 構成

- `MainActivity.kt`: 画面全体・状態管理。タイマー状態の正本は TimerService の companion
- `TimerService.kt`: フォアグラウンドサービス。remaining()/fallen()/endWallMs を UI に提供
- `TimeScale.kt`: 非線形ダイヤルの角度↔時間変換(ゾーン境界は ZONE1_SEC/ZONE2_SEC)
- `DialDrawing.kt` / `HourglassDrawing.kt` / `Plate.kt`: 描画(Plate は購入者向け情報バーのテーマ別プレート)
- `InfoBar.kt`: 終了時刻・プリセット・リピートのバー(購入者のみ表示)
- `Billing.kt`: remove_ads の買い切り課金
- `Ads.kt`: ラージアンカーアダプティブバナー(高さ固定)

## 公開・運用の我が家のやり方(過去アプリと共通)

- GitHub アカウント `radar-xz-one` が `gh` CLI で認証済み
- 各アプリは同名の GitHub リポジトリ(公開)にソースを置き、GitHub Pages を有効化する
- プライバシーポリシーはリポジトリ直下の `privacy.html`(日英バイリンガル1ページ)に書き、
  `https://radar-xz-one.github.io/<リポジトリ名>/privacy.html` の URL を Play Console に登録する
  - このアプリ: https://radar-xz-one.github.io/NonlinearTimer/privacy.html
- 鍵ファイル・署名情報・aab/apk は絶対にコミットしない(.gitignore 済み)
- `radar-xz-one/radar-xz-one.github.io` リポジトリに app-ads.txt(pub-5419101132706357)がある
- 連絡先メール: ecinojo@gmail.com(ポリシー内に記載)
- 他のアプリ例: MemoDrop, CalendarMemo, dentaku-rates
