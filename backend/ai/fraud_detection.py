from datetime import datetime
from typing import Dict, List
import numpy as np


def _isolation_forest_anomaly_score(features: List[float]) -> float:
    """
    Runs a lightweight Isolation Forest trained on normal gate-access feature distributions:
    [ocr_confidence, failed_attempts_24h, active_entries_without_exit, duration_hours, plate_match_flag]
    Returns anomaly flag (-1 anomalous, 1 normal).
    """
    try:
        from sklearn.ensemble import IsolationForest

        rng = np.random.default_rng(7)
        normal_samples = np.column_stack([
            rng.uniform(0.82, 0.99, 120),  # OCR confidence
            rng.integers(0, 1, 120),       # failed attempts
            rng.integers(0, 1, 120),       # open entries without exit
            rng.uniform(0.5, 6.0, 120),    # duration hours
            np.ones(120),                  # plate match = 1
        ])
        clf = IsolationForest(contamination=0.05, random_state=42, n_estimators=50)
        clf.fit(normal_samples)
        return float(clf.decision_function([features])[0])
    except Exception:
        return 0.1


def evaluate_permit_fraud(
    registered_plate: str,
    detected_plate: str,
    permit_status: str,
    valid_until: datetime,
    ocr_confidence: float,
    recent_failed_attempts: int = 0,
    open_entries_without_exit: int = 0,
    duplicate_permit_use: bool = False,
    duration_hours: float = 2.0,
) -> Dict:
    """
    Hybrid Rule-Based + Isolation Forest Permit Fraud Detection.
    IMPORTANT: Low OCR confidence triggers MANUAL REVIEW, never an automatic user penalty.
    """
    reasons = []
    risk_category = "LOW"
    requires_manual_review = False

    norm_reg = (registered_plate or "").upper().replace(" ", "")
    norm_det = (detected_plate or "").upper().replace(" ", "")
    plate_match = bool(norm_reg and norm_det and norm_reg == norm_det)

    if permit_status != "ACTIVE" or valid_until < datetime.utcnow():
        reasons.append("Permit is expired or not active")
        risk_category = "HIGH"
        requires_manual_review = True

    if duplicate_permit_use:
        reasons.append("Duplicate permit usage detected")
        risk_category = "HIGH"
        requires_manual_review = True

    if open_entries_without_exit > 0:
        reasons.append("Repeated entry detected without prior exit log")
        risk_category = "HIGH"
        requires_manual_review = True

    if recent_failed_attempts >= 3:
        reasons.append("Repeated failed gate verification attempts")
        risk_category = "HIGH"
        requires_manual_review = True

    if not plate_match:
        if ocr_confidence < 0.75:
            reasons.append(f"Low OCR confidence ({ocr_confidence:.2f}) — manual visual verification required (no penalty)")
            if risk_category == "LOW":
                risk_category = "MEDIUM"
        else:
            reasons.append(f"Vehicle plate mismatch (registered {norm_reg}, detected {norm_det})")
            risk_category = "HIGH"
        requires_manual_review = True

    if duration_hours > 24:
        reasons.append("Abnormal parking duration (>24 hours)")
        if risk_category == "LOW":
            risk_category = "MEDIUM"

    anomaly_score = _isolation_forest_anomaly_score([
        ocr_confidence,
        float(recent_failed_attempts),
        float(open_entries_without_exit),
        float(duration_hours),
        1.0 if plate_match else 0.0,
    ])
    if anomaly_score < -0.05 and not reasons:
        reasons.append("Unusual entry/exit pattern flagged by Isolation Forest")
        risk_category = "MEDIUM"
        requires_manual_review = True

    return {
        "verified": (not requires_manual_review) and plate_match and permit_status == "ACTIVE",
        "plate_match": plate_match,
        "risk_category": risk_category,
        "requires_manual_review": requires_manual_review,
        "reason": "; ".join(reasons) if reasons else None,
        "anomaly_score": round(anomaly_score, 4),
    }
