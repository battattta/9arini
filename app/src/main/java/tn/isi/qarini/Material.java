package tn.isi.qarini;

import android.net.Uri;

import java.util.List;

final class Material {
    final String id;
    final String title;
    final String category;
    final String documentType;
    final String subject;
    final String professor;
    final String program;
    final int studyLevel;
    final String year;
    final String semester;
    final String examType;
    final String description;
    final List<Uri> fileUris;
    float rating;
    int ratingCount;
    final boolean pending;
    final boolean correction;

    Material(String id, String title, String category, String documentType, String subject,
             String professor, String program, int studyLevel, String year, String semester,
             String examType,
             String description, List<Uri> fileUris, float rating, int ratingCount,
             boolean pending, boolean correction) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.documentType = documentType;
        this.subject = subject;
        this.professor = professor;
        this.program = program;
        this.studyLevel = studyLevel;
        this.year = year;
        this.semester = semester;
        this.examType = examType;
        this.description = description;
        this.fileUris = fileUris;
        this.rating = rating;
        this.ratingCount = ratingCount;
        this.pending = pending;
        this.correction = correction;
    }
}
