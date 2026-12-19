package com.example.notes_appcreator.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.notes_appcreator.model.Note;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {Note.class}, version = 3, exportSchema = false)
public abstract class NotesDatabase extends RoomDatabase {

    private static volatile NotesDatabase instance;

    private static final int NUMBER_OF_THREADS = 4;
    public static final ExecutorService databaseWriteExecutor =
            Executors.newFixedThreadPool(NUMBER_OF_THREADS);


    public static synchronized NotesDatabase getInstance(Context context){

        if (instance == null)
        {
            instance = Room.databaseBuilder(
                    context.getApplicationContext(),
                    NotesDatabase.class,
                    "note.db"
            ).fallbackToDestructiveMigration(true).build();
        }

        return instance;
    }


    public abstract NoteDao noteDao();


}
