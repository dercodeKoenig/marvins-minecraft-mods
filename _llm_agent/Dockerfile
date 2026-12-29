FROM python:3.11-slim

RUN apt update -y && apt install git curl zstd build-essential nodejs npm -y

RUN curl -fsSL https://ollama.com/install.sh | sh
RUN curl -fsSL https://claude.ai/install.sh | bash
RUN curl -fsSL https://opencode.ai/install | bash

ENV PATH="/root/.local/bin:${PATH}"

RUN apt install openjdk-21-jdk -y

WORKDIR /project

# Set default command
CMD ["bash"]