package com.yourname.todonotes.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.yourname.todonotes.R;
import com.yourname.todonotes.model.NoteItem;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class NotesAdapter extends RecyclerView.Adapter<NotesAdapter.NoteViewHolder> {

    private List<NoteItem> noteList;
    private OnNoteClickListener listener;
    private Map<Integer, Integer> childCounts = Collections.emptyMap();

    public interface OnNoteClickListener {
        void onNoteClick(NoteItem noteItem);
        void onNoteEdit(NoteItem noteItem);
        void onNoteDelete(NoteItem noteItem);
        void onAddSubNote(NoteItem parentNote);
    }

    public NotesAdapter(List<NoteItem> noteList, OnNoteClickListener listener) {
        this.noteList = noteList;
        this.listener = listener;
    }

    /** Note id to the number of sub-notes directly under it. */
    public void setChildCounts(Map<Integer, Integer> childCounts) {
        this.childCounts = childCounts;
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        NoteItem noteItem = noteList.get(position);
        Integer children = childCounts.get(noteItem.getId());
        holder.bind(noteItem, children == null ? 0 : children, listener);
    }

    @Override
    public int getItemCount() {
        return noteList.size();
    }

    static class NoteViewHolder extends RecyclerView.ViewHolder {
        private TextView textTitle;
        private TextView textContent;
        private TextView textPreview;
        private TextView textChildren;
        private ImageButton buttonEdit;
        private ImageButton buttonDelete;
        private ImageButton buttonAddSub;

        public NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            textTitle = itemView.findViewById(R.id.text_note_title);
            textContent = itemView.findViewById(R.id.text_note_content);
            textPreview = itemView.findViewById(R.id.text_note_preview);
            textChildren = itemView.findViewById(R.id.text_note_children);
            buttonEdit = itemView.findViewById(R.id.button_edit_note);
            buttonDelete = itemView.findViewById(R.id.button_delete_note);
            buttonAddSub = itemView.findViewById(R.id.button_add_sub_note);
        }

        public void bind(NoteItem noteItem, int childCount, OnNoteClickListener listener) {
            textTitle.setText(noteItem.getTitle());

            // Show preview of content (first 100 characters)
            String content = noteItem.getContent();
            if (content != null && content.length() > 100) {
                textPreview.setText(content.substring(0, 100) + "...");
            } else {
                textPreview.setText(content);
            }
            textPreview.setVisibility(content == null || content.isEmpty() ? View.GONE : View.VISIBLE);

            // Without this there is no way to tell which notes have sub-notes to open.
            if (childCount > 0) {
                textChildren.setText(childCount + (childCount == 1 ? " sub-note" : " sub-notes") + " ›");
                textChildren.setVisibility(View.VISIBLE);
            } else {
                textChildren.setVisibility(View.GONE);
            }

            buttonEdit.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onNoteEdit(noteItem);
                }
            });

            buttonDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onNoteDelete(noteItem);
                }
            });

            buttonAddSub.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAddSubNote(noteItem);
                }
            });

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onNoteClick(noteItem);
                }
            });
        }
    }
}
