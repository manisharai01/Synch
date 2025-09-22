package com.yourname.todonotes.ui;

import androidx.appcompat.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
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
        setupLabelChips();
        loadIdeas();
        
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
                database.ideaDao().deleteIdea(ideaItem);
                loadIdeas();
                setupLabelChips();
            }
        });
        
        // Staggered grid for sticky note effect
        StaggeredGridLayoutManager layoutManager = new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL);
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);
    }

    private void setupLabelChips() {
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
        List<String> labels = database.ideaDao().getAllLabels();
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

    private void showAddIdeaDialog() {
        showIdeaDialog(null);
    }

    private void showEditIdeaDialog(IdeaItem ideaItem) {
        showIdeaDialog(ideaItem);
    }

    private void showIdeaDialog(IdeaItem existingIdea) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_idea, null);
        
        EditText editTitle = dialogView.findViewById(R.id.edit_idea_title);
        EditText editContent = dialogView.findViewById(R.id.edit_idea_content);
        EditText editLabel = dialogView.findViewById(R.id.edit_idea_label);
        
        if (existingIdea != null) {
            editTitle.setText(existingIdea.getTitle());
            editContent.setText(existingIdea.getContent());
            editLabel.setText(existingIdea.getLabel());
        }
        
        builder.setView(dialogView)
                .setTitle(existingIdea == null ? "Add New Idea" : "Edit Idea")
                .setPositiveButton(existingIdea == null ? "Add" : "Update", (dialog, which) -> {
                    String title = editTitle.getText().toString().trim();
                    String content = editContent.getText().toString().trim();
                    String label = editLabel.getText().toString().trim();
                    
                    if (!title.isEmpty()) {
                        if (existingIdea == null) {
                            IdeaItem ideaItem = new IdeaItem(title, content, label);
                            database.ideaDao().insertIdea(ideaItem);
                        } else {
                            existingIdea.setTitle(title);
                            existingIdea.setContent(content);
                            existingIdea.setLabel(label);
                            database.ideaDao().updateIdea(existingIdea);
                        }
                        loadIdeas();
                        setupLabelChips();
                    }
                })
                .setNegativeButton("Cancel", null);
        
        if (existingIdea != null) {
            builder.setNeutralButton("Delete", (dialog, which) -> {
                database.ideaDao().deleteIdea(existingIdea);
                loadIdeas();
                setupLabelChips();
            });
        }
        
        builder.show();
    }
}