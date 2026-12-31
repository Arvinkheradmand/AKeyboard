use jni::objects::{JClass, JFloatArray, JString};
use jni::sys::{jlong, jstring};
use jni::JNIEnv;
use std::ptr;
use tinyasr::{Event, Models, Session, Word};

struct Engine {
    models_ptr: *mut Models,
    models: &'static Models,
    session: Option<Session<'static>>,
    lid: Option<tinyasr::lid::Model>,
    committed: String,
    partial: String,
}

fn append_words(target: &mut String, words: &[Word]) {
    for word in words {
        if !target.is_empty() && !word.join {
            target.push(' ');
        }
        target.push_str(&word.text);
    }
}

fn consume_events(engine: &mut Engine, events: Vec<Event>) {
    for event in events {
        match event {
            Event::Commit(words) => append_words(&mut engine.committed, &words),
            Event::Replace(words) => {
                engine.committed.clear();
                append_words(&mut engine.committed, &words);
            }
            Event::Partial { open, tail } => {
                engine.partial.clear();
                append_words(&mut engine.partial, &open);
                append_words(&mut engine.partial, &tail);
            }
            Event::Eou { .. } => {}
        }
    }
}

fn output_text(engine: &Engine) -> String {
    if engine.partial.is_empty() {
        engine.committed.clone()
    } else if engine.committed.is_empty() {
        engine.partial.clone()
    } else {
        format!("{} {}", engine.committed, engine.partial)
    }
}

fn java_string(env: &mut JNIEnv<'_>, value: &JString<'_>) -> Option<String> {
    env.get_string(value).ok().map(|s| s.to_string_lossy().into_owned())
}

