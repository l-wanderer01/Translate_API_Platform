from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    # 서버 설정
    app_port: int = 8085
    app_name: str = "recommend-service"

    # Eureka 설정
    eureka_server_url: str = "http://localhost:8761/eureka"
    eureka_instance_host: str = "localhost"

    # Auth Server
    jwt_issuer_uri: str = "http://localhost:9000"
    jwk_set_uri: str = "http://localhost:9000/oauth2/jwks"

    class Config:
        env_file = ".env"


settings = Settings()
