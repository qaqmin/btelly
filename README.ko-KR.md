[English](README.md) | [简体中文](README.zh-CN.md) | [日本語](README.ja-JP.md) | **한국어**

---

# <p align="center">B视机 · BTelly</p>
<p align="center"><strong>서드파티 Bilibili Android TV / 차량용 클라이언트 | 듀얼 플레이어 코어 · 탄막 댓글 · 공습 어시스턴트 · 청소년 모드 | Android 6.0 → 15 전 세대 지원 | Kotlin · MVVM · Koin · 광고 없음</strong></p>
<p align="center">
    <a href="https://github.com/qaqmin/btelly/releases/latest">
        <img alt="Latest Release" src="https://img.shields.io/github/v/release/qaqmin/btelly?style=flat&color=blue">
    </a>
    <a href="https://github.com/qaqmin/btelly/issues">
        <img alt="GitHub Issues" src="https://img.shields.io/github/issues/qaqmin/btelly?style=flat&color=red&label=%F0%9F%90%9B%20Bug%20%2F%20Feature">
    </a>
    <img alt="API" src="https://img.shields.io/badge/API-23%2B-brightgreen">
    <img alt="Android" src="https://img.shields.io/badge/Android-15%20ready-blue">
    <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.1.0-purple">
</p>

---

