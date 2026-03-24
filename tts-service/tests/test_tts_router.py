from fastapi.testclient import TestClient

from main import app


def test_tts_infer_returns_mock_payload():
    client = TestClient(app)

    request = {"text": "hello"}
    response = client.post("/api/tts/infer", json=request)

    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "tts-service 모델 서빙 완료"
    assert body["inputText"] == request["text"]
    assert body["resultText"] == request["text"]
