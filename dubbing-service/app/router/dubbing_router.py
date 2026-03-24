import logging
from fastapi import APIRouter
from app.model.schemas import DubbingRequest, DubbingResponse

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/api/dubbing", tags=["dubbing"])


@router.post("/infer", response_model=DubbingResponse)
async def run_dubbing(request: DubbingRequest):
    """
    POST /api/dubbing/infer

    Mock API: 실제 더빙/음성합성 파이프라인 대신 텍스트 기반 응답 반환
    """
    logger.info("[Dubbing] 요청 수신 - text 길이: %s", len(request.text))
    return DubbingResponse(
        status="dubbing-service 모델 서빙 완료",
        inputText=request.text,
        resultText=request.text,
    )
