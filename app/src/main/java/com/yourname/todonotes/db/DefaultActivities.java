package com.yourname.todonotes.db;

import androidx.sqlite.db.SupportSQLiteDatabase;
import com.yourname.todonotes.tracker.ActivityKind;

/** The activities the tracker starts with. They can be renamed, deleted or added to in the app. */
final class DefaultActivities {
    private static final Object[][] ROWS = {
            // name, emoji, kind, colour, sortOrder
            {"Study", "📚", ActivityKind.PRODUCTIVE, 0xFF2E7D32, 0},
            {"Work", "💼", ActivityKind.PRODUCTIVE, 0xFF00897B, 1},
            {"Sleep", "😴", ActivityKind.NEUTRAL, 0xFF5E35B1, 2},
            {"Eat", "🍽️", ActivityKind.NEUTRAL, 0xFFFB8C00, 3},
            {"Gossip", "🗣️", ActivityKind.WASTED, 0xFFE53935, 4},
    };

    private DefaultActivities() {
    }

    static void insertInto(SupportSQLiteDatabase db) {
        for (Object[] row : ROWS) {
            db.execSQL("INSERT INTO activity_types (name, emoji, kind, color, sortOrder) "
                    + "VALUES (?, ?, ?, ?, ?)", row);
        }
    }
}
