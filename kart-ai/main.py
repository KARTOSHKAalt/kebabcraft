import json
import os
import shutil
import subprocess
import threading
import urllib.error
import urllib.request
import webbrowser
from datetime import datetime
from pathlib import Path
from tkinter import filedialog, messagebox

import customtkinter as ctk

APP_NAME = "KART AI"
APP_VERSION = "0.1.0"
OLLAMA_DOWNLOAD = "https://ollama.com/download/windows"
DEFAULT_MODEL = "qwen2.5-coder:3b"
MODEL_CHOICES = ["qwen2.5-coder:1.5b", "qwen2.5-coder:3b", "qwen2.5-coder:7b", "qwen2.5-coder:14b"]
CODE_SUFFIXES = {".py", ".java", ".js", ".jsx", ".ts", ".tsx", ".html", ".css", ".json", ".xml", ".gradle", ".kts", ".md", ".txt", ".cs", ".cpp", ".c", ".h", ".hpp", ".rs", ".go", ".sql", ".yaml", ".yml", ".toml", ".properties", ".sh", ".bat", ".ps1", ".vue", ".svelte"}
SKIP_DIRS = {".git", ".idea", ".vscode", "__pycache__", "node_modules", "build", "dist", ".gradle", ".venv", "venv", "target", "bin", "obj"}
MAX_PROJECT_FILES = 120
MAX_FILE_CHARS = 10000
MAX_CONTEXT_CHARS = 45000


def app_data_dir() -> Path:
    base = os.environ.get("LOCALAPPDATA") or str(Path.home())
    folder = Path(base) / "KARTAI"
    folder.mkdir(parents=True, exist_ok=True)
    return folder


def read_json(path: Path, default):
    try:
        if path.exists():
            return json.loads(path.read_text(encoding="utf-8"))
    except Exception:
        pass
    return default