> ### 👤 메인테이너 근황 / Maintainer's Corner
> 본 프로젝트는 여가 시간에 유지보수하며, 리모컨 실기기 검수와 Mac 원격 빌드 머신으로 지속적으로 산출합니다.
> 보고된 버그는 하나하나 조사하고, 하나하나 수정합니다.
>
> - 📺 **테스트 기기**: Android TV 박스(리모컨 조작 검수 중심), 차량 표시 모드 대응 병행
> - 🚗 **차량 모드**: 설정 내 원클릭 전환, 텍스트와 터치 간격을 통일해 약 25% 확대, TV 모드는 변화 없음
>
> 📌 **계정 이전 공지(2026-10-10)**: 본 프로젝트의 GitHub 계정은 두 차례 제재되었습니다 — **min09577**와 **qaqmin09577**가 잇달아 불가항력적인 사유로 차단되어(리포지토리 모두 404) 두 개의 희생된 계정이 되었습니다.
> 프로젝트는 새 계정 **[qaqmin](https://github.com/qaqmin/btelly)**(으)로 전체 이전되었습니다.
> Codeberg 미러(min09577/btelly)는 계속 동기화 갱신하며 예비 채널로 남습니다.
> 앱 내 '업데이트 확인'은 **GitHub / Codeberg 듀얼 채널 감지**를 지원하며, 두 곳 중 더 최신 버전을 자동으로 선택합니다.
> 🔑 **v3.3.0 서명 키 변경 안내 (2026-12-03)**: `v3.3.0`부터 새로운 전용 정식 서명 키(`btelly_qaqmin`)를 사용합니다. **`v3.2.0` 이하 버전에서 업그레이드할 때는 기존 앱을 먼저 삭제한 뒤 설치해 주세요. `v3.3.0` 이후 버전부터는 모두 바로 덮어쓰기 업데이트가 가능합니다.**

---

## ☕ 후원 (Sponsor)

이 프로젝트는 여가 시간에 "애정으로" 만든 작품입니다. 여러분에게 도움이 되어 정말 기쁩니다. 다만 프로젝트가 발전함에 따라 테스트에 소모되는 API 토큰이 제 예상을 훨씬 넘어섰고, 오랜 디버깅까지 더해져 꽤 많은 휴식 시간을 투입했습니다(웃음).

혹시 이 프로젝트가 문제를 해결해 주었거나 삽질하는 시간을 줄여 주었다면, 후원을 환영합니다. 여러분의 후원은 모두 높은 API 청구서를 "회복"하는 데 쓰이며, 이는 제가 부담 없이 지속적으로 업데이트할 수 있는 가장 큰 원동력입니다.

물론 완전히 자발적이니 절대 부담 가지지 마세요. 쓰기 편하다고 느끼신다면 **Star** 하나만 눌러 주셔도 큰 힘이 됩니다!

> **Tip:** 높은 송금 수수료 부담을 피하기 위해 **BNB Smart Chain (BEP-20)** 네트워크를 이용해 주세요. 응원해 주셔서 감사합니다!

<p align="center">
    <img src="docs/images/sponsor_qr.png" alt="Sponsor QR (Binance · BEP-20)" width="360">
</p>

<p align="center"><i>바이낸스 수금 QR 코드 · Binance Wallet QR(USDT · BNB Smart Chain / BEP-20)</i></p>

---

## ✨ B视机를 선택하는 이유 / Why BTelly

| 특성 | 설명 |
|------|------|
| 📺 **TV/차량 듀얼 폼팩터** | 리모컨 조작을 위해 설계; 차량 모드에서 텍스트와 간격을 통일해 약 25% 확대, 일곱 가지 스킨 전역 적응 |
| 🎬 **전체 사이트 영상** | 애니·영화·드라마·UGC; 홈 추천/인기/랭킹/애니/영화 5대 탭 |
| 🔀 **듀얼 플레이어 코어** | ExoPlayer / IjkPlayer 자유롭게 전환, 다음 재생부터 적용; IjkPlayer는 패키지에 포함 배포(전 ABI), 추가 다운로드 불필요 |
| 📡 **라이브 & CCTV** | 라이브 탄막 실시간 표시; CCTV 1~17 채널을 리모컨 상하로 바로 전환 |
| 💬 **탄막 엔진** | Protobuf 프로토콜 파싱, 인물 영역 지능적 가림 방지 |
| 🗨️ **플레이어 내 댓글** | 재생 중 → 기타 작업 → 댓글, 댓글 영역이 플레이어 위에 바로 표시되어 BACK으로 플레이어로 복귀, 재생 중인 화면을 놓치지 않음 |
| ✈️ **공습 어시스턴트** | 광고/오프닝/엔딩 구간을 자동으로 스킵, 진행 바에 구간 마커 표시 |
| 🎮 **인터랙티브 영상 / 틱톡 모드** | 인터랙티브 분기 선택; 틱톡 모드에서 상하 스와이프로 추천 피드 전환 |
| 👶 **청소년 모드** | 설정 내 즉시 사용 가능한 자녀 보호 콘텐츠 필터링, 비밀 코드 불필요 |
| 🔍 **검색/즐겨찾기/기록** | 검색 후 바로 재생, 즐겨찾기 카드 스택, 시청 진행률 자동 이어보기 |
| ✨ **'Min화' 모션** | 포커스 스프링 / 리스트 플로팅 / Hero 전환, 마스터 스위치 하나로 애니메이션 제로 즉시 표시 |
| 📲 **QR 로그인** | TV에서 QR 스캔으로 빠르게 로그인, 인증 정보는 로컬에만 저장 |
| 🔒 **프라이버시 우선** | 트래킹 코드 없음, Bilibili API와만 통신하며 사용자 데이터를 수집·업로드하지 않음 |
| 📱 **초장기 세대 호환** | Android 6.0 (API 23)부터 Android 15 (API 35)까지 아우름 |

---

## 📖 소개

B视机(BTelly)는 **비공식** Bilibili Android TV / 차량용 클라이언트로, Kotlin으로 작성되었으며
MVVM + Koin 아키텍처와 청록빛 계열의 다크 자체 디자인 언어를 사용합니다. TV 리모컨과 차량 조작 환경을 위해 설계되어
큰 포커스, 넓은 간격, 리모컨만으로 모든 조작이 가능하며, 홈 탐색·영상 재생·탄막 인터랙션부터 정주행과 애니 추적까지의 완전한 흐름을 커버합니다.

> **⚠️ 고지:** 본 소프트웨어와 소스 코드는 학습 및 교류 목적으로만 사용 가능하며, 상업적 이용은 엄격히 금지됩니다. Bilibili와 아무런 관련이 없습니다.

### 🛠️ 기술 스택 / Tech Stack

- **Kotlin 2.1.0** · MVVM + Koin 의존성 주입
- **Coroutines + Flow + LiveData** 비동기
- **Retrofit + OkHttp + Gson** 네트워크 계층
- **Media3 (ExoPlayer) / IjkPlayer** 듀얼 플레이어 코어(CCTV는 WebView 경유)
- **탄막 엔진**(Protobuf 프로토콜 파싱)
- **DataStore Preferences** 데이터 저장
- **AndroidX** UI 컴포넌트
- **minSdk 23 (Android 6.0)** / **targetSdk 35 (Android 15)**

## 📷 앱 스크린샷

홈(추천 / 인기 / 랭킹 / 애니 / 영화)
<img width="960" height="540" alt="home" src="screenshots/home.png" />

재생 & 탄막
<img width="960" height="540" alt="player" src="screenshots/player.png" />

영상 상세
<img width="960" height="540" alt="detail" src="screenshots/detail.png" />

기기 정보 & 업데이트 확인
<img width="960" height="540" alt="about" src="screenshots/about.png" />

### v4.0.25 (2026-12-11) — CCTV 스트림 정밀 필터 및 만료 콜백 차단
- `CctvSniffFilter`를 추가하여 URL 경로 끝의 `.m3u8`만 허용하고 `p.data.cctv.com` 등 통계 요청 오탐을 차단했습니다.
- `sniffTargetGeneration` 가드로 채널 전환 후 이전 WebView 콜백이 하드웨어 디코딩 재생을 방해하지 않도록 수정했습니다.

## 🆕 v4.0.22 — 대규모 불통 링크 정리 및 기기 네트워크 기반 저빈도 헬스 필터

- **검증된 불통 IPTV 호스트 32곳 일괄 제거**: SSL 오류·타임아웃·403/404/500 노드를 정리하고 후야 룸은 공식 WUP 직결을 유지합니다.
- **기기 네트워크 기준 저빈도 헬스 필터(`ChannelHealthFilter`)**: 호스트당 1회 초경량 확인(최대 동시 6, 24시간 캐시)으로 속도 제한을 피하며, IPv4 전용 환경에서는 순수 IPv6 스트림을 자동 제외합니다. MENU에서 수동 재정리 가능.

## 🆕 v4.0.21 — 채널 즐겨찾기 고정 그룹, 전체 그룹 이어보기, 빠른 회선 전환 및 해상도 OSD

- **채널 즐겨찾기 영구 저장(`★ 我的收藏`)**: 채널 목록에서 오른쪽 키 또는 MENU 메뉴로 즐겨찾기를 토글할 수 있으며 재시작 후에도 최상단 그룹에 유지됩니다.
- **MENU 회선 전환 헤더 유지 및 전체 그룹 이어보기**: 수동 회선 전환 시 `User-Agent`/`Referer`/`Origin`을 보존하며 모든 M3U 그룹의 마지막 시청 채널을 자동 복원합니다.
- **빠른 다중 회선 페일오버 및 해상도 OSD**: IPv4 우선 DNS, 5s/8s 단축 타임아웃, 공식 CDN 우선 정렬, `http-referer` 파싱 및 실시간 해상도/회선 배지 표시를 지원합니다.

## 🆕 v4.0.20 — CCTV-1~17 전체 채널 HD 직결 보완 및 불통 IPTV 노드 자동 필터링

- **불통/타임아웃 IPTV 노드 자동 차단** 및 전체 CCTV 채널에 고화질 네이티브 H.264 직결 템플릿 자동 보완으로 CCTV-1~17 즉시 하드웨어 디코딩 재생 지원.

## 🆕 v4.0.19 — Huya 순환 채널 전체 공식 장시간 토큰 업그레이드 + CCTV 직접 재생 및 UA 전달 수정

- **Huya M3U 영화/드라마/애니 120초 끊김 완전 해결**: M3U의 `/huya/<roomId>` 링크를 자동 감지해 공식 WUP `huya_pc_exe` + `HYSDK` UA + H.264 엔진으로 전환(원본 URL 폴백 유지).
- **CCTV 채널 연결 불가 및 로딩 멈춤 수정**: M3U `http-user-agent` 파싱·전달 지원, `ghfast.top` 미러 우선 적용, CCTV 네이티브 H.264 직결 우선 재생 및 `/live.php` 리다이렉트 HLS의 IDR 키프레임 정렬 적용.

## 🆕 v4.0.18 — 일부 CCTV/HLS 채널 하드웨어 디코딩 녹색 화면 및 무화면 수정

- **HLS 녹색 화면 해소**: `HlsMediaSource`에서 `FLAG_ALLOW_NON_IDR_KEYFRAMES`를 제거하고 `allowChunklessPreparation`을 비활성화하여 IDR 키프레임 정렬 후 렌더링.
- **실제 첫 프레임 감시 및 `cctvchild` 매핑 보완**: `onRenderedFirstFrame` 기반 5초 무화면 자동 폴백을 CCTV 채널까지 확장하고 `cctvchild` → `CCTV14` 매핑 수정.

## 🆕 v4.0.17 — Huya 라이브 2분 주기 재버퍼링 근본 해결 (WUP PC 장기 토큰 + HYSDK UA)

- **2분마다 끊기는 CDN 차단 해소**: 미니프로그램 `tars_mp` 서명(약 120초마다 CDN EOF 종료)에서 공식 WUP `getCdnTokenInfoEx` PC 클라이언트 장기 토큰(`ctype=huya_pc_exe` + `rotl64(uid)` + `&codec=264` + 공식 `HYSDK` User-Agent)으로 업그레이드.
- **라이브 버퍼 창 최적화**: Media3 라이브 버퍼를 `5s~25s`로 조정하여 장시간 영화/애니 방송을 끊김 없이 재생.

## 🆕 v4.0.16 — Huya 영화 방송 몇 분 후 멈춤 현상 수정 (FLV 우선 + 자동 재연결)

- **FLV 연속 스트림 우선 및 9초 정지 감지 워치독**: 6초 짧은 HLS 슬라이딩 윈도우로 인한 멈춤을 방지하기 위해 FLV를 우선 사용하고, 화면 정지나 끊김 감지 시 공식 스트림 URL을 자동 재서명해 이어서 재생합니다.

## 🆕 v4.0.15 — Huya 공식 직연결 라이브 통합 (함께보기 / ACG / 인기)

- **플러그형 공식 직연결 아키텍처 (`LivePlatformProvider`)**: 불안정한 제3자 M3U 중계 대신 공식 API로 실시간 방송 중인 「虎牙·一起看(24시간 애니/영화)」·「二次元」·「热门」 채널을 최상단에 배치하고, 재생 시 멀티 CDN HLS/FLV 스트림을 즉시 서명해 재생합니다. 기존 사용자 지정 M3U 구독도 그대로 유지됩니다.

## 🆕 v4.0.14 — 채널 목록 길게 누름 포커스 이탈 수정 및 Huya 고안정 그룹 상단 배치

> - `FocusLockRecyclerView` 수직 포커스 잠금을 재작성하여 아래 방향키 길게 누를 때 커서가 화면 밖으로 튀거나 꼬이는 버그를 근본 수정하고, 고안정 Huya 롤링/이스포츠 그룹을 최상단에 배치했습니다.

## 🆕 v4.0.13 — 「채널」명칭 통일 및 사용자 지정 M3U 구독 추가

> - 탭과 설정 명칭을「채널(频道)」로 통일하고, 설정에 원하는 M3U 주소를 등록할 수 있는 사용자 지정 구독과 IPv4 우선 정렬을 추가했습니다.

## 🆕 v4.0.12 — 애니·영화·극장 그룹 복원 및 소리만 나오는 화면 수정

> - `v4.0.8`의 애니·영화·극장·스포츠·위성 그룹을 복원하면서 광고 하이재킹 IP만 차단하고, 비-IDR 키프레임 대응 및 6초 무화면 자동 회선 전환을 추가했습니다.

## 🆕 v4.0.11 — 국내 클린 직결 소스(CCTV·위성·키즈 애니) 복원 및 광고 소스 정밀 차단

> - `IPTV-CN` 국내 클린 스트림을 복원하고 전용「少儿动画」그룹을 추가했으며, 광고 오염 소스만 정밀 차단했습니다.

## 🆕 v4.0.10 — 광고 오염 소스 완전 제거 및 CCTV 403 수정

> - 광고 루프로 오염된 서드파티 생 IP 소스를 완전 제거하고 기존 캐시를 자동 삭제했으며, 공식 HTTPS 스트림만 허용하도록 강화했습니다.
> - CCTV 공식 스트림에 Cookie 전달을 보강하고 403 시 X5가 아닌 순정 System WebView로 안전하게 폴백하도록 수정했습니다.

## 🆕 v4.0.9 — iptv-org 글로벌 인기 채널 엄선 및 무료 네이티브 자막 지원

> - `iptv-org/iptv`에서 지역 제한 없는 24/7 고화질 공개 채널(국제 뉴스·다큐/스포츠·음악)을 엄선 통합했습니다.
> - Media3 네이티브 내장 자막(CEA-608/WebVTT) 켜기/끄기 및 공개 소스 즉시 새로고침을 `MENU` 바에 추가했습니다.

## 🆕 v4.0.8 — CCTV 네이티브 재생 & 공개 IPTV 정식 릴리스 (업데이트 감지 대응)

> - 앱 내 온라인 업데이트 감지를 위해 버전을 `v4.0.8`(`versionCode = 109`)으로 상향하고, Media3 ExoPlayer 기반 CCTV 네이티브 하드웨어 재생 및 공개 무료 M3U 다중 회선 자동 페일오버 기능을 포함했습니다.

## 🆕 v4.0.7 — CCTV 네이티브 하드웨어 재생 및 무료 공개 IPTV 소스 통합

> - X5 WebView 프리징으로 인한 무한 로딩 근본 해결: 1×1 헤드리스 System WebView로 공식 `.m3u8` 주소를 즉시 포착해 네이티브 **Media3 ExoPlayer** 하드웨어 디코딩으로 재생합니다.
> - 공개 무료 M3U 플레이리스트(`Guovin/iptv-api` / `IPTV-CN` / `iptv-org`, 6시간 캐시)를 통합하여 위성·지역·홍콩/마카오 채널 및 다중 회선 자동 페일오버를 지원합니다.

## 🆕 v4.0.6 — 새로운 적응형 아이콘 · 16:9 TV 배너 · 내장 6종 아이콘 전환

> - 기본 아이콘을「네온 리본 B」로 개편하고 사각형/원형 런처 모두에서 잘리지 않는 66% 안전영역 적응형 설계와 전용 16:9 Android TV 배너(`640×360`)를 추가했습니다.
> - 「설정 → 화면 → 앱 아이콘」에서 6종의 시네마 아이콘을 자유롭게 전환할 수 있으며 스플래시 및 상단 바 로고가 즉시 동기화됩니다.

## 🆕 v4.0.0 ~ v4.0.5 — 시네마 UI 전면 개편 및 라이브 개선

> - **v4.0.5**: 라이브 추천「팔로우」실시간 병렬 새로고침, 방송 중/오프라인 엄격 분리, 쇼핑/인터랙티브 상업 카테고리 자동 필터링.
> - **v4.0.4**: 라이브 추천「팔로우」오탐 필터 예외 처리 및 0명 방송 시에도 진입 헤더 유지.
> - **v4.0.3**: 라이브 카테고리 탭 D-Pad 이동 포커스 가시성 개선(고대비 실선 캡슐 + 2dp 화이트 테두리).
> - **v4.0.2**: 라이브 `MENU` 화질 전환 및 OSD 툴팁 수정, VPU 과부하 시 원본→블루레이 자동 하향, 홈 대형 배너 제거.
> - **v4.0.1**: 영상 상세 페이지 8×8 커버 주색상 무블러 앰비언트 배경 추가, TV 모드 뒤로가기 화살표 정리.
> - **v4.0.0**: 상단 플로팅 글래스 내비게이션, 7종 테마 토큰화, 시네마 플레이어 OSD, 3단 실시간 설정 화면 도입.

## 🆕 v3.1.0 — 라이브 '내 팔로우' 전면 개편

> ### 🏆 팔로우한 스트리머 전량 표시 · 방송 상태 한눈에
> 라이브 페이지의 '내 팔로우' 섹션 제목에서 OK를 누르면 팔로우 목록 페이지가 열립니다:
> **팔로우한 모든 스트리머를 페이지네이션으로 전량 표시**(홈 모듈의 소량 미리보기 제한 없음).
> 그룹 표시 — '방송 중'은 OK로 바로 라이브 방에, '방송 종료'는 OK로 해당 유저의 개인 공간으로 이동.
> 상단 요약 바에 '방송 중 N · 방송 종료 M'이 실시간 표시. 홈 팔로우 모듈의 카드 클릭도 수정했습니다.
> 카드 인기 표시도 수정 — 0 표시 대신 서버에서 사전 포맷된 시청자 수 텍스트를 보여주고, 방송 종료 카드는 배지를 숨깁니다.

## 🆕 v3.0.9 — 랭킹 탭 + 플레이어 내 댓글

> ### 🏆 랭킹 탭 + 플레이어 내 댓글
> 홈에 '랭킹' 탭 추가(추천/인기/랭킹/애니/영화 5단).
> 플레이어 '기타 작업' 패널에 댓글 진입점 추가, 댓글 영역이 플레이어 위에 바로 표시되고 BACK을 눌러도 재생이 중단되지 않음(겸사겸사 댓글 영역 컨테이너 누락으로 발생하던 크래시도 수정).
> 업데이트 감지가 듀얼 채널로 업그레이드.

## 🆕 v3.0.8 — Hero 전환: 표지가 상세 페이지로 날아간다

> ### 🖼️ 카드를 누르면 표지가 스스로 날아간다
> 영상 카드를 눌러 상세 페이지에 들어가면 표지가 카드 원래 위치에서 헤더 이미지 위치로 날아갑니다(300ms 감속 보간, 라운드는 비행에 따라 전환).
> 뒤로 가기를 누르면 다시 카드로 날아 돌아오며, 상세 페이지 내 관련 영상을 눌러도 같은 방식으로 이어집니다. 홈/피드/검색/즐겨찾기/기록의 모든 카드 진입점을 커버하며,
> 상세 데이터가 느리거나 인터페이스 실패 시 2.5s 대기 후 자동으로 철회되어 페이지를 막지 않습니다. 'Min화' 마스터 스위치로 제어됩니다.

## 🆕 v3.0.7 / v3.0.6 — 'Min화' 모션 전면 적용

> ### 🎞️ 리스트 플로팅 + 다이얼로그 스프링
> 홈/라이브 등 리스트가 첫 진입 시 stagger 플로팅(하위 항목 12%씩 점진적 지연, 14% 상승 + 페이드 인).
> 전체 16곳의 다이얼로그가 스프링으로 표시(0.92배 확대 반동 + 페이드 인), 홈/라이브 페이지 전환 시 페이드 인 —
> 모두 'Min화' 마스터 스위치로 제어: 끄면 애니메이션 제로 즉시 표시.

## 🆕 v3.0.5 — 'Min화' 애니메이션 마스터 스위치

> ### 🎛️ 스위치 하나, 두 가지 성격
> 설정 → 화면에 'Min화' 마스터 스위치 추가(기본 켜짐): 끄면 사이트 전체 모션이 애니메이션 제로 즉시 표시로 전환되어
> 시스템의 "동적 효과 줄이기"와 동등하며, 저성능 기기와 모션에 민감한 사용자에게 친화적입니다.

## 🆕 v3.0.4 — 포커스 스프링: 리모컨에도 "Apple 감성"

> ### 🍏 모션 기반 마련
> 영상 카드, 탭 chip, 내비게이션 바, 설정 행에 포커스하면 살짝 확대 반동하며 레이어가 상승하고,
> 포커스를 잃으면 감속하며 하강 — UiMotion / UiFocusMotion 중앙 토큰이 통일 구동.

## 🆕 v2.1.0 — B视机로 개명 · 듀얼 플레이어 코어 시대

> ### 🔀 ExoPlayer / IjkPlayer 자유 전환
> '플레이어 코어' 설정 추가: IjkPlayer가 영상과 라이브 재생을 지원(DASH 이중 트랙 로컬 MPD 합류, 라이브는 FLV/HLS 직접 연결), 코어 .so는 전 ABI 패키지 배포.
> Media3 Player 파사드로 구현되어 탄막/진행/제어 기존 체인은 수정 제로. 청소년 모드는 설정 내 직접 스위치로 변경되어 즉시 사용 가능.
>
> ### 🏷️ 브랜드 통일
> 화면, 아이콘, 코드 패키지명과 저장소 명명이 B视机(BTelly)(으)로 통일되고, 설치 식별자는 com.btelly로 전환.

## 💡 사용 팁 / Pro Tips

| 상황 | 권장 사항 |
|------|------|
| 🕹️ **리모컨 전용 조작** | OK로 재생/확인, BACK으로 단계별 뒤로; 영상 카드 길게 누르면 빠른 메뉴 호출 |
| 💬 **댓글 보기** | 재생 중 → 기타 작업 → 댓글; BACK을 누르면 플레이어로 복귀, 재생 중단 없음 |
| ✈️ **공습 어시스턴트** | 플레이어 진행 바에 스킵 가능 구간이 자동 표시, 설정 스위치를 따름 |
| 👶 **청소년 모드** | 설정 → 청소년 모드, 즉시 사용, 부적절 콘텐츠 차단 |
| 🔄 **업데이트 확인** | 설정 → 기기 정보 → 업데이트 확인(GitHub / Codeberg 듀얼 채널, 최신 버전 선택) |
| 🐛 **문제 해결 보조** | 정보 페이지에서 로그 보기 → 복사, issue 제출 시 로그를 첨부하면 한결 수월 |

## 💬 피드백과 기여 / Feedback and Contribution

🐛 버그 발견? 💡 좋은 아이디어? GitHub Issues로 제출해 주세요:

<p align="center">
    <a href="https://github.com/qaqmin/btelly/issues">
        <img alt="GitHub Issues" src="https://img.shields.io/github/issues/qaqmin/btelly?style=flat&color=red&label=%F0%9F%90%9B%20Bug%20%2F%20Feature">
    </a>
</p>

> 제출 시 **앱 로그**(정보 페이지 → 로그 보기 → 복사)를 함께 첨부해 주세요. 자세할수록 수정이 빠릅니다.

## 👨‍💻 원작자 / Original Author

본 프로젝트는 **[QAQMin (min09577)](https://github.com/min09577)** 이 개발하고 유지보수하며,
2026-09에 B视机(BTelly)(으)로 명칭을 변경했습니다.

> 🙏 **대부분의 화면과 조작 로직은 [BBLL](https://github.com/xiaye13579/BBLL)** 을 참고했으며,
> 일부 핵심 기능은 PiliPlus / BiliPai / Blbl을, Bilibili API 동작은
> [bilibili-API-collect](https://github.com/SocialSisterYi/bilibili-API-collect)을 참고했습니다.
> 위 오픈소스 프로젝트들에 진심으로 감사드립니다.

## 🔗 링크 모음

+ [SocialSisterYi/bilibili-API-collect](https://github.com/SocialSisterYi/bilibili-API-collect) - Bilibili API 수집 정리
+ [xiaye13579/BBLL](https://github.com/xiaye13579/BBLL) - 화면과 조작 로직의 주요 참고 구현
+ [bggRGjQaUbCoE/PiliPlus](https://github.com/bggRGjQaUbCoE/PiliPlus) / [jay3-yy/BiliPai](https://github.com/jay3-yy/BiliPai) / [cat3399/blbl](https://github.com/cat3399/blbl) - 일부 핵심 기능 참고

---

## 📋 버전 변경 이력 / Version History

| 버전 / Version | 날짜 / Date | 설명 / Description |
|---|---|---|
| v3.1.0 | 2026-10-11 | 🏆 **라이브 '내 팔로우' 개편** — 팔로우 스트리머 전량 페이지네이션 목록 · 방송 중/종료 그룹 · 방송 종료는 개인 공간 이동 · 팔로우 모듈 클릭과 카드 인기 표시 수정 |
| v3.0.9 | 2026-10-05 | 🗨️ **플레이어 내 댓글 + 랭킹 탭** · 듀얼 채널 업데이트 감지 · 댓글 영역 컨테이너 크래시 수정 |
| v3.0.8 | 2026-09-26 | 🖼️ **Hero 전환** — 표지가 상세 페이지로 날아감 · 전체 카드 진입점 커버 · 뒤로 가면 원위치로 복귀 |
| v3.0.7 | 2026-09-26 | 🎞️ **리스트 stagger 플로팅** — 홈/라이브 첫 진입 시 지연 상승 페이드 인 |
| v3.0.6 | 2026-09-26 | 🪀 **다이얼로그 스프링 표시** — 16곳 적용 · 홈/라이브 페이지 전환 페이드 인 |
| v3.0.5 | 2026-09-25 | 🎛️ **'Min화' 모션 마스터 스위치** — 원클릭으로 애니메이션 제로 즉시 표시 |
| v3.0.4 | 2026-09-25 | 🍏 **포커스 스프링** — 카드/탭/내비게이션 바 포커스 반동 · UiMotion 토큰 기반 |
| v3.0.3 | 2026-09-25 | 🚗 **차량 간격 적용 마무리** — 다이얼로그 + 상세 페이지 헤더 적용 · TV 모드는 변화 없음 |
| v3.0.2 | 2026-09-25 | 📺 **라이브 방 토큰화 마무리** — 방 카드/리스트 배경/빈 상태 문구 테마 통일 |
| v3.0.1 | 2026-09-25 | 🩺 **라이브 음영 동기 집중 개선** — HEVC 경로 14분 실기기 측정 무드리프트 |
| v3.0.0 | 2026-09-25 | 🎨 **아이콘 체계 전체 재작업 56개** · 차량 모드 전체화면 적용 · 즐겨찾기/사용자 공간 개편 · 구 색상 토큰 정리 |
| v2.1.0 | 2026-09-25 | 🏷️ **B视机 (BTelly) 개명** — 패키지명 com.btelly 전환 · **듀얼 플레이어 코어** · 청소년 모드 스위치 · 시작 페이지/설정 개편 |
| v2.0.4 | 2026-09-18 | 🐛 **탄막 스크롤 속도 수정** · 개인 공간 페이지 재제작 · 사용자 정보 팝업 공식 사이트 스타일 |
| v2.0.3 | 2026-09-10 | 🔤 **UI 글자 크기 5단계** · **영상 카드 크기 4단계** · 홈 로딩 스피너 수정 |
| v2.0.2 | 2026-09-10 | 🐛 검색 결과 뒤섞임/포커스 상실 수정 · 탄막 글자 크기 상한 100 · 초광폭 화면 한 줄 8카드 |
| v2.0.1 | 2026-09-10 | 🎫 **미리보기 고지 명확화** · 미리보기 종료 후 자동 재생 중단 · 일부 로딩 수정 |
| v2.0.0 | 2026-09-09 | 📦 **패키지명 변경 버전**(기존 버전 삭제 후 재설치 필요) · 뒤로 가기 포커스 이상 수정 |
| [▶ 전체 로그](CHANGELOG.md) | | 더 이른 버전(v1.2.0 ~ v1.6.x, 2025-04 ~ 2026-09)은 CHANGELOG.md를 참조하세요 |

---

## 🛠️ 빌드 설명 / Build Instructions

### 환경 요구 사항 / Prerequisites

- **JDK 17+**
- **Android SDK**(compileSdk 35)
- Android Studio(권장)

### 빌드 명령 / Build Commands

```bash
# 디버그 빌드 / Debug Build
./gradlew assembleDebug

# 릴리스 빌드 / Release Build
./gradlew assembleRelease
```

빌드 산출물은 `app/build/outputs/apk/` 디렉터리에 위치하며, 산출물 이름 형식은 `BTelly-v<버전>-<buildType>.apk` 입니다.

### 서명 설명 / Signing

릴리스 서명은 **Mac 원격 빌드 머신**이 통일 관리합니다(프로젝트당 키 하나, 최초 1회만 생성, 재생성 없음).
keystore 3종 세트는 **본 저장소에 없습니다**. 로컬에서 직접 릴리스를 빌드하려면 서명 구성을 직접 준비하세요.

```properties
# keystore.properties(버전 관리 시스템에 커밋 금지 / Do NOT commit)
storeFile=your_keystore_file.jks
storePassword=your_store_password
keyAlias=your_key_alias
keyPassword=your_key_password
```

> ⚠️ **주의 / Note:** `keystore.properties` 와 모든 `.jks` 파일을 버전 관리 시스템에 커밋하지 마세요.

---

## ⚠️ 고지 사항 / Disclaimer

<details>
<summary>🇨🇳 中文</summary>

1. 本软件为**非官方** Bilibili 客户端，与哔哩哔哩（上海宽娱数码科技有限公司）无任何关联。
2. 本软件及源码**仅供学习交流使用，严禁用于商业用途**。
3. 本项目不存储任何视频、弹幕、图片、文字内容，仅作播放呈现；相关内容版权归 Bilibili 及原创作者所有。
4. 本项目不收集、不上传任何用户数据；登录凭据仅保存在本地，不上传至任何第三方服务器。
5. 本项目「按现状」提供，不保证功能可用、稳定或持续更新；因使用本项目产生的任何直接或间接损失，作者不承担责任。
6. 不得在 B 站、官方账号区域（含微博评论区）及微信公众号宣传本项目；不得利用本项目牟利。
7. 若本项目侵犯了您的合法权益，请联系作者，确认后将在第一时间处理或下架。

</details>

<details>
<summary>🇯🇵 日本語</summary>

1. 本ソフトウェアは**非公式**の Bilibili クライアントであり、哔哩哔哩社とは一切の関係がありません。
2. 本ソフトウェアおよびソースコードは**学習・交流のみを目的としており、商業利用は厳禁**です。
3. 本ソフトウェアは動画・弾幕・画像・テキストを一切保存せず、再生呈现のみを行います。
4. 本ソフトウェアはユーザーデータを収集・アップロードしません。ログイン情報はローカルのみに保存されます。
5. 本ソフトウェアは「現状有姿」で提供され、機能の完全性・安定性・継続的な更新を保証するものではありません。

</details>

<details>
<summary>🇰🇷 한국어</summary>

1. 본 소프트웨어는 **비공식** Bilibili 클라이언트이며, 哔哩哔哩와는 아무런 관련이 없습니다.
2. 본 소프트웨어 및 소스코드는 **학습 및 교류 목적으로만 사용되며, 상업적 사용은 엄격히 금지**됩니다.
3. 본 소프트웨어는 영상·탄막·이미지·텍스트를 저장하지 않으며 재생만 제공합니다.
4. 본 소프트웨어는 사용자 데이터를 수집하거나 업로드하지 않습니다. 로그인 정보는 로컬에만 저장됩니다.
5. 본 소프트웨어는 기능의 완전성과 안정성을 보장하지 않습니다.

</details>

<details>
<summary>🇺🇸 English</summary>

1. This software is an **unofficial** Bilibili client and is not affiliated with Bilibili Inc.
2. This software and source code are **for learning and communication purposes only. Commercial use is strictly prohibited**.
3. This project stores no video, danmaku, image, or text content; it only presents playback. All related content copyrights belong to Bilibili and the original authors.
4. This project collects and uploads no user data; login credentials are stored locally only.
5. This software is provided "as is", without warranty of completeness, stability, or continued updates.

</details>

---

<p align="center">
    <sub>메인테이너 / Maintainer: <a href="https://github.com/qaqmin">qaqmin</a>(구 min09577) · Codeberg 미러: <a href="https://codeberg.org/min09577/btelly">min09577/btelly</a> · 소스 코드는 학습 및 교류 목적 전용</sub>
</p>
