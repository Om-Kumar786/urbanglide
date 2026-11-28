FROM python:3.12-slim
WORKDIR /app
COPY server.py .
ENV SIDECAR_HOST=127.0.0.1
ENV SIDECAR_PORT=8093
EXPOSE 8093
CMD ["python", "server.py"]

