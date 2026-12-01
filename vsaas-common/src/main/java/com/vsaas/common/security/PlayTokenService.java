package com.vsaas.common.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/** 播放/推流令牌，令牌绑定具体 streamKey 与用途。 */
@Component
public class PlayTokenService {

    static final String PURPOSE_PLAY = "play";
    static final String PURPOSE_PUBLISH = "publish";

    private final SignedTokenService tokens;
    private final long playExpireSeconds;
    private final long publishExpireSeconds;

    public PlayTokenService(SignedTokenService tokens,
                            @Value("${vsaas.play.expire-seconds:3600}") long playExpireSeconds,
                            @Value("${vsaas.publish.expire-seconds:86400}") long publishExpireSeconds) {
        this.tokens = tokens;
        this.playExpireSeconds = playExpireSeconds;
        this.publishExpireSeconds = publishExpireSeconds;
    }

    public String signPlay(String streamKey) {
        return tokens.sign(PURPOSE_PLAY, streamKey, playExpireSeconds);
    }

    public String signPublish(String streamKey) {
        return tokens.sign(PURPOSE_PUBLISH, streamKey, publishExpireSeconds);
    }

    public boolean verifyPlay(String streamKey, String token) {
        return tokens.verify(PURPOSE_PLAY, token).map(streamKey::equals).orElse(false);
    }

    public boolean verifyPublish(String streamKey, String token) {
        return tokens.verify(PURPOSE_PUBLISH, token).map(streamKey::equals).orElse(false);
    }

    public Map<String, String> appendToken(Map<String, String> urls, String streamKey) {
        String token = signPlay(streamKey);
        Map<String, String> out = new HashMap<>(urls);
        out.put("token", token);
        out.put("expireSeconds", String.valueOf(playExpireSeconds));
        for (String k : new String[]{"flv", "hls", "webrtc"}) {
            String u = out.get(k);
            if (u != null) {
                out.put(k, u + (u.contains("?") ? "&" : "?") + "token=" + token);
            }
        }
        return out;
    }

    public String appendPublishToken(String publishUrl, String streamKey) {
        return publishUrl + (publishUrl.contains("?") ? "&" : "?") + "token=" + signPublish(streamKey);
    }
}
