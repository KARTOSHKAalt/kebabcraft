# KART AI — Windows desktop coding assistant

KART AI is a local-first coding assistant for Windows 10/11. It uses Ollama on the same PC and does not require a paid API key.

## First launch

1. Download and install Ollama for Windows: https://ollama.com/download/windows
2. Start Ollama (it runs in the background).
3. Open KART AI and go to **Настройки ИИ**.
4. Choose qwen2.5-coder:3b and click **Скачать модель**.
5. When the model download finishes, click **Проверить ИИ** and start chatting.

Windows requirement: Windows 10 22H2 or newer. Model download requires an internet connection and several GB of free disk space. The 3B Qwen Coder model is about 1.9 GB; larger models need more memory and disk space.

## Features

- Russian-first programming assistant.
- Local Ollama chat, default qwen2.5-coder:3b.
- Model choices from 1.5B to 14B.
- Open a project folder and include source files as context.
- Attach individual code files.
- Persistent local instructions and memory.
- Save and copy generated answers.
- Chat history stored under %LOCALAPPDATA%\KARTAI.

## About learning

This starter app does not fine-tune model weights. It learns the user's preferences by keeping editable instructions and saved examples in local memory, then includes them in later prompts. Real weight training would require a curated dataset and much more compute.

## Build

Built on GitHub Actions for Windows using Python 3.11 and PyInstaller. The generated KART-AI.exe is a standalone application bundle; Ollama and the selected model are installed separately.
