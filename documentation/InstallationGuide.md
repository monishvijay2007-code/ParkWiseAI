# ParkWise AI — Installation & Setup Guide

## 1. MySQL 8 Database Setup

1. Install and start MySQL Server 8.0+.
2. Execute the schema and seed scripts:
   ```sql
   SOURCE database/parkwise_ai.sql;
   SOURCE database/seed_data.sql;
   ```
3. Verify `parkwise_ai` contains all 28 tables.

## 2. Python Flask Backend Setup

1. Navigate to `backend/`:
   ```powershell
   cd backend
   python -m venv venv
   .\venv\Scripts\Activate.ps1
   pip install -r requirements.txt
   ```
2. Copy `.env.example` to `.env` and update `DATABASE_URL` with your MySQL username and password:
   ```env
   DATABASE_URL=mysql+pymysql://root:your_password@127.0.0.1:3306/parkwise_ai
   ```
3. Train the Random Forest demand prediction model (generates `datasets/synthetic_occupancy_10000.csv` and `trained_models/demand_rf_model.joblib`):
   ```powershell
   python ai/demand_prediction.py
   ```
4. Start the Flask API server:
   ```powershell
   python app.py
   ```
   The API listens at `http://127.0.0.1:5000/`.

## 3. Android Application Setup

1. Open the project root in Android Studio.
2. **Android Emulator:** Connects automatically to `http://10.0.2.2:5000/` (configured in `app/build.gradle.kts` and `network_security_config.xml`).
3. **Physical Android Device:** Connect via USB with USB Debugging enabled and run:
   ```powershell
   adb reverse tcp:5000 tcp:5000
   ```
   Then set the API base URL to `http://127.0.0.1:5000/`.
4. Build and test from Windows PowerShell:
   ```powershell
   .\gradlew.bat assembleDebug
   .\gradlew.bat testDebugUnitTest
   ```

## 4. Optional Indian Number Plate YOLO Training

General COCO YOLO models detect vehicles, not Indian license plates. To enable YOLO plate cropping in `backend/ai/number_plate_detection.py`:
1. Obtain a licensed Indian License Plate dataset (e.g., Roboflow / Kaggle ANPR India in YOLO format).
2. Fine-tune `yolov8n.pt`:
   ```powershell
   yolo detect train data=indian_plates.yaml model=yolov8n.pt epochs=50 imgsz=640
   ```
3. Copy `runs/detect/train/weights/best.pt` to `backend/trained_models/indian_plate_yolo.pt`.
   When weights are not present, the backend automatically falls back to OpenCV + EasyOCR and manual entry for emulator testing.
