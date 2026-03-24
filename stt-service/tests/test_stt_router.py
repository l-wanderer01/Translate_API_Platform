from fastapi.testclient import TestClient

from main import app


def test_stt_infer_returns_mock_payload():
    client = TestClient(app)

    request = {"text": "안녕하세요"}
    response = client.post("/api/stt/infer", json=request)

    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "stt-service 모델 서빙 완료"
    assert body["inputText"] == request["text"]
    assert body["resultText"] == request["text"]
