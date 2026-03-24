# API 중개 플랫폼 (MSA) 구현 가이드

본 프로젝트는 MSA 기반 번역 API 중개 플랫폼입니다.

## 서비스 구성

- `api-gateway` : 라우팅, JWT 전달, 공개/보호 경로 제어
- `user-service` : 사용자 인증/조회
- `course-service` : API 카탈로그 관리 (`/api/apis`)
- `enrollment-service` : 구매 등록/조회 (`/api/purchases`)
- `payment-service` : 결제 처리 및 결제 이력 조회 (`/api/payments`)
- `stt-service`, `tts-service`, `dubbing-service` : 번역 Mock 엔진
- `eureka-server` : 서비스 디스커버리
- `auth-server` : OAuth2 인증 서버

## 실행 방법

```bash
docker compose up --build
```

## 실행/중지/재시작

### 전체 서비스 시작

```bash
docker compose up -d
```

### 전체 서비스 중지

```bash
docker compose down
```

### 변경 반영 후 재실행(최신 빌드)

```bash
docker compose up --build -d
```

### 선택적 서비스 재시작

```bash
docker compose restart api-gateway
docker compose restart course-service enrollment-service payment-service
```

## 기본 포트

- API Gateway: `8080`
- User Service: `8081`
- API Catalog: `8082`
- Purchase: `8083`
- Payment: `8084`
- TTS: `8086`
- STT: `8087`
- Dubbing: `8088`

## 공개 API 요약

### API 카탈로그
- `POST /api/apis` : API 등록
- `GET /api/apis` : API 목록
- `GET /api/apis/{id}` : API 상세
- `GET /api/apis/category/{category}` : 카테고리 조회

### 구매
- `POST /api/purchases` : API 구매 요청
- `GET /api/purchases/user/{userId}` : 사용자 구매 목록

### 결제
- `GET /api/payments/{paymentId}` : 결제 단건 조회
- `GET /api/payments/user/{userId}` : 사용자 결제 이력

### 번역(모킹)
- `POST /api/translations/stt/infer` : `{ "status": "stt-service 모델 서빙 완료" }`
- `POST /api/translations/tts/infer` : `{ "status": "tts-service 모델 서빙 완료" }`
- `POST /api/translations/dubbing/infer` : `{ "status": "dubbing-service 모델 서빙 완료" }`

## 내부 연동 API

- `GET /api/apis/internal/exists/{id}`
- `POST /api/apis/internal/{id}/purchase-count`
- `GET /api/purchases/internal/history/{userId}`
- `POST /api/payments/internal/request`

## 비고

- `/internal/*` 경로는 Gateway에서 외부 공개를 차단합니다.
- `recommend-service`는 프로젝트에서 제거된 상태입니다.
- 결제는 PG 연동 없이 `mock` 정책으로 처리되며, 실패율은 설정값으로 제어합니다.

## 운영 가이드

### 로그 확인

```bash
docker compose logs -f api-gateway
docker compose logs -f enrollment-service payment-service
```

### 서비스 상태 점검

```bash
docker compose ps
docker compose exec api-gateway wget -qO- http://localhost:8080/actuator/health
```

### 확장(스케일아웃)

구독량이 많은 API 호출 경로만 별도로 늘리고 싶다면 다음처럼 조정할 수 있습니다.

```bash
docker compose up -d --scale course-service=2
docker compose up -d --scale enrollment-service=2
docker compose up -d --scale payment-service=2
```

※ `eureka-server`, `mariadb`, `kafka`, `auth-server` 등 공통 인프라는 과도한 스케일을 피하고, 필요 시 별도 HA 아키텍처로 전환하세요.

### 장애 대응 기본 체크

- DB 연결 실패: `mariadb`와 `lecturedb` 생성/접속 상태 확인
- 서비스 미등록: `eureka-server`의 Service 상태 조회 후 다시 기동
- 결제 실패가 과도: `payment-service`의 mock 실패율 설정 값 확인

### 설정값 예시

```bash
PAYMENT_MOCK_FORCE_FAIL_RATE=0.0
SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWK_SET_URI=http://auth-server:9000/oauth2/jwks
SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI=http://auth-server:9000
```
