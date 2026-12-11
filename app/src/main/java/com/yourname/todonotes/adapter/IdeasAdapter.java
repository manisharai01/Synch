package com.yourname.todonotes.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;
import com.yourname.todonotes.R;
import com.yourname.todonotes.model.IdeaItem;
import java.util.List;
import java.util.Random;

public class IdeasAdapter extends RecyclerView.Adapter<IdeasAdapter.IdeaViewHolder> {
    
    private List<IdeaItem> ideaList;
    private OnIdeaClickListener listener;
    private int[] stickyNoteColors = {
        0xFFFFF59D, // Light Yellow
        0xFFFFCCBC, // Light Orange
        0xFFC8E6C9, // Light Green
        0xFFBBDEFB, // Light Blue
        0xFFE1BEE7, // Light Purple
        0xFFFFCDD2  // Light Pink
    };

    public interface OnIdeaClickListener {
        void onIdeaClick(IdeaItem ideaItem);
        void onIdeaDelete(IdeaItem ideaItem);
    }

    public IdeasAdapter(List<IdeaItem> ideaList, OnIdeaClickListener listener) {
        this.ideaList = ideaList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public IdeaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_idea, parent, false);
        return new IdeaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull IdeaViewHolder holder, int position) {
        IdeaItem ideaItem = ideaList.get(position);
        // Colour by id, not position, so a note keeps its colour when others are added or deleted.
        int color = stickyNoteColors[Math.floorMod(ideaItem.getId(), stickyNoteColors.length)];
        holder.bind(ideaItem, listener, color);
    }

    @Override
    public int getItemCount() {
        return ideaList.size();
    }

    static class IdeaViewHolder extends RecyclerView.ViewHolder {
        private TextView textTitle;
        private TextView textContent;
        private TextView textLabel;
        private ImageButton buttonDelete;
        private CardView cardView;

        public IdeaViewHolder(@NonNull View itemView) {
            super(itemView);
            textTitle = itemView.findViewById(R.id.text_idea_title);
            textContent = itemView.findViewById(R.id.text_idea_content);
            textLabel = itemView.findViewById(R.id.text_idea_label);
            buttonDelete = itemView.findViewById(R.id.button_delete_idea);
            cardView = itemView.findViewById(R.id.card_view_idea);
        }

        public void bind(IdeaItem ideaItem, OnIdeaClickListener listener, int backgroundColor) {
            textTitle.setText(ideaItem.getTitle());
            textContent.setText(ideaItem.getContent());
            
            if (ideaItem.getLabel() != null && !ideaItem.getLabel().trim().isEmpty()) {
                textLabel.setText(ideaItem.getLabel());
                textLabel.setVisibility(View.VISIBLE);
            } else {
                textLabel.setVisibility(View.GONE);
            }
            
            // Set sticky note background color
            cardView.setCardBackgroundColor(backgroundColor);

            buttonDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onIdeaDelete(ideaItem);
                }
            });

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onIdeaClick(ideaItem);
                }
            });
        }
    }
}