from pydantic import BaseModel, Field


class SttRequest(BaseModel):
    text: str = Field(..., min_length=1, max_length=2000)


class SttResponse(BaseModel):
    status: str
    inputText: str
    resultText: str
