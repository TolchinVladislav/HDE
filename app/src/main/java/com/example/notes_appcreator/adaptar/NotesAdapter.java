package com.example.notes_appcreator.adaptar;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.example.notes_appcreator.R;
import com.example.notes_appcreator.activities.AddEditNoteActivity;
import com.example.notes_appcreator.database.NotesDatabase;
import com.example.notes_appcreator.model.Note;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotesAdapter extends RecyclerView.Adapter<NotesAdapter.NoteViewHolder> {

    Context context;

    List<Note> list;

    Runnable refreshcallback;

    public NotesAdapter(Context context,  List<Note> list, Runnable refreshcallback) {

        this.context = context;
        this.list = list;
        this.refreshcallback = refreshcallback;
    }

    public void update(List<Note> newList) {
        list = newList;
        notifyDataSetChanged();
    }

    @Override
    public NoteViewHolder onCreateViewHolder(ViewGroup parent, int viewType){

        return new NoteViewHolder(
                LayoutInflater.from(context)
                        .inflate(R.layout.item_note,parent, false)
        );
    }

    @Override
    public void onBindViewHolder(NoteViewHolder holder, int position){

        Note note = list.get(position);
        holder.tvTitle.setText(note.title);


        //  бейджики
        String lvl = (note.level != null) ? note.level : "A1";
        holder.tvLevel.setText(lvl);
        switch (lvl) {
            case "A1":
                holder.tvLevel.setBackgroundColor(android.graphics.Color.parseColor("#E8F5E9"));
                holder.tvLevel.setTextColor(android.graphics.Color.parseColor("#2E7D32"));
                break;
            case "A2":
                holder.tvLevel.setBackgroundColor(android.graphics.Color.parseColor("#E3F2FD"));
                holder.tvLevel.setTextColor(android.graphics.Color.parseColor("#1565C0"));
                break;
            case "B1":
                holder.tvLevel.setBackgroundColor(android.graphics.Color.parseColor("#FFF3E0"));
                holder.tvLevel.setTextColor(android.graphics.Color.parseColor("#EF6C00"));
                break;
            default: // B2+
                holder.tvLevel.setBackgroundColor(android.graphics.Color.parseColor("#FFEBEE"));
                holder.tvLevel.setTextColor(android.graphics.Color.parseColor("#C62828"));
                break;
        }


        holder.tvContent.setText(note.content);

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault());
        holder.tvDate.setText(sdf.format(new Date(note.lastupdated)));

        holder.card.setCardBackgroundColor(note.color);
        holder.ivPinned.setVisibility(note.pinned ? View.VISIBLE : View.GONE);

        holder.card.setOnClickListener( v->{



            Intent intent = new Intent(context, AddEditNoteActivity.class);
            intent.putExtra("note_id", note.id);
            intent.putExtra("title", note.title);
            intent.putExtra("content", note.content);
            intent.putExtra("color", note.color);
            intent.putExtra("pinned", note.pinned);
            context.startActivity(intent);
        });

        holder.card.setOnLongClickListener(v -> {
            PopupMenu menu = new PopupMenu(context, v);
            menu.getMenu().add("Delete");

            menu.setOnMenuItemClickListener(item -> {
                if ("Delete".equals(item.getTitle())) {
                    NotesDatabase.databaseWriteExecutor.execute(() -> {
                        NotesDatabase.getInstance(context).noteDao().delete(note);
                        if (refreshcallback != null) {
                            refreshcallback.run();
                        }
                    });
                    return true;
                }
                return false;
            });

            menu.show();
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return list != null ? list.size() : 0;
    }


    static class NoteViewHolder extends RecyclerView.ViewHolder{

        TextView tvTitle, tvContent, tvDate, tvLevel;
        ImageView ivPinned;

         CardView card;

        NoteViewHolder(View itemView){
            super(itemView);

            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvContent = itemView.findViewById(R.id.tvContent);
            tvDate = itemView.findViewById(R.id.tvDate);
            ivPinned = itemView.findViewById(R.id.ivPinned);
            card = itemView.findViewById(R.id.card);
            tvLevel = itemView.findViewById(R.id.tvLevel);
        }

    }
}
