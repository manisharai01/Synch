package com.yourname.todonotes.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioGroup;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import com.yourname.todonotes.R;
import com.yourname.todonotes.model.ActivityType;
import com.yourname.todonotes.tracker.ActivityKind;
import com.yourname.todonotes.tracker.TrackerRepository;

/** The dialog that adds an activity, or edits or deletes one. */
final class ActivityEditor {

    private ActivityEditor() {
    }

    static void show(Context context, TrackerRepository repo, @Nullable ActivityType existing,
            Runnable onChanged) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_activity, null);
        TextInputLayout nameLayout = view.findViewById(R.id.layout_activity_name);
        EditText nameEdit = view.findViewById(R.id.edit_activity_name);
        EditText emojiEdit = view.findViewById(R.id.edit_activity_emoji);
        RadioGroup kindGroup = view.findViewById(R.id.radio_kind);

        int kind = ActivityKind.PRODUCTIVE;
        if (existing != null) {
            nameEdit.setText(existing.getName());
            emojiEdit.setText(existing.getEmoji());
            kind = existing.getKind();
        }
        kindGroup.check(kind == ActivityKind.WASTED ? R.id.radio_wasted
                : kind == ActivityKind.NEUTRAL ? R.id.radio_neutral : R.id.radio_productive);

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context)
                .setTitle(existing == null ? "New activity" : "Edit activity")
                .setView(view)
                .setPositiveButton(existing == null ? "Add" : "Save", null)
                .setNegativeButton("Cancel", null);
        if (existing != null) {
            builder.setNeutralButton("Delete", (d, which) -> confirmDelete(context, repo, existing, onChanged));
        }
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = nameEdit.getText().toString().trim();
            if (name.isEmpty()) {
                nameLayout.setError("Give it a name");
                return;
            }
            ActivityType activity = existing != null ? existing : new ActivityType();
            activity.setName(name);
            activity.setEmoji(emojiEdit.getText().toString().trim());
            int checked = kindGroup.getCheckedRadioButtonId();
            activity.setKind(checked == R.id.radio_wasted ? ActivityKind.WASTED
                    : checked == R.id.radio_neutral ? ActivityKind.NEUTRAL : ActivityKind.PRODUCTIVE);
            repo.saveActivity(activity);
            dialog.dismiss();
            onChanged.run();
        }));
        dialog.show();
    }

    private static void confirmDelete(Context context, TrackerRepository repo, ActivityType activity,
            Runnable onChanged) {
        int sessions = repo.countLogs(activity.getId());
        String message = sessions == 0
                ? "It has no logged time."
                : "Its " + sessions + (sessions == 1 ? " logged session" : " logged sessions")
                        + " will be deleted too, and the heatmap will forget that time.";
        new MaterialAlertDialogBuilder(context)
                .setTitle("Delete " + activity.getName() + "?")
                .setMessage(message)
                .setPositiveButton("Delete", (d, which) -> {
                    repo.deleteActivity(activity);
                    onChanged.run();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
