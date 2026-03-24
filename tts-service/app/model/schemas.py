from pydantic import BaseModel, Field


class TtsRequest(BaseModel):
    text: str = Field(..., min_length=1, max_length=2000)


class TtsResponse(BaseModel):
    status: str
    inputText: str
    resultText: str
