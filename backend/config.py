import os
from datetime import timedelta
from dotenv import load_dotenv

load_dotenv()


class Config:
    SECRET_KEY = os.getenv("SECRET_KEY", "dev-parkwise-secret-change-in-prod")
    JWT_SECRET_KEY = os.getenv("JWT_SECRET_KEY", "dev-parkwise-jwt-change-in-prod")
    QR_SIGNING_SECRET = os.getenv("QR_SIGNING_SECRET", "dev-parkwise-qr-hmac-key")
    SQLALCHEMY_DATABASE_URI = os.getenv(
        "DATABASE_URL",
        "mysql+pymysql://root:@127.0.0.1:3306/parkwise_ai",
    )
    SQLALCHEMY_TRACK_MODIFICATIONS = False
    SQLALCHEMY_ENGINE_OPTIONS = {"pool_pre_ping": True}
    JWT_ACCESS_TOKEN_EXPIRES = timedelta(hours=12)
    JWT_REFRESH_TOKEN_EXPIRES = timedelta(days=30)
    BOOKING_GRACE_PERIOD_MINUTES = int(os.getenv("BOOKING_GRACE_PERIOD_MINUTES", "15"))
    QUEUE_OFFER_EXPIRY_MINUTES = int(os.getenv("QUEUE_OFFER_EXPIRY_MINUTES", "5"))
    MAX_CONTENT_LENGTH = 8 * 1024 * 1024  # 8 MB upload limit


class TestConfig(Config):
    TESTING = True
    SQLALCHEMY_DATABASE_URI = "sqlite:///:memory:"
    SQLALCHEMY_ENGINE_OPTIONS = {}
