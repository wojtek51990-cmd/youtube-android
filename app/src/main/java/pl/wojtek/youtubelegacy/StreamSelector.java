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

        String selectedUrl = null;
        int selectedHeight = -1;
        String fallbackMp4Url = null;
        int fallbackMp4Height = Integer.MAX_VALUE;

        if (streams != null) {
            for (int i = 0; i < streams.length(); i++) {
                JSONObject stream = streams.optJSONObject(i);
                if (stream == null) continue;

                String url = stream.optString("url", "");
                String type = stream.optString("type", "").toLowerCase(Locale.US);
                if (!isHttpUrl(url) || !type.startsWith("video/mp4")) continue;

                // Android 4.4 is most reliable with a progressive H.264 + AAC MP4.
                // Reject streams explicitly marked as video-only or with unsupported codecs.
                if (type.contains("codecs=")) {
                    boolean hasH264 = type.contains("avc1");
                    boolean hasAac = type.contains("mp4a");
                    if (!hasH264 || !hasAac) continue;
                }

                int height = readHeight(stream);
                if (height <= 0) height = 360;
                if (height <= 480 && height > selectedHeight) {
                    selectedHeight = height;
                    selectedUrl = url;
                }
                if (height < fallbackMp4Height) {
                    fallbackMp4Height = height;
                    fallbackMp4Url = url;
                }
            }
        }

        if (selectedUrl != null) return selectedUrl;
        if (fallbackMp4Url != null) return fallbackMp4Url;

        // Some Invidious instances provide HLS but no progressive MP4.
        // Android's MediaPlayer on API 19 can play supported HLS playlists.
        String hlsUrl = details.optString("hlsUrl", "");
        if (isHttpUrl(hlsUrl)) return hlsUrl;

        return null;
    }

    private static boolean isHttpUrl(String url) {
        return url != null && (url.startsWith("https://") || url.startsWith("http://"));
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
