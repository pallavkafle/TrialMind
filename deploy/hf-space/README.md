---
title: TrailMind ML Service
emoji: 🧭
colorFrom: blue
colorTo: indigo
sdk: docker
app_port: 7860
pinned: false
---

# TrailMind ML service

FastAPI service for TrailMind: budget estimates, route optimisation, itineraries,
trip-text parsing and review safety analysis. Code lives at
https://github.com/pallavkafle/TrialMind (folder `ml-service`).

All endpoints except `/health` need the `X-ML-Key` header.
