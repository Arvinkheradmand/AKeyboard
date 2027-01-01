from __future__ import annotations

import queue
import threading
from pathlib import Path

import numpy as np
from PyQt6.QtCore import QThread, pyqtSignal


class TranscriptionWorker(QThread):
    text_ready = pyqtSignal(str)
    status = pyqtSignal(str)
    failed = pyqtSignal(str)
    finished_text = pyqtSignal(str)

    def __init__(self, source: str, model_name: str, language: str | None = None):
        super().__init__()
        self.source = source
        self.model_name = model_name.strip() or "small"
        self.language = language or None

    def run(self):
        try:
            from faster_whisper import WhisperModel
            self.status.emit("در حال بارگذاری مدل تشخیص گفتار…")
            model_path = Path(self.model_name).expanduser()
            model_ref = str(model_path) if model_path.exists() else self.model_name
            model = WhisperModel(model_ref, device="auto", compute_type="int8")
            self.status.emit("در حال تبدیل فایل صوتی به متن…")
            segments, info = model.transcribe(self.source, language=self.language, vad_filter=True, beam_size=5)
            pieces = []
            for segment in segments:
                value = segment.text.strip()
                if value:
                    pieces.append(value)
                    self.text_ready.emit(" ".join(pieces))
            self.finished_text.emit(" ".join(pieces))
            self.status.emit(f"پایان تبدیل · زبان تشخیص‌داده‌شده: {info.language or 'نامشخص'}")
        except Exception as exc:
            self.failed.emit(f"تبدیل صوت ناموفق بود: {exc}")


class LiveTranscriptionWorker(QThread):
    text_ready = pyqtSignal(str)
    status = pyqtSignal(str)
    failed = pyqtSignal(str)
    finished_text = pyqtSignal(str)

    def __init__(self, model_name: str, language: str | None = None):
        super().__init__()
        self.model_name = model_name.strip() or "small"
        self.language = language or None
        self._stop = threading.Event()
        self._audio_queue: queue.Queue = queue.Queue(maxsize=32)

    def stop(self):
        self._stop.set()

    def run(self):
        stream = None
        all_text: list[str] = []
        try:
            import sounddevice as sd
            from faster_whisper import WhisperModel

            self.status.emit("در حال بارگذاری مدل گفتار…")
            path = Path(self.model_name).expanduser()
            model = WhisperModel(str(path) if path.exists() else self.model_name, device="auto", compute_type="int8")

            def callback(indata, frames, time_info, status):
                if status:
                    self.status.emit(str(status))
                try:
                    self._audio_queue.put_nowait(indata[:, 0].copy())
                except queue.Full:
                    pass

            self.status.emit("میکروفون فعال است؛ صحبت کنید…")
            stream = sd.InputStream(samplerate=16000, channels=1, dtype="float32", blocksize=1600, callback=callback)
            stream.start()
            chunks = []
            samples = 0
            while not self._stop.is_set():
                try:
                    chunk = self._audio_queue.get(timeout=0.2)
                except queue.Empty:
                    continue
                chunks.append(chunk)
                samples += len(chunk)
                if samples >= 64000:
                    audio = np.concatenate(chunks).astype(np.float32, copy=False)
                    chunks.clear()
                    samples = 0
                    segments, _ = model.transcribe(audio, language=self.language, vad_filter=True, beam_size=1)
                    part = " ".join(s.text.strip() for s in segments if s.text.strip()).strip()
                    if part:
                        all_text.append(part)
                        self.text_ready.emit(" ".join(all_text))
            if chunks:
                audio = np.concatenate(chunks).astype(np.float32, copy=False)
                segments, _ = model.transcribe(audio, language=self.language, vad_filter=True, beam_size=1)
                part = " ".join(s.text.strip() for s in segments if s.text.strip()).strip()
                if part:
                    all_text.append(part)
            self.finished_text.emit(" ".join(all_text))
            self.status.emit("ضبط گفتار متوقف شد.")
        except Exception as exc:
            self.failed.emit(f"ضبط یا تشخیص گفتار ناموفق بود: {exc}")
        finally:
            if stream is not None:
                try:
                    stream.stop()
                    stream.close()
                except Exception:
                    pass


class TranslationWorker(QThread):
    translated = pyqtSignal(str)
    status = pyqtSignal(str)
    failed = pyqtSignal(str)

    def __init__(self, text: str, model_ref: str, source_code: str, target_code: str):
        super().__init__()
        self.input_text = text
        self.model_ref = model_ref.strip()
        self.source_code = source_code
        self.target_code = target_code

    def run(self):
        try:
            import torch
            from transformers import AutoModelForSeq2SeqLM, AutoTokenizer
            self.status.emit("در حال بارگذاری مدل ترجمه…")
            ref_path = Path(self.model_ref).expanduser()
            model_ref = str(ref_path) if ref_path.exists() else self.model_ref
            tokenizer = AutoTokenizer.from_pretrained(model_ref, src_lang=self.source_code)
            device = "cuda" if torch.cuda.is_available() else "cpu"
            dtype = torch.float16 if device == "cuda" else torch.float32
            model = AutoModelForSeq2SeqLM.from_pretrained(model_ref, torch_dtype=dtype).to(device)
            model.eval()
            inputs = tokenizer(self.input_text, return_tensors="pt", truncation=True, max_length=512).to(device)
            self.status.emit("در حال ترجمه…")
            with torch.inference_mode():
                output = model.generate(**inputs, forced_bos_token_id=tokenizer.lang_code_to_id[self.target_code], max_new_tokens=512, num_beams=4)
            result = tokenizer.batch_decode(output, skip_special_tokens=True)[0]
            self.translated.emit(result)
            self.status.emit("ترجمه انجام شد.")
        except Exception as exc:
            self.failed.emit(f"ترجمه ناموفق بود: {exc}")


class ModelDownloadWorker(QThread):
    completed = pyqtSignal(str)
    status = pyqtSignal(str)
    failed = pyqtSignal(str)

    def __init__(self, repository_id: str, destination: str):
        super().__init__()
        self.repository_id = repository_id.strip()
        self.destination = destination

    def run(self):
        try:
            from huggingface_hub import snapshot_download
            if not self.repository_id:
                raise ValueError("شناسهٔ مدل در Hugging Face خالی است.")
            target = Path(self.destination).expanduser() / self.repository_id.replace("/", "--")
            self.status.emit("در حال دریافت فایل‌های مدل از Hugging Face…")
            result = snapshot_download(repo_id=self.repository_id, local_dir=str(target))
            self.completed.emit(str(result))
            self.status.emit("دانلود مدل کامل شد.")
        except Exception as exc:
            self.failed.emit(f"دانلود مدل ناموفق بود: {exc}")
