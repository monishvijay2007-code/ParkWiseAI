import json
import os
from typing import Dict, Tuple

INTENTS_PATH = os.path.join(os.path.dirname(__file__), "..", "datasets", "chatbot_intents.json")


class ParkingChatbot:
    def __init__(self):
        with open(INTENTS_PATH, "r", encoding="utf-8") as f:
            self.intents = json.load(f)["intents"]
        self.patterns = []
        self.pattern_intents = []
        for intent in self.intents:
            for pattern in intent["patterns"]:
                self.patterns.append(pattern)
                self.pattern_intents.append(intent["tag"])

        self.vectorizer = None
        self.matrix = None
        try:
            from sklearn.feature_extraction.text import TfidfVectorizer

            self.vectorizer = TfidfVectorizer(ngram_range=(1, 2), stop_words="english")
            self.matrix = self.vectorizer.fit_transform(self.patterns)
        except Exception:
            self.vectorizer = None

    def classify(self, message: str) -> Tuple[str, float]:
        if self.vectorizer is not None and self.matrix is not None:
            from sklearn.metrics.pairwise import cosine_similarity

            vec = self.vectorizer.transform([message])
            sims = cosine_similarity(vec, self.matrix)[0]
            best_idx = int(sims.argmax())
            best_score = float(sims[best_idx])
            if best_score >= 0.18:
                return self.pattern_intents[best_idx], round(best_score, 4)

        lower = message.lower()
        for tag, keywords in [
            ("my_parking_space", ["where", "my space", "my slot", "parked"]),
            ("available_slots", ["how many", "available", "open slots", "free"]),
            ("permit_status", ["permit status", "my permit", "qr"]),
            ("parking_charges", ["charge", "price", "cost", "rate", "fee"]),
            ("session_expiry", ["expire", "remaining", "time left", "session"]),
            ("renew_permit", ["renew", "extend"]),
            ("queue_position", ["queue", "waiting", "position"]),
        ]:
            if any(k in lower for k in keywords):
                return tag, 0.75
        return "fallback", 0.0

    def answer(self, message: str, db_context: Dict) -> Dict:
        intent, conf = self.classify(message)

        if intent == "my_parking_space":
            booking = db_context.get("active_booking")
            if booking:
                reply = (
                    f"Your active reservation ({booking['booking_reference']}) is at {booking['location_name']}, "
                    f"Slot {booking['slot_code']} ({booking['floor_name']}) for vehicle {booking['vehicle_registration']}."
                )
            else:
                reply = "You don't have an active parking booking right now. Tap 'Find Parking' to reserve a space."

        elif intent == "available_slots":
            summary = db_context.get("availability_summary", [])
            if summary:
                lines = [f"• {loc['name']}: {loc['available']} / {loc['total']} open (₹{int(loc['rate'])}/hr)" for loc in summary[:4]]
                reply = "Live parking availability:\n" + "\n".join(lines)
            else:
                reply = "No parking locations are currently loaded."

        elif intent == "permit_status":
            permit = db_context.get("latest_permit")
            if permit:
                reply = (
                    f"Your permit {permit['permit_code']} ({permit['permit_type']}) at {permit['location_name']} "
                    f"is currently {permit['status']} and valid until {permit['valid_until'][:16]}."
                )
            else:
                reply = "You have no digital permits yet. Apply from the Permits tab to generate a signed QR pass."

        elif intent == "parking_charges":
            summary = db_context.get("availability_summary", [])
            rates = ", ".join([f"{loc['name']} ₹{int(loc['rate'])}/hr" for loc in summary[:4]])
            reply = f"Current hourly car rates: {rates}. Two-wheeler rates start from ₹10–₹20/hr."

        elif intent == "session_expiry":
            booking = db_context.get("active_booking")
            if booking:
                reply = (
                    f"Your booking {booking['booking_reference']} at {booking['location_name']} (Slot {booking['slot_code']}) "
                    f"is scheduled until {booking['booking_date']} {booking['end_time']} (15-min arrival grace period included)."
                )
            else:
                reply = "You have no active parking session running at the moment."

        elif intent == "renew_permit":
            reply = (
                "To renew a permit, open the 'Permits' tab in the bottom navigation bar and tap 'Renew' on any active or expired permit card."
            )

        elif intent == "queue_position":
            queue = db_context.get("queue_status")
            if queue and queue.get("in_queue"):
                reply = (
                    f"You are at position #{queue['position']} in the waiting queue for {queue['location_name']} "
                    f"(estimated wait: {queue['estimated_wait_minutes']} mins, status: {queue['status']})."
                )
            else:
                reply = "You are not currently in any waiting queue."

        else:
            reply = (
                "I can help with your parking slot location, live slot availability, permit status, parking charges, "
                "session expiry, permit renewal, and waiting queue position. Try one of the suggested questions above!"
            )

        return {
            "reply": reply,
            "intent": intent,
            "confidence": conf,
            "suggestions": [
                "Where is my parking space?",
                "How many parking slots are available?",
                "What is my permit status?",
                "What are the parking charges?",
                "When does my parking session expire?",
                "What is my waiting queue position?",
            ],
        }


_chatbot_instance = None


def get_chatbot() -> ParkingChatbot:
    global _chatbot_instance
    if _chatbot_instance is None:
        _chatbot_instance = ParkingChatbot()
    return _chatbot_instance
