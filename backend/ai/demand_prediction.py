import os
from datetime import datetime, timedelta
from typing import Dict, List
import numpy as np

MODEL_PATH = os.path.join(os.path.dirname(__file__), "..", "trained_models", "demand_rf_model.joblib")
DATASET_PATH = os.path.join(os.path.dirname(__file__), "..", "datasets", "synthetic_occupancy_10000.csv")


def generate_synthetic_dataset(num_rows: int = 10000, save_csv: bool = True):
    import pandas as pd

    rng = np.random.default_rng(42)
    start_date = datetime(2025, 1, 1)
    rows = []
    for i in range(num_rows):
        day_offset = i // 20
        dt = start_date + timedelta(days=day_offset)
        hour = 6 + (i % 17)
        loc_id = 1 + (i % 10)
        dow = dt.weekday()
        month = dt.month
        is_weekend = 1 if dow >= 5 else 0
        is_holiday = 1 if (day_offset % 29 == 0) else 0
        is_event = 1 if (day_offset % 19 == 0 and loc_id in (1, 3, 8)) else 0
        capacity = 24

        base = 0.35
        if 17 <= hour <= 20:
            base += 0.38
        elif 11 <= hour <= 14:
            base += 0.25
        elif 8 <= hour <= 10:
            base += 0.15
        if is_weekend:
            base += 0.10 if loc_id in (1, 3, 8) else -0.05
        if is_holiday or is_event:
            base += 0.12

        noise = rng.normal(0, 0.05)
        occ_ratio = float(np.clip(base + noise, 0.08, 0.96))
        hist_occ = int(round(occ_ratio * capacity))
        avail = max(0, capacity - hist_occ)

        rows.append({
            "date": dt.strftime("%Y-%m-%d"),
            "hour": hour,
            "day_of_week": dow,
            "month": month,
            "weekend": is_weekend,
            "holiday": is_holiday,
            "special_event": is_event,
            "location_id": loc_id,
            "parking_capacity": capacity,
            "historical_occupancy": hist_occ,
            "available_spaces": avail,
        })

    df = pd.DataFrame(rows)
    if save_csv:
        os.makedirs(os.path.dirname(DATASET_PATH), exist_ok=True)
        df.to_csv(DATASET_PATH, index=False)
    return df


def train_demand_model() -> Dict:
    import joblib
    from sklearn.ensemble import RandomForestRegressor
    from sklearn.metrics import mean_absolute_error, root_mean_squared_error

    df = generate_synthetic_dataset(10000, save_csv=True)
    df = df.sort_values(["date", "hour"]).reset_index(drop=True)

    feature_cols = [
        "hour", "day_of_week", "month", "weekend",
        "holiday", "special_event", "location_id", "parking_capacity",
    ]
    split_idx = int(len(df) * 0.8)  # Chronological train/test split
    train_df, test_df = df.iloc[:split_idx], df.iloc[split_idx:]

    model = RandomForestRegressor(n_estimators=80, max_depth=12, random_state=42, n_jobs=-1)
    model.fit(train_df[feature_cols], train_df["available_spaces"])

    preds = model.predict(test_df[feature_cols])
    mae = float(mean_absolute_error(test_df["available_spaces"], preds))
    rmse = float(root_mean_squared_error(test_df["available_spaces"], preds))

    os.makedirs(os.path.dirname(MODEL_PATH), exist_ok=True)
    joblib.dump(model, MODEL_PATH)

    return {
        "rows": len(df),
        "train_rows": len(train_df),
        "test_rows": len(test_df),
        "mae": round(mae, 3),
        "rmse": round(rmse, 3),
        "model_path": MODEL_PATH,
    }


def _load_or_train_model():
    try:
        import joblib

        if os.path.exists(MODEL_PATH):
            return joblib.load(MODEL_PATH)
        train_demand_model()
        return joblib.load(MODEL_PATH)
    except Exception:
        return None


def predict_location_demand(location_id: int, location_name: str, capacity: int, date_str: str, target_hour: int) -> Dict:
    try:
        dt = datetime.strptime(date_str[:10], "%Y-%m-%d")
    except Exception:
        dt = datetime.utcnow()

    dow = dt.weekday()
    month = dt.month
    is_weekend = 1 if dow >= 5 else 0
    model = _load_or_train_model()

    sample_hours = [8, 10, 12, 14, 16, 18, 20, 22]
    hourly_forecast: List[Dict] = []

    for hr in sample_hours:
        if model is not None:
            pred_avail = float(model.predict([[hr, dow, month, is_weekend, 0, 0, location_id, capacity]])[0])
            expected_avail = int(max(0, min(capacity, round(pred_avail))))
        else:
            ratio = 0.80 if 17 <= hr <= 20 else (0.62 if 11 <= hr <= 14 else 0.35)
            expected_avail = int(max(0, round(capacity * (1.0 - ratio))))
        occ_pct = int(round(((capacity - expected_avail) / max(1, capacity)) * 100))
        hourly_forecast.append({
            "hour": hr,
            "label": f"{hr:02d}:00",
            "predicted_occupancy_pct": occ_pct,
            "expected_available_spaces": expected_avail,
        })

    if model is not None:
        target_avail = int(max(0, min(capacity, round(float(model.predict([[target_hour, dow, month, is_weekend, 0, 0, location_id, capacity]])[0])))))
    else:
        target_avail = hourly_forecast[0]["expected_available_spaces"]

    best_point = max(hourly_forecast, key=lambda p: p["expected_available_spaces"])
    peak_point = max(hourly_forecast, key=lambda p: p["predicted_occupancy_pct"])

    return {
        "location_id": location_id,
        "location_name": location_name,
        "date": dt.strftime("%Y-%m-%d"),
        "expected_available_spaces": target_avail,
        "peak_hours": f"{peak_point['hour']:02d}:00 - {min(23, peak_point['hour'] + 2):02d}:00",
        "recommended_arrival": best_point["label"],
        "model_label": "Estimated via Random Forest Regression (Chronological Split)",
        "hourly_forecast": hourly_forecast,
    }


if __name__ == "__main__":
    metrics = train_demand_model()
    print("Trained Random Forest Demand Model:", metrics)
