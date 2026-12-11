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
import androidx.recyclerview.widget.StaggeredGridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import com.yourname.todonotes.R;
import com.yourname.todonotes.adapter.IdeasAdapter;
import com.yourname.todonotes.db.AppDatabase;
import com.yourname.todonotes.model.IdeaItem;
import java.util.ArrayList;
import java.util.List;

public class IdeasFragment extends Fragment {

    private RecyclerView recyclerView;
    private IdeasAdapter adapter;
    private List<IdeaItem> ideaList;
    private AppDatabase database;
    private FloatingActionButton fabAdd;
    private ChipGroup chipGroupLabels;
    private String selectedLabel = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_ideas, container, false);

        recyclerView = view.findViewById(R.id.recycler_view_ideas);
        fabAdd = view.findViewById(R.id.fab_add_idea);
        chipGroupLabels = view.findViewById(R.id.chip_group_labels);

        database = AppDatabase.getInstance(getContext());
        ideaList = new ArrayList<>();

        setupRecyclerView();
        refresh();

        fabAdd.setOnClickListener(v -> showAddIdeaDialog());

        return view;
    }

    private void setupRecyclerView() {
        adapter = new IdeasAdapter(ideaList, new IdeasAdapter.OnIdeaClickListener() {
            @Override
            public void onIdeaClick(IdeaItem ideaItem) {
                // Handle idea item click for editing
                showEditIdeaDialog(ideaItem);
            }

            @Override
            public void onIdeaDelete(IdeaItem ideaItem) {
                deleteIdea(ideaItem);
            }
        });

        // Staggered grid for sticky note effect
        StaggeredGridLayoutManager layoutManager = new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL);
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);
    }

    /** Rebuilds the label chips and the list. Call after any change to the ideas. */
    private void refresh() {
        List<String> labels = database.ideaDao().getAllLabels();
        // The label being filtered on may be gone (its last idea deleted or relabelled):
        // fall back to "All" rather than showing an empty list with no chip selected.
        if (selectedLabel != null && !labels.contains(selectedLabel)) {
            selectedLabel = null;
        }
        setupLabelChips(labels);
        loadIdeas();
    }

    private void setupLabelChips(List<String> labels) {
        chipGroupLabels.removeAllViews();

        // Add "All" chip
        Chip allChip = new Chip(getContext());
        allChip.setText("All");
        allChip.setCheckable(true);
        allChip.setChecked(selectedLabel == null);
        allChip.setOnClickListener(v -> {
            selectedLabel = null;
            loadIdeas();
            updateChipSelection();
        });
        chipGroupLabels.addView(allChip);

        // Add label chips
        for (String label : labels) {
            Chip chip = new Chip(getContext());
            chip.setText(label);
            chip.setCheckable(true);
            chip.setChecked(label.equals(selectedLabel));
            chip.setOnClickListener(v -> {
                selectedLabel = label;
                loadIdeas();
                updateChipSelection();
            });
            chipGroupLabels.addView(chip);
        }
    }

    private void updateChipSelection() {
        for (int i = 0; i < chipGroupLabels.getChildCount(); i++) {
            Chip chip = (Chip) chipGroupLabels.getChildAt(i);
            if (i == 0) { // "All" chip
                chip.setChecked(selectedLabel == null);
            } else {
                chip.setChecked(chip.getText().toString().equals(selectedLabel));
            }
        }
    }

    private void loadIdeas() {
        ideaList.clear();
        if (selectedLabel == null) {
            ideaList.addAll(database.ideaDao().getAllIdeas());
        } else {
            ideaList.addAll(database.ideaDao().getIdeasByLabel(selectedLabel));
        }
        adapter.notifyDataSetChanged();
    }

    private void deleteIdea(IdeaItem ideaItem) {
        database.ideaDao().deleteIdea(ideaItem);
        refresh();
        Snackbar.make(recyclerView, "Idea deleted", Snackbar.LENGTH_LONG)
                .setAction("Undo", v -> {
                    database.ideaDao().insertIdea(ideaItem);
                    refresh();
                })
                .show();
    }

    private void showAddIdeaDialog() {
        showIdeaDialog(null);
    }

    private void showEditIdeaDialog(IdeaItem ideaItem) {
        showIdeaDialog(ideaItem);
    }

    private void showIdeaDialog(IdeaItem existingIdea) {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_idea, null);

        TextInputLayout titleLayout = dialogView.findViewById(R.id.layout_idea_title);
        EditText editTitle = dialogView.findViewById(R.id.edit_idea_title);
        EditText editContent = dialogView.findViewById(R.id.edit_idea_content);
        EditText editLabel = dialogView.findViewById(R.id.edit_idea_label);

        if (existingIdea != null) {
            editTitle.setText(existingIdea.getTitle());
            editContent.setText(existingIdea.getContent());
            editLabel.setText(existingIdea.getLabel());
        } else if (selectedLabel != null) {
            // Adding while filtered on a label: start the new idea in that label.
            editLabel.setText(selectedLabel);
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setView(dialogView)
                .setTitle(existingIdea == null ? "Add New Idea" : "Edit Idea")
                .setPositiveButton(existingIdea == null ? "Add" : "Update", null)
                .setNegativeButton("Cancel", null);

        if (existingIdea != null) {
            builder.setNeutralButton("Delete", (dialog, which) -> deleteIdea(existingIdea));
        }

        AlertDialog dialog = builder.create();
        // Set after show() so that an empty title keeps the dialog open instead of losing the input.
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = editTitle.getText().toString().trim();
            String content = editContent.getText().toString().trim();
            String label = editLabel.getText().toString().trim();
            if (title.isEmpty()) {
                titleLayout.setError("Title is required");
                return;
            }
            if (existingIdea == null) {
                database.ideaDao().insertIdea(new IdeaItem(title, content, label));
            } else {
                existingIdea.setTitle(title);
                existingIdea.setContent(content);
                existingIdea.setLabel(label);
                database.ideaDao().updateIdea(existingIdea);
            }
            refresh();
            dialog.dismiss();
        }));
        dialog.show();
    }
}
