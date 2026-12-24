# KawaAI partner API
# Build from the backend/ directory:  docker build -t kawaai-api .
# The model is mounted at runtime (not baked into the image):
#   docker run -p 8000:8000 --env-file .env -v "$PWD/../models:/models:ro" \
#     -e MODEL_PATH=/models/student_best.keras kawaai-api

FROM python:3.12-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    TF_CPP_MIN_LOG_LEVEL=2

WORKDIR /srv

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY app ./app

RUN useradd --system --uid 10001 kawaai
USER kawaai

EXPOSE 8000
HEALTHCHECK --interval=30s --timeout=5s CMD python -c "import urllib.request,sys; sys.exit(0 if urllib.request.urlopen('http://127.0.0.1:8000/v1/health').status==200 else 1)"

CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000", "--proxy-headers"]
