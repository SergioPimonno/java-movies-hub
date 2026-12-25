package ru.practicum.moviehub.http;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.practicum.moviehub.store.MoviesStore;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MoviesApiTest {
    private static final String BASE = "http://localhost:8080";
    private static MoviesStore store;
    private static MoviesServer server;
    private static HttpClient client;

    @BeforeAll
    static void beforeAll() {
        store = new MoviesStore();
        server = new MoviesServer(store, 8080);
        server.start();

        client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
    }

    @BeforeEach
    void beforeEach() {
        store.clear();
    }

    @AfterAll
    static void afterAll() {
        server.stop();
    }

    @Test
    void getMovies_whenEmpty_returnsEmptyArray() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .GET()
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(200, response.statusCode());
        String contentType = response.headers().firstValue("Content-Type").orElse("");

        assertEquals("application/json; charset=UTF-8", contentType);

        JsonArray movies = JsonParser.parseString(response.body())
                .getAsJsonArray();
        assertEquals(0, movies.size());
    }

    @Test
    void getMovies_whenNotEmpty_returnsMovieArray() throws Exception{

    }

    @Test
    void postMovies_whenIncorrectRequest_returnsStatus(){

    }

    @Test
    void postMovies_whenCorrectRequestAndFilmAdded_returnsMovieID(){

    }

    @Test
    void postMovies_whenCorrectRequestAndUnprocessableEntity_returnsErrorBody(){

    }

    @Test
    void postMovies_whenCorrectRequestAndWrongContentType_returnsErrorCode(){

    }

    @Test
    void getMoviesByID_whenMovieFound_returnMovieInBody(){

    }

    @Test
    void getMoviesByID_whenMovieNotFound_return404ErrorBody(){

    }

    @Test
    void getMoviesByID_whenMovieIDIsNotNumber_returnBadRequestErrorBody(){

    }

    @Test
    void deleteMovies_whenMovieDeleted_returnNoContent(){

    }

    @Test
    void deleteMovies_whenMovieNotFound_returnNotFound(){

    }

    @Test
    void filterMovies_whenYearCorrect_returnMoviesByYear(){

    }

    @Test
    void filterMovies_whenYearNotCorrect_returnBadRequest(){

    }
}