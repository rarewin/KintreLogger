# KintreLogger

筋トレ記録用のAndroidアプリ（Kotlin + Jetpack Compose）です。

## ローカルビルド手順

1. `local.properties` にAndroid SDKパスを設定します（gitignore済み）。

   ```properties
   sdk.dir=/path/to/Android/Sdk
   ```

2. ユニットテストとデバッグAPKビルドを実行します。

   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

## Firebase App Distribution による配布

[`.github/workflows/android-distribute.yml`](.github/workflows/android-distribute.yml) を使って、GitHub Actions から署名済み Release APK をビルドし、Firebase App Distribution へ配布できます。`master` へのプッシュ（アプリ・Gradle・ワークフロー変更時）または手動実行（`workflow_dispatch`）で動作します。

### 1. Firebase / GCP 側の準備

1. Firebase Console で既存または新規の Firebase プロジェクトを開く。
2. **Project Settings > Your apps** から Android アプリを追加し、パッケージ名に `org.tirasweel.kintrelogger` を登録してアプリID（`1:...:android:...`）を取得する。
3. **App Distribution > Testers & Groups** で `testers` グループを作成し、配布先のメールアドレスを追加する。
4. GitHub Actions から Workload Identity Federation で認証できるよう、GCP 側で Workload Identity Pool / Provider と配布用サービスアカウント（`Firebase App Distribution Admin` 権限）を用意する。

> [!NOTE]
> 他アプリ（KaimonoLogger 等）と Firebase プロジェクトや署名鍵を共有する場合、`RELEASE_*` と `GCP_*` は同じ値を利用でき、異なるのは主に `FIREBASE_APP_ID`（アプリごと）のみです。Workload Identity Pool の属性条件でリポジトリを制限している場合は、本リポジトリの許可も追加してください。

### 2. 署名用 Keystore の準備（未作成の場合）

```bash
keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias kintre
base64 -w 0 release.jks
```

### 3. GitHub Secrets / Variables の設定

リポジトリの **Settings > Secrets and variables > Actions** に以下を登録します。

#### Secrets

| Secret名 | 必須 | 内容 |
| :--- | :---: | :--- |
| `RELEASE_KEYSTORE_BASE64` | 必須 | Base64エンコードした署名用 Keystore |
| `RELEASE_STORE_PASSWORD` | 必須 | Keystore のパスワード |
| `RELEASE_KEY_ALIAS` | 必須 | 鍵のエイリアス名 |
| `RELEASE_KEY_PASSWORD` | 必須 | 鍵のパスワード |
| `FIREBASE_APP_ID` | 必須 | `org.tirasweel.kintrelogger` の Firebase App ID |
| `GCP_WORKLOAD_IDENTITY_PROVIDER` | 必須 | Workload Identity Provider のリソース名 |
| `GCP_SERVICE_ACCOUNT` | 必須 | 配布用サービスアカウントのメールアドレス |
| `GOOGLE_SERVICES_JSON` | 任意 | Firebase SDK導入後に `app/google-services.json` を使う場合のみ設定 |

#### Variables

| Variable名 | 必須 | 内容 |
| :--- | :---: | :--- |
| `FIREBASE_TESTER_GROUPS` | 任意 | 配布先テスターグループ（カンマ区切り。未設定時は `testers`） |

### 4. 配布の実行

- `master` に変更をプッシュすると自動実行されます（必須 Secrets が未設定の場合はスキップされ、Step Summary に未設定項目が表示されます）。
- GitHub の **Actions > Android App Distribution > Run workflow** から手動実行もできます（`release_notes`・`version_name`・`groups` を任意指定可能）。
- 既存の Debug 版から署名済み Release 版へ切り替える場合は署名が異なるため上書きインストールできません。事前にアプリ内の JSON エクスポートでデータをバックアップしてから切り替えてください。