def write_json(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")


class KartAI(ctk.CTk):
    def __init__(self):
        super().__init__()
        ctk.set_appearance_mode("dark")
        ctk.set_default_color_theme("blue")
        self.title(f"{APP_NAME} — AI Coding Partner")
        self.geometry("1180x780")
        self.minsize(920, 640)
        self.configure(fg_color="#0b1020")

        self.data_dir = app_data_dir()
        self.settings_path = self.data_dir / "settings.json"
        self.memory_path = self.data_dir / "memory.json"
        self.history_dir = self.data_dir / "chats"
        self.history_dir.mkdir(exist_ok=True)
        self.settings = read_json(self.settings_path, {
            "model": DEFAULT_MODEL,
            "ollama_url": "http://localhost:11434",
            "instructions": "Объясняй программирование понятно и по шагам. Когда пишешь код, указывай имя файла и давай полный рабочий пример. Для Minecraft учитывай версию и загрузчик, которые указаны в запросе."
        })
        self.memories = read_json(self.memory_path, [])
        self.messages = []
        self.attachments = []
        self.project_path = None
        self.project_context = ""
        self.last_answer = ""
        self.busy = False

        self.grid_columnconfigure(1, weight=1)
        self.grid_rowconfigure(0, weight=1)
        self._build_sidebar()
        self._build_main()
        self._render_welcome()
        self.after(500, self.check_backend_async)

    def _build_sidebar(self):
        self.sidebar = ctk.CTkFrame(self, width=235, corner_radius=0, fg_color="#111827")
        self.sidebar.grid(row=0, column=0, sticky="nsew")
        self.sidebar.grid_propagate(False)

        logo = ctk.CTkFrame(self.sidebar, fg_color="transparent")
        logo.pack(fill="x", padx=18, pady=(22, 18))
        ctk.CTkLabel(logo, text="K", width=42, height=42, corner_radius=14,
                     fg_color="#f59e0b", text_color="#1b1307",
                     font=ctk.CTkFont(size=25, weight="bold")).pack(side="left")
        title_box = ctk.CTkFrame(logo, fg_color="transparent")
        title_box.pack(side="left", padx=10)
        ctk.CTkLabel(title_box, text="KART AI", font=ctk.CTkFont(size=19, weight="bold"),
                     text_color="#f9fafb").pack(anchor="w")
        ctk.CTkLabel(title_box, text="CODING COMPANION", font=ctk.CTkFont(size=9),
                     text_color="#8b98ad").pack(anchor="w")

        self._side_button("＋   Новый чат", self.new_chat, primary=True).pack(fill="x", padx=14, pady=(4, 8))
        self._side_button("▣   Открыть проект", self.open_project).pack(fill="x", padx=14, pady=4)
        self._side_button("＋   Добавить файлы", self.add_files).pack(fill="x", padx=14, pady=4)
        self._side_button("⚙   Настройки ИИ", self.open_settings).pack(fill="x", padx=14, pady=4)

        ctk.CTkLabel(self.sidebar, text="ТВОЙ ПРОЕКТ", font=ctk.CTkFont(size=10, weight="bold"),
                     text_color="#718096").pack(anchor="w", padx=20, pady=(26, 6))
        self.project_label = ctk.CTkLabel(self.sidebar, text="Проект не выбран", text_color="#9aa7bb",
                                          wraplength=190, justify="left", anchor="w",
                                          font=ctk.CTkFont(size=11))
        self.project_label.pack(fill="x", padx=20, pady=(0, 10))
        ctk.CTkFrame(self.sidebar, height=1, fg_color="#263247").pack(fill="x", padx=16, pady=15)
        ctk.CTkLabel(self.sidebar, text="ЛОКАЛЬНЫЙ ИИ", font=ctk.CTkFont(size=10, weight="bold"),
                     text_color="#718096").pack(anchor="w", padx=20, pady=(0, 8))
        self.connection_label = ctk.CTkLabel(self.sidebar, text="● Проверяю подключение…",
                                             text_color="#d6a64a", font=ctk.CTkFont(size=11))
        self.connection_label.pack(anchor="w", padx=20)
        ctk.CTkLabel(self.sidebar, text="Инструкции и память хранятся\nна этом компьютере.",
                     text_color="#68758b", font=ctk.CTkFont(size=10),
                     justify="left").pack(side="bottom", anchor="w", padx=20, pady=20)

    def _side_button(self, text, command, primary=False):
        return ctk.CTkButton(
            self.sidebar, text=text, command=command, height=40, anchor="w",
            corner_radius=10, font=ctk.CTkFont(size=12, weight="bold" if primary else "normal"),
            fg_color="#b96b16" if primary else "transparent",
            hover_color="#d27c1b" if primary else "#202c40",
            text_color="#fff7ed" if primary else "#cbd5e1",
            border_width=1 if not primary else 0, border_color="#2b3a51"
        )

    def _build_main(self):
        self.main = ctk.CTkFrame(self, fg_color="#0b1020", corner_radius=0)
        self.main.grid(row=0, column=1, sticky="nsew")
        self.main.grid_columnconfigure(0, weight=1)
        self.main.grid_rowconfigure(1, weight=1)

        header = ctk.CTkFrame(self.main, height=72, fg_color="#0f1728", corner_radius=0)
        header.grid(row=0, column=0, sticky="ew")
        header.grid_columnconfigure(0, weight=1)
        ctk.CTkLabel(header, text="AI-ПРОГРАММИСТ", text_color="#f8fafc",
                     font=ctk.CTkFont(size=17, weight="bold")).grid(row=0, column=0, sticky="w", padx=24, pady=(14, 0))
        ctk.CTkLabel(header, text="Пиши код. Разбирай ошибки. Создавай проекты.",
                     text_color="#8190a8", font=ctk.CTkFont(size=11)).grid(row=1, column=0, sticky="w", padx=24, pady=(0, 13))
        self.model_badge = ctk.CTkLabel(
            header, text=self.settings.get("model", DEFAULT_MODEL),
            fg_color="#1c2a40", corner_radius=8, text_color="#f8c46b",
            font=ctk.CTkFont(size=10, weight="bold"), padx=10, pady=7
        )
        self.model_badge.grid(row=0, column=1, rowspan=2, padx=22)

        chat_frame = ctk.CTkFrame(self.main, fg_color="#0b1020", corner_radius=0)
        chat_frame.grid(row=1, column=0, sticky="nsew", padx=18, pady=(14, 8))
        chat_frame.grid_rowconfigure(0, weight=1)
        chat_frame.grid_columnconfigure(0, weight=1)
        self.chat = ctk.CTkTextbox(
            chat_frame, wrap="word", corner_radius=14, border_width=1,
            border_color="#233149", fg_color="#111a2b", text_color="#e5eaf2",
            font=ctk.CTkFont(family="Segoe UI", size=13), padx=18, pady=16
        )
        self.chat.grid(row=0, column=0, sticky="nsew")
        self.chat.configure(state="disabled")
        self.chat._textbox.tag_configure("user", foreground="#ffc46b", font=("Segoe UI", 12, "bold"))
        self.chat._textbox.tag_configure("assistant", foreground="#8fd3bd", font=("Segoe UI", 12, "bold"))
        self.chat._textbox.tag_configure("body", foreground="#e5eaf2", font=("Segoe UI", 11))
        self.chat._textbox.tag_configure("muted", foreground="#8492a8", font=("Segoe UI", 10))

        self.attachment_label = ctk.CTkLabel(self.main, text="", text_color="#f3bd65", anchor="w",
                                             font=ctk.CTkFont(size=10))
        self.attachment_label.grid(row=2, column=0, sticky="ew", padx=24, pady=(0, 3))

        composer = ctk.CTkFrame(self.main, fg_color="#111a2b", corner_radius=14,
                                border_width=1, border_color="#26364f")
        composer.grid(row=3, column=0, sticky="ew", padx=18, pady=(0, 10))
        composer.grid_columnconfigure(0, weight=1)
        self.input = ctk.CTkTextbox(composer, height=88, wrap="word", fg_color="transparent",
                                    text_color="#f1f5f9", border_width=0,
                                    font=ctk.CTkFont(family="Segoe UI", size=12))
        self.input.grid(row=0, column=0, sticky="ew", padx=12, pady=(8, 0))
        self.input.bind("<Control-Return>", self._send_shortcut)
        self.input.bind("<Control-KP_Enter>", self._send_shortcut)
        actions = ctk.CTkFrame(composer, fg_color="transparent")
        actions.grid(row=1, column=0, sticky="ew", padx=10, pady=8)
        ctk.CTkButton(actions, text="＋ Файл", width=78, height=30, command=self.add_files,
                      fg_color="#202d42", hover_color="#2a3c56").pack(side="left", padx=3)
        ctk.CTkButton(actions, text="Запомнить ответ", width=130, height=30,
                      command=self.remember_last_exchange, fg_color="#202d42",
                      hover_color="#2a3c56").pack(side="left", padx=3)
        self.status_label = ctk.CTkLabel(actions, text="Ctrl + Enter — отправить",
                                         text_color="#718096", font=ctk.CTkFont(size=10))
        self.status_label.pack(side="left", padx=10)
        self.send_button = ctk.CTkButton(
            actions, text="Отправить  ➤", width=125, height=34, command=self.send_message,
            fg_color="#d97706", hover_color="#f59e0b", text_color="#1b1307",
            font=ctk.CTkFont(size=12, weight="bold")
        )
        self.send_button.pack(side="right", padx=3)

        footer = ctk.CTkFrame(self.main, fg_color="transparent")
        footer.grid(row=4, column=0, sticky="ew", padx=24, pady=(0, 10))
        ctk.CTkLabel(footer, text="KART AI  •  Локальный помощник для программирования",
                     text_color="#526078", font=ctk.CTkFont(size=9)).pack(side="left")
        ctk.CTkButton(footer, text="Копировать ответ", width=115, height=25,
                      command=self.copy_last_answer, fg_color="transparent",
                      hover_color="#1b2940", text_color="#92a1b7").pack(side="right", padx=3)
        ctk.CTkButton(footer, text="Сохранить .md", width=105, height=25,
                      command=self.save_last_answer, fg_color="transparent",
                      hover_color="#1b2940", text_color="#92a1b7").pack(side="right", padx=3)

    def _render_welcome(self):
        self._write_chat("muted", "KART AI готов помогать с программированием.\n")
        self._write_chat("assistant", "Привет! Я твой ИИ-помощник по коду.\n")
        self._write_chat("body",
            "Могу написать программу с нуля, разобрать ошибку, объяснить чужой код "
            "или помочь с модом Minecraft.\n\n"
            "Для начала установи Ollama и скачай модель в «Настройках ИИ». "
            "После этого можно будет общаться без платного API-ключа.\n\n"
            "Пример запроса: «Создай мод NeoForge 1.21.11 с новым предметом и объясни, какие файлы нужны».\n"
        )

    def _write_chat(self, tag, text):
        self.chat.configure(state="normal")
        self.chat._textbox.insert("end", text, tag)
        self.chat.see("end")
        self.chat.configure(state="disabled")

    def _append_message(self, role, content):
        tag = "user" if role == "user" else "assistant"
        title = "ТЫ" if role == "user" else "KART AI"
        self._write_chat(tag, f"\n{title}\n")
        self._write_chat("body", content.strip() + "\n")
        self._write_chat("muted", "─" * 70 + "\n")

    def new_chat(self):
        if self.messages:
            self._save_chat()
        self.messages = []
        self.last_answer = ""
        self.chat.configure(state="normal")
        self.chat.delete("1.0", "end")
        self.chat.configure(state="disabled")
        self._render_welcome()

    def _send_shortcut(self, _event):
        self.send_message()
        return "break"

    def send_message(self):
        if self.busy:
            return
        text = self.input.get("1.0", "end").strip()
        if not text:
            return
        self.input.delete("1.0", "end")
        self.messages.append({"role": "user", "content": text})
        self._append_message("user", text)
        self._set_busy(True, "ИИ пишет ответ…")
        threading.Thread(target=self._request_answer, daemon=True).start()

    def _make_system_prompt(self):
        instructions = self.settings.get("instructions", "").strip()
        memory_text = "\n".join(f"- {m}" for m in self.memories[-20:])
        attached = "\n".join(f"\n--- FILE: {item['name']} ---\n{item['content']}" for item in self.attachments)
        prompt = (
            "Ты KART AI — доброжелательный и сильный помощник-программист. "
            "Отвечай на русском, если пользователь не попросил другой язык. "
            "Пиши точный, применимый код; называй пути файлов; не пропускай важные импорты; "
            "объясняй команды запуска и проверки. Если данных не хватает, явно укажи предположения. "
            "При исправлении ошибки сначала назови причину, затем покажи конкретное исправление. "
            "Не утверждай, что код протестирован, если запуск фактически не выполнялся.\n\n"
            f"Пожелания пользователя:\n{instructions or 'Нет дополнительных пожеланий.'}\n\n"
            f"Локальная память:\n{memory_text or 'Пока пусто.'}\n\n"
            f"Открытый проект:\n{self.project_context or 'Проект не открыт.'}\n\n"
            f"Прикреплённые файлы:\n{attached or 'Нет.'}"
        )
        return prompt[:MAX_CONTEXT_CHARS]

    def _request_answer(self):
        try:
            url = self.settings.get("ollama_url", "http://localhost:11434").rstrip("/")
            model = self.settings.get("model", DEFAULT_MODEL)
            messages = [{"role": "system", "content": self._make_system_prompt()}]
            messages.extend(self.messages[-16:])
            payload = json.dumps({
                "model": model, "messages": messages, "stream": False,
                "options": {"temperature": 0.25, "num_ctx": 16384}
            }).encode("utf-8")
            request = urllib.request.Request(
                url + "/api/chat", data=payload,
                headers={"Content-Type": "application/json"}, method="POST"
            )
            with urllib.request.urlopen(request, timeout=600) as response:
                data = json.loads(response.read().decode("utf-8"))
            answer = data.get("message", {}).get("content", "").strip()
            if not answer:
                raise RuntimeError("Модель вернула пустой ответ.")
            self.messages.append({"role": "assistant", "content": answer})
            self.last_answer = answer
            self.after(0, lambda: self._finish_answer(answer))
        except urllib.error.URLError as exc:
            detail = getattr(exc, "reason", exc)
            self.after(0, lambda: self._show_error(
                "Не удалось подключиться к Ollama.\n"
                "Проверь, что Ollama установлена и запущена, а модель скачана.\n\n"
                f"Подробности: {detail}"
            ))
        except Exception as exc:
            self.after(0, lambda: self._show_error(f"Ошибка ответа ИИ:\n{exc}"))

    def _finish_answer(self, answer):
        self._append_message("assistant", answer)
        self._set_busy(False, "Ответ готов")
        self._save_chat()

    def _show_error(self, message):
        self._append_message("assistant", "Не получилось получить ответ.\n\n" + message)
        self._set_busy(False, "Проверь подключение в настройках")

    def _set_busy(self, busy, text):
        self.busy = busy
        self.send_button.configure(state="disabled" if busy else "normal",
                                   text="Думаю…" if busy else "Отправить  ➤")
        self.status_label.configure(text=text)

    def open_project(self):
        folder = filedialog.askdirectory(title="Выбери папку проекта")
        if not folder:
            return
        self.project_path = Path(folder)
        self.project_label.configure(text=str(self.project_path))
        self.status_label.configure(text="Читаю файлы проекта…")
        threading.Thread(target=self._index_project, daemon=True).start()

    def _index_project(self):
        chunks, count, total = [], 0, 0
        try:
            for root, dirs, files in os.walk(self.project_path):
                dirs[:] = [d for d in dirs if d not in SKIP_DIRS]
                for filename in files:
                    path = Path(root) / filename
                    if path.suffix.lower() not in CODE_SUFFIXES:
                        continue
                    try:
                        if path.stat().st_size > 250_000:
                            continue
                        content = path.read_text(encoding="utf-8", errors="replace")[:MAX_FILE_CHARS]
                    except Exception:
                        continue
                    block = f"\n--- {path.relative_to(self.project_path)} ---\n{content}\n"
                    if total + len(block) > MAX_CONTEXT_CHARS:
                        break
                    chunks.append(block)
                    total += len(block)
                    count += 1
                    if count >= MAX_PROJECT_FILES:
                        break
                if count >= MAX_PROJECT_FILES or total >= MAX_CONTEXT_CHARS:
                    break
            self.project_context = (
                f"Папка проекта: {self.project_path}\nПроиндексировано файлов: {count}\n" + "".join(chunks)
            )
            self.after(0, lambda: self.status_label.configure(text=f"Проект подключён: {count} файлов"))
        except Exception as exc:
            self.after(0, lambda: self.status_label.configure(text=f"Ошибка чтения проекта: {exc}"))

    def add_files(self):
        paths = filedialog.askopenfilenames(title="Добавить файлы с кодом")
        if not paths:
            return
        added = 0
        for raw in paths:
            path = Path(raw)
            if path.suffix.lower() not in CODE_SUFFIXES:
                continue
            try:
                if path.stat().st_size > 250_000:
                    continue
                content = path.read_text(encoding="utf-8", errors="replace")[:MAX_FILE_CHARS]
                self.attachments.append({"name": path.name, "content": content})
                added += 1
            except Exception:
                continue
        self.attachment_label.configure(text=f"Прикреплено файлов: {len(self.attachments)}" if self.attachments else "")
        self.status_label.configure(text=f"Добавлено файлов: {added}")

    def remember_last_exchange(self):
        if len(self.messages) < 2 or self.messages[-1]["role"] != "assistant":
            messagebox.showinfo("Память KART AI", "Сначала дождись ответа ИИ.")
            return
        user_text = self.messages[-2]["content"][:900]
        ai_text = self.messages[-1]["content"][:900]
        self.memories.append(f"Пример предпочтительного взаимодействия.\nЗапрос: {user_text}\nХороший ответ: {ai_text}")
        self.memories = self.memories[-40:]
        write_json(self.memory_path, self.memories)
        self.status_label.configure(text="Диалог добавлен в локальную память")

    def copy_last_answer(self):
        if not self.last_answer:
            return
        self.clipboard_clear()
        self.clipboard_append(self.last_answer)
        self.status_label.configure(text="Ответ скопирован")

    def save_last_answer(self):
        if not self.last_answer:
            return
        path = filedialog.asksaveasfilename(
            title="Сохранить ответ", defaultextension=".md",
            filetypes=[("Markdown", "*.md"), ("Текст", "*.txt")]
        )
        if path:
            Path(path).write_text(self.last_answer, encoding="utf-8")
            self.status_label.configure(text="Ответ сохранён")

    def _save_chat(self):
        if self.messages:
            name = datetime.now().strftime("%Y%m%d-%H%M%S")
            write_json(self.history_dir / f"{name}.json", self.messages)

    def check_backend_async(self):
        threading.Thread(target=self._check_backend, daemon=True).start()

    def _check_backend(self):
        try:
            url = self.settings.get("ollama_url", "http://localhost:11434").rstrip("/")
            with urllib.request.urlopen(url + "/api/tags", timeout=4) as response:
                data = json.loads(response.read().decode("utf-8"))
            names = [m.get("name", "") for m in data.get("models", [])]
            selected = self.settings.get("model", DEFAULT_MODEL)
            available = any(n == selected or n.startswith(selected + ":") for n in names)
            state = ("connected", selected, available)
        except Exception:
            state = ("offline", "", False)
        self.after(0, lambda: self._update_connection(state))

    def _update_connection(self, state):
        if state[0] == "connected":
            self.connection_label.configure(text="● Ollama подключена", text_color="#70d6a4")
            if not state[2]:
                self.status_label.configure(text=f"Скачай модель {state[1]} в настройках")
        else:
            self.connection_label.configure(text="● Ollama не найдена", text_color="#e5a84b")

    def open_settings(self):
        window = ctk.CTkToplevel(self)
        window.title("Настройки KART AI")
        window.geometry("600x680")
        window.minsize(560, 600)
        window.configure(fg_color="#111827")
        window.transient(self)
        window.grab_set()

        ctk.CTkLabel(window, text="Настройки ИИ", font=ctk.CTkFont(size=23, weight="bold"),
                     text_color="#f8fafc").pack(anchor="w", padx=24, pady=(22, 4))
        ctk.CTkLabel(window, text="Локальная модель работает на твоём компьютере.",
                     text_color="#91a0b6").pack(anchor="w", padx=24, pady=(0, 16))

        ctk.CTkLabel(window, text="Модель для программирования", text_color="#dbe4f0").pack(anchor="w", padx=24)
        model_var = ctk.StringVar(value=self.settings.get("model", DEFAULT_MODEL))
        ctk.CTkComboBox(window, values=MODEL_CHOICES, variable=model_var, width=350,
                        state="readonly").pack(anchor="w", padx=24, pady=(5, 14))

        ctk.CTkLabel(window, text="Адрес Ollama", text_color="#dbe4f0").pack(anchor="w", padx=24)
        url_var = ctk.StringVar(value=self.settings.get("ollama_url", "http://localhost:11434"))
        ctk.CTkEntry(window, textvariable=url_var, width=350).pack(anchor="w", padx=24, pady=(5, 14))

        ctk.CTkLabel(window, text="Твои инструкции для ИИ", text_color="#dbe4f0").pack(anchor="w", padx=24)
        instructions = ctk.CTkTextbox(window, height=105, wrap="word", fg_color="#0b1020",
                                      border_color="#30415b", border_width=1)
        instructions.pack(fill="x", padx=24, pady=(5, 14))
        instructions.insert("1.0", self.settings.get("instructions", ""))

        ctk.CTkLabel(window, text=f"Память: сохранено заметок — {len(self.memories)}",
                     text_color="#f5bd67").pack(anchor="w", padx=24, pady=(0, 8))
        status = ctk.CTkLabel(
            window, text="Ollama нужна для локальных ответов. Модель скачивается один раз.",
            text_color="#91a0b6", wraplength=530, justify="left"
        )
        status.pack(anchor="w", padx=24, pady=(0, 8))
        row = ctk.CTkFrame(window, fg_color="transparent")
        row.pack(fill="x", padx=20, pady=4)

        def save_settings():
            self.settings["model"] = model_var.get()
            self.settings["ollama_url"] = url_var.get().strip().rstrip("/")
            self.settings["instructions"] = instructions.get("1.0", "end").strip()
            write_json(self.settings_path, self.settings)
            self.model_badge.configure(text=self.settings["model"])
            self.status_label.configure(text="Настройки сохранены")
            self.check_backend_async()
            status.configure(text="Настройки сохранены.")

        def open_ollama():
            webbrowser.open(OLLAMA_DOWNLOAD)
            status.configure(text="Открыл официальный сайт Ollama. Установи Ollama для Windows, затем вернись сюда.")

        def pull_model():
            model = model_var.get()
            executable = shutil.which("ollama")
            if not executable:
                status.configure(text="Ollama пока не установлена. Нажми «Скачать Ollama», установи её и перезапусти KART AI.")
                return
            save_settings()
            status.configure(text=f"Скачиваю {model}. Загрузка может занять время; окно можно оставить открытым.")
            threading.Thread(target=self._pull_model, args=(executable, model, status), daemon=True).start()

        ctk.CTkButton(row, text="Скачать Ollama", command=open_ollama,
                      fg_color="#26364f", hover_color="#344966", width=140).pack(side="left", padx=4)
        ctk.CTkButton(row, text="Скачать модель", command=pull_model,
                      fg_color="#b96b16", hover_color="#d27c1b", width=140).pack(side="left", padx=4)
        ctk.CTkButton(row, text="Проверить ИИ", command=lambda: self._test_connection(status),
                      fg_color="#26364f", hover_color="#344966", width=130).pack(side="left", padx=4)
        ctk.CTkButton(window, text="Сохранить настройки", command=save_settings,
                      height=42, fg_color="#d97706", hover_color="#f59e0b",
                      text_color="#1b1307", font=ctk.CTkFont(size=13, weight="bold")).pack(
                          side="bottom", fill="x", padx=24, pady=20
                      )

    def _test_connection(self, label):
        def worker():
            try:
                url = self.settings.get("ollama_url", "http://localhost:11434").rstrip("/")
                with urllib.request.urlopen(url + "/api/tags", timeout=5) as response:
                    data = json.loads(response.read().decode("utf-8"))
                names = [m.get("name", "") for m in data.get("models", [])]
                msg = "Подключение работает. Модели: " + (", ".join(names) if names else "пока не скачаны")
            except Exception as exc:
                msg = f"Нет подключения: {exc}"
            self.after(0, lambda: label.configure(text=msg))
            self.check_backend_async()
        threading.Thread(target=worker, daemon=True).start()

    def _pull_model(self, executable, model, label):
        try:
            process = subprocess.Popen(
                [executable, "pull", model], stdout=subprocess.PIPE,
                stderr=subprocess.STDOUT, text=True, encoding="utf-8", errors="replace",
                creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0)
            )
            tail = []
            for line in process.stdout:
                line = line.strip()
                if line:
                    tail.append(line)
                    tail = tail[-3:]
                    text = "Загрузка модели:\n" + "\n".join(tail)
                    self.after(0, lambda t=text: label.configure(text=t))
            code = process.wait()
            result = f"Модель {model} установлена. Нажми «Проверить ИИ»." if code == 0 else (
                "Ollama завершила загрузку с ошибкой:\n" + "\n".join(tail)
            )
        except Exception as exc:
            result = f"Не удалось скачать модель: {exc}"
        self.after(0, lambda: label.configure(text=result))
        self.check_backend_async()


if __name__ == "__main__":
    KartAI().mainloop()
