package com.yourname.todonotes.ui;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import com.yourname.todonotes.R;
import com.yourname.todonotes.adapter.NotesAdapter;
import com.yourname.todonotes.db.AppDatabase;
import com.yourname.todonotes.db.NoteDao;
import com.yourname.todonotes.model.NoteItem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NotesFragment extends Fragment {

    private static final String STATE_PARENT_ID = "current_parent_id";

    private RecyclerView recyclerView;
    private NotesAdapter adapter;
    private List<NoteItem> noteList;
    private AppDatabase database;
    private FloatingActionButton fabAdd;
    private View pathBar;
    private TextView pathText;
    private int currentParentId = -1; // -1 for root level

    // Back goes up one level while inside a chapter, instead of closing the app.
    private final OnBackPressedCallback backCallback = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            goUp();
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_notes, container, false);

        recyclerView = view.findViewById(R.id.recycler_view_notes);
        fabAdd = view.findViewById(R.id.fab_add_note);
        pathBar = view.findViewById(R.id.bar_notes_path);
        pathText = view.findViewById(R.id.text_notes_path);

        database = AppDatabase.getInstance(getContext());
        noteList = new ArrayList<>();

        if (savedInstanceState != null) {
            currentParentId = savedInstanceState.getInt(STATE_PARENT_ID, -1);
            if (currentParentId != -1 && database.noteDao().getNoteById(currentParentId) == null) {
                currentParentId = -1;
            }
        }

        setupRecyclerView();
        loadNotes();

        fabAdd.setOnClickListener(v -> showAddNoteDialog());
        view.findViewById(R.id.button_notes_up).setOnClickListener(v -> goUp());

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), backCallback);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_PARENT_ID, currentParentId);
    }

    private void setupRecyclerView() {
        adapter = new NotesAdapter(noteList, new NotesAdapter.OnNoteClickListener() {
            @Override
            public void onNoteClick(NoteItem noteItem) {
                if (database.noteDao().countChildren(noteItem.getId()) > 0) {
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
                deleteNote(noteItem);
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
        Map<Integer, Integer> childCounts = new HashMap<>();
        for (NoteDao.ChildCount count : database.noteDao().getChildCounts()) {
            childCounts.put(count.parentId, count.count);
        }
        adapter.setChildCounts(childCounts);
        adapter.notifyDataSetChanged();
        updatePathBar();
    }

    /** Shows "Notes › Chapter › Section" while inside a note, and lets Back go up a level. */
    private void updatePathBar() {
        boolean nested = currentParentId != -1;
        pathBar.setVisibility(nested ? View.VISIBLE : View.GONE);
        backCallback.setEnabled(nested);
        if (!nested) {
            return;
        }
        List<String> titles = new ArrayList<>();
        int id = currentParentId;
        while (id != -1 && titles.size() < 50) {
            NoteItem note = database.noteDao().getNoteById(id);
            if (note == null) {
                break;
            }
            titles.add(0, note.getTitle());
            id = note.getParentId();
        }
        pathText.setText("Notes › " + TextUtils.join(" › ", titles));
    }

    private void goUp() {
        if (currentParentId == -1) {
            return;
        }
        NoteItem currentParent = database.noteDao().getNoteById(currentParentId);
        currentParentId = currentParent == null ? -1 : currentParent.getParentId();
        loadNotes();
    }

    /**
     * Deletes the note with every sub-note under it, so none are left behind invisible.
     * Asks first when there are sub-notes; a single note can be brought back with Undo.
     */
    private void deleteNote(NoteItem note) {
        List<Integer> ids = new ArrayList<>();
        ids.add(note.getId());
        for (int i = 0; i < ids.size(); i++) {
            for (NoteItem child : database.noteDao().getChildNotes(ids.get(i))) {
                ids.add(child.getId());
            }
        }
        int subNotes = ids.size() - 1;
        if (subNotes == 0) {
            database.noteDao().deleteNote(note);
            loadNotes();
            Snackbar.make(recyclerView, "Note deleted", Snackbar.LENGTH_LONG)
                    .setAction("Undo", v -> {
                        database.noteDao().insertNote(note);
                        loadNotes();
                    })
                    .show();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Delete \"" + note.getTitle() + "\"?")
                .setMessage("Its " + subNotes + (subNotes == 1 ? " sub-note" : " sub-notes")
                        + " will be deleted too.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    database.runInTransaction(() -> {
                        for (int id : ids) {
                            database.noteDao().deleteNoteById(id);
                        }
                    });
                    loadNotes();
                })
                .setNegativeButton("Cancel", null)
                .show();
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
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_note, null);

        TextInputLayout titleLayout = dialogView.findViewById(R.id.layout_note_title);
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

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setView(dialogView)
                .setTitle(dialogTitle)
                .setPositiveButton(existingNote == null ? "Add" : "Update", null)
                .setNegativeButton("Cancel", null);

        if (existingNote != null) {
            builder.setNeutralButton("Delete", (dialog, which) -> deleteNote(existingNote));
        }

        AlertDialog dialog = builder.create();
        // Set after show() so that an empty title keeps the dialog open instead of losing the input.
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = editTitle.getText().toString().trim();
            String content = editContent.getText().toString().trim();
            if (title.isEmpty()) {
                titleLayout.setError("Title is required");
                return;
            }
            if (existingNote == null) {
                NoteItem noteItem = new NoteItem(title, content, parentId);
                // New notes go after their siblings.
                noteItem.setOrderIndex(database.noteDao().countChildren(parentId));
                database.noteDao().insertNote(noteItem);
            } else {
                existingNote.setTitle(title);
                existingNote.setContent(content);
                database.noteDao().updateNote(existingNote);
            }
            loadNotes();
            dialog.dismiss();
        }));
        dialog.show();
    }
}
