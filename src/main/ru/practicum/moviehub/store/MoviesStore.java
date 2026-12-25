package ru.practicum.moviehub.store;

import ru.practicum.moviehub.model.Movie;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MoviesStore {
    private final Map<Integer, Movie> movies = new LinkedHashMap<>();

    public List<Movie> getAll(){
        return new ArrayList<>(movies.values());
    }

    public void clear() {
        movies.clear();
    }
}