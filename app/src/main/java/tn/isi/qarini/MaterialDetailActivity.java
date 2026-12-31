package tn.isi.qarini;

import android.os.Bundle;
import androidx.fragment.app.FragmentActivity;
import android.widget.Toolbar;
import android.widget.Toast;

public final class MaterialDetailActivity extends FragmentActivity {
    static final String EXTRA_DETAILS = "tn.isi.qarini.MATERIAL_DETAILS";
    static final String KEY_ID = "id";
    static final String KEY_TITLE = "title";
    static final String KEY_CATEGORY = "category";
    static final String KEY_TYPE = "type";
    static final String KEY_SUBJECT = "subject";
    static final String KEY_TEACHER = "teacher";
    static final String KEY_PROGRAM = "program";
    static final String KEY_STUDY_LEVEL = "study_level";
    static final String KEY_YEAR = "year";
    static final String KEY_SEMESTER = "semester";
    static final String KEY_EXAM_TYPE = "exam_type";
    static final String KEY_DESCRIPTION = "description";
    static final String KEY_PENDING = "pending";
    static final String KEY_SAMPLE = "sample";
    static final String KEY_FILE_COUNT = "file_count";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_material_detail);

        Bundle details = getIntent().getBundleExtra(EXTRA_DETAILS);
        if (details == null || !details.containsKey(KEY_TITLE)) {
            Toast.makeText(this, R.string.detail_unavailable, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        Toolbar toolbar = findViewById(R.id.detail_toolbar);
        toolbar.setTitle(R.string.material_details);
        toolbar.setTitleTextColor(themeColor(R.attr.appBrand));
        toolbar.setNavigationIcon(android.R.drawable.ic_media_previous);
        toolbar.setNavigationContentDescription(R.string.back);
        toolbar.setNavigationOnClickListener(view -> finish());

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.detail_fragment_container,
                            MaterialDetailsFragment.newInstance(details))
                    .commit();
        }
    }

    private int themeColor(int attribute) {
        android.util.TypedValue value = new android.util.TypedValue();
        if (!getTheme().resolveAttribute(attribute, value, true)) {
            throw new IllegalStateException("Missing theme color attribute: " + attribute);
        }
        return value.data;
    }
}
