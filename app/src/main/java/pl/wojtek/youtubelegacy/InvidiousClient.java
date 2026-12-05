package pl.wojtek.youtubelegacy;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

public final class InvidiousClient {
    // Official Invidious documentation currently lists these public instances.
    private static final String[] INSTANCES = new String[] {
            "https://yt.chocolatemoo53.com",
            "https://inv.nadeko.net",
            "https://invidious.nerdvpn.de",
            "https://invidious.tiekoetter.com"
    };
    private String preferredInstance;
    private final Tls12SocketFactory tlsSocketFactory;

    public InvidiousClient(Context context) {
        tlsSocketFactory = new Tls12SocketFactory(context.getApplicationContext());
    }

    public JSONArray search(String query, String type) throws Exception {
        return parseListResponse(request("/api/v1/search?q=" + encode(query)
                + "&type=" + encode(type) + "&region=PL&hl=pl"));
    }

    public JSONArray trending() throws Exception {
        return parseListResponse(request("/api/v1/trending?region=PL"));
    }

    public JSONArray channelVideos(String channelId) throws Exception {
        return parseListResponse(request("/api/v1/channels/" + encode(channelId)
                + "/videos?sort_by=newest&hl=pl"));
    }

    // Invidious instances normally return a JSON array. Some compatible
    // endpoints wrap the same list in an object such as {"videos":[...]}.
    // Accept both forms so the UI always receives the actual video entries.
    private static JSONArray parseListResponse(String body) throws Exception {
        String trimmed = body == null ? "" : body.trim();
        if (trimmed.startsWith("[")) return new JSONArray(trimmed);
        if (trimmed.startsWith("{")) {
            JSONObject object = new JSONObject(trimmed);
            String[] keys = new String[] {"videos", "items", "results", "data"};
            for (String key : keys) {
                Object value = object.opt(key);
                if (value instanceof JSONArray) return (JSONArray) value;
                if (value instanceof JSONObject) {
                    JSONObject nested = (JSONObject) value;
                    JSONArray nestedVideos = nested.optJSONArray("videos");
                    if (nestedVideos != null) return nestedVideos;
                    JSONArray nestedItems = nested.optJSONArray("items");
                    if (nestedItems != null) return nestedItems;
                }
            }
            throw new IOException("Serwer zwrócił JSON, ale nie znalazłem listy filmów.");
        }
        throw new IOException("Serwer zwrócił nieprawidłową odpowiedź zamiast listy filmów.");
    }

    public JSONObject videoDetails(String videoId) throws Exception {
        return new JSONObject(request("/api/v1/videos/" + encode(videoId) + "?hl=pl"));
    }

    public synchronized String getLastUsedInstance() {
        return preferredInstance == null ? "brak połączenia" : preferredInstance;
    }

    private String request(String path) throws Exception {
        Exception lastError = null;
        for (String instance : orderedInstances()) {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(instance + path).openConnection();
                if (connection instanceof javax.net.ssl.HttpsURLConnection) {
                    // Android 4.4 may default to TLS 1.0; current instances require TLS 1.2.
                    ((javax.net.ssl.HttpsURLConnection) connection)
                            .setSSLSocketFactory(tlsSocketFactory);
                }
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(7000);
                connection.setReadTimeout(12000);
                connection.setUseCaches(false);
                connection.setRequestProperty("Accept", "application/json");
                connection.setRequestProperty("User-Agent",
                        "YouTubeLegacyAndroid/0.1 (Android 4.4 compatible client)");
                int code = connection.getResponseCode();
                if (code != HttpURLConnection.HTTP_OK) {
                    throw new IOException("Serwer " + instance + " zwrócił HTTP " + code);
                }
                String body = readFully(connection.getInputStream());
                if (body == null || body.trim().isEmpty()) {
                    throw new IOException("Pusta odpowiedź serwera " + instance);
                }
                synchronized (this) {
                    preferredInstance = instance;
                }
                return body;
            } catch (Exception error) {
                lastError = error;
            } finally {
                if (connection != null) connection.disconnect();
            }
        }
        String reason = lastError == null ? "brak odpowiedzi" : lastError.getMessage();
        throw new IOException("Nie udało się połączyć z żadnym serwerem Invidious. "
                + "Sprawdź internet lub spróbuj później. Szczegóły: " + reason, lastError);
    }

    private synchronized List<String> orderedInstances() {
        List<String> ordered = new ArrayList<String>();
        if (preferredInstance != null) ordered.add(preferredInstance);
        for (String instance : INSTANCES) {
            if (!ordered.contains(instance)) ordered.add(instance);
        }
        return ordered;
    }

    private static String readFully(InputStream input) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(input, "UTF-8"));
        StringBuilder result = new StringBuilder();
        String line;
        try {
            while ((line = reader.readLine()) != null) result.append(line);
        } finally {
            reader.close();
        }
        return result.toString();
    }

    private static String encode(String value) throws Exception {
        return URLEncoder.encode(value, "UTF-8");
    }
}
