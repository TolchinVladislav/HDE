package com.example.notes_appcreator.ml;

import android.content.Context;

import org.json.JSONObject;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FeatureExtractor {

    private static final String[] NOUN_SUFFIXES_COMPLEX = {
            "ung", "keit", "heit", "schaft", "tion", "tät", "ismus", "ling", "ei",
            "or", "ent", "ant", "eur", "ar", "ist"
    };
    private static final String[] NOUN_SUFFIXES_SIMPLE = {"chen", "lein", "er", "el", "en"};
    private static final String[] INSEPARABLE_PREFIXES = {"ver", "ent", "er", "be", "ge", "zer", "emp", "miss"};
    private static final String[] SEPARABLE_PREFIXES = {
            "ab", "an", "auf", "aus", "ein", "mit", "nach", "vor", "zu",
            "zurück", "her", "hin", "los", "fest", "weiter", "zusammen"
    };
    private static final String[] NEGATIVE_PREFIXES = {"un", "miss"};
    private static final String[] SPECIFIC_SUFFIXES = {"ung", "keit", "heit", "schaft", "tion", "tät", "ismus", "ling", "ei"};
    private static final String[] LATIN_SUFFIXES = {"tion", "tät", "ie", "ik", "ismus", "ent", "ant", "eur", "at", "iv"};
    private static final String[] LATIN_PREFIXES = {"kon", "pro", "re", "de", "in", "ex", "trans", "inter", "per"};

    private static final Pattern VOWEL_PATTERN = Pattern.compile("[aeiouäöü]+");
    private static final Pattern CONSONANT_PATTERN = Pattern.compile("[^aeiouäöü]+");

    private final Map<String, Float> zipfMap = new HashMap<>();

    public FeatureExtractor(Context context) {
        loadZipfDictionary(context);
    }

    private void loadZipfDictionary(Context context) {
        try (InputStream is = context.getAssets().open("zipf_de.json");
             java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream()) {

            byte[] chunk = new byte[8192];
            int bytesRead;
            while ((bytesRead = is.read(chunk)) != -1) {
                baos.write(chunk, 0, bytesRead);
            }

            String jsonStr = baos.toString(StandardCharsets.UTF_8.name());
            JSONObject jsonObject = new JSONObject(jsonStr);
            Iterator<String> keys = jsonObject.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                zipfMap.put(key, (float) jsonObject.getDouble(key));
            }
            android.util.Log.d("ML_CHECK", "Загружено слов в zipfMap: " + zipfMap.size());
        } catch (Exception e) {
            android.util.Log.e("ML_CHECK", "Ошибка загрузки zipf_de.json", e);
        }
    }

    public float[] extract(String word) {
        float[] features = new float[28];
        if (word == null || word.isEmpty()) return features;

        String w = word.trim();
        String wLower = w.toLowerCase(Locale.GERMAN);
        int idx = 0;


        features[idx++] = w.length();
        features[idx++] = Character.isUpperCase(w.charAt(0)) ? 1f : 0f;
        features[idx++] = (wLower.contains("ä") || wLower.contains("ö") || wLower.contains("ü") || wLower.contains("ß")) ? 1f : 0f;

        int syllables = 0;
        Matcher vMatcher = VOWEL_PATTERN.matcher(wLower);
        while (vMatcher.find()) syllables++;
        features[idx++] = Math.max(1, syllables);

        int complexCount = 0;
        for (String s : NOUN_SUFFIXES_COMPLEX) {
            if (wLower.endsWith(s)) complexCount++;
        }
        features[idx++] = complexCount;

        int simpleCount = 0;
        for (String s : NOUN_SUFFIXES_SIMPLE) {
            if (wLower.endsWith(s)) simpleCount++;
        }
        features[idx++] = simpleCount;

        // ung,keit,
        for (String suffix : SPECIFIC_SUFFIXES) {
            features[idx++] = wLower.endsWith(suffix) ? 1f : 0f;
        }

        features[idx++] = startsWithAny(wLower, INSEPARABLE_PREFIXES) ? 1f : 0f;

        features[idx++] = startsWithAny(wLower, SEPARABLE_PREFIXES) ? 1f : 0f;

        features[idx++] = startsWithAny(wLower, NEGATIVE_PREFIXES) ? 1f : 0f;

        features[idx++] = (endsWithAny(wLower, LATIN_SUFFIXES) || startsWithAny(wLower, LATIN_PREFIXES)) ? 1f : 0f;

        features[idx++] = (wLower.endsWith("nd") && w.length() > 3) ? 1f : 0f;

        features[idx++] = (wLower.startsWith("ge") && (wLower.endsWith("t") || wLower.endsWith("en")) && w.length() > 4) ? 1f : 0f;

        features[idx++] = (wLower.endsWith("lich") || wLower.endsWith("ig") || wLower.endsWith("bar")) ? 1f : 0f;

        int internalCaps = 0;
        for (int i = 1; i < w.length(); i++) {
            if (Character.isUpperCase(w.charAt(i))) internalCaps++;
        }
        features[idx++] = internalCaps;

        boolean hasRare = false;
        for (int i = 0; i < wLower.length(); i++) {
            char c = wLower.charAt(i);
            if (c == 'v' || c == 'x' || c == 'y' || c == 'q' || c == 'ß') {
                hasRare = true;
                break;
            }
        }
        features[idx++] = hasRare ? 1f : 0f;

        int maxCluster = 0;
        Matcher cMatcher = CONSONANT_PATTERN.matcher(wLower);
        while (cMatcher.find()) {
            maxCluster = Math.max(maxCluster, cMatcher.group().length());
        }
        features[idx++] = maxCluster;

        // корень

        String root = wLower;
        String[] allPrefixes = concatArrays(INSEPARABLE_PREFIXES, SEPARABLE_PREFIXES, NEGATIVE_PREFIXES);
        for (String p : allPrefixes) {
            if (root.startsWith(p)) {
                root = root.substring(p.length());
                break;
            }
        }
        String[] allSuffixes = concatArrays(NOUN_SUFFIXES_COMPLEX, NOUN_SUFFIXES_SIMPLE);
        for (String s : allSuffixes) {
            if (root.endsWith(s)) {
                root = root.substring(0, root.length() - s.length());
                break;
            }
        }


        features[idx++] = root.length();
        features[idx++] = (root.contains("ä") || root.contains("ö") || root.contains("ü")) ? 1f : 0f;

        Float freq = zipfMap.get(wLower);
        features[idx] = (freq != null && freq > 0f) ? freq : 0f;

        return features;
    }

    private boolean startsWithAny(String s, String[] prefixes) {
        for (String p : prefixes) if (s.startsWith(p)) return true;
        return false;
    }

    private boolean endsWithAny(String s, String[] suffixes) {
        for (String suf : suffixes) if (s.endsWith(suf)) return true;
        return false;
    }

    private String[] concatArrays(String[]... arrays) {
        int totalLen = 0;
        for (String[] arr : arrays) totalLen += arr.length;
        String[] res = new String[totalLen];
        int pos = 0;
        for (String[] arr : arrays) {
            System.arraycopy(arr, 0, res, pos, arr.length);
            pos += arr.length;
        }
        return res;
    }
}
