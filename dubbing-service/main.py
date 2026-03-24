import logging
from fastapi import FastAPI
from app.router.dubbing_router import router
import os
import threading
import time
import requests

logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(name)s - %(message)s")
logger = logging.getLogger(__name__)

app = FastAPI(
    title="Dubbing Mock Service",
    description="API 플랫폼 번역 엔진 Mock - Dubbing",
    version="0.0.1"
)

app.include_router(router)


@app.get("/health")
async def health():
    return {"status": "UP", "service": "dubbing-service"}


def _normalize_eureka_url() -> str | None:
    raw = os.getenv("EUREKA_CLIENT_SERVICEURL_DEFAULTZONE")
    if not raw:
        return None
    return raw if raw.endswith("/") else raw + "/"


def _instance_id(port: int) -> str:
    return os.getenv("EUREKA_INSTANCE_ID", f"dubbing-service:{port}")


def _register_to_eureka() -> None:
    base = _normalize_eureka_url()
    if not base:
        logger.debug("[Eureka] SKIP: EUREKA_CLIENT_SERVICEURL_DEFAULTZONE not set")
        return

    host = os.getenv("EUREKA_INSTANCE_HOSTNAME", "dubbing-service")
    port = int(os.getenv("PORT", "8088"))
    app_name = os.getenv("EUREKA_APP_NAME", "dubbing-service").replace("-", "_").upper()
    instance_id = _instance_id(port)

    register_url = f"{base}apps/{app_name}"
    heartbeat_url = f"{base}apps/{app_name}/{instance_id}"

    payload = {
        "instance": {
            "instanceId": instance_id,
            "hostName": host,
            "app": app_name,
            "ipAddr": host,
            "status": "UP",
            "port": {"$": port, "@enabled": True},
            "homePageUrl": f"http://{host}:{port}/health",
            "statusPageUrl": f"http://{host}:{port}/health",
            "dataCenterInfo": {
                "@class": "com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo",
                "name": "MyOwn"
            }
        }
    }

    try:
        register_response = requests.post(register_url, json=payload, timeout=2)
        if register_response.status_code not in (200, 204):
            logger.warning("[Eureka] register failed: status=%s body=%s",
                           register_response.status_code, register_response.text)
            return

        while True:
            heartbeat_response = requests.put(heartbeat_url, timeout=2)
            if heartbeat_response.status_code not in (200, 204):
                logger.debug("[Eureka] heartbeat status=%s body=%s",
                             heartbeat_response.status_code, heartbeat_response.text)
            time.sleep(15)
    except Exception:
        logger.error("[Eureka] registration/heartbeat error", exc_info=True)


def _start_eureka_worker() -> None:
    thread = threading.Thread(target=_register_to_eureka, daemon=True)
    thread.start()


@app.on_event("startup")
async def startup_event():
    _start_eureka_worker()


if __name__ == "__main__":
    import uvicorn
    uvicorn.run("main:app", host="0.0.0.0", port=8088, reload=True)
