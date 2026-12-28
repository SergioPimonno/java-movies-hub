package ru.practicum.moviehub.http;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Year;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MoviesApiTest {
    private static final String BASE = "http://localhost:8080";
    private static MoviesStore store;
    private static MoviesServer server;
    private static HttpClient client;

    private HttpResponse<String> postMovie(String json) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> postMovie(String json, String contentType) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", contentType)
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();

        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private JsonObject assertError(HttpResponse<String> response, int status){
        assertEquals(status, response.statusCode());

        JsonObject error = JsonParser.parseString(response.body()).getAsJsonObject();

        assertFalse(error.get("error").getAsString().isBlank());

        return error;
    }

    private void checkMovieAssertion(String movieJson, HttpResponse<String> moviePosted) {
        JsonObject expectedMovie = JsonParser.parseString(movieJson).getAsJsonObject();
        JsonObject postedMovie = JsonParser.parseString(moviePosted.body()).getAsJsonObject();

        assertTrue(postedMovie.has("id"));
        assertEquals(expectedMovie.get("title").getAsString(), postedMovie.get("title").getAsString());
        assertEquals(expectedMovie.get("year").getAsInt(), postedMovie.get("year").getAsInt());
    }

    private HttpResponse<String> getMovieByID(String id) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/" + id))
                .GET()
                .build();

        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> deleteMovieByID(String id) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/" + id))
                .DELETE()
                .build();

        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private String addMovieAndGetID(String json) throws IOException, InterruptedException {
        HttpResponse<String> posted = postMovie(json);

        assertEquals(201, posted.statusCode());

        JsonObject movie = JsonParser.parseString(posted.body()).getAsJsonObject();
        return movie.get("id").getAsString();
    }

    private HttpResponse<String> getMoviesByYear(String year) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies?year=" + year))
                .GET()
                .build();

        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private void assertMethodNotAllowed(HttpRequest request, String expectedAllow) throws IOException,
            InterruptedException {

        List<Movie> before = store.getAll();
        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        JsonObject error = assertError(response, 405);

        assertEquals("метод не поддерживается", error.get("error").getAsString());
        assertEquals(expectedAllow, response.headers().firstValue("Allow").orElse(""));
        assertEquals(before, store.getAll());
    }

    private JsonObject assertMovieNotAdded(HttpResponse<String> response, int status) {
        JsonObject error = assertError(response, status);

        assertTrue(store.getAll().isEmpty());

        return error;
    }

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
    void getMovies_whenEmpty_returns200EmptyArray() throws Exception {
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
    void getMovies_whenNotEmpty_returns200MovieArray() throws Exception{
        String firstMovie = "{\"title\":\"Interstellar\",\"year\":2014}";
        String secondMovie = "{\"title\":\"Inception\",\"year\":2010}";

        postMovie(firstMovie);
        postMovie(secondMovie);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .GET()
                .build();

        HttpResponse<String> response = client.send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(200, response.statusCode());

        JsonArray movies = JsonParser.parseString(response.body()).getAsJsonArray();

        assertEquals(2, movies.size());

        JsonObject first = movies.get(0).getAsJsonObject();
        JsonObject second = movies.get(1).getAsJsonObject();

        assertEquals("Interstellar", first.get("title").getAsString());
        assertEquals("Inception", second.get("title").getAsString());
        assertNotEquals(first.get("id").getAsInt(),
                second.get("id").getAsInt());
    }

    @Test
    void postMovies_whenIncorrectRequest_returns400CodeStatus() throws IOException, InterruptedException {
        String json = "{\"title\":\"Interstellar\",\"year\":2014";
        assertMovieNotAdded(postMovie(json), 400);
    }

    @Test
    void postMovies_whenCorrectRequestAndFilmAdded_returns201MovieWithID() throws IOException, InterruptedException {
        String json = "{\"title\":\"Interstellar\",\"year\":2014}";
        HttpResponse<String> response = postMovie(json);

        assertEquals(201, response.statusCode());

        String contentType = response.headers()
                .firstValue("Content-Type")
                .orElse("");

        assertEquals("application/json; charset=UTF-8", contentType);
        checkMovieAssertion(json, response);
    }

    @Test
    void postMovies_whenCorrectRequestAndUnprocessableEntity_returns422ErrorBody() throws IOException,
            InterruptedException {
        String json = "{\"title\":\"\",\"year\":1887}";
        JsonObject error = assertMovieNotAdded(postMovie(json), 422);

        assertEquals("ошибка валидации", error.get("error").getAsString());

        JsonArray details = error.getAsJsonArray("details");

        assertEquals(2, details.size());
        assertEquals("название не должно быть пустым", details.get(0).getAsString());
        assertEquals("год должен быть между 1888 и " + (Year.now().getValue() + 1),
                details.get(1).getAsString());
    }

    @Test
    void postMovies_whenCorrectRequestAndWrongContentType_returns415ErrorCode() throws IOException,
            InterruptedException {
        String json = "{\"title\":\"Interstellar\",\"year\":2014}";
        assertMovieNotAdded(postMovie(json, "text/plain"), 415);
    }

    @Test
    void postMovies_whenTitleIsInvalid_returns422InvalidTitle() throws IOException, InterruptedException {
        String emptyTitleJson = "{\"title\":\"  \",\"year\":2014}";
        assertMovieNotAdded(postMovie(emptyTitleJson), 422);

        String tooLongTitle = "{\"title\":\"" + "A".repeat(101) + "\",\"year\":2014}";
        assertMovieNotAdded(postMovie(tooLongTitle), 422);
    }

    @Test
    void postMovies_whenYearIsInvalid_returns422InvalidYear() throws IOException, InterruptedException {
        int futureYear = Year.now().getValue() + 2;

        String oldMovieJson = "{\"title\":\"Interstellar\",\"year\":1887}";
        String futureMovieJson = "{\"title\":\"Interstellar\",\"year\":" + futureYear + "}";

        assertMovieNotAdded(postMovie(oldMovieJson), 422);
        assertMovieNotAdded(postMovie(futureMovieJson), 422);
    }

    @Test
    void postMovies_whenFieldsAreMissingOrContainDataOfWrongType_returns422InvalidJson() throws IOException,
            InterruptedException {
        assertMovieNotAdded(postMovie("{}"), 422);
        assertMovieNotAdded(postMovie("{\"title\":123,\"year\":2014}"), 422);
        assertMovieNotAdded(postMovie("{\"title\":\"Inception\",\"year\":\"2010\"}"), 422);
        assertMovieNotAdded(postMovie("{\"title\":\"Inception\",\"year\":2010.5}"), 422);
    }

    @Test
    void postMovies_whenValuesAreInBoundaries_returns201Movie() throws IOException, InterruptedException {
        String title = "A".repeat(100);
        int maxYear = Year.now().getValue() + 1;

        String firstMovie = "{\"title\":\"" + title + "\",\"year\":1888}";
        String secondMovie = "{\"title\":\"Test\",\"year\":" + maxYear + "}";

        HttpResponse<String> firstMoviePosted = postMovie(firstMovie);
        HttpResponse<String> secondMoviePosted = postMovie(secondMovie);

        assertEquals(201, firstMoviePosted.statusCode());
        checkMovieAssertion(firstMovie, firstMoviePosted);
        assertEquals(201, secondMoviePosted.statusCode());
        checkMovieAssertion(secondMovie, secondMoviePosted);
    }



    @Test
    void getMoviesByID_whenMovieFound_returns200Movie() throws IOException, InterruptedException {
        postMovie("{\"title\":\"Interstellar\",\"year\":2014}");

        HttpResponse<String> posted = postMovie(
                "{\"title\":\"Inception\",\"year\":2010}");

        assertEquals(201, posted.statusCode());

        JsonObject expected = JsonParser.parseString(posted.body()).getAsJsonObject();
        String id = expected.get("id").getAsString();

        HttpResponse<String> response = getMovieByID(id);
        assertEquals(200, response.statusCode());
        assertEquals("application/json; charset=UTF-8",
                response.headers().firstValue("Content-Type").orElse(""));

        JsonObject actual = JsonParser.parseString(response.body())
                .getAsJsonObject();

        assertEquals(expected, actual);
    }

    @Test
    void getMoviesByID_whenMovieNotFound_returns404ErrorBody() throws IOException, InterruptedException {
        JsonObject error = assertError(getMovieByID("999"), 404);

        assertEquals("фильм не найден", error.get("error").getAsString());
    }

    @Test
    void getMoviesByID_whenMovieIDIsNotNumber_returns400BadRequestErrorBody() throws IOException, InterruptedException {
        JsonObject error = assertError(getMovieByID("abc"), 400);

        assertEquals("некорректный ID", error.get("error").getAsString());
    }

    @Test
    void deleteMovies_whenMovieDeleted_returns204NoContent() throws IOException, InterruptedException {
        String firstMovieid = addMovieAndGetID("{\"title\":\"Interstellar\",\"year\":2014}");
        String  secondMovieID = addMovieAndGetID( "{\"title\":\"Inception\",\"year\":2010}");

        HttpResponse<String> response = deleteMovieByID(secondMovieID);

        assertEquals(204, response.statusCode());
        assertEquals("", response.body());

        assertEquals("application/json; charset=UTF-8",
                response.headers().firstValue("Content-Type").orElse(""));

        assertEquals(404, getMovieByID(secondMovieID).statusCode());
        assertEquals(200, getMovieByID(firstMovieid).statusCode());
    }

    @Test
    void deleteMovies_whenMovieNotFound_returns404NotFound() throws IOException, InterruptedException {
        JsonObject error = assertError(deleteMovieByID("999"), 404);

        assertEquals("фильм не найден", error.get("error").getAsString());
    }

    @Test
    void deleteMovies_whenIDInvalid_returns400BadRequest() throws IOException, InterruptedException {
        JsonObject error = assertError(deleteMovieByID("abc"), 400);

        assertEquals("некорректный ID", error.get("error").getAsString());
    }

    @Test
    void filterMovies_whenYearCorrect_returns200MoviesByYear() throws IOException, InterruptedException {
        addMovieAndGetID("{\"title\":\"Interstellar\",\"year\":2014}");
        addMovieAndGetID("{\"title\":\"Inception\",\"year\":2010}");
        addMovieAndGetID("{\"title\":\"Whiplash\",\"year\":2014}");

        HttpResponse<String> response = getMoviesByYear("2014");

        assertEquals(200, response.statusCode());
        assertEquals("application/json; charset=UTF-8",
                response.headers().firstValue("Content-Type").orElse(""));

        JsonArray movies = JsonParser.parseString(response.body()).getAsJsonArray();

        assertEquals(2, movies.size());
        assertEquals("Interstellar",
                movies.get(0).getAsJsonObject().get("title").getAsString());

        assertEquals("Whiplash",
                movies.get(1).getAsJsonObject().get("title").getAsString());
    }

    @Test
    void filterMovies_whenNoMovieMatches_return200EmptyArray() throws IOException, InterruptedException {
        addMovieAndGetID("{\"title\":\"Interstellar\",\"year\":2014}");

        HttpResponse<String> response = getMoviesByYear("2010");

        assertEquals(200, response.statusCode());

        JsonArray movies = JsonParser.parseString(response.body()).getAsJsonArray();

        assertEquals(0, movies.size());
    }

    @Test
    void filterMovies_whenYearNotCorrect_returns400BadRequest() throws IOException, InterruptedException {
        JsonObject error = assertError(getMoviesByYear("abc"), 400);
        assertEquals("некорректный параметр запроса - \"year\"" , error.get("error").getAsString());
    }
    
    @Test
    void deleteMovies_withoutID_returns405MethodNotAllowed() throws IOException, InterruptedException {
        addMovieAndGetID("{\"title\":\"Inception\",\"year\":2010}");

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .DELETE()
                .build();

        assertMethodNotAllowed(request, "GET, POST");
    }

}