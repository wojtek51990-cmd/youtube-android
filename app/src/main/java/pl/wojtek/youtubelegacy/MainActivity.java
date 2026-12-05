package pl.wojtek.youtubelegacy;

import android.app.Activity;
import android.graphics.Color;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.VideoView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private InvidiousClient client;
    private EditText searchInput;
    private LinearLayout resultsContainer;
    private TextView statusText;
    private TextView nowPlayingText;
    private VideoView videoView;
    private Button searchButton;
    private String activeSearchType = "video";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        client = new InvidiousClient(this);
        buildInterface();
        showTrending();
    }

    private void buildInterface() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(245, 246, 248));
        root.setPadding(dp(10), dp(8), dp(10), dp(8));

        TextView heading = new TextView(this);
        heading.setText("YouTube Legacy");
        heading.setTextSize(23);
        heading.setTextColor(Color.rgb(32, 33, 36));
        heading.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(heading, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(38)));

        TextView description = new TextView(this);
        description.setText("Lekki odtwarzacz dla starszych tabletów");
        description.setTextSize(12);
        description.setTextColor(Color.DKGRAY);
        root.addView(description);

        searchInput = new EditText(this);
        searchInput.setSingleLine(true);
        searchInput.setTextSize(16);
        searchInput.setHint("Wpisz tytuł filmu lub wklej link YouTube");
        searchInput.setPadding(dp(9), 0, dp(9), 0);
        searchInput.setBackgroundColor(Color.WHITE);

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.addView(searchInput, new LinearLayout.LayoutParams(0, dp(48), 1f));
        searchButton = new Button(this);
        searchButton.setText("Szukaj");
        searchButton.setAllCaps(false);
        searchRow.addView(searchButton, new LinearLayout.LayoutParams(dp(92), dp(48)));
        root.addView(searchRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50)));

        LinearLayout filterRow = new LinearLayout(this);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        Button videosButton = createSmallButton("Filmy");
        Button channelsButton = createSmallButton("Kanały");
        Button trendingButton = createSmallButton("Popularne");
        filterRow.addView(videosButton, new LinearLayout.LayoutParams(0, dp(42), 1f));
        filterRow.addView(channelsButton, new LinearLayout.LayoutParams(0, dp(42), 1f));
        filterRow.addView(trendingButton, new LinearLayout.LayoutParams(0, dp(42), 1f));
        root.addView(filterRow);

        statusText = new TextView(this);
        statusText.setText("Łączenie z serwerem wideo…");
        statusText.setTextSize(12);
        statusText.setTextColor(Color.rgb(70, 70, 70));
        statusText.setPadding(dp(2), dp(5), dp(2), dp(5));
        root.addView(statusText);

        videoView = new VideoView(this);
        videoView.setBackgroundColor(Color.BLACK);
        root.addView(videoView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(205)));
        MediaController controls = new MediaController(this);
        controls.setAnchorView(videoView);
        videoView.setMediaController(controls);
        videoView.setOnErrorListener((mp, what, extra) -> {
            setStatus("Nie można odtworzyć tego strumienia. Spróbuj innego filmu.");
            return true;
        });

        nowPlayingText = new TextView(this);
        nowPlayingText.setText("Wybierz film z listy albo wpisz wyszukiwaną frazę.");
        nowPlayingText.setTextSize(13);
        nowPlayingText.setTextColor(Color.DKGRAY);
        nowPlayingText.setPadding(dp(2), dp(6), dp(2), dp(6));
        root.addView(nowPlayingText);

        ScrollView scroll = new ScrollView(this);
        resultsContainer = new LinearLayout(this);
        resultsContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(resultsContainer);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        searchButton.setOnClickListener(v -> searchFromInput("video"));
        videosButton.setOnClickListener(v -> searchFromInput("video"));
        channelsButton.setOnClickListener(v -> searchFromInput("channel"));
        trendingButton.setOnClickListener(v -> showTrending());
        searchInput.setOnEditorActionListener((view, actionId, event) -> {
            searchFromInput(activeSearchType);
            return true;
        });
        setContentView(root);
    }

    private Button createSmallButton(String title) {
        Button button = new Button(this);
        button.setText(title);
        button.setTextSize(13);
        button.setAllCaps(false);
        return button;
    }

    private void searchFromInput(String type) {
        String query = searchInput.getText().toString().trim();
        if (query.isEmpty()) {
            setStatus("Wpisz nazwę filmu, kanału lub wklej link YouTube.");
            return;
        }
        String videoId = extractVideoId(query);
        if (videoId != null) {
            playVideo(videoId, query);
            return;
        }
        activeSearchType = type;
        searchButton.setEnabled(false);
        setStatus("Szukam…");
        new AsyncTask<String, Void, JSONArray>() {
            private String errorMessage;
            @Override
            protected JSONArray doInBackground(String... values) {
                try {
                    return client.search(values[0], type);
                } catch (Exception error) {
                    errorMessage = error.getMessage();
                    return null;
                }
            }
            @Override
            protected void onPostExecute(JSONArray results) {
                searchButton.setEnabled(true);
                if (results == null) {
                    setStatus(errorMessage == null ? "Błąd wyszukiwania." : errorMessage);
                    return;
                }
                renderResults(results);
                setStatus("Wyniki: " + results.length() + "  •  " + client.getLastUsedInstance());
            }
        }.execute(query);
    }

    private void showTrending() {
        setStatus("Pobieram popularne filmy…");
        new AsyncTask<Void, Void, JSONArray>() {
            private String errorMessage;
            @Override
            protected JSONArray doInBackground(Void... unused) {
                try {
                    return client.trending();
                } catch (Exception error) {
                    errorMessage = error.getMessage();
                    return null;
                }
            }
            @Override
            protected void onPostExecute(JSONArray results) {
                if (results == null) {
                    setStatus(errorMessage == null ? "Nie udało się pobrać filmów." : errorMessage);
                    return;
                }
                activeSearchType = "video";
                renderResults(results);
                setStatus("Popularne w Polsce: " + results.length() + "  •  " + client.getLastUsedInstance());
            }
        }.execute();
    }

    private void loadChannel(final VideoItem channel) {
        setStatus("Pobieram filmy kanału: " + channel.title);
        new AsyncTask<Void, Void, JSONArray>() {
            private String errorMessage;
            @Override
            protected JSONArray doInBackground(Void... unused) {
                try {
                    return client.channelVideos(channel.id);
                } catch (Exception error) {
                    errorMessage = error.getMessage();
                    return null;
                }
            }
            @Override
            protected void onPostExecute(JSONArray results) {
                if (results == null) {
                    setStatus(errorMessage == null ? "Nie udało się pobrać kanału." : errorMessage);
                    return;
                }
                activeSearchType = "video";
                renderResults(results);
                setStatus("Kanał: " + channel.title + "  •  filmów: " + results.length());
            }
        }.execute();
    }

    private void playVideo(final String videoId, final String fallbackTitle) {
        setStatus("Pobieram dane filmu…");
        new AsyncTask<Void, Void, JSONObject>() {
            private String errorMessage;
            @Override
            protected JSONObject doInBackground(Void... unused) {
                try {
                    return client.videoDetails(videoId);
                } catch (Exception error) {
                    errorMessage = error.getMessage();
                    return null;
                }
            }
            @Override
            protected void onPostExecute(JSONObject details) {
                if (details == null) {
                    setStatus(errorMessage == null ? "Nie udało się otworzyć filmu." : errorMessage);
                    return;
                }
                String streamUrl = StreamSelector.chooseCompatibleUrl(details);
                if (streamUrl == null) {
                    setStatus("Serwer nie udostępnił zgodnego strumienia MP4 z dźwiękiem.");
                    return;
                }
                String title = details.optString("title", fallbackTitle);
                nowPlayingText.setText(title + "  •  " + details.optString("author", ""));
                videoView.setVideoURI(Uri.parse(streamUrl));
                videoView.requestFocus();
                videoView.start();
                setStatus("Odtwarzanie  •  " + client.getLastUsedInstance());
            }
        }.execute();
    }

    private void renderResults(JSONArray results) {
        resultsContainer.removeAllViews();
        if (results.length() == 0) {
            addMessage("Brak wyników. Spróbuj innej frazy.");
            return;
        }
        for (int i = 0; i < results.length(); i++) {
            JSONObject json = results.optJSONObject(i);
            final VideoItem item = VideoItem.fromJson(json);
            if (item == null || item.id.length() == 0) continue;
            if (!"video".equals(item.type) && !"channel".equals(item.type)) continue;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(10), dp(9), dp(10), dp(9));
            row.setBackgroundColor(Color.WHITE);
            row.setClickable(true);
            row.setFocusable(true);

            TextView title = new TextView(this);
            title.setText(item.title);
            title.setTextColor(Color.rgb(25, 25, 25));
            title.setTextSize(15);
            title.setMaxLines(2);
            row.addView(title);

            TextView subtitle = new TextView(this);
            subtitle.setText(item.getSubtitle());
            subtitle.setTextColor(Color.rgb(100, 100, 100));
            subtitle.setTextSize(12);
            row.addView(subtitle);

            row.setOnClickListener(v -> {
                if ("channel".equals(item.type)) loadChannel(item);
                else playVideo(item.id, item.title);
            });
            resultsContainer.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            View divider = new View(this);
            divider.setBackgroundColor(Color.rgb(225, 225, 225));
            resultsContainer.addView(divider, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));
        }
        if (resultsContainer.getChildCount() == 0) {
            addMessage("Serwer zwrócił wyniki, których aplikacja nie może wyświetlić.");
        }
    }

    private void addMessage(String message) {
        TextView text = new TextView(this);
        text.setText(message);
        text.setTextSize(14);
        text.setTextColor(Color.DKGRAY);
        text.setPadding(dp(10), dp(14), dp(10), dp(14));
        resultsContainer.addView(text);
    }

    private String extractVideoId(String input) {
        Pattern pattern = Pattern.compile("(?:v=|youtu\\.be/|shorts/|embed/)([A-Za-z0-9_-]{11})");
        Matcher matcher = pattern.matcher(input);
        if (matcher.find()) return matcher.group(1);
        return input.matches("[A-Za-z0-9_-]{11}") ? input : null;
    }

    private void setStatus(String message) {
        statusText.setText(message);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onPause() {
        if (videoView != null && videoView.isPlaying()) videoView.pause();
        super.onPause();
    }
}
