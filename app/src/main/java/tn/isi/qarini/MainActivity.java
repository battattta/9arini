package tn.isi.qarini;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.database.Cursor;
import android.database.sqlite.SQLiteException;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.util.TypedValue;
import android.view.ContextMenu;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toolbar;
import android.widget.AdapterView;
import android.widget.AutoCompleteTextView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Normalizer;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MainActivity extends Activity {
    private static final String TAG = "9arini";
    private static final int REQUEST_PICK_DOCUMENTS = 42;
    private static final String PREFERENCES_NAME = "qarini_preferences";
    private static final String DARK_THEME_KEY = "dark_theme";
    private static final String FRENCH_LANGUAGE_KEY = "french_language";
    private static final String PENDING_DOWNLOAD_SOURCE_KEY = "pending_download_source";
    private static final int REQUEST_SAVE_DOCUMENT = 43;
    private static final int RESOURCE_CONTEXT_GROUP = 1;
    private static final int CONTEXT_SHOW_DETAILS = 1;
    private static final int CONTEXT_OPEN_FILE = 2;
    private static final int CONTEXT_DOWNLOAD_FILE = 3;

    private final List<Material> materials = new ArrayList<>();
    private final Map<String, String> advancedFilters = new HashMap<>();
    private AppDatabase database;
    private boolean darkTheme;
    private boolean moderatorMode;
    private Uri pendingDownloadUri;
    private Material contextMenuMaterial;
    private BroadcastReceiver copyStatusReceiver;
    private LinearLayout materialList;
    private LinearLayout categoryButtons;
    private LinearLayout browseControls;
    private TextView resultsTitle;
    private TextView resultsCount;
    private EditText searchInput;
    private String selectedCategory = "All";
    private String selectedProgram = "computer_science";
    private int selectedStudyLevel = 1;
    private String selectedSemester = "Semester 1";
    private String selectedSubject = "";
    private String selectedExamKind = "";
    private List<Uri> selectedUploadUris = new ArrayList<>();
    private TextView selectedFilesLabel;
    private RadioGroup uploadFileFormat;
    private int uploadImagesOptionId;
    private AlertDialog uploadDialog;
    private Spinner uploadCategorySpinner;
    private Spinner uploadTypeSpinner;
    private Spinner uploadExamTypeSpinner;
    private Spinner uploadProgramSpinner;
    private Spinner uploadStudyLevelSpinner;
    private Spinner uploadDocumentYearSpinner;
    private Spinner uploadSemesterSpinner;
    private LinearLayout examTypeRow;
    private Spinner browseProgramSpinner;
    private Spinner browseLevelSpinner;
    private Spinner browseSemesterSpinner;
    private Spinner browseSubjectSpinner;
    private Spinner browseExamKindSpinner;
    private TextView browseNoSubjects;

    private static final String[] CATEGORIES = {
            "All", "Exams", "Courses", "Notes"
    };
    private static final String[] PROGRAMS = {
            "computer_science", "computer_engineering", "integrated_preparatory"
    };
    private static final String[] SEMESTERS = {
            "Semester 1", "Semester 2"
    };
    private static final String[] EXAM_TYPES = {
            "Midterm", "Final", "Resit"
    };
    private static final String[] EXAM_KINDS = {
            "", "ds", "exam", "exam_correction"
    };

    @Override
    protected void attachBaseContext(Context base) {
        boolean french = base.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                .getBoolean(FRENCH_LANGUAGE_KEY, false);
        Configuration configuration = new Configuration(base.getResources().getConfiguration());
        configuration.setLocale(french ? Locale.FRENCH : Locale.ENGLISH);
        super.attachBaseContext(base.createConfigurationContext(configuration));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            String pendingSource = savedInstanceState.getString(PENDING_DOWNLOAD_SOURCE_KEY);
            if (pendingSource != null) {
                pendingDownloadUri = Uri.parse(pendingSource);
            }
        }
        darkTheme = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
                .getBoolean(DARK_THEME_KEY, true);
        setTheme(darkTheme ? R.style.AppTheme_Dark : R.style.AppTheme_Light);
        setContentView(R.layout.activity_main);
        database = new AppDatabase(this);
        moderatorMode = database.isModeratorMode();

        materialList = findViewById(R.id.material_list);
        categoryButtons = findViewById(R.id.category_buttons);
        browseControls = findViewById(R.id.browse_controls);
        resultsTitle = findViewById(R.id.results_title);
        resultsCount = findViewById(R.id.results_count);
        searchInput = findViewById(R.id.search_input);

        seedDemoMaterials();
        loadLocalUploads();
        loadLocalRatings();
        setupCategoryButtons();
        setupBrowseControls();
        setupSearch();
        findViewById(R.id.filter_button).setOnClickListener(view -> showFiltersDialog());
        findViewById(R.id.upload_button).setOnClickListener(view -> showUploadDialog());
        findViewById(R.id.lock_in_button).setOnClickListener(view ->
                startActivity(new Intent(this, LockInActivity.class)));
        setupToolbar();
        renderMaterials();
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.app_toolbar);
        toolbar.inflateMenu(R.menu.main_toolbar);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.menu_options) {
                showOptionsDialog();
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        registerCopyStatusReceiver();
    }

    @Override
    protected void onStop() {
        if (copyStatusReceiver != null) {
            unregisterReceiver(copyStatusReceiver);
            copyStatusReceiver = null;
        }
        super.onStop();
    }

    private void registerCopyStatusReceiver() {
        if (copyStatusReceiver != null) {
            return;
        }
        copyStatusReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                int status = intent.getIntExtra(FileCopyService.EXTRA_STATUS, 0);
                if (status == FileCopyService.STATUS_STARTED) {
                    Toast.makeText(MainActivity.this, R.string.copy_started,
                            Toast.LENGTH_SHORT).show();
                } else if (status == FileCopyService.STATUS_SUCCEEDED) {
                    Toast.makeText(MainActivity.this, R.string.download_saved,
                            Toast.LENGTH_LONG).show();
                } else if (status == FileCopyService.STATUS_FAILED) {
                    Toast.makeText(MainActivity.this, R.string.download_failed,
                            Toast.LENGTH_LONG).show();
                } else {
                    Log.w(TAG, "Received an unknown file-copy status: " + status);
                }
            }
        };
        IntentFilter filter = new IntentFilter(FileCopyService.ACTION_STATUS);
        androidx.core.content.ContextCompat.registerReceiver(
                this, copyStatusReceiver, filter, androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (pendingDownloadUri != null) {
            outState.putString(PENDING_DOWNLOAD_SOURCE_KEY, pendingDownloadUri.toString());
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        if (database != null) {
            database.close();
        }
        super.onDestroy();
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View view,
                                    ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, view, menuInfo);
        Object tag = view.getTag();
        if (!(tag instanceof Material)) {
            return;
        }
        Material material = (Material) tag;
        contextMenuMaterial = material;
        menu.setHeaderTitle(material.title);
        menu.add(RESOURCE_CONTEXT_GROUP, CONTEXT_SHOW_DETAILS, 0,
                R.string.context_view_details);
        menu.add(RESOURCE_CONTEXT_GROUP, CONTEXT_OPEN_FILE, 1,
                R.string.context_open_file);
        menu.add(RESOURCE_CONTEXT_GROUP, CONTEXT_DOWNLOAD_FILE, 2,
                R.string.context_download_file);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        if (item.getGroupId() != RESOURCE_CONTEXT_GROUP) {
            return super.onContextItemSelected(item);
        }
        Material material = contextMenuMaterial;
        contextMenuMaterial = null;
        if (material == null) {
            return super.onContextItemSelected(item);
        }
        if (item.getItemId() == CONTEXT_SHOW_DETAILS) {
            openMaterialDetailsActivity(material);
        } else if (item.getItemId() == CONTEXT_OPEN_FILE) {
            openMaterialFile(material);
        } else if (item.getItemId() == CONTEXT_DOWNLOAD_FILE) {
            downloadMaterialFile(material);
        } else {
            return super.onContextItemSelected(item);
        }
        return true;
    }

    private void seedDemoMaterials() {
        materials.add(new Material("demo-alg-final", getString(R.string.sample_algorithm_title),
                "Exams", "exam", getString(R.string.sample_algorithm_subject),
                getString(R.string.sample_teacher), "computer_science", 1,
                "2024-2025", "Semester 2", "Final", getString(R.string.sample_description),
                new ArrayList<>(), 0f, 0, false, false));
        materials.add(new Material("demo-android-tp", getString(R.string.sample_android_title),
                "Courses", "tp", getString(R.string.sample_android_subject),
                getString(R.string.sample_teacher), "computer_engineering", 2,
                "2024-2025", "Semester 1", "", getString(R.string.sample_description),
                new ArrayList<>(), 4.6f, 12, false, false));
        materials.add(new Material("demo-db-summary", getString(R.string.sample_database_title),
                "Notes", "summary", getString(R.string.sample_database_subject),
                getString(R.string.sample_teacher), "computer_science", 2,
                "2023-2024", "Semester 2", "", getString(R.string.sample_note_description),
                new ArrayList<>(), 4.9f, 31, false, false));
        materials.add(new Material("demo-net-midterm", getString(R.string.sample_network_title),
                "Exams", "exam_paper", getString(R.string.sample_network_subject),
                getString(R.string.sample_teacher), "computer_engineering", 3,
                "2023-2024", "Semester 1", "Midterm", getString(R.string.sample_description),
                new ArrayList<>(), 0f, 0, false, false));
        materials.add(new Material("demo-net-correction",
                getString(R.string.sample_network_correction_title),
                "Exams", "exam_correction", getString(R.string.sample_network_subject),
                getString(R.string.sample_teacher), "computer_engineering", 3,
                "2023-2024", "Semester 1", "Midterm", getString(R.string.sample_description),
                new ArrayList<>(), 4.7f, 8, false, true));
        materials.add(new Material("demo-se-slides", getString(R.string.sample_software_title),
                "Courses", "lecture", getString(R.string.sample_software_subject),
                getString(R.string.sample_teacher), "computer_engineering", 3,
                "2022-2023", "Semester 1", "", getString(R.string.sample_description),
                new ArrayList<>(), 4.7f, 14, false, false));
        materials.add(new Material("demo-prepa-math", getString(R.string.sample_math_title),
                "Courses", "lecture", getString(R.string.sample_math_subject),
                getString(R.string.sample_teacher), "integrated_preparatory", 1,
                "2024-2025", "Semester 1", "", getString(R.string.sample_description),
                new ArrayList<>(), 0f, 0, false, false));
        materials.add(new Material("demo-ds-semantic-web",
                getString(R.string.sample_semantic_web_ds_title),
                "Exams", "ds", getString(R.string.sample_semantic_web_subject),
                getString(R.string.teacher_not_specified), "computer_science", 3,
                "2023-2024", "Semester 1", "", getString(R.string.sample_exam_description),
                Arrays.asList(Uri.parse(
                        "qarini-sample://pdf/ds_web_semantique_2023.pdf")),
                0f, 0, false, false));
        materials.add(new Material("demo-exam-warehouse",
                getString(R.string.sample_warehouse_exam_title),
                "Exams", "exam", getString(R.string.sample_warehouse_subject),
                "Riadh Zaafrani", "computer_science", 2,
                "2022-2023", "Semester 2", "Final",
                getString(R.string.sample_exam_description),
                Arrays.asList(Uri.parse(
                        "qarini-sample://pdf/exam_entrepots_donnees_2023.pdf")),
                0f, 0, false, false));
    }

    private void setupCategoryButtons() {
        categoryButtons.removeAllViews();
        List<String> categories = new ArrayList<>(Arrays.asList(CATEGORIES));
        if (moderatorMode) {
            categories.add("Review");
        }
        for (String category : categories) {
            Button button = new Button(this);
            button.setText(categoryLabel(category));
            button.setAllCaps(false);
            button.setTextSize(11);
            button.setMinHeight(dp(48));
            button.setMinimumHeight(dp(48));
            button.setPadding(dp(2), 0, dp(2), 0);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            button.setLayoutParams(params);
            updateCategoryButtonStyle(button, category.equals(selectedCategory));
            button.setOnClickListener(view -> {
                selectedCategory = category;
                setupCategoryButtons();
                setupBrowseControls();
                renderMaterials();
            });
            categoryButtons.addView(button);
        }
    }

    private String categoryLabel(String category) {
        switch (category) {
            case "All":
                return getString(R.string.all);
            case "Exams":
                return getString(R.string.exams);
            case "Courses":
                return getString(R.string.courses);
            case "Notes":
                return getString(R.string.notes);
            case "Review":
                return getString(R.string.review);
            default:
                return category;
        }
    }

    private String programLabel(String program) {
        switch (program) {
            case "computer_engineering":
                return getString(R.string.program_computer_engineering);
            case "integrated_preparatory":
                return getString(R.string.program_integrated_preparatory);
            default:
                return getString(R.string.program_computer_science);
        }
    }

    private void setupBrowseControls() {
        browseControls.removeAllViews();
        if (selectedCategory.equals("All") || selectedCategory.equals("Review")) {
            browseControls.setVisibility(View.GONE);
            return;
        }
        browseControls.setVisibility(View.VISIBLE);

        String[] programLabels = new String[PROGRAMS.length];
        for (int i = 0; i < PROGRAMS.length; i++) {
            programLabels[i] = programLabel(PROGRAMS[i]);
        }
        browseProgramSpinner = addSpinnerField(
                browseControls, getString(R.string.program_label), programLabels);
        browseProgramSpinner.setSelection(indexOf(PROGRAMS, selectedProgram));

        String[] levelLabels = new String[]{
                getString(R.string.study_year_format, 1),
                getString(R.string.study_year_format, 2),
                getString(R.string.study_year_format, 3)
        };
        browseLevelSpinner = addSpinnerField(
                browseControls, getString(R.string.study_year_label), levelLabels);
        browseLevelSpinner.setSelection(selectedStudyLevel - 1);

        String[] semesterLabels = {
                getString(R.string.semester_one), getString(R.string.semester_two)
        };
        browseSemesterSpinner = addSpinnerField(
                browseControls, getString(R.string.semester_label), semesterLabels);
        browseSemesterSpinner.setSelection(selectedSemester.equals("Semester 2") ? 1 : 0);

        if (selectedCategory.equals("Exams")) {
            browseExamKindSpinner = addSpinnerField(
                    browseControls, getString(R.string.exam_category_label),
                    localizedExamKinds());
            browseExamKindSpinner.setSelection(indexOf(EXAM_KINDS, selectedExamKind));
            browseExamKindSpinner.setOnItemSelectedListener(
                    new SimpleItemSelectedListener(position -> {
                        selectedExamKind = EXAM_KINDS[position];
                        renderMaterials();
                    }));
        }

        browseSubjectSpinner = addSpinnerField(
                browseControls, getString(R.string.subject_label), subjectSpinnerLabels());
        updateSelectedSubjectPosition();
        browseNoSubjects = new TextView(this);
        browseNoSubjects.setText(R.string.no_subjects);
        browseNoSubjects.setTextColor(themeColor(R.attr.appMuted));
        browseNoSubjects.setTextSize(12);
        browseControls.addView(browseNoSubjects);
        updateNoSubjectsHint();
        Button suggestSubject = new Button(this);
        suggestSubject.setText(R.string.request_subject);
        suggestSubject.setAllCaps(false);
        browseControls.addView(suggestSubject);
        suggestSubject.setOnClickListener(view -> showSubjectRequestDialog());

        browseProgramSpinner.setOnItemSelectedListener(new SimpleItemSelectedListener(position -> {
            selectedProgram = PROGRAMS[position];
            selectedSubject = "";
            refreshBrowseSubjects();
            renderMaterials();
        }));
        browseLevelSpinner.setOnItemSelectedListener(new SimpleItemSelectedListener(position -> {
            selectedStudyLevel = position + 1;
            selectedSubject = "";
            refreshBrowseSubjects();
            renderMaterials();
        }));
        browseSemesterSpinner.setOnItemSelectedListener(new SimpleItemSelectedListener(position -> {
            selectedSemester = SEMESTERS[position];
            selectedSubject = "";
            refreshBrowseSubjects();
            renderMaterials();
        }));
        browseSubjectSpinner.setOnItemSelectedListener(new SimpleItemSelectedListener(position -> {
            List<String> subjects = browseSubjectOptions();
            selectedSubject = position == 0 ? "" : subjects.get(position - 1);
            renderMaterials();
        }));
    }

    private String[] subjectSpinnerLabels() {
        List<String> subjects = browseSubjectOptions();
        String[] labels = new String[subjects.size() + 1];
        labels[0] = getString(R.string.any_subject);
        for (int i = 0; i < subjects.size(); i++) {
            labels[i + 1] = subjects.get(i);
        }
        return labels;
    }

    private List<String> browseSubjectOptions() {
        Set<String> subjects = new LinkedHashSet<>(
                database.getApprovedSubjects(selectedProgram, selectedStudyLevel, selectedSemester));
        for (Material material : materials) {
            if (!material.pending && material.program.equals(selectedProgram) &&
                    material.studyLevel == selectedStudyLevel &&
                    material.semester.equals(selectedSemester)) {
                subjects.add(material.subject);
            }
        }
        return new ArrayList<>(subjects);
    }

    private void refreshBrowseSubjects() {
        browseSubjectSpinner.setAdapter(adapter(subjectSpinnerLabels()));
        browseSubjectSpinner.setSelection(0);
        updateNoSubjectsHint();
    }

    private void updateNoSubjectsHint() {
        if (browseNoSubjects != null) {
            browseNoSubjects.setVisibility(
                    browseSubjectOptions().isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private void updateSelectedSubjectPosition() {
        if (selectedSubject.isEmpty()) {
            browseSubjectSpinner.setSelection(0);
            return;
        }
        List<String> subjects = browseSubjectOptions();
        browseSubjectSpinner.setSelection(indexOf(subjects.toArray(new String[0]), selectedSubject) + 1);
    }

    private interface ItemSelection {
        void onSelected(int position);
    }

    private static final class SimpleItemSelectedListener
            implements AdapterView.OnItemSelectedListener {
        private final ItemSelection callback;

        SimpleItemSelectedListener(ItemSelection callback) {
            this.callback = callback;
        }

        @Override
        public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
            callback.onSelected(position);
        }

        @Override
        public void onNothingSelected(AdapterView<?> parent) {
        }
    }

    private void updateCategoryButtonStyle(Button button, boolean selected) {
        button.setTextColor(selected ? themeColor(R.attr.appOnBrand) : themeColor(R.attr.appInk));
        button.setBackground(roundBackground(
                selected ? themeColor(R.attr.appBrand) : themeColor(R.attr.appSurface),
                selected ? themeColor(R.attr.appBrand) : themeColor(R.attr.appLine), 20));
        button.setElevation(selected ? dp(2) : 0);
    }

    private void showOptionsDialog() {
        LinearLayout content = verticalContainer();
        Spinner language = addSpinnerField(content, getString(R.string.language),
                new String[]{getString(R.string.english), getString(R.string.french)});
        boolean french = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
                .getBoolean(FRENCH_LANGUAGE_KEY, false);
        language.setSelection(french ? 1 : 0);

        Spinner appearance = addSpinnerField(content, getString(R.string.appearance),
                new String[]{getString(R.string.dark), getString(R.string.light)});
        appearance.setSelection(darkTheme ? 0 : 1);

        Spinner role = addSpinnerField(content, getString(R.string.account_mode),
                new String[]{getString(R.string.student), getString(R.string.moderator_mode)});
        role.setSelection(moderatorMode ? 1 : 0);

        TextView notice = new TextView(this);
        notice.setText(getString(R.string.moderator_preview_notice));
        notice.setTextColor(themeColor(R.attr.appMuted));
        notice.setTextSize(12);
        content.addView(notice);

        new AlertDialog.Builder(this)
                .setTitle(R.string.options)
                .setView(content)
                .setPositiveButton(R.string.apply, (dialog, which) -> {
                    getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE).edit()
                            .putBoolean(FRENCH_LANGUAGE_KEY,
                                    language.getSelectedItemPosition() == 1)
                            .putBoolean(DARK_THEME_KEY,
                                    appearance.getSelectedItemPosition() == 0)
                            .apply();
                    database.setModeratorMode(role.getSelectedItemPosition() == 1);
                    recreate();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void setupSearch() {
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                renderMaterials();
            }

            @Override
            public void afterTextChanged(Editable value) {
            }
        });
    }

    private void renderMaterials() {
        materialList.removeAllViews();
        if (selectedCategory.equals("Review")) {
            renderSubjectRequests();
            return;
        }
        resultsTitle.setText(selectedCategory.equals("All")
                ? getString(R.string.recent_uploads) : categoryLabel(selectedCategory));
        String query = normalize(searchInput.getText().toString().trim());
        int visibleCount = 0;
        for (Material material : materials) {
            if (!matches(material, query)) {
                continue;
            }
            materialList.addView(createMaterialCard(material));
            visibleCount++;
        }

        resultsCount.setText(getResources().getQuantityString(
                R.plurals.materials_count, visibleCount, visibleCount));
        if (visibleCount == 0) {
            TextView empty = new TextView(this);
            empty.setText(R.string.no_results);
            empty.setTextColor(themeColor(R.attr.appMuted));
            empty.setTextSize(14);
            empty.setPadding(dp(4), dp(28), dp(4), dp(28));
            materialList.addView(empty);
        }
    }

    private void renderSubjectRequests() {
        resultsTitle.setText(R.string.review_subject_requests);
        try {
            List<AppDatabase.SubjectRequest> requests = database.getPendingSubjectRequests();
            resultsCount.setText(getResources().getQuantityString(
                    R.plurals.subject_requests_count, requests.size(), requests.size()));
            if (requests.isEmpty()) {
                TextView empty = new TextView(this);
                empty.setText(R.string.no_subject_requests);
                empty.setTextColor(themeColor(R.attr.appMuted));
                empty.setPadding(dp(4), dp(28), dp(4), dp(28));
                materialList.addView(empty);
                return;
            }

            for (AppDatabase.SubjectRequest request : requests) {
                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(16), dp(14), dp(16), dp(14));
                card.setBackground(roundBackground(
                        themeColor(R.attr.appSurface), themeColor(R.attr.appLine), 14));
                LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                cardParams.setMargins(0, dp(6), 0, dp(8));
                card.setLayoutParams(cardParams);

                TextView name = new TextView(this);
                name.setText(request.name);
                name.setTextColor(themeColor(R.attr.appInk));
                name.setTextSize(16);
                name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                card.addView(name);

                TextView metadata = new TextView(this);
                metadata.setText(programLabel(request.program) + " · " +
                        getString(R.string.study_year_format, request.studyLevel) + " · " +
                        semesterLabel(request.semester));
                metadata.setTextColor(themeColor(R.attr.appMuted));
                metadata.setPadding(0, dp(4), 0, dp(8));
                card.addView(metadata);

                LinearLayout actions = new LinearLayout(this);
                actions.setOrientation(LinearLayout.HORIZONTAL);
                Button accept = new Button(this);
                accept.setText(R.string.accept);
                accept.setAllCaps(false);
                Button reject = new Button(this);
                reject.setText(R.string.reject);
                reject.setAllCaps(false);
                actions.addView(accept, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                actions.addView(reject, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                card.addView(actions);
                accept.setOnClickListener(view -> resolveSubjectRequest(request, true));
                reject.setOnClickListener(view -> resolveSubjectRequest(request, false));
                materialList.addView(card);
            }
        } catch (SecurityException exception) {
            Log.w(TAG, "Subject review requires moderator mode.", exception);
            Toast.makeText(this, R.string.moderator_only, Toast.LENGTH_LONG).show();
        } catch (SQLiteException exception) {
            Log.e(TAG, "Could not load subject requests.", exception);
            Toast.makeText(this, R.string.uploads_load_failed, Toast.LENGTH_LONG).show();
        }
    }

    private void resolveSubjectRequest(AppDatabase.SubjectRequest request, boolean accept) {
        try {
            database.resolveSubjectRequest(request.id, accept);
            Toast.makeText(this, accept ? R.string.subject_accepted : R.string.subject_rejected,
                    Toast.LENGTH_SHORT).show();
            setupBrowseControls();
            renderMaterials();
        } catch (SecurityException exception) {
            Log.w(TAG, "Subject review requires moderator mode.", exception);
            Toast.makeText(this, R.string.moderator_only, Toast.LENGTH_LONG).show();
        } catch (SQLiteException | IllegalStateException exception) {
            Log.e(TAG, "Could not resolve subject request.", exception);
            Toast.makeText(this, R.string.cannot_save_upload, Toast.LENGTH_LONG).show();
        }
    }

    private boolean matches(Material material, String query) {
        if (!selectedCategory.equals("All") && !selectedCategory.equals(material.category)) {
            return false;
        }
        if (!selectedCategory.equals("All") &&
                (!material.program.equals(selectedProgram) ||
                        material.studyLevel != selectedStudyLevel ||
                        !material.semester.equals(selectedSemester) ||
                        (!selectedSubject.isEmpty() &&
                                !normalize(material.subject).equals(normalize(selectedSubject))))) {
            return false;
        }
        if (selectedCategory.equals("Exams") && !selectedExamKind.isEmpty() &&
                !material.documentType.equals(selectedExamKind)) {
            return false;
        }
        if (!query.isEmpty()) {
            String searchable = normalize(material.title + " " + material.category + " " +
                    material.documentType + " " + material.subject + " " + material.professor +
                    " " + programLabel(material.program) + " " + material.studyLevel +
                    " " + material.year + " " + material.semester +
                    " " + material.examType);
            if (!searchable.contains(query)) {
                return false;
            }
        }
        for (Map.Entry<String, String> filter : advancedFilters.entrySet()) {
            String expected = filter.getValue();
            if (expected == null || expected.isEmpty()) {
                continue;
            }
            String actual;
            switch (filter.getKey()) {
                case "Program":
                    actual = material.program;
                    break;
                case "Study year":
                    actual = String.valueOf(material.studyLevel);
                    break;
                case "Semester":
                    actual = material.semester;
                    break;
                case "Document year":
                    actual = material.year;
                    break;
                case "Teacher":
                    actual = material.professor;
                    break;
                default:
                    actual = material.subject;
                    break;
            }
            if (!normalize(actual).equals(normalize(expected))) {
                return false;
            }
        }
        return true;
    }

    private View createMaterialCard(Material material) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(roundBackground(
                themeColor(R.attr.appSurface), themeColor(R.attr.appLine), 16));
        card.setElevation(dp(1));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.setMargins(0, dp(6), 0, dp(8));
        card.setLayoutParams(cardParams);
        card.setClickable(true);
        card.setFocusable(true);
        card.setTag(material);
        registerForContextMenu(card);

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.HORIZONTAL);
        labels.setGravity(Gravity.CENTER_VERTICAL);
        TextView category = new TextView(this);
        category.setText(categoryLabel(material.category).toUpperCase(Locale.ROOT) +
                "  ·  " + documentTypeLabel(material.documentType));
        category.setTextColor(themeColor(R.attr.appBrand));
        category.setTextSize(10);
        category.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        labels.addView(category);
        if (material.pending) {
            TextView pending = new TextView(this);
            pending.setText(getString(R.string.pending_badge));
            pending.setTextColor(themeColor(R.attr.appWarning));
            pending.setTextSize(10);
            pending.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            labels.addView(pending);
        } else if (material.id.startsWith("demo-")) {
            TextView sample = new TextView(this);
            sample.setText(getString(R.string.sample_badge));
            sample.setTextColor(themeColor(R.attr.appMuted));
            sample.setTextSize(10);
            sample.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            labels.addView(sample);
        }
        card.addView(labels);

        TextView title = new TextView(this);
        title.setText(material.title);
        title.setTextColor(themeColor(R.attr.appInk));
        title.setTextSize(16);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setPadding(0, dp(7), 0, dp(4));
        card.addView(title);

        TextView metadata = new TextView(this);
        String metadataText = material.subject + "  •  " + material.professor + "\n" +
                programLabel(material.program) + "  ·  " +
                getString(R.string.study_year_format, material.studyLevel) + "\n" +
                material.year + "  ·  " + semesterLabel(material.semester);
        if (!material.examType.isEmpty()) {
            metadataText += "  ·  " + examTypeLabel(material.examType);
        }
        metadata.setText(metadataText);
        metadata.setTextColor(themeColor(R.attr.appMuted));
        metadata.setTextSize(12);
        metadata.setLineSpacing(dp(2), 1f);
        card.addView(metadata);

        if (canRate(material)) {
            TextView rating = new TextView(this);
            rating.setText(material.rating > 0
                    ? String.format(Locale.getDefault(), getString(R.string.rating_summary),
                    material.rating, material.ratingCount)
                    : getString(R.string.not_rated));
            rating.setTextColor(themeColor(R.attr.appStar));
            rating.setTextSize(12);
            rating.setPadding(0, dp(8), 0, 0);
            card.addView(rating);
        }

        card.setOnClickListener(view -> showMaterialDetails(material));
        return card;
    }

    private String documentTypeLabel(String documentType) {
        switch (documentType) {
            case "ds":
                return getString(R.string.ds_category);
            case "exam":
            case "exam_paper":
                return getString(R.string.exam_category);
            case "exam_correction":
                return getString(R.string.exam_correction);
            case "lecture":
                return getString(R.string.lecture_slides);
            case "summary":
                return getString(R.string.summary);
            case "cheat_sheet":
                return getString(R.string.cheat_sheet);
            case "revision_notes":
                return getString(R.string.revision_notes);
            case "td":
                return "TD";
            case "tp":
                return "TP";
            default:
                return documentType;
        }
    }

    private String semesterLabel(String semester) {
        return semester.equals("Semester 2")
                ? getString(R.string.semester_two) : getString(R.string.semester_one);
    }

    private String examTypeLabel(String examType) {
        switch (examType) {
            case "Midterm":
                return getString(R.string.exam_midterm);
            case "Resit":
                return getString(R.string.exam_resit);
            default:
                return getString(R.string.exam_final);
        }
    }

    private boolean canRate(Material material) {
        return !material.category.equals("Exams") || material.correction;
    }

    private void showMaterialDetails(Material material) {
        StringBuilder details = new StringBuilder();
        details.append(categoryLabel(material.category)).append("  ·  ")
                .append(documentTypeLabel(material.documentType)).append("\n")
                .append(getString(R.string.subject_value, material.subject)).append("\n")
                .append(getString(R.string.teacher_value, material.professor)).append("\n")
                .append(getString(R.string.program_value, programLabel(material.program))).append("\n")
                .append(getString(R.string.study_year_value, material.studyLevel)).append("\n")
                .append(getString(R.string.academic_year_value, material.year)).append("\n")
                .append(getString(R.string.semester_value, semesterLabel(material.semester)));
        if (!material.examType.isEmpty()) {
            details.append("\n").append(getString(
                    R.string.exam_type_value, examTypeLabel(material.examType)));
        }
        if (!material.description.isEmpty()) {
            details.append("\n\n").append(material.description);
        }
        if (material.pending) {
            details.append("\n\n").append(getString(R.string.pending_detail));
        }
        if (material.fileUris.isEmpty()) {
            details.append("\n\n").append(getString(R.string.sample_no_file));
        } else {
            details.append("\n\n").append(getString(
                    R.string.attached_files, material.fileUris.size()));
        }

        LinearLayout content = verticalContainer();
        TextView detailsText = new TextView(this);
        detailsText.setText(details.toString());
        detailsText.setTextColor(themeColor(R.attr.appInk));
        detailsText.setTextSize(14);
        content.addView(detailsText);

        if (!material.fileUris.isEmpty()) {
            LinearLayout fileActions = new LinearLayout(this);
            fileActions.setOrientation(LinearLayout.HORIZONTAL);
            fileActions.setPadding(0, dp(12), 0, 0);

            Button open = new Button(this);
            open.setText(R.string.open_file);
            open.setAllCaps(false);
            open.setTextSize(13);
            open.setTextColor(themeColor(R.attr.appBrand));
            open.setBackground(roundBackground(
                    themeColor(R.attr.appSurface), themeColor(R.attr.appLine), 12));
            Button download = new Button(this);
            download.setText(R.string.download_file);
            download.setAllCaps(false);
            download.setTextSize(13);
            download.setTextColor(themeColor(R.attr.appOnBrand));
            download.setBackground(roundBackground(
                    themeColor(R.attr.appBrand), themeColor(R.attr.appBrand), 12));

            LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                    0, dp(46), 1f);
            actionParams.setMargins(0, 0, dp(8), 0);
            fileActions.addView(open, actionParams);
            LinearLayout.LayoutParams downloadParams = new LinearLayout.LayoutParams(
                    0, dp(46), 1f);
            fileActions.addView(download, downloadParams);
            content.addView(fileActions);

            open.setOnClickListener(view -> openMaterialFile(material));
            download.setOnClickListener(view -> downloadMaterialFile(material));
        }

        ScrollView detailsScroll = new ScrollView(this);
        detailsScroll.addView(content);
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(material.title)
                .setView(detailsScroll);
        if (canRate(material)) {
            builder.setPositiveButton(R.string.rate, (alert, which) -> showRatingDialog(material));
        }
        builder.setNeutralButton(R.string.full_details,
                (alert, which) -> openMaterialDetailsActivity(material));
        builder.setNegativeButton(material.fileUris.isEmpty() && !canRate(material)
                ? R.string.ok : R.string.close, null).show();
    }

    private void openMaterialDetailsActivity(Material material) {
        Bundle details = new Bundle();
        details.putString(MaterialDetailActivity.KEY_TITLE, material.title);
        details.putString(MaterialDetailActivity.KEY_ID, material.id);
        details.putString(MaterialDetailActivity.KEY_CATEGORY, categoryLabel(material.category));
        details.putString(MaterialDetailActivity.KEY_TYPE,
                documentTypeLabel(material.documentType));
        details.putString(MaterialDetailActivity.KEY_SUBJECT, material.subject);
        details.putString(MaterialDetailActivity.KEY_TEACHER, material.professor);
        details.putString(MaterialDetailActivity.KEY_PROGRAM, programLabel(material.program));
        details.putInt(MaterialDetailActivity.KEY_STUDY_LEVEL, material.studyLevel);
        details.putString(MaterialDetailActivity.KEY_YEAR, material.year);
        details.putString(MaterialDetailActivity.KEY_SEMESTER, semesterLabel(material.semester));
        details.putString(MaterialDetailActivity.KEY_EXAM_TYPE,
                material.examType.isEmpty() ? "" : examTypeLabel(material.examType));
        details.putString(MaterialDetailActivity.KEY_DESCRIPTION, material.description);
        details.putBoolean(MaterialDetailActivity.KEY_PENDING, material.pending);
        details.putBoolean(MaterialDetailActivity.KEY_SAMPLE, material.id.startsWith("demo-"));
        details.putInt(MaterialDetailActivity.KEY_FILE_COUNT, material.fileUris.size());

        Intent intent = new Intent(this, MaterialDetailActivity.class);
        intent.putExtra(MaterialDetailActivity.EXTRA_DETAILS, details);
        startActivity(intent);
    }

    private void openMaterialFile(Material material) {
        if (material.fileUris.isEmpty()) {
            Toast.makeText(this, R.string.sample_no_attachment, Toast.LENGTH_SHORT).show();
            return;
        }
        if (material.fileUris.size() > 1) {
            String[] names = materialFileNames(material);
            new AlertDialog.Builder(this)
                    .setTitle(R.string.select_file_to_open)
                    .setItems(names, (dialog, position) ->
                            openMaterialFile(material.fileUris.get(position), material.title,
                                    position + 1, names.length))
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return;
        }
        openMaterialFile(material.fileUris.get(0), material.title, 1, 1);
    }

    private void openMaterialFile(Uri uri, String title, int fileNumber, int fileCount) {
        if ("qarini-sample".equals(uri.getScheme())) {
            openSamplePdf(uri.getLastPathSegment(), title);
            return;
        }
        try {
            String mimeType = getContentResolver().getType(uri);
            if (mimeType == null) {
                mimeType = "*/*";
            }
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, mimeType);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
            if (fileCount > 1) {
                Toast.makeText(this, getString(R.string.opening_image, fileNumber, fileCount),
                        Toast.LENGTH_SHORT).show();
            }
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, R.string.no_viewer, Toast.LENGTH_LONG).show();
        } catch (SecurityException exception) {
            Log.e(TAG, "Permission to open the selected file is unavailable.", exception);
            Toast.makeText(this, R.string.file_access_failed, Toast.LENGTH_LONG).show();
        }
    }

    private void downloadMaterialFile(Material material) {
        if (material.fileUris.isEmpty()) {
            return;
        }
        if (material.fileUris.size() > 1) {
            String[] names = materialFileNames(material);
            new AlertDialog.Builder(this)
                    .setTitle(R.string.select_file_to_download)
                    .setItems(names, (dialog, position) ->
                            beginFileDownload(material.fileUris.get(position)))
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return;
        }
        beginFileDownload(material.fileUris.get(0));
    }

    private String[] materialFileNames(Material material) {
        String[] names = new String[material.fileUris.size()];
        for (int i = 0; i < material.fileUris.size(); i++) {
            names[i] = getFileDisplayName(material.fileUris.get(i));
        }
        return names;
    }

    private String getFileDisplayName(Uri uri) {
        if ("qarini-sample".equals(uri.getScheme())) {
            String assetName = uri.getLastPathSegment();
            return assetName == null ? getString(R.string.download_name_fallback) : assetName;
        }
        try (Cursor cursor = getContentResolver().query(
                uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                String name = cursor.getString(0);
                if (name != null && !name.trim().isEmpty()) {
                    return name;
                }
            }
        } catch (SecurityException exception) {
            Log.w(TAG, "Could not read the selected file name.", exception);
        }
        String pathName = uri.getLastPathSegment();
        return pathName == null || pathName.trim().isEmpty()
                ? getString(R.string.download_name_fallback) : pathName;
    }

    private void beginFileDownload(Uri source) {
        pendingDownloadUri = source;
        try {
            String mimeType = "qarini-sample".equals(source.getScheme())
                    ? "application/pdf" : getContentResolver().getType(source);
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType(mimeType == null ? "*/*" : mimeType);
            intent.putExtra(Intent.EXTRA_TITLE, getFileDisplayName(source));
            startActivityForResult(intent, REQUEST_SAVE_DOCUMENT);
        } catch (ActivityNotFoundException | SecurityException exception) {
            pendingDownloadUri = null;
            Log.e(TAG, "Could not start saving the selected file.", exception);
            int message = exception instanceof ActivityNotFoundException
                    ? R.string.download_picker_unavailable : R.string.download_failed;
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }
    }

    private void saveDownloadedFile(int resultCode, Intent data) {
        Uri source = pendingDownloadUri;
        pendingDownloadUri = null;
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        if (source == null) {
            Log.e(TAG, "The file download source was lost before saving.");
            Toast.makeText(this, R.string.download_failed, Toast.LENGTH_LONG).show();
            return;
        }
        Intent copyIntent = new Intent(this, FileCopyService.class);
        copyIntent.putExtra(FileCopyService.EXTRA_SOURCE_URI, source.toString());
        copyIntent.putExtra(FileCopyService.EXTRA_DESTINATION_URI,
                data.getData().toString());
        try {
            if (startService(copyIntent) == null) {
                throw new IllegalStateException("The file-copy service did not start.");
            }
        } catch (IllegalStateException | SecurityException exception) {
            Log.e(TAG, "Could not start copying the selected document.", exception);
            Toast.makeText(this, R.string.download_failed, Toast.LENGTH_LONG).show();
        }
    }

    private boolean isBundledSamplePdf(String assetName) {
        return "ds_web_semantique_2023.pdf".equals(assetName) ||
                "exam_entrepots_donnees_2023.pdf".equals(assetName);
    }

    private void openSamplePdf(String assetName, String title) {
        if (!isBundledSamplePdf(assetName)) {
            Log.e(TAG, "Unrecognized bundled sample PDF: " + assetName);
            Toast.makeText(this, R.string.sample_pdf_unavailable, Toast.LENGTH_LONG).show();
            return;
        }

        File cachedPdf = new File(getCacheDir(), assetName);
        List<Bitmap> renderedPages = new ArrayList<>();
        List<ImageView> pageImages = new ArrayList<>();
        try {
            if (!cachedPdf.isFile() || cachedPdf.length() == 0) {
                copySamplePdfToCache(assetName, cachedPdf);
            }
            LinearLayout pages = new LinearLayout(this);
            pages.setOrientation(LinearLayout.VERTICAL);
            int pageWidth = Math.max(1, Math.min(
                    getResources().getDisplayMetrics().widthPixels - dp(32), dp(720)));
            try (ParcelFileDescriptor descriptor = ParcelFileDescriptor.open(
                    cachedPdf, ParcelFileDescriptor.MODE_READ_ONLY);
                 PdfRenderer renderer = new PdfRenderer(descriptor)) {
                for (int pageIndex = 0; pageIndex < renderer.getPageCount(); pageIndex++) {
                    PdfRenderer.Page page = renderer.openPage(pageIndex);
                    try {
                        int pageHeight = Math.round(
                                (float) page.getHeight() * pageWidth / page.getWidth());
                        Bitmap bitmap = Bitmap.createBitmap(
                                pageWidth, pageHeight, Bitmap.Config.ARGB_8888);
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                        renderedPages.add(bitmap);

                        ImageView image = new ImageView(this);
                        image.setImageBitmap(bitmap);
                        image.setAdjustViewBounds(true);
                        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                        image.setBackgroundColor(Color.WHITE);
                        LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT);
                        imageParams.setMargins(0, dp(6), 0, dp(6));
                        pages.addView(image, imageParams);
                        pageImages.add(image);
                    } finally {
                        page.close();
                    }
                }
            }

            ScrollView scrollView = new ScrollView(this);
            scrollView.addView(pages);
            AlertDialog preview = new AlertDialog.Builder(this)
                    .setTitle(title)
                    .setView(scrollView)
                    .setPositiveButton(R.string.close, null)
                    .create();
            preview.setOnDismissListener(dialog -> {
                for (ImageView image : pageImages) {
                    image.setImageDrawable(null);
                }
                recycleBitmaps(renderedPages);
            });
            preview.show();
        } catch (IOException | SecurityException exception) {
            cachedPdf.delete();
            recycleBitmaps(renderedPages);
            Log.e(TAG, "Could not render bundled sample PDF: " + assetName, exception);
            Toast.makeText(this, R.string.sample_pdf_unavailable, Toast.LENGTH_LONG).show();
        }
    }

    private void copySamplePdfToCache(String assetName, File destination) throws IOException {
        try (InputStream input = getAssets().open("samples/" + assetName);
             FileOutputStream output = new FileOutputStream(destination)) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
        }
    }

    private void recycleBitmaps(List<Bitmap> bitmaps) {
        for (Bitmap bitmap : bitmaps) {
            if (!bitmap.isRecycled()) {
                bitmap.recycle();
            }
        }
    }

    private void showRatingDialog(Material material) {
        LinearLayout content = verticalContainer();
        TextView prompt = new TextView(this);
        prompt.setText(R.string.rate_prompt);
        prompt.setTextColor(themeColor(R.attr.appInk));
        prompt.setTextSize(14);
        content.addView(prompt);
        RatingBar ratingBar = new RatingBar(this);
        ratingBar.setNumStars(5);
        ratingBar.setStepSize(1f);
        ratingBar.setRating(5f);
        content.addView(ratingBar);

        new AlertDialog.Builder(this)
                .setTitle(R.string.rate_title)
                .setView(content)
                .setPositiveButton(R.string.submit_rating, (dialog, which) -> {
                    saveRating(material, (int) ratingBar.getRating());
                    renderMaterials();
                    Toast.makeText(this, R.string.rating_saved, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void saveRating(Material material, int score) {
        int previous;
        try {
            previous = database.getRating(material.id);
            database.saveRating(material.id, score);
        } catch (SQLiteException exception) {
            Log.e(TAG, "Could not save local rating.", exception);
            Toast.makeText(this, R.string.cannot_save_rating, Toast.LENGTH_LONG).show();
            return;
        }
        int previousCount = material.ratingCount;
        if (previous > 0) {
            material.rating = ((material.rating * previousCount) - previous + score) / previousCount;
        } else {
            material.rating = ((material.rating * previousCount) + score) / (previousCount + 1);
            material.ratingCount++;
        }
    }

    private void showFiltersDialog() {
        String[] keys = {"Program", "Study year", "Semester", "Document year", "Teacher", "Subject"};
        int[] labels = {
                R.string.filter_program, R.string.filter_study_year, R.string.filter_semester,
                R.string.filter_document_year, R.string.filter_teacher, R.string.filter_subject
        };
        String[][] options = new String[keys.length][];
        Spinner[] spinners = new Spinner[keys.length];
        LinearLayout content = verticalContainer();
        for (int i = 0; i < keys.length; i++) {
            options[i] = filterOptions(keys[i]);
            String[] displayOptions = new String[options[i].length];
            for (int j = 0; j < options[i].length; j++) {
                displayOptions[j] = filterOptionLabel(keys[i], options[i][j]);
            }
            Spinner spinner = new Spinner(this);
            addFieldLabel(content, getString(labels[i]));
            spinner.setAdapter(adapter(displayOptions));
            String selected = advancedFilters.get(keys[i]);
            if (selected != null) {
                spinner.setSelection(indexOf(options[i], selected));
            }
            content.addView(spinner);
            spinners[i] = spinner;
        }

        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(content);
        new AlertDialog.Builder(this)
                .setTitle(R.string.filter_title)
                .setView(scrollView)
                .setPositiveButton(R.string.apply, (dialog, which) -> {
                    advancedFilters.clear();
                    for (int i = 0; i < keys.length; i++) {
                        String value = options[i][spinners[i].getSelectedItemPosition()];
                        if (!value.isEmpty()) {
                            advancedFilters.put(keys[i], value);
                        }
                    }
                    renderMaterials();
                })
                .setNeutralButton(R.string.clear, (dialog, which) -> {
                    advancedFilters.clear();
                    renderMaterials();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showUploadDialog() {
        selectedUploadUris = new ArrayList<>();
        LinearLayout form = verticalContainer();
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(form);

        EditText title = addTextField(form,
                getString(R.string.document_title), getString(R.string.document_title_hint));
        AutoCompleteTextView subject = addSubjectField(form);
        EditText professor = addTextField(form, getString(R.string.teacher_required), "");
        EditText description = addTextField(form, getString(R.string.short_description), "");

        uploadProgramSpinner = addSpinnerField(form, getString(R.string.program_required),
                localizedProgramLabels());
        uploadStudyLevelSpinner = addSpinnerField(form, getString(R.string.study_year_required),
                localizedStudyLevels());
        uploadDocumentYearSpinner = addSpinnerField(form,
                getString(R.string.document_year_required),
                getResources().getStringArray(R.array.document_years));
        uploadSemesterSpinner = addSpinnerField(form, getString(R.string.semester_required),
                localizedSemesterLabels());
        uploadCategorySpinner = addSpinnerField(form, getString(R.string.category_required),
                localizedCategories());
        uploadTypeSpinner = addSpinnerField(form, getString(R.string.document_type_required),
                localizedDocumentTypes("Exams"));
        examTypeRow = new LinearLayout(this);
        examTypeRow.setOrientation(LinearLayout.VERTICAL);
        addFieldLabel(examTypeRow, getString(R.string.exam_type_required));
        uploadExamTypeSpinner = new Spinner(this);
        uploadExamTypeSpinner.setAdapter(adapter(localizedExamTypes()));
        examTypeRow.addView(uploadExamTypeSpinner);
        form.addView(examTypeRow);

        addFieldLabel(form, getString(R.string.upload_file_format));
        uploadFileFormat = new RadioGroup(this);
        uploadFileFormat.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton pdfOption = new RadioButton(this);
        pdfOption.setId(View.generateViewId());
        pdfOption.setText(R.string.file_format_pdf);
        RadioButton imagesOption = new RadioButton(this);
        uploadImagesOptionId = View.generateViewId();
        imagesOption.setId(uploadImagesOptionId);
        imagesOption.setText(R.string.file_format_images);
        uploadFileFormat.addView(pdfOption, new RadioGroup.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        uploadFileFormat.addView(imagesOption, new RadioGroup.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        uploadFileFormat.check(pdfOption.getId());
        form.addView(uploadFileFormat);

        uploadCategorySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String category = CATEGORIES[position + 1];
                updateUploadTypeOptions(category);
                updateExamTypeVisibility();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        uploadTypeSpinner.setOnItemSelectedListener(
                new SimpleItemSelectedListener(position -> updateExamTypeVisibility()));
        AdapterView.OnItemSelectedListener updateSubjectSuggestions =
                new SimpleItemSelectedListener(position -> {
                    if (subject != null) {
                        refreshUploadSubjectSuggestions(subject);
                    }
                });
        uploadProgramSpinner.setOnItemSelectedListener(updateSubjectSuggestions);
        uploadStudyLevelSpinner.setOnItemSelectedListener(updateSubjectSuggestions);
        uploadSemesterSpinner.setOnItemSelectedListener(updateSubjectSuggestions);
        refreshUploadSubjectSuggestions(subject);

        Button chooseFiles = new Button(this);
        chooseFiles.setText(R.string.choose_files);
        chooseFiles.setAllCaps(false);
        form.addView(chooseFiles);
        selectedFilesLabel = new TextView(this);
        selectedFilesLabel.setText(R.string.no_files_selected);
        selectedFilesLabel.setTextColor(themeColor(R.attr.appMuted));
        selectedFilesLabel.setTextSize(12);
        form.addView(selectedFilesLabel);
        uploadFileFormat.setOnCheckedChangeListener((group, checkedId) -> {
            if (!selectedUploadUris.isEmpty()) {
                selectedUploadUris.clear();
                selectedFilesLabel.setText(R.string.no_files_selected);
            }
        });
        chooseFiles.setOnClickListener(view -> launchDocumentPicker());

        CheckBox sharePermission = new CheckBox(this);
        sharePermission.setText(R.string.upload_sharing_confirmation);
        sharePermission.setTextColor(themeColor(R.attr.appInk));
        form.addView(sharePermission);

        uploadDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.share_material)
                .setView(scrollView)
                .setPositiveButton(R.string.submit, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        uploadDialog.setOnShowListener(dialog -> uploadDialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String documentTitle = title.getText().toString().trim();
                    String documentSubject = subject.getText().toString().trim();
                    String documentProfessor = professor.getText().toString().trim();
                    if (documentTitle.isEmpty() || documentSubject.isEmpty() ||
                            documentProfessor.isEmpty()) {
                        Toast.makeText(this, R.string.required_fields, Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (!sharePermission.isChecked()) {
                        sharePermission.setError(getString(
                                R.string.upload_sharing_confirmation_required));
                        sharePermission.requestFocus();
                        return;
                    }
                    sharePermission.setError(null);
                    if (selectedUploadUris.isEmpty()) {
                        Toast.makeText(this, R.string.file_required, Toast.LENGTH_LONG).show();
                        return;
                    }
                    String category = CATEGORIES[uploadCategorySpinner.getSelectedItemPosition() + 1];
                    String type = uploadTypeKeys(category)[uploadTypeSpinner.getSelectedItemPosition()];
                    String examType = category.equals("Exams") && !type.equals("ds")
                            ? EXAM_TYPES[uploadExamTypeSpinner.getSelectedItemPosition()] : "";
                    String program = PROGRAMS[uploadProgramSpinner.getSelectedItemPosition()];
                    int studyLevel = uploadStudyLevelSpinner.getSelectedItemPosition() + 1;
                    String semester = SEMESTERS[uploadSemesterSpinner.getSelectedItemPosition()];
                    boolean needsSubjectApproval = !isKnownSubject(
                            program, studyLevel, semester, documentSubject);
                    boolean subjectRequestCreated = false;
                    if (needsSubjectApproval) {
                        try {
                            subjectRequestCreated = database.requestSubject(
                                    program, studyLevel, semester, documentSubject);
                        } catch (SQLiteException exception) {
                            Log.e(TAG, "Could not request subject approval.", exception);
                            Toast.makeText(this, R.string.cannot_save_upload, Toast.LENGTH_LONG).show();
                            return;
                        }
                    }
                    Material uploaded = new Material(
                            "upload-" + System.currentTimeMillis(),
                            documentTitle,
                            category,
                            type,
                            documentSubject,
                            documentProfessor,
                            program,
                            studyLevel,
                            uploadDocumentYearSpinner.getSelectedItem().toString(),
                            semester,
                            examType,
                            description.getText().toString().trim(),
                            new ArrayList<>(selectedUploadUris),
                            0f, 0, true, type.equals("exam_correction"));
                    try {
                        database.insertUpload(uploaded);
                    } catch (SQLiteException exception) {
                        Log.e(TAG, "Could not save upload in local database.", exception);
                        Toast.makeText(this, R.string.cannot_save_upload, Toast.LENGTH_LONG).show();
                        return;
                    }
                    materials.add(0, uploaded);
                    selectedCategory = "All";
                    setupCategoryButtons();
                    setupBrowseControls();
                    renderMaterials();
                    uploadDialog.dismiss();
                    int message = !needsSubjectApproval
                            ? R.string.upload_pending
                            : (subjectRequestCreated
                            ? R.string.upload_pending_subject
                            : R.string.upload_subject_already_pending);
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                }));
        uploadDialog.show();
    }

    private void updateUploadTypeOptions(String category) {
        uploadTypeSpinner.setAdapter(adapter(localizedDocumentTypes(category)));
    }

    private void updateExamTypeVisibility() {
        if (uploadCategorySpinner == null || uploadTypeSpinner == null || examTypeRow == null) {
            return;
        }
        String category = CATEGORIES[uploadCategorySpinner.getSelectedItemPosition() + 1];
        if (!category.equals("Exams")) {
            examTypeRow.setVisibility(View.GONE);
            return;
        }
        String type = uploadTypeKeys(category)[uploadTypeSpinner.getSelectedItemPosition()];
        examTypeRow.setVisibility(type.equals("ds") ? View.GONE : View.VISIBLE);
    }

    private String[] uploadTypeKeys(String category) {
        if (category.equals("Exams")) {
            return new String[]{"ds", "exam", "exam_correction"};
        }
        if (category.equals("Courses")) {
            return new String[]{"lecture", "td", "tp"};
        }
        return new String[]{"summary", "cheat_sheet", "revision_notes"};
    }

    private String[] localizedProgramLabels() {
        String[] labels = new String[PROGRAMS.length];
        for (int i = 0; i < PROGRAMS.length; i++) {
            labels[i] = programLabel(PROGRAMS[i]);
        }
        return labels;
    }

    private String[] localizedStudyLevels() {
        return new String[]{
                getString(R.string.study_year_format, 1),
                getString(R.string.study_year_format, 2),
                getString(R.string.study_year_format, 3)
        };
    }

    private String[] localizedSemesterLabels() {
        return new String[]{getString(R.string.semester_one), getString(R.string.semester_two)};
    }

    private String[] localizedCategories() {
        return new String[]{
                categoryLabel("Exams"), categoryLabel("Courses"), categoryLabel("Notes")
        };
    }

    private String[] localizedExamTypes() {
        return new String[]{
                getString(R.string.exam_midterm),
                getString(R.string.exam_final),
                getString(R.string.exam_resit)
        };
    }

    private String[] localizedExamKinds() {
        return new String[]{
            getString(R.string.all_exam_categories),
            getString(R.string.ds_category),
            getString(R.string.exam_category),
            getString(R.string.exam_correction)
        };
    }

    private String[] localizedDocumentTypes(String category) {
        if (category.equals("Exams")) {
            return new String[]{
                getString(R.string.ds_category), getString(R.string.exam_category),
                getString(R.string.exam_correction)
            };
        }
        if (category.equals("Courses")) {
            return new String[]{getString(R.string.lecture_slides), "TD", "TP"};
        }
        return new String[]{
                getString(R.string.summary), getString(R.string.cheat_sheet),
                getString(R.string.revision_notes)
        };
    }

    private AutoCompleteTextView addSubjectField(LinearLayout parent) {
        addFieldLabel(parent, getString(R.string.subject_required));
        AutoCompleteTextView input = new AutoCompleteTextView(this);
        input.setSingleLine(true);
        input.setTextSize(14);
        input.setHint(R.string.subject_request_hint);
        input.setThreshold(1);
        input.setPadding(dp(12), dp(8), dp(12), dp(8));
        input.setBackground(roundBackground(
                themeColor(R.attr.appSurface), themeColor(R.attr.appLine), 10));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        params.setMargins(0, 0, 0, dp(8));
        input.setLayoutParams(params);
        parent.addView(input);
        refreshUploadSubjectSuggestions(input);
        return input;
    }

    private void refreshUploadSubjectSuggestions(AutoCompleteTextView input) {
        if (uploadProgramSpinner == null || uploadStudyLevelSpinner == null ||
                uploadSemesterSpinner == null) {
            return;
        }
        String program = PROGRAMS[uploadProgramSpinner.getSelectedItemPosition()];
        int studyLevel = uploadStudyLevelSpinner.getSelectedItemPosition() + 1;
        String semester = SEMESTERS[uploadSemesterSpinner.getSelectedItemPosition()];
        ArrayAdapter<String> suggestions = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line,
                subjectOptionsForUpload(program, studyLevel, semester));
        input.setAdapter(suggestions);
    }

    private boolean isKnownSubject(String program, int studyLevel, String semester, String subject) {
        if (database.isApprovedSubject(program, studyLevel, semester, subject)) {
            return true;
        }
        for (Material material : materials) {
            if (!material.pending && material.program.equals(program) &&
                    material.studyLevel == studyLevel &&
                    material.semester.equals(semester) &&
                    normalize(material.subject).equals(normalize(subject))) {
                return true;
            }
        }
        return false;
    }

    private void showSubjectRequestDialog() {
        LinearLayout form = verticalContainer();
        EditText name = addTextField(form, getString(R.string.subject_required),
                getString(R.string.subject_request_hint));
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.subject_request_title)
                .setView(form)
                .setPositiveButton(R.string.submit, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String subjectName = name.getText().toString().trim();
                    if (subjectName.isEmpty()) {
                        Toast.makeText(this, R.string.subject_name_required,
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    try {
                        if (isKnownSubject(selectedProgram, selectedStudyLevel,
                                selectedSemester, subjectName)) {
                            Toast.makeText(this, R.string.subject_exists,
                                    Toast.LENGTH_LONG).show();
                            return;
                        }
                        boolean requested = database.requestSubject(
                                selectedProgram, selectedStudyLevel, selectedSemester, subjectName);
                        Toast.makeText(this, requested
                                ? R.string.subject_request_sent
                                : R.string.subject_request_already_pending, Toast.LENGTH_LONG).show();
                        dialog.dismiss();
                    } catch (SQLiteException exception) {
                        Log.e(TAG, "Could not submit subject suggestion.", exception);
                        Toast.makeText(this, R.string.cannot_save_upload, Toast.LENGTH_LONG).show();
                    }
                }));
        dialog.show();
    }

    private void launchDocumentPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        boolean imagesSelected = uploadFileFormat.getCheckedRadioButtonId() ==
                uploadImagesOptionId;
        intent.setType(imagesSelected ? "image/*" : "application/pdf");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, imagesSelected);
        startActivityForResult(intent, REQUEST_PICK_DOCUMENTS);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_SAVE_DOCUMENT) {
            saveDownloadedFile(resultCode, data);
            return;
        }
        if (requestCode != REQUEST_PICK_DOCUMENTS || resultCode != RESULT_OK || data == null) {
            return;
        }

        List<Uri> picked = new ArrayList<>();
        if (data.getClipData() != null) {
            for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                picked.add(data.getClipData().getItemAt(i).getUri());
            }
        } else if (data.getData() != null) {
            picked.add(data.getData());
        }
        if (!isValidSelection(picked)) {
            return;
        }

        if ((data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0) {
            for (Uri uri : picked) {
                try {
                    getContentResolver().takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (SecurityException exception) {
                    Log.w(TAG, "File access may not persist after the app closes: " + uri, exception);
                }
            }
        }
        selectedUploadUris = picked;
        if (selectedFilesLabel != null) {
            selectedFilesLabel.setText(picked.size() == 1
                    ? getString(R.string.one_file_selected)
                    : getString(R.string.images_selected, picked.size()));
        }
    }

    private boolean isValidSelection(List<Uri> picked) {
        if (picked.isEmpty()) {
            return false;
        }
        boolean hasPdf = false;
        boolean hasImage = false;
        for (Uri uri : picked) {
            String mimeType = getContentResolver().getType(uri);
            if (mimeType == null) {
                Toast.makeText(this, R.string.cannot_identify_file, Toast.LENGTH_LONG).show();
                return false;
            }
            if (mimeType.equalsIgnoreCase("application/pdf")) {
                if (uploadFileFormat.getCheckedRadioButtonId() == uploadImagesOptionId) {
                    Toast.makeText(this, R.string.file_format_mismatch, Toast.LENGTH_LONG).show();
                    return false;
                }
                hasPdf = true;
            } else if (mimeType.toLowerCase(Locale.ROOT).startsWith("image/")) {
                if (uploadFileFormat.getCheckedRadioButtonId() != uploadImagesOptionId) {
                    Toast.makeText(this, R.string.file_format_mismatch, Toast.LENGTH_LONG).show();
                    return false;
                }
                hasImage = true;
            } else {
                Toast.makeText(this, R.string.supported_files_only, Toast.LENGTH_LONG).show();
                return false;
            }
        }
        if (hasPdf && (hasImage || picked.size() > 1)) {
            Toast.makeText(this, R.string.choose_pdf_or_images, Toast.LENGTH_LONG).show();
            return false;
        }
        return true;
    }

    private void loadLocalUploads() {
        try {
            materials.addAll(0, database.getUploads());
        } catch (SQLiteException exception) {
            Log.e(TAG, "Could not load local uploads.", exception);
            Toast.makeText(this, R.string.uploads_load_failed, Toast.LENGTH_LONG).show();
        }
    }

    private void loadLocalRatings() {
        try {
            Map<String, Integer> ratings = database.getRatings();
            for (Material material : materials) {
                Integer score = ratings.get(material.id);
                if (score == null) {
                    continue;
                }
                material.rating = (material.rating * material.ratingCount + score) /
                        (material.ratingCount + 1);
                material.ratingCount++;
            }
        } catch (SQLiteException exception) {
            Log.e(TAG, "Could not read saved ratings.", exception);
            Toast.makeText(this, R.string.ratings_load_failed, Toast.LENGTH_LONG).show();
        }
    }

    private EditText addTextField(LinearLayout parent, String label, String hint) {
        addFieldLabel(parent, label);
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextSize(14);
        input.setHint(hint);
        input.setPadding(dp(12), dp(8), dp(12), dp(8));
        input.setBackground(roundBackground(
                themeColor(R.attr.appSurface), themeColor(R.attr.appLine), 10));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        params.setMargins(0, 0, 0, dp(8));
        input.setLayoutParams(params);
        parent.addView(input);
        return input;
    }

    private Spinner addSpinnerField(LinearLayout parent, String label, String[] choices) {
        addFieldLabel(parent, label);
        Spinner spinner = new Spinner(this);
        spinner.setAdapter(adapter(choices));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        params.setMargins(0, 0, 0, dp(8));
        spinner.setLayoutParams(params);
        parent.addView(spinner);
        return spinner;
    }

    private void addFieldLabel(LinearLayout parent, String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextColor(themeColor(R.attr.appInk));
        label.setTextSize(13);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setPadding(0, dp(4), 0, dp(3));
        parent.addView(label);
    }

    private LinearLayout verticalContainer() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(20), dp(8), dp(20), dp(8));
        return container;
    }

    private ArrayAdapter<String> adapter(String[] values) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }

    private String[] filterOptions(String field) {
        Set<String> values = new LinkedHashSet<>();
        values.add("");
        switch (field) {
            case "Program":
                values.addAll(Arrays.asList(PROGRAMS));
                break;
            case "Study year":
                values.addAll(Arrays.asList("1", "2", "3"));
                break;
            case "Semester":
                values.addAll(Arrays.asList(SEMESTERS));
                break;
            case "Document year":
                values.addAll(Arrays.asList(getResources().getStringArray(R.array.document_years)));
                break;
            case "Teacher":
                for (Material material : materials) {
                    values.add(material.professor);
                }
                break;
            case "Subject":
                for (Material material : materials) {
                    values.add(material.subject);
                }
                break;
            default:
                break;
        }
        return values.toArray(new String[0]);
    }

    private String filterOptionLabel(String field, String value) {
        if (value.isEmpty()) {
            return getString(R.string.any);
        }
        if (field.equals("Program")) {
            return programLabel(value);
        }
        if (field.equals("Study year")) {
            return getString(R.string.study_year_format, Integer.parseInt(value));
        }
        if (field.equals("Semester")) {
            return semesterLabel(value);
        }
        return value;
    }

    private String[] subjectOptionsForUpload(String program, int studyLevel, String semester) {
        Set<String> values = new LinkedHashSet<>(
                database.getApprovedSubjects(program, studyLevel, semester));
        for (Material material : materials) {
            if (!material.pending && material.program.equals(program) &&
                    material.studyLevel == studyLevel &&
                    material.semester.equals(semester)) {
                values.add(material.subject);
            }
        }
        return values.toArray(new String[0]);
    }

    private int indexOf(String[] values, String sought) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(sought)) {
                return i;
            }
        }
        return 0;
    }

    private String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    private GradientDrawable roundBackground(int fill, int stroke, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radiusDp));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private int themeColor(int attribute) {
        TypedValue value = new TypedValue();
        if (!getTheme().resolveAttribute(attribute, value, true)) {
            throw new IllegalStateException("Missing theme color attribute: " + attribute);
        }
        return value.data;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

}
