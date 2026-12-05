package pl.wojtek.youtubelegacy;

import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class StreamSelectorTest {
    @Test
    public void prefersHighestCompatibleQualityAtOrBelow480p() throws Exception {
        JSONObject details = new JSONObject("{\"formatStreams\":["
                + "{\"url\":\"https://video.example/720.mp4\",\"type\":\"video/mp4; codecs=\\\"avc1.42001E, mp4a.40.2\\\"\",\"qualityLabel\":\"720p\",\"resolution\":\"1280x720\"},"
                + "{\"url\":\"https://video.example/360.mp4\",\"type\":\"video/mp4; codecs=\\\"avc1.42001E, mp4a.40.2\\\"\",\"qualityLabel\":\"360p\",\"resolution\":\"640x360\"},"
                + "{\"url\":\"https://video.example/240.mp4\",\"type\":\"video/mp4; codecs=\\\"avc1.42001E, mp4a.40.2\\\"\",\"qualityLabel\":\"240p\",\"resolution\":\"426x240\"}"
                + "]}");
        assertEquals("https://video.example/360.mp4", StreamSelector.chooseCompatibleUrl(details));
    }

    @Test
    public void rejectsAdaptiveVideoWithoutCombinedAudio() throws Exception {
        JSONObject details = new JSONObject("{\"formatStreams\":["
                + "{\"url\":\"https://video.example/video-only.mp4\",\"type\":\"video/mp4; codecs=\\\"avc1.42001E\\\"\",\"qualityLabel\":\"360p\"}"
                + "]}");
        assertNull(StreamSelector.chooseCompatibleUrl(details));
    }

    @Test
    public void rejectsNonHttpStreamUrls() throws Exception {
        JSONObject details = new JSONObject("{\"formatStreams\":["
                + "{\"url\":\"javascript:alert(1)\",\"type\":\"video/mp4\",\"qualityLabel\":\"360p\"}"
                + "]}");
        assertNull(StreamSelector.chooseCompatibleUrl(details));
    }

    @Test
    public void returnsNullWhenNoProgressiveMp4Exists() throws Exception {
        JSONObject details = new JSONObject("{\"adaptiveFormats\":["
                + "{\"url\":\"https://video.example/audio.m4a\",\"type\":\"audio/mp4\"}"
                + "]}");
        assertNull(StreamSelector.chooseCompatibleUrl(details));
    }
}
