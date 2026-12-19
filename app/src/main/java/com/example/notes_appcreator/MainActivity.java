package com.example.notes_appcreator;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.notes_appcreator.activities.AddEditNoteActivity;
import com.example.notes_appcreator.adaptar.NotesAdapter;
import com.example.notes_appcreator.database.NotesDatabase;
import com.example.notes_appcreator.model.Note;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    RecyclerView recyclerView;

    NotesAdapter adapterr;

    NotesDatabase database;
    List<Note> notesList;

    TextView tvEmpty;

    TextInputEditText searchview;



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            androidx.core.graphics.Insets systemBars = insets.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.systemBars()
            );
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        recyclerView = findViewById(R.id.recyclerView);
        searchview = findViewById(R.id.searchview);
        tvEmpty = findViewById(R.id.tvEmpty);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setItemAnimator(new DefaultItemAnimator());


        database = NotesDatabase.getInstance(this);
        notesList = new ArrayList<>();

        adapterr = new NotesAdapter(this, notesList, this:: refreshList);
        recyclerView.setAdapter(adapterr);

        refreshList();

        FloatingActionButton fab = findViewById(R.id.fabAdd);
        fab.setOnClickListener(v ->{
            startActivity(new Intent(this, AddEditNoteActivity.class));
        });


        searchview.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {}

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString();
                NotesDatabase.databaseWriteExecutor.execute(() -> {
                    List<Note> filtered = database.noteDao().searchNotes(query);
                    runOnUiThread(() -> {
                        adapterr.update(filtered);
                        updateEmptyState(filtered);
                    });
                });
            }
        });

    }

    public void refreshList() {
        NotesDatabase.databaseWriteExecutor.execute(() -> {
            List<Note> list = database.noteDao().getAllNotes();
            runOnUiThread(() -> {
                adapterr.update(list);
                updateEmptyState(list);
            });
        });
    }

    public void updateEmptyState(List<Note> list){
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onResume(){
        super.onResume();
        refreshList();
    }
}