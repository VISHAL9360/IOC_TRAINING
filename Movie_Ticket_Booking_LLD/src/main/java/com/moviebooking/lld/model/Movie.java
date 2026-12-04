package com.moviebooking.lld.model;

public class Movie {
    private final String movieId;
    private final String title;
    private final String genre;
    private final int durationMinutes;
    private final String language;
    private final String certificate;

    public Movie(String movieId, String title, String genre, int durationMinutes, String language, String certificate) {
        if (durationMinutes <= 0) throw new IllegalArgumentException("Duration must be positive");
        this.movieId = movieId;
        this.title = title;
        this.genre = genre;
        this.durationMinutes = durationMinutes;
        this.language = language;
        this.certificate = certificate;
    }

    public String getMovieId() { return movieId; }
    public String getTitle() { return title; }
    public String getGenre() { return genre; }
    public int getDurationMinutes() { return durationMinutes; }
    public String getLanguage() { return language; }
    public String getCertificate() { return certificate; }

    @Override
    public String toString() {
        return String.format("%s [%s | %d mins | %s]", title, language, durationMinutes, certificate);
    }
}
