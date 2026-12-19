package com.example.notes_appcreator.ml;

import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

public class OfflineTranslator {

    private static OfflineTranslator instance;
    private final Translator translator;
    private boolean isModelReady = false;

    public interface TranslationCallback {
        void onSuccess(String translatedText);
        void onError(String errorMessage);
    }

    private OfflineTranslator() {
        TranslatorOptions options = new TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.GERMAN)
                .setTargetLanguage(TranslateLanguage.RUSSIAN)
                .build();
        translator = Translation.getClient(options);

        //  офлайн-словарь DE ---- RU (интернет соединение надо)

        DownloadConditions conditions = new DownloadConditions.Builder().build();
        translator.downloadModelIfNeeded(conditions)
                .addOnSuccessListener(unused -> isModelReady = true)
                .addOnFailureListener(e -> isModelReady = false);
    }

    public static synchronized OfflineTranslator getInstance() {
        if (instance == null) {
            instance = new OfflineTranslator();
        }
        return instance;
    }

    public void translate(String germanText, TranslationCallback callback) {
        if (germanText == null || germanText.trim().isEmpty()) {
            callback.onError("");
            return;
        }


        translator.downloadModelIfNeeded(new DownloadConditions.Builder().build())
                .addOnSuccessListener(unused -> {
                    isModelReady = true;
                    translator.translate(germanText)
                            .addOnSuccessListener(callback::onSuccess)
                            .addOnFailureListener(e -> callback.onError("Не удалось перевести"));
                })
                .addOnFailureListener(e -> callback.onError("Нет сети для первой загрузки словаря (~30 МБ)"));
    }
}
