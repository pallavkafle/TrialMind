const express = require("express");
const protect = require("../middleware/auth");
const ml = require("../controllers/mlController");
const { chatLimiter } = require("../middleware/security");

const router = express.Router();

router.get("/health", ml.health);
router.get("/destinations", ml.destinations);

router.post("/budget", protect, ml.budget);
router.post("/route", protect, ml.route);
router.post("/itinerary", protect, ml.itinerary);
router.post("/analyze-review", protect, ml.analyzeReview);
router.post("/parse-trip", protect, ml.parseTrip);
router.post("/chat/turn", protect, chatLimiter, ml.chatTurn);
router.post("/chat", protect, chatLimiter, ml.chat);

module.exports = router;