# Desktop Speech Studio

A focused Windows desktop app for two offline-first workflows:

1. Transcribe microphone input or audio files with faster-whisper.
2. Translate text locally with a user-selected Hugging Face sequence-to-sequence model, including NLLB.

The app does not upload recordings or transcription text to a remote service. Models are downloaded only when the user requests them. Model downloads and first model loads require an internet connection unless the model is already available locally.

## Features

- Live microphone transcription with incremental text updates and a clear stop action.
- Audio-file transcription for WAV, MP3, M4A, FLAC, OGG, AAC and WMA formats supported by the installed decoder.
- Select a Whisper model name or a local model directory.
- Select a translation model by Hugging Face repository ID or local directory.
- Download translation models into the user's application data folder.
- Source and target language selection for supported NLLB language codes.
- Copy and save transcription results.
- Persian right-to-left interface.

## Windows setup from source

Use 64-bit Python 3.11. In PowerShell, from this directory:

```powershell
py -3.11 -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install --upgrade pip
python -m pip install torch --index-url https://download.pytorch.org/whl/cpu
python -m pip install -e ".[test,packaging]"
python run.py
```

The first Whisper or translation model load downloads model files if they are not already cached. The default translation model is `facebook/nllb-200-distilled-1.3B`, which is large and may require substantial RAM. A smaller compatible sequence-to-sequence model can be selected by entering its Hugging Face repository ID or choosing its local directory. The model must support the selected language codes and the Transformers `AutoModelForSeq2SeqLM` interface.

## Tests

```powershell
python -m compileall -q speechstudio run.py
python -m pytest -q
```

The automated Windows workflow runs these checks and packages a portable application directory as a ZIP artifact. A successful CI build verifies packaging and unit tests, but does not replace testing microphone access and model inference on the target Windows computer.

## Build a portable Windows application

```powershell
pyinstaller --noconfirm --clean --windowed --name DesktopSpeechStudio --collect-all faster_whisper --collect-all ctranslate2 --collect-all transformers --collect-all tokenizers --collect-all sentencepiece --collect-all sounddevice --collect-all PyQt6 run.py
```

The application is generated under `dist\DesktopSpeechStudio\`. Model weights are not bundled in the executable and remain in the Hugging Face cache or the model directory selected by the user.

## Model and hardware notes

- Whisper model names such as `tiny`, `base`, `small`, `medium` and `large-v3` are accepted. Larger models need more memory and run more slowly on CPU.
- Translation models are not interchangeable just because they are hosted on Hugging Face. Choose a compatible sequence-to-sequence model and valid language codes.
- CPU inference is supported. CUDA can be used by the translation worker when a compatible CUDA-enabled PyTorch installation is present.
- The NLLB-200 1.3B model is licensed CC-BY-NC 4.0. It is not suitable for commercial redistribution or commercial use without separate permission. Check the selected model's own license before use.
