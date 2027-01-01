from __future__ import annotations

import sys
from pathlib import Path

from PyQt6.QtCore import Qt
from PyQt6.QtWidgets import (
    QApplication, QFileDialog, QComboBox, QHBoxLayout, QLabel, QLineEdit,
    QMainWindow, QMessageBox, QPushButton, QPlainTextEdit, QProgressBar,
    QTabWidget, QVBoxLayout, QWidget,
)

from .config import APP_NAME, CONFIG_DIR, DEFAULT_TRANSLATION_MODEL, DEFAULT_WHISPER_MODEL, LANGUAGES, load_settings, save_settings
from .workers import LiveTranscriptionWorker, ModelDownloadWorker, TranscriptionWorker, TranslationWorker


class MainWindow(QMainWindow):
    def __init__(self):
        super().__init__()
        self.settings = load_settings()
        self.worker = None
        self.setWindowTitle(APP_NAME)
        self.resize(1060, 760)
        self.setMinimumSize(760, 560)
        self.setLayoutDirection(Qt.LayoutDirection.RightToLeft)
        self._build_ui()
        self._restore_settings()

    def _build_ui(self):
        root = QWidget()
        layout = QVBoxLayout(root)
        layout.setContentsMargins(24, 20, 24, 18)
        layout.setSpacing(12)
        title = QLabel("دستیار صوت و ترجمه")
        title.setObjectName("title")
        subtitle = QLabel("تبدیل گفتار به متن و ترجمهٔ محلی با مدل‌های قابل انتخاب")
        subtitle.setObjectName("subtitle")
        layout.addWidget(title)
        layout.addWidget(subtitle)

        self.tabs = QTabWidget()
        self.tabs.addTab(self._transcription_tab(), "تبدیل صوت به متن")
        self.tabs.addTab(self._translation_tab(), "ترجمه")
        layout.addWidget(self.tabs, 1)

        self.status_label = QLabel("آماده")
        self.status_label.setObjectName("status")
        layout.addWidget(self.status_label)
        self.progress = QProgressBar()
        self.progress.setRange(0, 0)
        self.progress.hide()
        layout.addWidget(self.progress)
        self.setCentralWidget(root)
        self.setStyleSheet("""
            QMainWindow, QWidget { background:#171a20; color:#edf1f7; font-family:'Segoe UI','Vazirmatn'; font-size:14px; }
            QLabel#title { font-size:25px; font-weight:700; color:#f5f7fb; }
            QLabel#subtitle, QLabel#status { color:#aab4c2; }
            QTabWidget::pane { border:1px solid #303743; border-radius:12px; top:-1px; }
            QTabBar::tab { background:#222832; color:#b9c3d0; padding:12px 22px; margin:3px; border-radius:8px; }
            QTabBar::tab:selected { background:#365b72; color:white; }
            QPlainTextEdit, QLineEdit, QComboBox { background:#202630; border:1px solid #394451; border-radius:8px; padding:9px; selection-background-color:#477b9a; }
            QPushButton { background:#315c75; border:0; border-radius:8px; padding:10px 18px; font-weight:600; }
            QPushButton:hover { background:#3c718f; }
            QPushButton:disabled { background:#343b44; color:#78818d; }
            QProgressBar { border:0; background:#252d37; border-radius:4px; height:6px; text-align:center; }
            QProgressBar::chunk { background:#69b8dc; border-radius:4px; }
        """)

    def _transcription_tab(self):
        page = QWidget()
        layout = QVBoxLayout(page)
        layout.setSpacing(10)
        model_row = QHBoxLayout()
        self.whisper_model = QLineEdit(DEFAULT_WHISPER_MODEL)
        self.whisper_model.setPlaceholderText("نام مدل Whisper یا مسیر پوشهٔ مدل")
        self.audio_language = QComboBox()
        self.audio_language.addItem("تشخیص خودکار زبان", "")
        for name, code in LANGUAGES.items():
            self.audio_language.addItem(name, code)
        model_row.addWidget(QLabel("مدل گفتار"))
        model_row.addWidget(self.whisper_model, 2)
        model_row.addWidget(QLabel("زبان"))
        model_row.addWidget(self.audio_language, 1)
        layout.addLayout(model_row)

        actions = QHBoxLayout()
        self.open_audio = QPushButton("انتخاب فایل صوتی")
        self.open_audio.clicked.connect(self._choose_audio)
        self.start_live = QPushButton("شروع ضبط میکروفون")
        self.start_live.clicked.connect(self._toggle_live)
        self.stop_live = QPushButton("توقف")
        self.stop_live.setEnabled(False)
        self.stop_live.clicked.connect(self._stop_live)
        actions.addWidget(self.open_audio)
        actions.addWidget(self.start_live)
        actions.addWidget(self.stop_live)
        layout.addLayout(actions)
        self.audio_path = QLabel("فایلی انتخاب نشده است")
        self.audio_path.setWordWrap(True)
        layout.addWidget(self.audio_path)
        self.transcript = QPlainTextEdit()
        self.transcript.setPlaceholderText("متن تشخیص‌داده‌شده اینجا نمایش داده می‌شود…")
        layout.addWidget(self.transcript, 1)
        save_row = QHBoxLayout()
        self.save_transcript = QPushButton("ذخیرهٔ متن")
        self.save_transcript.clicked.connect(self._save_transcript)
        self.copy_transcript = QPushButton("کپی متن")
        self.copy_transcript.clicked.connect(lambda: QApplication.clipboard().setText(self.transcript.toPlainText()))
        save_row.addWidget(self.save_transcript)
        save_row.addWidget(self.copy_transcript)
        layout.addLayout(save_row)
        return page

    def _translation_tab(self):
        page = QWidget()
        layout = QVBoxLayout(page)
        layout.setSpacing(10)
        model_row = QHBoxLayout()
        self.translation_model = QLineEdit(DEFAULT_TRANSLATION_MODEL)
        self.translation_model.setPlaceholderText("شناسهٔ Hugging Face یا مسیر مدل محلی")
        self.browse_model = QPushButton("انتخاب پوشهٔ مدل")
        self.browse_model.clicked.connect(self._choose_model)
        self.download_model = QPushButton("دانلود مدل")
        self.download_model.clicked.connect(self._download_model)
        model_row.addWidget(QLabel("مدل ترجمه"))
        model_row.addWidget(self.translation_model, 2)
        model_row.addWidget(self.browse_model)
        model_row.addWidget(self.download_model)
        layout.addLayout(model_row)
        lang_row = QHBoxLayout()
        self.source_language = QComboBox()
        self.target_language = QComboBox()
        for name, code in LANGUAGES.items():
            self.source_language.addItem(name, code)
            self.target_language.addItem(name, code)
        self.source_language.setCurrentIndex(0)
        self.target_language.setCurrentIndex(1)
        lang_row.addWidget(QLabel("از"))
        lang_row.addWidget(self.source_language)
        lang_row.addWidget(QLabel("به"))
        lang_row.addWidget(self.target_language)
        layout.addLayout(lang_row)
        self.translation_input = QPlainTextEdit()
        self.translation_input.setPlaceholderText("متن برای ترجمه…")
        self.translation_output = QPlainTextEdit()
        self.translation_output.setReadOnly(True)
        self.translation_output.setPlaceholderText("ترجمه اینجا نمایش داده می‌شود…")
        layout.addWidget(QLabel("متن مبدأ"))
        layout.addWidget(self.translation_input, 1)
        translate_row = QHBoxLayout()
        self.translate_button = QPushButton("ترجمهٔ متن")
        self.translate_button.clicked.connect(self._translate)
        self.copy_translation = QPushButton("کپی ترجمه")
        self.copy_translation.clicked.connect(lambda: QApplication.clipboard().setText(self.translation_output.toPlainText()))
        translate_row.addWidget(self.translate_button)
        translate_row.addWidget(self.copy_translation)
        layout.addLayout(translate_row)
        layout.addWidget(QLabel("نتیجهٔ ترجمه"))
        layout.addWidget(self.translation_output, 1)
        return page

    def _restore_settings(self):
        self.whisper_model.setText(self.settings.get("whisper_model", DEFAULT_WHISPER_MODEL))
        self.translation_model.setText(self.settings.get("translation_model", DEFAULT_TRANSLATION_MODEL))

    def _persist_settings(self):
        save_settings({"whisper_model": self.whisper_model.text().strip(), "translation_model": self.translation_model.text().strip()})

    def _set_busy(self, busy: bool, message: str):
        self.status_label.setText(message)
        self.progress.setVisible(busy)
        self.open_audio.setEnabled(not busy)
        self.start_live.setEnabled(not busy)
        self.translate_button.setEnabled(not busy)

    def _choose_audio(self):
        path, _ = QFileDialog.getOpenFileName(self, "انتخاب فایل صوتی", "", "Audio files (*.wav *.mp3 *.m4a *.flac *.ogg *.aac *.wma);;All files (*)")
        if not path:
            return
        self.audio_path.setText(path)
        self.transcript.clear()
        worker = TranscriptionWorker(path, self.whisper_model.text(), self.audio_language.currentData())
        self._run_worker(worker)

    def _toggle_live(self):
        self.transcript.clear()
        worker = LiveTranscriptionWorker(self.whisper_model.text(), self.audio_language.currentData())
        self.worker = worker
        worker.text_ready.connect(self.transcript.setPlainText)
        worker.status.connect(self.status_label.setText)
        worker.failed.connect(self._show_error)
        worker.finished_text.connect(self._live_finished)
        worker.start()
        self.start_live.setEnabled(False)
        self.stop_live.setEnabled(True)

    def _stop_live(self):
        if isinstance(self.worker, LiveTranscriptionWorker):
            self.worker.stop()
            self.stop_live.setEnabled(False)
            self.status_label.setText("در حال پایان دادن به ضبط…")

    def _live_finished(self, text: str):
        self.transcript.setPlainText(text)
        self.start_live.setEnabled(True)
        self.stop_live.setEnabled(False)

    def _run_worker(self, worker):
        self.worker = worker
        worker.text_ready.connect(self.transcript.setPlainText)
        worker.status.connect(self.status_label.setText)
        worker.failed.connect(self._show_error)
        worker.finished_text.connect(self._worker_finished)
        self._set_busy(True, "در حال آماده‌سازی…")
        worker.start()

    def _worker_finished(self, text: str):
        self.transcript.setPlainText(text)
        self._set_busy(False, "عملیات پایان یافت.")

    def _translate(self):
        text = self.translation_input.toPlainText().strip()
        if not text:
            QMessageBox.information(self, "متن خالی", "ابتدا متن موردنظر برای ترجمه را وارد کنید.")
            return
        if self.source_language.currentData() == self.target_language.currentData():
            QMessageBox.information(self, "زبان یکسان", "زبان مبدأ و مقصد یکسان هستند.")
            return
        worker = TranslationWorker(text, self.translation_model.text(), self.source_language.currentData(), self.target_language.currentData())
        self.worker = worker
        worker.translated.connect(self.translation_output.setPlainText)
        worker.status.connect(self.status_label.setText)
        worker.failed.connect(self._show_error)
        worker.start()
        self.translate_button.setEnabled(False)
        self.progress.show()
        worker.finished.connect(self._translation_finished)

    def _translation_finished(self):
        self.translate_button.setEnabled(True)
        self.progress.hide()

    def _choose_model(self):
        path = QFileDialog.getExistingDirectory(self, "انتخاب پوشهٔ مدل ترجمه")
        if path:
            self.translation_model.setText(path)

    def _download_model(self):
        repo = self.translation_model.text().strip()
        if not repo or Path(repo).expanduser().exists():
            QMessageBox.information(self, "شناسهٔ مدل", "برای دانلود، شناسهٔ مدل Hugging Face را وارد کنید؛ برای مدل موجود از انتخاب پوشه استفاده کنید.")
            return
        destination = str(CONFIG_DIR / "models")
        worker = ModelDownloadWorker(repo, destination)
        self.worker = worker
        worker.status.connect(self.status_label.setText)
        worker.completed.connect(self._model_downloaded)
        worker.failed.connect(self._show_error)
        worker.start()
        self.download_model.setEnabled(False)
        worker.finished.connect(lambda: self.download_model.setEnabled(True))

    def _model_downloaded(self, path: str):
        self.translation_model.setText(path)
        self.status_label.setText("مدل دانلود و انتخاب شد.")

    def _save_transcript(self):
        text = self.transcript.toPlainText().strip()
        if not text:
            return
        path, _ = QFileDialog.getSaveFileName(self, "ذخیرهٔ متن", "transcription.txt", "Text files (*.txt)")
        if path:
            Path(path).write_text(text, encoding="utf-8")

    def _show_error(self, message: str):
        self._set_busy(False, "خطا")
        self.start_live.setEnabled(True)
        self.stop_live.setEnabled(False)
        QMessageBox.critical(self, "خطا", message)

    def closeEvent(self, event):
        self._persist_settings()
        if isinstance(self.worker, LiveTranscriptionWorker) and self.worker.isRunning():
            self.worker.stop()
            self.worker.wait(3000)
        elif self.worker is not None and self.worker.isRunning():
            self.worker.wait()
        event.accept()


def main():
    app = QApplication(sys.argv)
    app.setApplicationName(APP_NAME)
    window = MainWindow()
    window.show()
    sys.exit(app.exec())
