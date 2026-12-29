import base64
from typing import Dict, List, Optional


def detect_parking_spaces(
    image_base64: Optional[str] = None,
    slot_regions: Optional[List[Dict]] = None,
) -> Dict:
    """
    OpenCV + YOLO parking space occupancy detector.
    Detects cars (COCO class 2) and motorcycles (COCO class 3) and intersects
    vehicle bounding boxes with configured slot polygons/rectangles.
    """
    regions = slot_regions or [
        {"slot_code": "A01", "bbox": [10, 10, 120, 160]},
        {"slot_code": "A02", "bbox": [130, 10, 240, 160]},
        {"slot_code": "A03", "bbox": [250, 10, 360, 160]},
        {"slot_code": "A04", "bbox": [370, 10, 480, 160]},
    ]

    detected_vehicles = []
    method = "SIMULATED_FALLBACK"

    if image_base64:
        try:
            import cv2
            import numpy as np
            from ultralytics import YOLO

            img_bytes = base64.b64decode(image_base64.split(",")[-1])
            frame = cv2.imdecode(np.frombuffer(img_bytes, np.uint8), cv2.IMREAD_COLOR)
            if frame is not None:
                model = YOLO("yolov8n.pt")
                results = model.predict(frame, classes=[2, 3, 5, 7], verbose=False)
                for box in results[0].boxes:
                    x1, y1, x2, y2 = box.xyxy[0].tolist()
                    cls_id = int(box.cls[0].item())
                    detected_vehicles.append({
                        "type": "TWO_WHEELER" if cls_id == 3 else "CAR",
                        "center": [(x1 + x2) / 2.0, (y1 + y2) / 2.0],
                        "confidence": round(float(box.conf[0].item()), 3),
                    })
                method = "OPENCV_YOLOV8"
        except Exception:
            method = "OPENCV_FALLBACK"

    slot_statuses = []
    occupied_count = 0
    for region in regions:
        x1, y1, x2, y2 = region["bbox"]
        is_occupied = any(
            x1 <= v["center"][0] <= x2 and y1 <= v["center"][1] <= y2
            for v in detected_vehicles
        )
        if is_occupied:
            occupied_count += 1
        slot_statuses.append({
            "slot_code": region["slot_code"],
            "physical_status": "OCCUPIED" if is_occupied else "AVAILABLE",
        })

    return {
        "method": method,
        "total_slots": len(regions),
        "occupied_slots": occupied_count,
        "available_slots": len(regions) - occupied_count,
        "detected_vehicles": len(detected_vehicles),
        "slots": slot_statuses,
    }
