from fastapi.testclient import TestClient

from main import app


def test_dubbing_infer_returns_mock_payload():
    client = TestClient(app)

    request = {"text": "こんにちは"}
    response = client.post("/api/dubbing/infer", json=request)

    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "dubbing-service 모델 서빙 완료"
    assert body["inputText"] == request["text"]
    assert body["resultText"] == request["text"]
