package com.yourname.todonotes.db;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.yourname.todonotes.model.TodoItem;
import java.util.List;

@Dao
public interface TodoDao {
    @Query("SELECT * FROM todo_items ORDER BY createdAt DESC")
    List<TodoItem> getAllTodos();

    @Insert
    long insertTodo(TodoItem todoItem);

    @Update
    void updateTodo(TodoItem todoItem);

    @Delete
    void deleteTodo(TodoItem todoItem);

    @Query("DELETE FROM todo_items WHERE id = :id")
    void deleteTodoById(int id);
}