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
import com.yourname.todonotes.adapter.TodoAdapter;
import com.yourname.todonotes.db.AppDatabase;
import com.yourname.todonotes.model.TodoItem;
import java.util.ArrayList;
import java.util.List;

public class ToDoFragment extends Fragment {
    
    private RecyclerView recyclerView;
    private TodoAdapter adapter;
    private List<TodoItem> todoList;
    private AppDatabase database;
    private FloatingActionButton fabAdd;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_todo, container, false);
        
        recyclerView = view.findViewById(R.id.recycler_view_todos);
        fabAdd = view.findViewById(R.id.fab_add_todo);
        
        database = AppDatabase.getInstance(getContext());
        todoList = new ArrayList<>();
        
        setupRecyclerView();
        loadTodos();
        
        fabAdd.setOnClickListener(v -> showAddTodoDialog());
        
        return view;
    }

    private void setupRecyclerView() {
        adapter = new TodoAdapter(todoList, new TodoAdapter.OnTodoClickListener() {
            @Override
            public void onTodoClick(TodoItem todoItem) {
                // Handle todo item click
            }

            @Override
            public void onTodoCheckChanged(TodoItem todoItem, boolean isChecked) {
                todoItem.setCompleted(isChecked);
                database.todoDao().updateTodo(todoItem);
            }

            @Override
            public void onTodoDelete(TodoItem todoItem) {
                database.todoDao().deleteTodo(todoItem);
                loadTodos();
            }
        });
        
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);
    }

    private void loadTodos() {
        todoList.clear();
        todoList.addAll(database.todoDao().getAllTodos());
        adapter.notifyDataSetChanged();
    }

    private void showAddTodoDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_todo, null);
        
        EditText editTitle = dialogView.findViewById(R.id.edit_todo_title);
        EditText editDescription = dialogView.findViewById(R.id.edit_todo_description);
        
        builder.setView(dialogView)
                .setTitle("Add New Todo")
                .setPositiveButton("Add", (dialog, which) -> {
                    String title = editTitle.getText().toString().trim();
                    String description = editDescription.getText().toString().trim();
                    
                    if (!title.isEmpty()) {
                        TodoItem todoItem = new TodoItem(title, description);
                        database.todoDao().insertTodo(todoItem);
                        loadTodos();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}