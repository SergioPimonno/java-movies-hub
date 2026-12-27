package ru.practicum.moviehub.http;

import com.google.gson.*;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.xml.sax.ErrorHandler;
import ru.practicum.moviehub.api.ErrorResponse;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MoviesHandler extends BaseHttpHandler {
    private final MoviesStore store;
    private final Gson gson = new Gson();

    public MoviesHandler(MoviesStore store) {
        this.store = store;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();

        if(!path.equals("/movies")){
            sendJson(ex, 404, gson.toJson(Map.of("error", "Путь не найден")));
            return;
        }
        switch(method){
            case "GET":
                handleGetMovies(ex);
                break;
            case "POST":
                handlePostMovie(ex);
                break;
            case "DELETE":
            default:
                ex.getResponseHeaders().set("Allow", "GET, POST");
                sendJson(ex, 405, gson.toJson(Map.of("error", "Метод не поддерживается")));
        }


    }

    private void handleGetMovies(HttpExchange ex) throws IOException {
        String json = gson.toJson(store.getAll());
        sendJson(ex, 200, json);
    }


    private void handlePostMovie(HttpExchange ex) throws IOException {
        String contentType = ex.getRequestHeaders().getFirst("Content-Type");

        if(contentType == null ||
            !contentType.split(";", 2)[0].trim().equalsIgnoreCase("application/json")){
            ErrorResponse error = new ErrorResponse("ожидается application/json");
            sendJson(ex, 415, gson.toJson(error));
            return;
        }

        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        JsonObject json;
        try{
            json = parseMovie(body);
        } catch (IOException | JsonParseException | NumberFormatException e) {
            ErrorResponse error = new ErrorResponse("некорректный json");
            sendJson(ex, 400, gson.toJson(error));
            return;
        }

        List<String> errors = validateMovie(json);

        if(!errors.isEmpty()){
            ErrorResponse error = new ErrorResponse("ошибка валидации", errors);
            sendJson(ex, 422, gson.toJson(error));
            return;
        }

        String title = json.get("title").getAsString();
        int year = json.get("year").getAsInt();

        Movie movie = store.add(title, year);
        sendJson(ex, 201, gson.toJson(movie));
    }

    private List<String> validateMovie(JsonObject json){
        List<String> errors = new ArrayList<>();
        JsonElement title = json.get("title");
        JsonElement year = json.get("year");

        if(title == null || !title.isJsonPrimitive() || !title.getAsJsonPrimitive().isString()){
            errors.add("название должно быть строкой");
        } else if (title.getAsString().isBlank()) {
            errors.add("название не должно быть пустым");
        } else if (title.getAsString().length() > 100) {
            errors.add("длина названия не должна превышать 100 символов");

        }

        int maxValidYear = Year.now().getValue() + 1;

        if(year == null || !year.isJsonPrimitive() || !year.getAsJsonPrimitive().isNumber() ||
                !year.getAsString().matches("[0-9]{4}")){
            errors.add("год должен быть целым четырехзначным числом");
        } else if (year.getAsInt() < 1888 || year.getAsInt() > maxValidYear) {
            errors.add("год должен быть между 1888 и " + maxValidYear);
        }

        return errors;
    }

    private JsonObject parseMovie(String body) throws IOException {
        try(JsonReader reader = new JsonReader(new StringReader(body))){
            JsonElement element = gson.getAdapter(JsonElement.class).read(reader);

            if(!element.isJsonObject() || reader.peek() != JsonToken.END_DOCUMENT){
                throw new JsonParseException("Ожидался один JSON объект");
            }
            return element.getAsJsonObject();
        }
    }
}
