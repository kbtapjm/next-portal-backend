# 백엔드 개발 규칙

## 작업 시작과 구조

- 이 폴더는 독립된 Git 저장소다. Git 명령과 Gradle 실행 기준은 이 폴더다.
- README, 관련 코드, `docs/authorization.md`, OpenAPI 명세와 기존 테스트를 먼저 확인한다.
- 이전 채팅은 결정 배경을 확인하는 자료로 사용하고, 현재 구현은 소스와 명세로 확인한다.
- Java 21 / Spring Boot 4.1 / Spring Data JPA / Querydsl을 유지한다.
- 모듈 의존성은 `admin/user → api → common`, `batch → common`이다.
- `api`는 공통 웹·인증 라이브러리이며 별도 실행 서버가 아니다.
- 기능별 패키지 안에서 `controller`, `service`, `dto`를 나눈다.
- 공유 Entity·관련 enum은 common의 기능별 `entity`, JPA Repository·Querydsl 조회는 `repository`에 둔다.
- 기본은 Controller → Service → Repository다. 필요가 확인된 기능부터 Port/Adapter를 검토한다.

## Java와 DTO

- 외부 요청·응답과 설정은 Record를 사용하고 외부 DTO는 기능별 dto 패키지에 파일 하나당 하나씩 둔다.
- 이름은 도메인 + 작업 + Request/Response 순서다. 예: `MemberCreateRequest`, `MemberUpdateRequest`, `RoleAssignRequest`.
- 단순 응답 매핑은 `Response.from(entity)` 안에서 `new Response(...)`로 생성하는 방식을 기본으로 한다.
- Builder는 필드가 많거나 선택적으로 조립해야 하는 경우만 필요성을 검토한다. 일괄 적용하지 않는다.
- 서비스·컨트롤러의 단순 생성자 주입은 `@RequiredArgsConstructor`와 final 필드를 사용한다.
- JPA Entity는 일반 클래스로 유지하고 필요한 `@Getter`, `@NoArgsConstructor(access = PROTECTED)`만 사용한다.
- `@Data`, `@Setter`를 사용하지 않는다. Entity 생성·변경과 초기화가 필요한 생성자는 직접 작성한다.
- 변환·집계에는 Stream, 타입별 분기에는 Java 21 패턴 매칭 switch 표현식을 활용한다.
- 전통적 switch/break, `if (obj instanceof Type)`와 수동 캐스팅을 사용하지 않는다.
- 컨트롤러 메서드 사이에 빈 줄을 두고 긴 애너테이션·매개변수·체인을 여러 줄로 정리한다.

## 인증·계약·설정

- RBAC + 세부 Permission을 재사용한다. ADMIN/USER 분류만으로 인가를 새로 구현하지 않는다.
- 마지막 활성 ADMIN, 시스템 역할, 본인 권한 변경 보호와 권한 변경 시 세션 무효화를 유지한다.
- 기존 API의 경로·필드·OpenAPI 스키마 이름은 의도적인 계약 변경이 아니면 유지한다.
- DB 변경은 기존 Flyway 이력 뒤에 새 마이그레이션으로 추가한다.
- 공통 YAML / `config/application-local.yml` / 운영 환경변수를 구분하고 로컬 비밀값은 Git에서 제외한다.
- 기존 MariaDB·Redis를 사용하고 테스트 데이터를 정리한다. 무관한 계정·세션을 삭제하지 않는다.

## 검증과 완료

- 변경에 맞는 기존 테스트를 수행한다. 전체 검증은 `.\gradlew.bat build`다.
- 실제 Redis 검증이 필요하면 `$env:ENABLE_REDIS_TESTS='true'`로 기존 통합 테스트를 실행한다.
- 패키지 이동 시 import, Spring/JPA 스캔, Querydsl Q 클래스와 API 명세를 확인한다.
- 기능·규칙·계약이 바뀌면 README와 명세를 갱신한다. 기획 요청만으로 코드를 변경하지 않는다.
- 사용자 변경과 실행 중인 서버를 보존한다. 커밋·푸시는 요청 범위에서 수행하고 한국어로 결과를 보고한다.
