package tn.isi.qarini;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteException;
import android.net.Uri;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class AppDatabase extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "qarini.db";
    private static final int DATABASE_VERSION = 3;
    private static final String LOCAL_USER_ID = "local-student";
    private final Context appContext;

    AppDatabase(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        appContext = context.getApplicationContext();
    }

    @Override
    public void onConfigure(SQLiteDatabase database) {
        super.onConfigure(database);
        database.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase database) {
        database.execSQL("CREATE TABLE users (" +
                "id TEXT PRIMARY KEY NOT NULL, " +
                "display_name TEXT NOT NULL, " +
                "email TEXT NOT NULL, " +
                "role TEXT NOT NULL CHECK(role IN ('student','moderator','admin')))");
        database.execSQL("CREATE TABLE documents (" +
                "id TEXT PRIMARY KEY NOT NULL, " +
                "title TEXT NOT NULL, " +
                "category TEXT NOT NULL, " +
                "document_type TEXT NOT NULL, " +
                "subject TEXT NOT NULL, " +
                "professor TEXT NOT NULL, " +
                "program TEXT NOT NULL, " +
                "study_level INTEGER NOT NULL CHECK(study_level BETWEEN 1 AND 3), " +
                "academic_year TEXT NOT NULL, " +
                "semester TEXT NOT NULL, " +
                "exam_type TEXT, " +
                "is_correction INTEGER NOT NULL DEFAULT 0, " +
                "description TEXT NOT NULL DEFAULT '', " +
                "status TEXT NOT NULL CHECK(status IN ('pending','approved','rejected')), " +
                "uploaded_by TEXT NOT NULL REFERENCES users(id), " +
                "created_at INTEGER NOT NULL)");
        database.execSQL("CREATE INDEX documents_browse_index ON documents(" +
                "category, program, study_level, academic_year, semester, subject, professor)");
        database.execSQL("CREATE TABLE document_files (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "document_id TEXT NOT NULL REFERENCES documents(id) ON DELETE CASCADE, " +
                "content_uri TEXT NOT NULL, " +
                "sort_order INTEGER NOT NULL, " +
                "mime_type TEXT NOT NULL)");
        database.execSQL("CREATE TABLE ratings (" +
                "document_id TEXT NOT NULL, " +
                "user_id TEXT NOT NULL REFERENCES users(id), " +
                "score INTEGER NOT NULL CHECK(score BETWEEN 1 AND 5), " +
                "created_at INTEGER NOT NULL, " +
                "PRIMARY KEY(document_id, user_id))");
        createSubjectTables(database);

        ContentValues student = new ContentValues();
        student.put("id", LOCAL_USER_ID);
        student.put("display_name", "Local student");
        student.put("email", "student@local.qarini");
        student.put("role", "student");
        database.insertOrThrow("users", null, student);
    }

    @Override
    public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            database.execSQL("ALTER TABLE documents ADD COLUMN program TEXT NOT NULL DEFAULT 'computer_science'");
            database.execSQL("ALTER TABLE documents ADD COLUMN study_level INTEGER NOT NULL DEFAULT 1");
            database.execSQL("ALTER TABLE documents ADD COLUMN is_correction INTEGER NOT NULL DEFAULT 0");
            database.execSQL("UPDATE documents SET program = CASE " +
                    "WHEN major IN ('Software Engineering','Networks','Computer Engineering') " +
                    "THEN 'computer_engineering' ELSE 'computer_science' END");
            database.execSQL("UPDATE documents SET document_type = CASE " +
                    "WHEN category = 'Exams' AND document_type = 'Past exam' THEN 'exam_paper' " +
                    "WHEN category = 'Courses' AND document_type = 'Lecture slides' THEN 'lecture' " +
                    "WHEN category = 'Courses' AND document_type = 'TD' THEN 'td' " +
                    "WHEN category = 'Courses' AND document_type = 'TP' THEN 'tp' " +
                    "WHEN category = 'Notes' AND document_type = 'Summary' THEN 'summary' " +
                    "WHEN category = 'Notes' AND document_type = 'Cheat sheet' THEN 'cheat_sheet' " +
                    "WHEN category = 'Notes' AND document_type = 'Revision notes' THEN 'revision_notes' " +
                    "ELSE document_type END");
            createSubjectTables(database);
        }
        if (oldVersion < 3) {
            database.execSQL("UPDATE documents SET document_type = 'exam' " +
                    "WHERE document_type = 'exam_paper'");
        }
    }

    private void createSubjectTables(SQLiteDatabase database) {
        database.execSQL("CREATE TABLE subjects (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "program TEXT NOT NULL, " +
                "study_level INTEGER NOT NULL CHECK(study_level BETWEEN 1 AND 3), " +
                "semester TEXT NOT NULL, " +
                "name TEXT NOT NULL COLLATE NOCASE, " +
                "created_by TEXT NOT NULL REFERENCES users(id), " +
                "UNIQUE(program, study_level, semester, name))");
        database.execSQL("CREATE TABLE subject_requests (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "program TEXT NOT NULL, " +
                "study_level INTEGER NOT NULL CHECK(study_level BETWEEN 1 AND 3), " +
                "semester TEXT NOT NULL, " +
                "name TEXT NOT NULL COLLATE NOCASE, " +
                "requested_by TEXT NOT NULL REFERENCES users(id), " +
                "status TEXT NOT NULL CHECK(status IN ('pending','accepted','rejected')), " +
                "created_at INTEGER NOT NULL)");
    }

    void insertUpload(Material material) {
        SQLiteDatabase database = getWritableDatabase();
        database.beginTransaction();
        try {
            ContentValues document = new ContentValues();
            document.put("id", material.id);
            document.put("title", material.title);
            document.put("category", material.category);
            document.put("document_type", material.documentType);
            document.put("subject", material.subject);
            document.put("professor", material.professor);
            document.put("program", material.program);
            document.put("study_level", material.studyLevel);
            document.put("academic_year", material.year);
            document.put("semester", material.semester);
            document.put("exam_type", material.examType);
            document.put("is_correction", material.correction ? 1 : 0);
            document.put("description", material.description);
            document.put("status", "pending");
            document.put("uploaded_by", LOCAL_USER_ID);
            document.put("created_at", System.currentTimeMillis());
            database.insertOrThrow("documents", null, document);

            for (int i = 0; i < material.fileUris.size(); i++) {
                Uri uri = material.fileUris.get(i);
                String mimeType = getMimeType(uri);
                ContentValues file = new ContentValues();
                file.put("document_id", material.id);
                file.put("content_uri", uri.toString());
                file.put("sort_order", i);
                file.put("mime_type", mimeType);
                database.insertOrThrow("document_files", null, file);
            }
            database.setTransactionSuccessful();
        } finally {
            database.endTransaction();
        }
    }

    List<Material> getUploads() {
        List<Material> uploads = new ArrayList<>();
        SQLiteDatabase database = getReadableDatabase();
        try (Cursor cursor = database.query("documents",
                new String[]{"id", "title", "category", "document_type", "subject",
                        "professor", "program", "study_level", "academic_year", "semester",
                        "exam_type", "description", "is_correction"},
                "uploaded_by = ?", new String[]{LOCAL_USER_ID}, null, null, "created_at DESC")) {
            while (cursor.moveToNext()) {
                String id = cursor.getString(0);
                uploads.add(new Material(
                        id,
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getString(4),
                        cursor.getString(5),
                        cursor.getString(6),
                        cursor.getInt(7),
                        cursor.getString(8),
                        cursor.getString(9),
                        cursor.getString(10),
                        cursor.getString(11),
                        getFiles(database, id),
                        0f, 0, true,
                        cursor.getInt(12) == 1));
            }
        }
        return uploads;
    }

    private List<Uri> getFiles(SQLiteDatabase database, String documentId) {
        List<Uri> files = new ArrayList<>();
        try (Cursor cursor = database.query("document_files", new String[]{"content_uri"},
                "document_id = ?", new String[]{documentId}, null, null, "sort_order ASC")) {
            while (cursor.moveToNext()) {
                files.add(Uri.parse(cursor.getString(0)));
            }
        }
        return files;
    }

    int getRating(String documentId) {
        SQLiteDatabase database = getReadableDatabase();
        try (Cursor cursor = database.query("ratings", new String[]{"score"},
                "document_id = ? AND user_id = ?",
                new String[]{documentId, LOCAL_USER_ID}, null, null, null)) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    Map<String, Integer> getRatings() {
        Map<String, Integer> ratings = new HashMap<>();
        SQLiteDatabase database = getReadableDatabase();
        try (Cursor cursor = database.query("ratings", new String[]{"document_id", "score"},
                "user_id = ?", new String[]{LOCAL_USER_ID}, null, null, null)) {
            while (cursor.moveToNext()) {
                ratings.put(cursor.getString(0), cursor.getInt(1));
            }
        }
        return ratings;
    }

    void setModeratorMode(boolean enabled) {
        ContentValues values = new ContentValues();
        values.put("role", enabled ? "moderator" : "student");
        getWritableDatabase().update("users", values, "id = ?",
                new String[]{LOCAL_USER_ID});
    }

    boolean isModeratorMode() {
        try (Cursor cursor = getReadableDatabase().query("users", new String[]{"role"},
                "id = ?", new String[]{LOCAL_USER_ID}, null, null, null)) {
            return cursor.moveToFirst() && cursor.getString(0).equals("moderator");
        }
    }

    List<String> getApprovedSubjects(String program, int studyLevel, String semester) {
        List<String> subjects = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query("subjects", new String[]{"name"},
                "program = ? AND study_level = ? AND semester = ?",
                new String[]{program, String.valueOf(studyLevel), semester},
                null, null, "name COLLATE NOCASE ASC")) {
            while (cursor.moveToNext()) {
                subjects.add(cursor.getString(0));
            }
        }
        return subjects;
    }

    boolean isApprovedSubject(String program, int studyLevel, String semester, String name) {
        try (Cursor cursor = getReadableDatabase().query("subjects", new String[]{"id"},
                "program = ? AND study_level = ? AND semester = ? AND name = ? COLLATE NOCASE",
                new String[]{program, String.valueOf(studyLevel), semester, name},
                null, null, null)) {
            return cursor.moveToFirst();
        }
    }

    boolean requestSubject(String program, int studyLevel, String semester, String name) {
        if (isApprovedSubject(program, studyLevel, semester, name)) {
            return false;
        }
        try (Cursor cursor = getReadableDatabase().query("subject_requests",
                new String[]{"id"},
                "program = ? AND study_level = ? AND semester = ? AND name = ? COLLATE NOCASE " +
                        "AND status = 'pending'",
                new String[]{program, String.valueOf(studyLevel), semester, name},
                null, null, null)) {
            if (cursor.moveToFirst()) {
                return false;
            }
        }

        ContentValues request = new ContentValues();
        request.put("program", program);
        request.put("study_level", studyLevel);
        request.put("semester", semester);
        request.put("name", name);
        request.put("requested_by", LOCAL_USER_ID);
        request.put("status", "pending");
        request.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insertOrThrow("subject_requests", null, request) != -1;
    }

    List<SubjectRequest> getPendingSubjectRequests() {
        requireModerator();
        List<SubjectRequest> requests = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query("subject_requests",
                new String[]{"id", "program", "study_level", "semester", "name"},
                "status = 'pending'", null, null, null, "created_at ASC")) {
            while (cursor.moveToNext()) {
                requests.add(new SubjectRequest(cursor.getLong(0), cursor.getString(1),
                        cursor.getInt(2), cursor.getString(3), cursor.getString(4)));
            }
        }
        return requests;
    }

    void resolveSubjectRequest(long requestId, boolean accept) {
        requireModerator();
        SQLiteDatabase database = getWritableDatabase();
        database.beginTransaction();
        try (Cursor cursor = database.query("subject_requests",
                new String[]{"program", "study_level", "semester", "name"},
                "id = ? AND status = 'pending'",
                new String[]{String.valueOf(requestId)}, null, null, null)) {
            if (!cursor.moveToFirst()) {
                throw new IllegalStateException("Subject request is no longer pending.");
            }
            if (accept) {
                ContentValues subject = new ContentValues();
                subject.put("program", cursor.getString(0));
                subject.put("study_level", cursor.getInt(1));
                subject.put("semester", cursor.getString(2));
                subject.put("name", cursor.getString(3));
                subject.put("created_by", LOCAL_USER_ID);
                database.insertWithOnConflict(
                        "subjects", null, subject, SQLiteDatabase.CONFLICT_IGNORE);
            }
            ContentValues decision = new ContentValues();
            decision.put("status", accept ? "accepted" : "rejected");
            database.update("subject_requests", decision,
                    "id = ? AND status = 'pending'",
                    new String[]{String.valueOf(requestId)});
            database.setTransactionSuccessful();
        } finally {
            database.endTransaction();
        }
    }

    private void requireModerator() {
        if (!isModeratorMode()) {
            throw new SecurityException("Moderator access is required.");
        }
    }

    void saveRating(String documentId, int score) {
        ContentValues rating = new ContentValues();
        rating.put("document_id", documentId);
        rating.put("user_id", LOCAL_USER_ID);
        rating.put("score", score);
        rating.put("created_at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict(
                "ratings", null, rating, SQLiteDatabase.CONFLICT_REPLACE);
    }

    private String getMimeType(Uri uri) {
        String mimeType = appContext.getContentResolver().getType(uri);
        if (mimeType == null) {
            throw new SQLiteException("The selected file type could not be determined.");
        }
        return mimeType;
    }

    static final class SubjectRequest {
        final long id;
        final String program;
        final int studyLevel;
        final String semester;
        final String name;

        SubjectRequest(long id, String program, int studyLevel, String semester, String name) {
            this.id = id;
            this.program = program;
            this.studyLevel = studyLevel;
            this.semester = semester;
            this.name = name;
        }
    }
}
