package ru.practicum.moviehub.http;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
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

        if(!method.equals("GET")){
            ex.getResponseHeaders().set("Allow", "GET");
            sendJson(ex, 405, gson.toJson(Map.of("error", "Метод не поддерживается")));
            return;
        }

        String json = gson.toJson(store.getAll());
        sendJson(ex, 200, json);
    }
}
