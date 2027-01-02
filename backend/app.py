from flask import Flask, jsonify
from config import Config
from extensions import db, jwt, migrate
from routes.ai_routes import ai_bp
from routes.auth_routes import auth_bp
from routes.booking_routes import booking_bp
from routes.maps_routes import maps_bp
from routes.notification_routes import notification_bp
from routes.overpass_routes import overpass_bp
from routes.parking_routes import parking_bp
from routes.permit_routes import permit_bp
from routes.security_routes import security_bp
from routes.vehicle_routes import vehicle_bp
from seed_db import seed_database


def create_app(config_class=Config):
    app = Flask(__name__)
    app.config.from_object(config_class)

    db.init_app(app)
    jwt.init_app(app)
    migrate.init_app(app, db)

    # Register modular blueprints
    app.register_blueprint(auth_bp)
    app.register_blueprint(vehicle_bp)
    app.register_blueprint(parking_bp)
    app.register_blueprint(booking_bp)
    app.register_blueprint(permit_bp)
    app.register_blueprint(security_bp)
    app.register_blueprint(ai_bp)
    app.register_blueprint(notification_bp)
    app.register_blueprint(maps_bp)
    app.register_blueprint(overpass_bp)

    @app.route("/api/health", methods=["GET"])
    def health():
        return jsonify({"success": True, "message": "ParkWise AI Flask API is running", "data": {"status": "UP"}}), 200

    @app.errorhandler(404)
    def not_found(_):
        return jsonify({"success": False, "error": "Endpoint not found"}), 404

    @app.errorhandler(500)
    def server_error(err):
        return jsonify({"success": False, "error": f"Internal server error: {err}"}), 500

    with app.app_context():
        db.create_all()
        seed_database(app.config["QR_SIGNING_SECRET"])

    return app


if __name__ == "__main__":
    application = create_app()
    application.run(host="0.0.0.0", port=5000, debug=True)
