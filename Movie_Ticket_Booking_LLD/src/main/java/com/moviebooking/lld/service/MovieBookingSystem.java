package com.moviebooking.lld.service;

import com.moviebooking.lld.model.Movie;
import com.moviebooking.lld.model.Show;
import com.moviebooking.lld.model.Theatre;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe Singleton registry managing movies, theatres, and scheduled shows.
 */
public class MovieBookingSystem {

    private static volatile MovieBookingSystem instance;

    private final Map<String, Movie> movies = new ConcurrentHashMap<>();
    private final Map<String, Theatre> theatres = new ConcurrentHashMap<>();
    private final Map<String, Show> shows = new ConcurrentHashMap<>();

    private MovieBookingSystem() {}

    public static MovieBookingSystem getInstance() {
        if (instance == null) {
            synchronized (MovieBookingSystem.class) {
                if (instance == null) {
                    instance = new MovieBookingSystem();
                }
            }
        }
        return instance;
    }

    public void registerMovie(Movie movie) {
        movies.put(movie.getMovieId(), movie);
    }

    public void registerTheatre(Theatre theatre) {
        theatres.put(theatre.getTheatreId(), theatre);
    }

    public void scheduleShow(Show show) {
        shows.put(show.getShowId(), show);
    }

    public List<Show> searchShows(String city, String movieTitleQuery) {
        String cityNorm = city == null ? "" : city.trim().toLowerCase();
        String titleNorm = movieTitleQuery == null ? "" : movieTitleQuery.trim().toLowerCase();

        return shows.values().stream()
                .filter(s -> cityNorm.isEmpty() || s.getTheatre().getCity().toLowerCase().contains(cityNorm))
                .filter(s -> titleNorm.isEmpty() || s.getMovie().getTitle().toLowerCase().contains(titleNorm))
                .sorted(Comparator.comparing(Show::getStartTime))
                .toList();
    }

    public Optional<Show> findShow(String showId) {
        return Optional.ofNullable(shows.get(showId));
    }

    public synchronized void clearForTest() {
        movies.clear();
        theatres.clear();
        shows.clear();
    }
}
