# ParkWise AI

**AI-Powered Smart Parking and Digital Permit Management System with Predictive Analytics and Intelligent Fraud Detection**

## Overview

ParkWise AI is a complete end-to-end B.Sc Computer Science final-year project built with:

- **Android Frontend (`app/`):** Kotlin, Jetpack Compose, Material Design 3, MVVM Architecture, Navigation Compose, StateFlow, Coroutines, Retrofit + OkHttp, Android Keystore AES-GCM token storage, DataStore, SQLite offline permit cache, CameraX, and ZXing QR code generation across **all 30 screens** (Driver + Security Officer portals).
- **Python Flask Backend (`backend/`):** Modular Flask REST API with Flask-SQLAlchemy, Flask-JWT-Extended, Flask-Migrate, PyMySQL, transactional double-booking prevention, configurable organization rules, virtual waiting queue with 5-minute parking offers, and audit logging.
- **MySQL 8 Database (`database/`):** 28 normalized tables (`parkwise_ai.sql`) with foreign keys, indexes, organization isolation, separated physical vs. reservation slot state, and a synthetic seed script (`seed_data.sql`).
- **AI / ML Engine (`backend/ai/`):**
  1. **ANPR (`number_plate_detection.py`):** OpenCV + YOLO + EasyOCR Indian plate extraction with graceful manual/OCR fallback.
  2. **Parking Occupancy Detection (`parking_detection.py`):** OpenCV + YOLOv8 car/motorcycle slot detection.
  3. **Demand Forecasting (`demand_prediction.py`):** Random Forest Regression trained on 10,000 synthetic occupancy observations with chronological train/test split, MAE/RMSE evaluation, and Joblib persistence.
  4. **Fraud Detection (`fraud_detection.py`):** Isolation Forest + rule-based validation generating manual review alerts (never auto-penalizing low OCR confidence).
  5. **Weighted Slot Recommendation (`recommendation.py`):** 40% walking distance, 25% price, 20% availability, 15% user preference.
  6. **AI Parking Assistant (`chatbot.py`):** Local Python NLP using TF-IDF + cosine similarity backed by live authenticated database queries (zero paid LLM APIs).

## Demonstration Accounts

| Role | Credentials |
|---|---|
| **Driver** | Email: `arjun.kumar@parkwise.demo` / Password: `Password@123` |
| **Security Officer** | Org: `City Mall Management` / Officer ID: `OFF-CM-001` / Password: `Officer@123` |
