import logging
from fastapi import APIRouter
from app.model.schemas import TtsRequest, TtsResponse

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/api/tts", tags=["tts"])


@router.post("/infer", response_model=TtsResponse)
async def run_tts(request: TtsRequest):
    """
    POST /api/tts/infer
    
    Mock API: 실제 모델 연동 대신 텍스트 기반 응답 반환
    """
    logger.info("[TTS] 요청 수신 - text 길이: %s", len(request.text))
    return TtsResponse(
        status="tts-service 모델 서빙 완료",
        inputText=request.text,
        resultText=request.text,
    )
