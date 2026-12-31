package tn.isi.qarini;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public final class MaterialDetailsFragment extends Fragment {
    static MaterialDetailsFragment newInstance(Bundle details) {
        MaterialDetailsFragment fragment = new MaterialDetailsFragment();
        Bundle arguments = new Bundle(details);
        fragment.setArguments(arguments);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_material_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Bundle details = getArguments();
        TextView title = view.findViewById(R.id.detail_title);
        TextView metadata = view.findViewById(R.id.detail_metadata);
        if (details == null || !details.containsKey(MaterialDetailActivity.KEY_TITLE)) {
            title.setText(R.string.detail_unavailable);
            metadata.setText("");
            return;
        }

        title.setText(details.getString(MaterialDetailActivity.KEY_TITLE, ""));
        StringBuilder text = new StringBuilder();
        text.append(getString(R.string.detail_category_value,
                        details.getString(MaterialDetailActivity.KEY_CATEGORY, "")))
                .append(" · ")
                .append(details.getString(MaterialDetailActivity.KEY_TYPE, ""))
                .append("\n")
                .append(getString(R.string.subject_value,
                        details.getString(MaterialDetailActivity.KEY_SUBJECT, "")))
                .append("\n")
                .append(getString(R.string.teacher_value,
                        details.getString(MaterialDetailActivity.KEY_TEACHER, "")))
                .append("\n")
                .append(getString(R.string.program_value,
                        details.getString(MaterialDetailActivity.KEY_PROGRAM, "")))
                .append("\n")
                .append(getString(R.string.study_year_value,
                        details.getInt(MaterialDetailActivity.KEY_STUDY_LEVEL, 1)))
                .append("\n")
                .append(getString(R.string.academic_year_value,
                        details.getString(MaterialDetailActivity.KEY_YEAR, "")))
                .append("\n")
                .append(getString(R.string.semester_value,
                        details.getString(MaterialDetailActivity.KEY_SEMESTER, "")));

        String examType = details.getString(MaterialDetailActivity.KEY_EXAM_TYPE, "");
        if (!examType.isEmpty()) {
            text.append("\n").append(getString(R.string.exam_type_value, examType));
        }
        String description = details.getString(MaterialDetailActivity.KEY_DESCRIPTION, "");
        if (!description.isEmpty()) {
            text.append("\n\n").append(description);
        }
        if (details.getBoolean(MaterialDetailActivity.KEY_PENDING, false)) {
            text.append("\n\n").append(getString(R.string.pending_detail));
        }
        int fileCount = details.getInt(MaterialDetailActivity.KEY_FILE_COUNT, 0);
        int noFilesMessage = details.getBoolean(MaterialDetailActivity.KEY_SAMPLE, false)
                ? R.string.sample_no_file : R.string.no_attached_files;
        text.append("\n\n").append(fileCount == 0
                ? getString(noFilesMessage)
                : getString(R.string.attached_files, fileCount));
        metadata.setText(text);
    }
}
