import httpx
from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials
from jose import jwt, JWTError
from app.config.settings import settings

security = HTTPBearer()

# JWK 캐시 (서비스 시작 시 Auth Server에서 공개키 조회)
_jwks_cache: dict = {}


async def get_jwks() -> dict:
    """Auth Server에서 JWK Set(공개키) 조회"""
    global _jwks_cache
    if not _jwks_cache:
        async with httpx.AsyncClient() as client:
            response = await client.get(settings.jwk_set_uri)
            _jwks_cache = response.json()
    return _jwks_cache


async def verify_token(
    credentials: HTTPAuthorizationCredentials = Depends(security)
) -> dict:
    """
    JWT 토큰 검증
    - Authorization: Bearer <token> 헤더에서 추출
    - Auth Server JWK Set으로 서명 검증
    """
    token = credentials.credentials
    credentials_exception = HTTPException(
        status_code=status.HTTP_401_UNAUTHORIZED,
        detail="유효하지 않은 토큰입니다",
        headers={"WWW-Authenticate": "Bearer"},
    )

    try:
        jwks = await get_jwks()
        # JWK에서 공개키 추출하여 검증
        payload = jwt.decode(
            token,
            jwks,
            algorithms=["RS256"],
            issuer=settings.jwt_issuer_uri,
            options={"verify_aud": False}  # 실습 환경 - audience 검증 생략
        )
        return payload
    except JWTError:
        raise credentials_exception


async def verify_service_token(
    credentials: HTTPAuthorizationCredentials = Depends(security)
) -> dict:
    """
    서비스 간 통신용 토큰 검증 (Client Credentials)
    - scope: service.read 확인
    """
    payload = await verify_token(credentials)
    scopes = payload.get("scope", "").split()
    if "service.read" not in scopes:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="서비스 권한이 없습니다"
        )
    return payload
