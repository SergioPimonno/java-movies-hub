package ru.practicum.moviehub.store;

import ru.practicum.moviehub.model.Movie;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class MoviesStore {
    private final Map<Integer, Movie> movies = new LinkedHashMap<>();
    private int nextId = 1;

    public List<Movie> getAll(){
        return new ArrayList<>(movies.values());
    }

    public void clear() {
        movies.clear();
        nextId = 1;
    }

    public Movie add(String title, int year){
        Movie movie = new Movie(nextId, title, year);
        movies.put(nextId ,movie);
        nextId++;

        return movie;
    }

    public Movie getByID(int id){
        return movies.get(id);
    }

    public boolean deleteByID(int id){
        Movie deletedMovie = movies.remove(id);

        if(deletedMovie == null){
            return false;
        }

        return true;
    }

    public List<Movie> getByYear(int year){
        return movies.values().stream()
                .filter(movie -> movie.getYear() == year)
                .collect(Collectors.toList());
    }
}