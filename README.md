# 스캔 풀이 (안드로이드 앱)

카메라를 문제 위로 지나가게 하면 2초마다 자동 촬영 → Claude가 풀이 → 정답을 한국어 음성으로 반복해서 읽어줍니다. 객관식 · 주관식 · 서술형 지원.

## APK 만드는 법 (PC 없이도 가능, GitHub 무료)
1. github.com 가입 → 오른쪽 위 **+** → **New repository** → 이름 `ScanSolver` → Create.
2. 저장소 화면에서 **uploading an existing file** 클릭 → 이 압축을 푼 폴더 안의 내용(`app`, `.github`, `build.gradle` 등)을 전부 끌어다 놓기 → **Commit changes**.
   - `.github` 폴더가 숨김이라 안 보이면, PC에서 숨김 파일 표시를 켜고 올리세요. 이 폴더가 있어야 자동 빌드됩니다.
3. 위쪽 **Actions** 탭 → `Build APK` 가 초록 체크가 될 때까지 5분쯤 기다리기.
4. 완료된 실행을 눌러 아래 **Artifacts** 의 `ScanSolver-apk` 다운로드 → 압축 풀면 `app-release.apk`.
5. 갤럭시로 APK를 옮겨 실행 → "출처를 알 수 없는 앱 설치" 허용 → 설치.

Android Studio가 있는 PC라면 이 폴더를 열고 ▶ Run 해도 됩니다.

## 처음 실행
- 카메라 권한 허용.
- 설정 → **Anthropic API 키** 입력 (console.anthropic.com 에서 발급, 사용량만큼 과금 · 한 장에 대략 10원대).
- 음성이 안 나오면: 휴대폰 설정 → 일반 → 텍스트 음성 변환 → 삼성 TTS, 언어 한국어 확인.

## 구성
- `app/src/main/assets/index.html` — 화면과 풀이 로직 (웹 버전과 동일)
- `app/src/main/java/.../MainActivity.java` — WebView, 카메라 권한, 삼성 TTS 연결, 화면 꺼짐 방지
