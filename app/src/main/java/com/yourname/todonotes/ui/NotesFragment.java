package com.yourname.todonotes.ui;

import androidx.appcompat.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.yourname.todonotes.R;
import com.yourname.todonotes.adapter.NotesAdapter;
import com.yourname.todonotes.db.AppDatabase;
import com.yourname.todonotes.model.NoteItem;
import java.util.ArrayList;
import java.util.List;

public class NotesFragment extends Fragment {
    
    private RecyclerView recyclerView;
    private NotesAdapter adapter;
    private List<NoteItem> noteList;
    private AppDatabase database;
    private FloatingActionButton fabAdd;
    private int currentParentId = -1; // -1 for root level

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_notes, container, false);
        
        recyclerView = view.findViewById(R.id.recycler_view_notes);
        fabAdd = view.findViewById(R.id.fab_add_note);
        
        database = AppDatabase.getInstance(getContext());
        noteList = new ArrayList<>();
        
        setupRecyclerView();
        loadNotes();
        
        fabAdd.setOnClickListener(v -> showAddNoteDialog());
        
        return view;
    }

    private void setupRecyclerView() {
        adapter = new NotesAdapter(noteList, new NotesAdapter.OnNoteClickListener() {
            @Override
            public void onNoteClick(NoteItem noteItem) {
                // Check if this note has children
                List<NoteItem> children = database.noteDao().getChildNotes(noteItem.getId());
                if (children.size() > 0) {
                    // Navigate to children
                    currentParentId = noteItem.getId();
                    loadNotes();
                } else {
                    // Edit the note
                    showEditNoteDialog(noteItem);
                }
            }

            @Override
            public void onNoteEdit(NoteItem noteItem) {
                showEditNoteDialog(noteItem);
            }

            @Override
            public void onNoteDelete(NoteItem noteItem) {
                database.noteDao().deleteNote(noteItem);
                loadNotes();
            }

            @Override
            public void onAddSubNote(NoteItem parentNote) {
                showAddSubNoteDialog(parentNote.getId());
            }
        });
        
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);
    }

    private void loadNotes() {
        noteList.clear();
        if (currentParentId == -1) {
            noteList.addAll(database.noteDao().getRootNotes());
        } else {
            noteList.addAll(database.noteDao().getChildNotes(currentParentId));
        }
        adapter.notifyDataSetChanged();
    }

    private void showAddNoteDialog() {
        showNoteDialog(null, currentParentId);
    }

    private void showAddSubNoteDialog(int parentId) {
        showNoteDialog(null, parentId);
    }

    private void showEditNoteDialog(NoteItem noteItem) {
        showNoteDialog(noteItem, noteItem.getParentId());
    }

    private void showNoteDialog(NoteItem existingNote, int parentId) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_note, null);
        
        EditText editTitle = dialogView.findViewById(R.id.edit_note_title);
        EditText editContent = dialogView.findViewById(R.id.edit_note_content);
        
        if (existingNote != null) {
            editTitle.setText(existingNote.getTitle());
            editContent.setText(existingNote.getContent());
        }
        
        String dialogTitle = "Add New ";
        if (parentId == -1) {
            dialogTitle += "Chapter";
        } else {
            dialogTitle += "Sub-Note";
        }
        if (existingNote != null) {
            dialogTitle = "Edit Note";
        }
        
        builder.setView(dialogView)
                .setTitle(dialogTitle)
                .setPositiveButton(existingNote == null ? "Add" : "Update", (dialog, which) -> {
                    String title = editTitle.getText().toString().trim();
                    String content = editContent.getText().toString().trim();
                    
                    if (!title.isEmpty()) {
                        if (existingNote == null) {
                            NoteItem noteItem = new NoteItem(title, content, parentId);
                            database.noteDao().insertNote(noteItem);
                        } else {
                            existingNote.setTitle(title);
                            existingNote.setContent(content);
                            database.noteDao().updateNote(existingNote);
                        }
                        loadNotes();
                    }
                })
                .setNegativeButton("Cancel", null);
        
        if (existingNote != null) {
            builder.setNeutralButton("Delete", (dialog, which) -> {
                database.noteDao().deleteNote(existingNote);
                loadNotes();
            });
        }
        
        builder.show();
    }

    // Method to handle back navigation in hierarchical notes
    public boolean onBackPressed() {
        if (currentParentId != -1) {
            // Navigate back to parent level
            NoteItem currentParent = database.noteDao().getAllNotes().stream()
                    .filter(note -> note.getId() == currentParentId)
                    .findFirst()
                    .orElse(null);
            
            if (currentParent != null) {
                currentParentId = currentParent.getParentId();
            } else {
                currentParentId = -1;
            }
            loadNotes();
            return true; // Handled back press
        }
        return false; // Let activity handle back press
    }
}