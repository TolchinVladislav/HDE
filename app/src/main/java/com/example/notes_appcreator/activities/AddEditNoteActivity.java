package com.example.notes_appcreator.activities;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Layout;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.BackgroundColorSpan;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.notes_appcreator.R;
import com.example.notes_appcreator.database.NotesDatabase;
import com.example.notes_appcreator.ml.GermanLevelPredictor;
import com.example.notes_appcreator.ml.OfflineTranslator;
import com.example.notes_appcreator.model.Note;
import com.example.notes_appcreator.utils.NoteColors;
import com.google.android.material.bottomsheet.BottomSheetDialog;

public class AddEditNoteActivity extends AppCompatActivity {

    EditText etTitle, etContent;
    ScrollView scrollRead;
    TextView tvReadContent, tvModeHint;
    ImageView ivSave, ivPin, ivModeToggle;

    boolean pinned = false;
    boolean oldPinned = false;
    boolean isReadMode = false;
    int selectedColor = NoteColors.DEFAULT;
    int noteId = -1;
    String oldTitle = "", oldContent = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_note);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etTitle = findViewById(R.id.etTitle);
        etContent = findViewById(R.id.etContent);
        scrollRead = findViewById(R.id.scrollRead);

        tvReadContent = findViewById(R.id.tvReadContent);
        tvModeHint = findViewById(R.id.tvModeHint);


        ivSave = findViewById(R.id.ivSave);
        ivPin = findViewById(R.id.ivPin);
        ivModeToggle = findViewById(R.id.ivModeToggle);

        //  инициализация переводчика
        OfflineTranslator.getInstance();

        if (getIntent() != null && getIntent().hasExtra("note_id")) {
            noteId = getIntent().getIntExtra("note_id", -1);
            oldTitle = getIntent().getStringExtra("title");
            oldContent = getIntent().getStringExtra("content");
            etTitle.setText(oldTitle);
            etContent.setText(oldContent);

            selectedColor = getIntent().getIntExtra("color", NoteColors.DEFAULT);
            pinned = getIntent().getBooleanExtra("pinned", false);
            oldPinned = pinned;

            setReadMode(true);
        } else {
            setReadMode(false);
        }

        updatePinIcon();
        setupWordTapListener();

        ivModeToggle.setOnClickListener(v -> setReadMode(!isReadMode));

        ivPin.setOnClickListener(v -> {
            pinned = !pinned;
            updatePinIcon();
        });

        ivSave.setOnClickListener(v -> saveNote());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                boolean textChanged = !etTitle.getText().toString().equals(oldTitle)
                        || !etContent.getText().toString().equals(oldContent);
                if (textChanged || pinned != oldPinned) {
                    saveNote();
                } else {
                    finish();
                }
            }
        });
    }

    private void setReadMode(boolean readMode) {
        isReadMode = readMode;
        if (isReadMode) {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null && getCurrentFocus() != null) {
                imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
            }

            tvReadContent.setText(etContent.getText().toString());

            etContent.setVisibility(View.GONE);
            scrollRead.setVisibility(View.VISIBLE);
            tvModeHint.setVisibility(View.VISIBLE);
            etTitle.setEnabled(false);

            ivModeToggle.setImageResource(android.R.drawable.ic_menu_edit);
            ivModeToggle.setAlpha(1f);
        } else {
            scrollRead.setVisibility(View.GONE);
            tvModeHint.setVisibility(View.GONE);
            etContent.setVisibility(View.VISIBLE);
            etTitle.setEnabled(true);

            ivModeToggle.setImageResource(android.R.drawable.ic_menu_view);
            ivModeToggle.setAlpha(0.7f);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupWordTapListener() {
        tvReadContent.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    downX = event.getX();
                    downY = event.getY();
                } else if (event.getAction() == MotionEvent.ACTION_UP) {
                    if (Math.abs(event.getX() - downX) < 20 && Math.abs(event.getY() - downY) < 20) {
                        Layout layout = tvReadContent.getLayout();
                        if (layout != null) {
                            int line = layout.getLineForVertical((int) event.getY());
                            int offset = layout.getOffsetForHorizontal(line, event.getX());
                            extractAndShowWord(offset);
                        }
                    }
                }
                return true;
            }
        });
    }

    private void extractAndShowWord(int offset) {
        String text = tvReadContent.getText().toString();
        if (text.isEmpty() || offset < 0 || offset >= text.length()) return;


        //  границы слова

        int start = offset;
        int end = offset;

        while (start > 0 && isGermanLetter(text.charAt(start - 1))) {
            start--;
        }
        while (end < text.length() && isGermanLetter(text.charAt(end))) {
            end++;
        }

        if (start >= end) return;
        String tappedWord = text.substring(start, end);

        //  границы предложения

        int sentStart = start;
        while (sentStart > 0) {
            char c = text.charAt(sentStart - 1);
            if (c == '.' || c == '!' || c == '?' || c == '\n') break;
            sentStart--;
        }
        int sentEnd = end;
        while (sentEnd < text.length()) {
            char c = text.charAt(sentEnd);
            if (c == '.' || c == '!' || c == '?') {
                sentEnd++;
                break;
            }
            if (c == '\n') break;
            sentEnd++;
        }
        String sentence = text.substring(sentStart, sentEnd).trim();

        // подсвтека слова
        SpannableString spannable = new SpannableString(text);

        spannable.setSpan(new BackgroundColorSpan(Color.parseColor("#B2DFDB")), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        tvReadContent.setText(spannable);

        showWordBottomSheet(tappedWord, sentence);
    }

    private boolean isGermanLetter(char c) {
        return Character.isLetter(c) || c == 'ä' || c == 'ö' || c == 'ü' || c == 'Ä' || c == 'Ö' || c == 'Ü' || c == 'ß';
    }

    private void showWordBottomSheet(String word, String sentence) {        BottomSheetDialog dialog = new BottomSheetDialog(this);

        View sheetView = getLayoutInflater().inflate(R.layout.bottom_sheet_word_info, null);
        dialog.setContentView(sheetView);

        TextView tvWord = sheetView.findViewById(R.id.tvPopupWord);
        TextView tvLevel = sheetView.findViewById(R.id.tvPopupLevel);
        TextView tvTranslation = sheetView.findViewById(R.id.tvPopupTranslation);
        TextView tvContextTranslation = sheetView.findViewById(R.id.tvPopupContextTranslation);

        tvWord.setText(word);
        tvTranslation.setText("Перевод");
        tvContextTranslation.setText("Перевод предложения");

        // 1. Уровень слова от твоей ONNX-модели
        String level = GermanLevelPredictor.getInstance(this).predictWordLevel(word);
        tvLevel.setText(level);
        switch (level) {
            case "A1":
                tvLevel.setBackgroundColor(Color.parseColor("#E8F5E9"));
                tvLevel.setTextColor(Color.parseColor("#2E7D32"));
                break;
            case "A2":
                tvLevel.setBackgroundColor(Color.parseColor("#E3F2FD"));
                tvLevel.setTextColor(Color.parseColor("#1565C0"));
                break;
            case "B1":
                tvLevel.setBackgroundColor(Color.parseColor("#FFF3E0"));
                tvLevel.setTextColor(Color.parseColor("#EF6C00"));
                break;
            default:
                tvLevel.setBackgroundColor(Color.parseColor("#FFEBEE"));
                tvLevel.setTextColor(Color.parseColor("#C62828"));
                break;
        }

        // перевод отдельного слова

        String wordForTranslate = word.toLowerCase(java.util.Locale.GERMAN);
        OfflineTranslator.getInstance().translate(wordForTranslate, new OfflineTranslator.TranslationCallback() {
            @Override
            public void onSuccess(String translatedText) {
                runOnUiThread(() -> tvTranslation.setText(translatedText));
            }

            @Override
            public void onError(String errorMessage) {
                runOnUiThread(() -> tvTranslation.setText(errorMessage));
            }
        });

        // Перевод  предложения


        OfflineTranslator.getInstance().translate(sentence, new OfflineTranslator.TranslationCallback() {
            @Override
            public void onSuccess(String translatedSentence) {
                runOnUiThread(() -> tvContextTranslation.setText(translatedSentence));
            }

            @Override
            public void onError(String errorMessage) {

                runOnUiThread(() -> tvContextTranslation.setText(""));
            }
        });

        dialog.show();
    }

    private void updatePinIcon() {
        ivPin.setAlpha(pinned ? 1f : 0.4f);
    }

    private void saveNote() {
        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();

        if (title.isEmpty() && content.isEmpty()) {
            finish();
            return;
        }

        long now = System.currentTimeMillis();

        NotesDatabase.databaseWriteExecutor.execute(() -> {
            NotesDatabase db = NotesDatabase.getInstance(this);

            String textLevel = GermanLevelPredictor
                    .getInstance(this)
                    .predictTextLevel(content);

            if (noteId == -1) {
                Note newNote = new Note(title, content, now, selectedColor, pinned, now);
                newNote.level = textLevel;
                db.noteDao().insert(newNote);
            } else {
                Note note = new Note(title, content, now, selectedColor, pinned, now);
                note.id = noteId;
                note.level = textLevel;
                db.noteDao().update(note);
            }

            runOnUiThread(this::finish);
        });
    }
}
