FROM python:3.12-slim

ENV PYTHONUNBUFFERED=1 \
    PIP_NO_CACHE_DIR=1 \
    HF_HOME=/home/user/.cache/huggingface

RUN apt-get update \
    && apt-get install -y --no-install-recommends git \
    && rm -rf /var/lib/apt/lists/* \
    && useradd -m -u 1000 user

USER user
ENV PATH=/home/user/.local/bin:$PATH
WORKDIR /home/user/app

# branch or tag of the public GitHub repo to deploy
ARG REPO_REF=feature/cloud-deployment
RUN git clone --depth 1 --branch ${REPO_REF} https://github.com/pallavkafle/TrialMind.git /home/user/src \
    && cp -r /home/user/src/ml-service/. /home/user/app/ \
    && rm -rf /home/user/src

# CPU-only torch first, then everything else the server needs at runtime
RUN pip install torch==2.15.0 --index-url https://download.pytorch.org/whl/cpu \
    && pip install -r requirements-runtime.txt

# download the sentiment model now so the first review is not slow
RUN python -c "from transformers import pipeline; pipeline('text-classification', model='distilbert-base-uncased-finetuned-sst-2-english')"

EXPOSE 7860
CMD ["uvicorn", "app:app", "--host", "0.0.0.0", "--port", "7860"]
