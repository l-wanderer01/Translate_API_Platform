import logging
from fastapi import APIRouter
from app.model.schemas import SttRequest, SttResponse

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/api/stt", tags=["stt"])


@router.post("/infer", response_model=SttResponse)
async def run_stt(request: SttRequest):
    """
    POST /api/stt/infer

    Mock API: 실제 음성-텍스트 변환 대신 텍스트 기반 응답 반환
    """
    logger.info("[STT] 요청 수신 - text 길이: %s", len(request.text))
    return SttResponse(
        status="stt-service 모델 서빙 완료",
        inputText=request.text,
        resultText=request.text,
    )
