package pl.wojtek.youtubelegacy;

import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class VideoItemTest {
    @Test
    public void parsesVideoSearchResult() throws Exception {
        JSONObject json = new JSONObject("{\"type\":\"video\",\"videoId\":\"abcdefghijk\","
                + "\"title\":\"Testowy film\",\"author\":\"Kanał\",\"lengthSeconds\":125,"
                + "\"viewCountText\":\"1 tys. wyświetleń\"}");
        VideoItem item = VideoItem.fromJson(json);
        assertEquals("abcdefghijk", item.id);
        assertEquals("Testowy film", item.title);
        assertEquals("Kanał  •  2:05  •  1 tys. wyświetleń", item.getSubtitle());
    }

    @Test
    public void parsesChannelSearchResult() throws Exception {
        JSONObject json = new JSONObject("{\"type\":\"channel\",\"authorId\":\"UC12345\","
                + "\"author\":\"Kanał testowy\"}");
        VideoItem item = VideoItem.fromJson(json);
        assertEquals("UC12345", item.id);
        assertEquals("Kanał testowy", item.title);
        assertEquals("Kanał YouTube", item.getSubtitle());
    }
}