fn make_string(env: &mut JNIEnv<'_>, value: String) -> jstring {
    env.new_string(value).map(|s| s.into_raw()).unwrap_or(ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_arvinkheradmand_akeyboard_speech_TinyAsrNative_nativeCreateModels(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    asr_path: JString<'_>,
    vad_path: JString<'_>,
) -> jlong {
    let Some(asr_path) = java_string(&mut env, &asr_path) else { return 0 };
    let Some(vad_path) = java_string(&mut env, &vad_path) else { return 0 };
    let Ok(models) = Models::load_file(asr_path, vad_path) else { return 0 };

    // The model is intentionally kept alive for the lifetime of this handle. Its session is
    // always dropped before the model is reclaimed in nativeDestroyModels.
    let models_ptr = Box::into_raw(Box::new(models));
    let models_ref: &'static Models = unsafe { &*models_ptr };
    let engine = Engine {
        models_ptr,
        models: models_ref,
        session: None,
        lid: None,
        committed: String::new(),
        partial: String::new(),
    };
    Box::into_raw(Box::new(engine)) as jlong
}

#[no_mangle]
pub extern "system" fn Java_com_arvinkheradmand_akeyboard_speech_TinyAsrNative_nativeStartSession(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    handle: jlong,
    language: JString<'_>,
) -> jlong {
    if handle == 0 { return 0; }
    let Some(language) = java_string(&mut env, &language) else { return 0 };
    let engine = unsafe { &mut *(handle as *mut Engine) };
    match Session::new(engine.models, &language, Default::default()) {
        Ok(session) => {
            engine.session = Some(session);
            engine.committed.clear();
            engine.partial.clear();
            1
        }
        Err(_) => 0,
    }
}

#[no_mangle]
pub extern "system" fn Java_com_arvinkheradmand_akeyboard_speech_TinyAsrNative_nativePushAudio(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    handle: jlong,
    audio: JFloatArray<'_>,
) -> jstring {
    if handle == 0 { return ptr::null_mut(); }
    let engine = unsafe { &mut *(handle as *mut Engine) };
    let Ok(length) = env.get_array_length(&audio) else { return ptr::null_mut(); };
    if length <= 0 { return make_string(&mut env, output_text(engine)); }
    let mut samples = vec![0.0f32; length as usize];
    if env.get_float_array_region(&audio, 0, &mut samples).is_err() {
        return ptr::null_mut();
    }
    let events = match engine.session.as_mut() {
        Some(session) => session.push(&samples),
        None => return ptr::null_mut(),
    };
    consume_events(engine, events);
    make_string(&mut env, output_text(engine))
}

#[no_mangle]
pub extern "system" fn Java_com_arvinkheradmand_akeyboard_speech_TinyAsrNative_nativeFinishSession(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    handle: jlong,
) -> jstring {
    if handle == 0 { return ptr::null_mut(); }
    let engine = unsafe { &mut *(handle as *mut Engine) };
    let events = match engine.session.as_mut() {
        Some(session) => session.finish(),
        None => Vec::new(),
    };
    consume_events(engine, events);
    engine.session = None;
    engine.partial.clear();
    make_string(&mut env, engine.committed.clone())
}

#[no_mangle]
pub extern "system" fn Java_com_arvinkheradmand_akeyboard_speech_TinyAsrNative_nativeDestroyModels(
    _env: JNIEnv<'_>,
    _class: JClass<'_>,
    handle: jlong,
) {
    if handle == 0 { return; }
    unsafe {
        let mut engine = Box::from_raw(handle as *mut Engine);
        engine.session = None;
        let models_ptr = engine.models_ptr;
        drop(engine);
        drop(Box::from_raw(models_ptr));
    }
}

#[no_mangle]
pub extern "system" fn Java_com_arvinkheradmand_akeyboard_speech_TinyAsrNative_nativeLoadLanguageIdentifier(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    handle: jlong,
    lid_path: JString<'_>,
    vad_path: JString<'_>,
) -> jlong {
    if handle == 0 { return 0; }
    let Some(lid_path) = java_string(&mut env, &lid_path) else { return 0 };
    let Some(vad_path) = java_string(&mut env, &vad_path) else { return 0 };
    let Ok(lid_bytes) = std::fs::read(lid_path) else { return 0 };
    let Ok(vad_bytes) = std::fs::read(vad_path) else { return 0 };
    let Ok(mut lid) = tinyasr::lid::Model::from_bytes(&lid_bytes) else { return 0 };
    if lid.set_vad(&vad_bytes).is_err() { return 0; }
    let engine = unsafe { &mut *(handle as *mut Engine) };
    engine.lid = Some(lid);
    1
}

#[no_mangle]
pub extern "system" fn Java_com_arvinkheradmand_akeyboard_speech_TinyAsrNative_nativeDetectLanguage(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    handle: jlong,
    audio: JFloatArray<'_>,
    candidates: JString<'_>,
) -> jstring {
    if handle == 0 { return ptr::null_mut(); }
    let Some(candidates) = java_string(&mut env, &candidates) else { return ptr::null_mut() };
    let candidate_codes: Vec<String> = candidates
        .split(',')
        .map(str::trim)
        .filter(|code| !code.is_empty())
        .map(str::to_owned)
        .collect();
    if candidate_codes.is_empty() { return make_string(&mut env, String::new()); }

    let Ok(length) = env.get_array_length(&audio) else { return ptr::null_mut(); };
    if length <= 0 { return make_string(&mut env, String::new()); }
    let mut samples = vec![0.0f32; length.min(30 * 16_000) as usize];
    if env.get_float_array_region(&audio, 0, &mut samples).is_err() {
        return ptr::null_mut();
    }
    let refs: Vec<&str> = candidate_codes.iter().map(String::as_str).collect();
    let engine = unsafe { &mut *(handle as *mut Engine) };
    let Some(lid) = engine.lid.as_ref() else { return ptr::null_mut(); };
    let language = lid.detect(&samples, &refs).map(|(code, _probability)| code).unwrap_or_default();
    make_string(&mut env, language)
}

#[no_mangle]
pub extern "system" fn Java_com_arvinkheradmand_akeyboard_speech_TinyAsrNative_nativeUnloadLanguageIdentifier(
    _env: JNIEnv<'_>,
    _class: JClass<'_>,
    handle: jlong,
) {
    if handle == 0 { return; }
    let engine = unsafe { &mut *(handle as *mut Engine) };
    engine.lid = None;
}

#[no_mangle]
pub extern "system" fn Java_com_arvinkheradmand_akeyboard_speech_TinyAsrNative_nativeListLanguages(
    mut env: JNIEnv<'_>,
    _class: JClass<'_>,
    handle: jlong,
) -> jstring {
    if handle == 0 { return ptr::null_mut(); }
    let engine = unsafe { &mut *(handle as *mut Engine) };
    make_string(&mut env, engine.models.langs().join(","))
}
