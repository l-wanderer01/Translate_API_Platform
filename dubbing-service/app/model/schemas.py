from pydantic import BaseModel, Field


class DubbingRequest(BaseModel):
    text: str = Field(..., min_length=1, max_length=2000)


class DubbingResponse(BaseModel):
    status: str
    inputText: str
    resultText: str
