# EduMind Mobile (Android)

Ứng dụng Android cho học viên của hệ thống EduMind (Kotlin, Jetpack Compose).

## Stack

Phiên bản chi tiết xem tại [`build.gradle.kts`](build.gradle.kts), [`app/build.gradle.kts`](app/build.gradle.kts) và [`gradle/wrapper/gradle-wrapper.properties`](gradle/wrapper/gradle-wrapper.properties). Project không dùng `gradle/libs.versions.toml`.

- **Build & SDK:** Gradle Wrapper, AGP, Kotlin, JDK (theo `compileOptions` / `kotlinOptions` trong `app/build.gradle.kts`)
- **UI:** Jetpack Compose, Material 3, Navigation Compose
- **DI & Async:** Dagger Hilt, Kotlin Coroutines, StateFlow
- **Network:** Retrofit (Gson), OkHttp
- **Local Storage:** Room (export schema tại `app/schemas/`), DataStore Preferences, `security-crypto`
- **Media & Image:** AndroidX Media3 (ExoPlayer, HLS), Coil, AndroidX Browser
- **Background:** WorkManager
- **Test:** JUnit, MockK, Turbine, Coroutines Test, Hilt Testing, Espresso, Compose UI Test

## Module UI

Các package chính trong `app/src/main/java/com/edumind/app/ui/`:

- `splash`, `onboarding`, `auth`: khởi động, đăng nhập, đăng ký, quên/đặt lại mật khẩu
- `home`, `explore`, `search`: trang chủ, khám phá khóa học, tìm kiếm
- `course`, `payment`: chi tiết khóa học, thanh toán, nhận callback deep link
- `player`, `notes`: video HLS, PiP, phụ đề, ghi chú
- `ai`: trợ giảng AI, tóm tắt bài học
- `quiz`, `exercise`: quiz trong video, bài tập, kết quả
- `progress`, `library`, `notification`, `profile`, `settings`: tiến độ, khóa học đã đăng ký, thông báo, hồ sơ, cài đặt

## Cấu trúc thư mục

```text
app/
├── schemas/                         # Room JSON schemas (room.schemaLocation)
├── proguard-rules.pro               # R8/ProGuard rules
└── src/
    ├── main/java/com/edumind/app/
    │   ├── data/
    │   │   ├── local/               # DataStore, Room (AppDatabase, dao, entity), EncryptedTokenStorage
    │   │   ├── model/               # Request/Response DTOs
    │   │   └── remote/              # Retrofit services, AuthInterceptor, TokenAuthenticator
    │   ├── di/                      # Hilt modules
    │   ├── repository/              # Interfaces, Remote/Local và Fake implementations
    │   ├── ui/                      # Screens, ViewModels, Navigation, Theme
    │   └── util/                    # Helpers
    └── test/                        # Unit tests
```

## Yêu cầu

- Android Studio (bản hỗ trợ phiên bản AGP trong `build.gradle.kts`)
- JDK đúng theo `sourceCompatibility` / `jvmTarget` trong `app/build.gradle.kts`
- Android SDK Platform tương ứng `compileSdk`

## Cấu hình `local.properties`

Tạo hoặc chỉnh sửa `local.properties` ở thư mục gốc (đã có trong `.gitignore`, không commit):

```properties
sdk.dir=<ANDROID_SDK_PATH>

# Base URL phải kết thúc bằng dấu / (yêu cầu của Retrofit)
API_BASE_URL_STAGING=<API_BASE_URL_STAGING>
API_BASE_URL_PROD=<API_BASE_URL_PROD>

# Cờ fake data cho bản debug (release luôn ép về false)
USE_FAKE_LESSON_API=false
USE_FAKE_QUIZ_API=false
USE_FAKE_EXERCISE_API=false
USE_FAKE_AI=false
USE_FAKE_PAYMENT=false

# Ký bản release
RELEASE_STORE_FILE=<KEYSTORE_PATH>
RELEASE_STORE_PASSWORD=<STORE_PASSWORD>
RELEASE_KEY_ALIAS=<KEY_ALIAS>
RELEASE_KEY_PASSWORD=<KEY_PASSWORD>
```

| Khóa | Bắt buộc | Ghi chú |
| :--- | :--- | :--- |
| `API_BASE_URL_STAGING` | Có (khuyến nghị) | Base URL dùng cho bản `debug` (`BuildConfig.API_BASE_URL`) |
| `API_BASE_URL_PROD` | Khi release | Base URL cho bản `release`; nếu trống sẽ fallback về `API_BASE_URL_STAGING` |
| `USE_FAKE_LESSON_API` | Không | Bật fake lesson API ở `debug` (mặc định `false`) |
| `USE_FAKE_QUIZ_API` | Không | Bật fake quiz repository ở `debug` (mặc định `false`) |
| `USE_FAKE_EXERCISE_API` | Không | Bật fake exercise repository ở `debug` (mặc định `false`) |
| `USE_FAKE_AI` | Không | Bật fake AI / summary repository ở `debug` (mặc định `false`) |
| `USE_FAKE_PAYMENT` | Không | Bật fake payment repository ở `debug` (mặc định `false`) |
| `RELEASE_STORE_FILE` | Khi release | Đường dẫn tệp `.jks` / `.keystore` |
| `RELEASE_STORE_PASSWORD` | Khi release | Mật khẩu keystore |
| `RELEASE_KEY_ALIAS` | Khi release | Alias của key |
| `RELEASE_KEY_PASSWORD` | Khi release | Mật khẩu key |

## Build & Test

Mở `edumind-mobile` bằng Android Studio, Gradle Sync và chạy trên thiết bị/emulator đáp ứng `minSdk`.

Windows (PowerShell):

```powershell
.\gradlew.bat :app:compileDebugKotlin
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
.\gradlew.bat assembleRelease
```

macOS / Linux:

```bash
./gradlew :app:compileDebugKotlin
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleRelease
```

## Deep Link

`MainActivity` (`launchMode="singleTask"`, `supportsPictureInPicture="true"`) đăng ký intent filter:

```text
edumind://payment/result
```

Callback URL thanh toán từ backend/cổng thanh toán cần khớp đúng scheme, host và path prefix này.

## Release & Signing

- Bản `release` bật `isMinifyEnabled = true`, `isShrinkResources = true` với `app/proguard-rules.pro`.
- Toàn bộ cờ `USE_FAKE_*` bị ép về `false` ở bản `release`.
- Không commit `*.jks`, `*.keystore` hoặc `local.properties`. Trên CI/CD, lấy các giá trị `RELEASE_*` và `API_BASE_URL_PROD` từ secret store để ghi `local.properties` tạm khi build.

## License

[MIT](LICENSE)
