FROM ghcr.io/astral-sh/uv:python3.12-bookworm-slim
WORKDIR /app
ENV UV_COMPILE_BYTECODE=1 UV_LINK_MODE=copy
COPY pyproject.toml uv.lock ./
RUN uv sync --locked --no-dev --no-install-project
# modelo dentro da imagem, numa camada própria: o job não baixa nada na execução
ENV HF_HOME=/app/hf
RUN uv run --no-sync python -c "from sentence_transformers import SentenceTransformer as S; S('paraphrase-multilingual-MiniLM-L12-v2')"
ENV HF_HUB_OFFLINE=1
COPY src ./src
RUN uv sync --locked --no-dev
EXPOSE 8000
CMD ["uv", "run", "--no-sync", "uvicorn", "englinow_ai.main:app", "--host", "0.0.0.0", "--port", "8000"]
