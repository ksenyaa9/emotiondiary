package com.example.emotiondiary;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.emotiondiary.entities.Note;
import com.example.emotiondiary.repository.AppRepository;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import java.util.List;

public class NotesFragment extends Fragment {

    private RecyclerView recyclerView;
    private NotesAdapter adapter;
    private AppRepository repository;
    private LinearLayout emptyState;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_notes, container, false);
        recyclerView = view.findViewById(R.id.notes_recycler_view);
        emptyState = view.findViewById(R.id.empty_state);
        FloatingActionButton fabAdd = view.findViewById(R.id.fab_add_note);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new NotesAdapter();
        recyclerView.setAdapter(adapter);

        if (getActivity() != null) {
            repository = ((MainApplication) getActivity().getApplicationContext()).getRepository();
        }

        fabAdd.setOnClickListener(v -> openAddEditNoteDialog(null));
        loadNotes();
        return view;
    }

    private void loadNotes() {
        if (repository == null) return;
        new Thread(() -> {
            List<Note> notes = repository.getAllNotes();
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (notes != null && !notes.isEmpty()) {
                        adapter.setNotes(notes);
                        recyclerView.setVisibility(View.VISIBLE);
                        emptyState.setVisibility(View.GONE);
                    } else {
                        recyclerView.setVisibility(View.GONE);
                        emptyState.setVisibility(View.VISIBLE);
                    }
                });
            }
        }).start();
    }

    private void openAddEditNoteDialog(Note note) {
        AddEditNoteDialog dialog = new AddEditNoteDialog(note, this::loadNotes);
        dialog.show(getParentFragmentManager(), "add_edit_note_dialog");
    }

    private class NotesAdapter extends RecyclerView.Adapter<NotesAdapter.NoteViewHolder> {
        private List<Note> notes;

        void setNotes(List<Note> notes) {
            this.notes = notes;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_note, parent, false);
            return new NoteViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
            Note note = notes.get(position);
            holder.title.setText(note.getTitle());
            holder.content.setText(note.getContent());
            holder.itemView.setOnClickListener(v -> openAddEditNoteDialog(note));
            holder.btnDelete.setOnClickListener(v -> {
                new Thread(() -> {
                    repository.deleteNote(note);
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> loadNotes());
                    }
                }).start();
            });
        }

        @Override
        public int getItemCount() { return notes != null ? notes.size() : 0; }

        class NoteViewHolder extends RecyclerView.ViewHolder {
            TextView title, content;
            ImageButton btnDelete;
            NoteViewHolder(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.note_title);
                content = itemView.findViewById(R.id.note_content);
                btnDelete = itemView.findViewById(R.id.btn_delete_note);
            }
        }
    }
}