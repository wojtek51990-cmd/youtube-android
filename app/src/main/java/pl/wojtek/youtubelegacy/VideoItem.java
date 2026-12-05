package pl.wojtek.youtubelegacy;

import org.json.JSONArray;
import org.json.JSONObject;

public final class VideoItem {
    public final String id;
    public final String title;
    public final String author;
    public final String type;
    public final String thumbnailUrl;
    public final int lengthSeconds;
    public final String viewCountText;

    private VideoItem(String id, String title, String author, String type,
                      String thumbnailUrl, int lengthSeconds, String viewCountText) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.type = type;
        this.thumbnailUrl = thumbnailUrl;
        this.lengthSeconds = lengthSeconds;
        this.viewCountText = viewCountText;
    }

    public static VideoItem fromJson(JSONObject json) {
        if (json == null) return null;
        String type = json.optString("type", "video");
        boolean channel = "channel".equals(type);
        String id = channel ? json.optString("authorId", "") : json.optString("videoId", "");
        String title = channel
                ? json.optString("author", json.optString("title", "Kanał"))
                : json.optString("title", "Film bez tytułu");
        String author = channel ? "" : json.optString("author", "");
        String thumbnail = "";
        JSONArray thumbnails = json.optJSONArray(channel ? "authorThumbnails" : "videoThumbnails");
        if (thumbnails != null) {
            for (int i = thumbnails.length() - 1; i >= 0; i--) {
                JSONObject image = thumbnails.optJSONObject(i);
                if (image != null) {
                    String candidate = image.optString("url", "");
                    if (candidate.startsWith("https://") || candidate.startsWith("http://")) {
                        thumbnail = candidate;
                        break;
                    }
                }
            }
        }
        return new VideoItem(id, title, author, type, thumbnail,
                json.optInt("lengthSeconds", 0), json.optString("viewCountText", ""));
    }

    public String getSubtitle() {
        if ("channel".equals(type)) return "Kanał YouTube";
        StringBuilder text = new StringBuilder();
        if (!author.isEmpty()) text.append(author);
        if (lengthSeconds > 0) {
            if (text.length() > 0) text.append("  •  ");
            text.append(formatDuration(lengthSeconds));
        }
        if (!viewCountText.isEmpty()) {
            if (text.length() > 0) text.append("  •  ");
            text.append(viewCountText);
        }
        return text.length() == 0 ? "Film" : text.toString();
    }

    private static String formatDuration(int seconds) {
        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        int remaining = seconds % 60;
        if (hours > 0) return String.format("%d:%02d:%02d", hours, minutes, remaining);
        return String.format("%d:%02d", minutes, remaining);
    }
}
