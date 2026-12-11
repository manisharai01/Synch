package com.yourname.todonotes.adapter;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.yourname.todonotes.R;
import com.yourname.todonotes.model.TodoItem;
import java.util.List;

public class TodoAdapter extends RecyclerView.Adapter<TodoAdapter.TodoViewHolder> {

    private List<TodoItem> todoList;
    private OnTodoClickListener listener;

    public interface OnTodoClickListener {
        void onTodoClick(TodoItem todoItem);
        void onTodoCheckChanged(TodoItem todoItem, boolean isChecked);
        void onTodoDelete(TodoItem todoItem);
    }

    public TodoAdapter(List<TodoItem> todoList, OnTodoClickListener listener) {
        this.todoList = todoList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public TodoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_todo, parent, false);
        return new TodoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TodoViewHolder holder, int position) {
        TodoItem todoItem = todoList.get(position);
        holder.bind(todoItem, listener);
    }

    @Override
    public int getItemCount() {
        return todoList.size();
    }

    static class TodoViewHolder extends RecyclerView.ViewHolder {
        private CheckBox checkBox;
        private TextView textTitle;
        private TextView textDescription;
        private ImageButton buttonDelete;

        public TodoViewHolder(@NonNull View itemView) {
            super(itemView);
            checkBox = itemView.findViewById(R.id.checkbox_todo);
            textTitle = itemView.findViewById(R.id.text_todo_title);
            textDescription = itemView.findViewById(R.id.text_todo_description);
            buttonDelete = itemView.findViewById(R.id.button_delete_todo);
        }

        public void bind(TodoItem todoItem, OnTodoClickListener listener) {
            textTitle.setText(todoItem.getTitle());
            String description = todoItem.getDescription();
            textDescription.setText(description);
            textDescription.setVisibility(
                    description == null || description.isEmpty() ? View.GONE : View.VISIBLE);

            // Drop the previous item's listener before setChecked(): on a recycled row it would
            // otherwise save this row's state onto the to-do the row showed before.
            checkBox.setOnCheckedChangeListener(null);
            checkBox.setChecked(todoItem.isCompleted());
            showCompleted(todoItem.isCompleted());

            checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                showCompleted(isChecked);
                if (listener != null) {
                    listener.onTodoCheckChanged(todoItem, isChecked);
                }
            });

            buttonDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTodoDelete(todoItem);
                }
            });

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTodoClick(todoItem);
                }
            });
        }

        /** Strikes the text through when done, right away rather than on the next reload. */
        private void showCompleted(boolean completed) {
            if (completed) {
                textTitle.setPaintFlags(textTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                textDescription.setPaintFlags(textDescription.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            } else {
                textTitle.setPaintFlags(textTitle.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
                textDescription.setPaintFlags(textDescription.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            }
            itemView.setAlpha(completed ? 0.6f : 1f);
        }
    }
}
