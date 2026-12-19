package com.example.notes_appcreator.ml;

import android.content.Context;

import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

public class GermanLevelPredictor {

    private static GermanLevelPredictor instance;
    private final FeatureExtractor featureExtractor;
    private OrtEnvironment env;
    private OrtSession session;

    private static final Pattern WORD_PATTERN = Pattern.compile("[a-zA-ZäöüÄÖÜß]+");

    private GermanLevelPredictor(Context context) {
        featureExtractor = new FeatureExtractor(context.getApplicationContext());
        try (InputStream is = context.getAssets().open("complexity_model.onnx");
             java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream()) {

            env = OrtEnvironment.getEnvironment();
            byte[] chunk = new byte[8192];
            int bytesRead;
            while ((bytesRead = is.read(chunk)) != -1) {
                baos.write(chunk, 0, bytesRead);
            }

            session = env.createSession(baos.toByteArray(), new OrtSession.SessionOptions());
            android.util.Log.d("ML_CHECK", " ONNX модель даунлоадед!");
        } catch (Exception e) {
            android.util.Log.e("ML_CHECK", " ошибка загрузки ONNX модели", e);
        }
    }

    public static synchronized GermanLevelPredictor getInstance(Context context) {

        if (instance == null) {
            instance = new GermanLevelPredictor(context);
        }
        return instance;
    }

    //  одно слово
    public float predictWordScore(String word) {
        if (session == null || word == null || word.isEmpty()) return 1.0f;
        try {
            float[] features = featureExtractor.extract(word);
            long[] shape = new long[]{1, 28};
            OnnxTensor tensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(features), shape);

            OrtSession.Result result = session.run(Collections.singletonMap("float_input", tensor));
            Object rawOutput = result.get(0).getValue();

            float score = 1.0f;
            if (rawOutput instanceof float[][]) {
                score = ((float[][]) rawOutput)[0][0];
            } else if (rawOutput instanceof float[]) {
                score = ((float[]) rawOutput)[0];
            } else if (rawOutput instanceof double[][]) {
                score = (float) ((double[][]) rawOutput)[0][0];
            }

            tensor.close();
            result.close();
            return score;
        } catch (Exception e) {
            android.util.Log.e("ML_CHECK", "Ошибка в predictWordScore для слова: " + word, e);
            return 1.0f;
        }
    }


    // Оценка одного слова в виде строки ("A1", "A2", "B1", "B2+")
    public String predictWordLevel(String word) {
        return scoreToLabel(predictWordScore(word));
    }






    // Оценка  немецкого текста черз 75 квантиль сложности значимых слов
    public String predictTextLevel(String text) {
        if (text == null || text.trim().isEmpty()) return "A1";

        Matcher matcher = WORD_PATTERN.matcher(text);
        List<Float> scores = new ArrayList<>();

        while (matcher.find()) {
            String w = matcher.group();
            // игнорируем  короткие служебные слова
            if (w.length() > 4) {
                scores.add(predictWordScore(w));
            }
        }

        if (scores.isEmpty()) return "A1";

        Collections.sort(scores);
        //  70 квантиль - верхняя треть самых сложных слов текста
        int index = (int) (scores.size() * 0.80);
        if (index >= scores.size()) index = scores.size() - 1;

        return scoreToLabel(scores.get(index));
    }





    private String scoreToLabel(float score) {
        int rounded = Math.round(score);
        if (rounded <= 1) return "A1";
        if (rounded == 2) return "A2";
        if (rounded == 3) return "B1";
        return "B2+";
    }
}