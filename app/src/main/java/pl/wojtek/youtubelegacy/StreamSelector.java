package pl.wojtek.youtubelegacy;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class StreamSelector {
    private static final Pattern HEIGHT_PATTERN = Pattern.compile("(\\d{2,4})p", Pattern.CASE_INSENSITIVE);
    private StreamSelector() { }

    public static String chooseCompatibleUrl(JSONObject details) {
        if (details == null) return null;
        JSONArray streams = details.optJSONArray("formatStreams");
        if (streams == null || streams.length() == 0) return null;

        String selectedUrl = null;
        int selectedScore = Integer.MIN_VALUE;
        String highResolutionUrl = null;
        int lowestHighResolutionScore = Integer.MAX_VALUE;

        for (int i = 0; i < streams.length(); i++) {
            JSONObject stream = streams.optJSONObject(i);
            if (stream == null) continue;
            String url = stream.optString("url", "");
            String type = stream.optString("type", "").toLowerCase(Locale.US);
            if (!(url.startsWith("https://") || url.startsWith("http://"))) continue;
            if (!type.startsWith("video/mp4")) continue;
            if (type.contains("codecs=") && (!type.contains("avc1") || !type.contains("mp4a"))) continue;

            int height = readHeight(stream);
            if (height <= 0) height = 360;
            if (height <= 480) {
                if (height > selectedScore) {
                    selectedScore = height;
                    selectedUrl = url;
                }
            } else if (height < lowestHighResolutionScore) {
                lowestHighResolutionScore = height;
                highResolutionUrl = url;
            }
        }
        return selectedUrl != null ? selectedUrl : highResolutionUrl;
    }

    private static int readHeight(JSONObject stream) {
        String resolution = stream.optString("resolution", "");
        int x = resolution.indexOf('x');
        if (x >= 0 && x < resolution.length() - 1) {
            try {
                return Integer.parseInt(resolution.substring(x + 1));
            } catch (NumberFormatException ignored) {
                // Use qualityLabel as a fallback.
            }
        }
        Matcher matcher = HEIGHT_PATTERN.matcher(stream.optString("qualityLabel", ""));
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }
}
