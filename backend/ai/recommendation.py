from typing import Dict, List


def recommend_best_slots(
    candidates: List[Dict],
    vehicle_type: str = "Car",
    priority: str = "BALANCED",
) -> List[Dict]:
    """
    Weighted Parking Recommendation Engine.
    Default weights:
      Walking distance = 40%
      Parking charges  = 25%
      Availability     = 20%
      User preferences = 15%
    Filters incompatible/unavailable slots first, normalizes inputs via min-max scaling,
    and returns the top 3 matches with transparent explanations.
    """
    # Filter compatible slots first
    is_two_wheeler = "two" in (vehicle_type or "").lower()
    is_ev = "ev" in (vehicle_type or "").lower()
    is_emergency = "emergency" in (vehicle_type or "").lower()

    compatible = []
    for c in candidates:
        stype = (c.get("slot_type") or "CAR").upper()
        if is_two_wheeler and stype not in ("TWO_WHEELER", "CAR"):
            continue
        if not is_two_wheeler and stype == "TWO_WHEELER":
            continue
        if stype == "PRIORITY" and not is_emergency:
            continue
        compatible.append(c)

    if not compatible:
        return []

    # Adjust weights according to user ranking preference
    if priority == "LOWER_PRICE":
        w_dist, w_price, w_avail, w_pref = 0.25, 0.45, 0.15, 0.15
    elif priority == "SHORTER_WALK":
        w_dist, w_price, w_avail, w_pref = 0.55, 0.15, 0.15, 0.15
    else:
        w_dist, w_price, w_avail, w_pref = 0.40, 0.25, 0.20, 0.15

    dists = [c["walking_distance_m"] for c in compatible]
    prices = [c["hourly_rate"] for c in compatible]
    avails = [c["available_spaces"] for c in compatible]

    min_d, max_d = min(dists), max(dists)
    min_p, max_p = min(prices), max(prices)
    min_a, max_a = min(avails), max(avails)

    scored = []
    for c in compatible:
        norm_dist = 1.0 if max_d == min_d else 1.0 - (c["walking_distance_m"] - min_d) / (max_d - min_d)
        norm_price = 1.0 if max_p == min_p else 1.0 - (c["hourly_rate"] - min_p) / (max_p - min_p)
        norm_avail = 1.0 if max_a == min_a else (c["available_spaces"] - min_a) / (max_a - min_a)
        pref_bonus = 1.0 if (is_ev and c["slot_type"] == "EV") or c["floor_name"] == "Level 1" else 0.65

        score = (w_dist * norm_dist) + (w_price * norm_price) + (w_avail * norm_avail) + (w_pref * pref_bonus)

        reasons = []
        if norm_dist >= 0.75:
            reasons.append(f"short {c['walking_distance_m']}m walk to entrance")
        if norm_price >= 0.75:
            reasons.append(f"competitive ₹{int(c['hourly_rate'])}/hr rate")
        if c["available_spaces"] >= 5:
            reasons.append(f"high availability ({c['available_spaces']} open)")
        if not reasons:
            reasons.append("balanced proximity, price, and availability")

        item = dict(c)
        item["score"] = round(float(score), 3)
        item["reason"] = "Recommended for " + " and ".join(reasons) + "."
        scored.append(item)

    scored.sort(key=lambda x: x["score"], reverse=True)
    return scored[:3]
