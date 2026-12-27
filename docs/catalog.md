# 데이터 카탈로그 MVP

## 구현 범위

관리자·사용자가 데이터셋의 설명·스키마·분류·원천을 수동 등록하고, 사용자 신청은 관리자 승인 후 카탈로그에 공개합니다.
기준금리 변경 이력을 첫 사례로 사용하며 포털을 금융 데이터 전용으로 제한하지 않습니다.

데이터셋 이름·설명·제공기관·http(s) 원문 링크·카테고리·컬럼 1개 이상은 필수입니다.
태그는 최대 20개(각 50자), 컬럼은 최대 200개입니다. 컬럼은 이름·타입·설명·단위·필수 여부를 기록합니다.
갱신 주기·정보 기준일·이용 조건도 등록할 수 있습니다. 중복 컬럼명과 계정 정보가 포함된 원문 URL은 거부합니다.
타입은 스키마 설명 값이며 입력한 타입으로 실제 DB DDL을 실행하지 않습니다.
카테고리는 문자열, 태그는 공백 제거·소문자 정규화한 집합으로 관리합니다. 별도 분류 마스터 편집 기능은 없습니다.

## 상태와 공개 정책

| 작업 | 결과 |
|---|---|
| 사용자 등록·수정·재신청 | PENDING |
| 관리자 직접 등록·수정 | publish=true: APPROVED, false: DRAFT |
| 관리자 승인 | PENDING → APPROVED |
| 관리자 반려 | PENDING → REJECTED, 사유 필수 |
| 본인 신청 취소·공개 중단, 관리자 공개 중단 | DRAFT |

PENDING·REJECTED·DRAFT는 등록자와 조회 권한을 가진 관리자만 볼 수 있습니다.
일반 카탈로그에는 APPROVED만 포함합니다. 사용자 수정 시 이전 공개본도 즉시 카탈로그에서 제외하며 재승인 후 다시 공개합니다.
승인 이력은 등록자·관리자 상세에서만 반환합니다. 다른 일반 사용자와 목록 응답에는 이력·반려 사유를 포함하지 않습니다.
권한이 없는 비공개 데이터셋과 다른 사람의 수정 대상은 404로 응답합니다.
모든 수정·검토·공개 중단은 현재 version을 요구하고 낙관적 잠금으로 동시 변경을 보호합니다.
비로그인 조회·공개 회원가입·자료 삭제·별도 공개 버전 보관은 제공하지 않습니다.

## API

관리자 서버 기본 8080, 사용자 서버 기본 8081(현재 로컬 YAML은 18081)입니다.
브라우저는 각 Next.js 앱의 같은 출처 `/api/*`를 통해 호출합니다.
권한 조건은 [authorization.md](authorization.md)를 따릅니다.

| 메서드 | 경로 | 기능 |
|---|---|---|
| POST | `/api/user/auth/login` | 사용자 로그인 |
| POST | `/api/user/auth/refresh` | 사용자 세션 회전 |
| GET | `/api/user/auth/me` | 본인 정보·역할·권한 |
| POST | `/api/user/auth/logout` | 사용자 로그아웃 |
| GET | `/api/user/datasets` | 승인된 카탈로그 검색 |
| GET | `/api/user/datasets/mine` | 본인 등록 내역·상태 검색 |
| GET | `/api/user/datasets/{id}` | 허용된 상세·컬럼·출처 조회 |
| POST | `/api/user/datasets` | 등록 신청 |
| PUT | `/api/user/datasets/{id}` | 수정·재신청 |
| PUT | `/api/user/datasets/{id}/withdraw` | 본인 신청 취소·공개 중단 |
| GET | `/api/admin/datasets` | 전체 목록·승인 대기 검색 |
| GET | `/api/admin/datasets/{id}` | 상세·검토 이력 |
| POST | `/api/admin/datasets` | 관리자 등록 |
| PUT | `/api/admin/datasets/{id}` | 관리자 수정·공개 설정 |
| POST | `/api/admin/datasets/{id}/reviews` | 승인·반려 |
| PUT | `/api/admin/datasets/{id}/withdraw` | 관리자 공개 중단 |

목록은 0부터 시작하는 page, size(1~100)를 사용하며 최신 변경순·ID 역순입니다.
keyword는 이름·설명·제공기관의 부분 검색, category·tag는 정확한 분류 검색입니다.
상태 필터는 관리자 목록·본인 내역에서만 적용됩니다. 일반 카탈로그의 상태는 항상 APPROVED로 고정됩니다.
등록·수정은 DatasetSaveRequest, 검토는 DatasetReviewRequest, 공개 중단은 DatasetVersionRequest를 사용합니다.
검토 요청은 decision(APPROVE/REJECT), reason, version을 전달합니다.
상세 JSON 계약은 실행 서버에서 생성한 [관리자 OpenAPI](openapi.json)와 [사용자 OpenAPI](openapi-user.json)를 참고하세요.

## DB와 모듈

Flyway V3가 portal_dataset, portal_dataset_column, portal_dataset_tag, portal_dataset_review와 신규 권한을 추가합니다.
기존 테이블·계정·역할 배정을 삭제하지 않습니다. 적용 전 DB 백업을 권장하며 로컬 백업은 Git 제외 경로 `.local-backups/`에 보관합니다.
배포 시 기존 관리자·사용자 서버를 중지한 뒤 새 버전을 실행하세요. 두 서버는 같은 DB 스키마를 사용합니다.

Entity·Repository는 common/dataset, 공유 데이터셋 서비스·DTO와 인증 세션 서비스는 api에 둡니다.
관리자·사용자 Controller는 각 실행 모듈에 두고 HTTP 접근 범위와 서비스 작업 권한을 함께 적용합니다.
프론트엔드는 shared에 등록·목록·상세 컴포넌트를 공유하고 앱별로 같은 출처의 API 클라이언트를 연결합니다.

## 검증과 후속 범위

관리자·사용자 통합 테스트는 등록·공개·소유자·권한 분리·반려 사유·재승인·오래된 version·검색·입력 검증을 확인합니다.
기존 인증·RBAC 회귀 테스트와 사용자 클라이언트 회전·경합 테스트도 실행합니다.
실제 MariaDB·Redis·Next.js 연결과 데스크톱·모바일 브라우저에서도 등록→승인→탐색 및 수정 후 재승인을 검증했습니다.

첫 MVP의 원천은 등록자가 기재한 기관·원문 링크입니다. 실제 가공·적재 경로를 자동 수집한 계보가 아닙니다.
원본 파일 업로드·다운로드, ECOS 등 외부 API 수집, 원본 행 조회·분석, 자동 계보·그래프는 후속 범위입니다.
현재 제공되는 카탈로그 JSON API와 원본 데이터 제공 API를 구분합니다.
