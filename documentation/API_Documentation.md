# ParkWise AI — REST API Documentation

Base URL (Local): `http://127.0.0.1:5000/`  
Base URL (Android Emulator): `http://10.0.2.2:5000/`  
Response Envelope:
```json
{
  "success": true,
  "message": "...",
  "data": {}
}
```

## Authentication
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/api/register` | Public | Register driver account |
| POST | `/api/login` | Public | Driver login (rate-limited, returns JWT access + refresh) |
| POST | `/api/logout` | Optional | Logout session |
| POST | `/api/refresh` | Refresh JWT | Issue new access token |
| GET | `/api/profile` | Driver JWT | Fetch logged-in user profile |
| PUT | `/api/profile` | Driver JWT | Update profile & recommendation preference |
| POST | `/api/change-password` | Driver JWT | Change account password |

## Vehicles
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| GET | `/api/vehicles` | Driver JWT | List user's vehicles |
| POST | `/api/vehicles` | Driver JWT | Register vehicle (validates Indian plate format) |
| PUT | `/api/vehicles/{id}` | Driver JWT | Update vehicle or set default |
| DELETE | `/api/vehicles/{id}` | Driver JWT | Remove vehicle |

## Parking & Slots
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| GET | `/api/parking-locations` | Public | Search/filter locations (`query`, `vehicle_type`, `available_only`) |
| GET | `/api/parking-locations/{id}` | Public | Location details |
| GET | `/api/parking-slots/{locationId}` | Public | Floor-filtered slot layout (physical + reservation status) |
| GET | `/api/parking-availability` | Public | System-wide availability summary |

## Bookings & Waiting Queue
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/api/bookings` | Driver JWT | Create transactional booking (prevents double booking via row lock) |
| GET | `/api/bookings` | Driver JWT | List bookings (`status` optional) |
| GET | `/api/bookings/{id}` | Driver JWT | Booking detail |
| POST | `/api/bookings/{id}/cancel` | Driver JWT | Cancel booking, release slot, trigger queue offer |
| POST | `/api/queue/join` | Driver JWT | Join virtual waiting queue |
| GET | `/api/queue/status` | Driver JWT | Current queue position & active 5-min offer |
| POST | `/api/queue/leave` | Driver JWT | Leave waiting queue |
| POST | `/api/queue/accept` | Driver JWT | Accept parking offer within 5-minute window |

## Digital Permits
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/api/permits/apply` | Driver JWT | Apply for Single Visit, Daily, or Monthly permit |
| GET | `/api/permits` | Driver JWT | List user's permits (auto-expires past permits) |
| GET | `/api/permits/{id}` | Driver JWT | Permit detail |
| GET | `/api/permits/{id}/qr` | Driver JWT | Signed QR payload for ZXing rendering |
| POST | `/api/permits/{id}/renew` | Driver JWT | Renew permit validity & regenerate signature |
| POST | `/api/permits/verify` | Public | Verify permit payload + plate |

## AI / Machine Learning
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/api/ai/recognize-plate` | Public | ANPR (OpenCV + YOLO + EasyOCR / manual fallback) |
| POST | `/api/ai/detect-parking` | Public | OpenCV + YOLOv8 slot occupancy detection |
| POST | `/api/ai/predict-demand` | Public | Random Forest Regression hourly demand forecast |
| POST | `/api/ai/recommend-parking` | Public | Weighted Top-3 slot recommendations |
| POST | `/api/ai/detect-fraud` | Public | Isolation Forest + rule-based fraud evaluation |
| POST | `/api/ai/chatbot` | Driver JWT | TF-IDF + Cosine Similarity NLP assistant backed by MySQL |

## Security Officer Portal
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/api/security/login` | Public | Officer login scoped to organization |
| GET | `/api/security/dashboard` | Officer JWT | Gate occupancy, latest entry & pending alerts |
| POST | `/api/security/verify` | Officer JWT | Dual QR + ANPR verification & fraud alert generation |
| POST | `/api/security/entry` | Officer JWT | Log vehicle entry & mark slot OCCUPIED |
| POST | `/api/security/exit` | Officer JWT | Log vehicle exit, release slot & notify waiting queue |
| GET | `/api/security/alerts` | Officer JWT | List organization fraud/manual review alerts |
| POST | `/api/security/manual-review` | Officer JWT | Approve, reject, or request rescan on an alert |

## Notifications, Reports & History
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| GET | `/api/notifications` | Driver JWT | List user notifications |
| PUT | `/api/notifications/{id}/read` | Driver JWT | Mark notification read |
| POST | `/api/report-issue` | Driver JWT | Submit parking/gate issue ticket |
| GET | `/api/parking-history` | Driver JWT | Past completed/cancelled bookings |
