package com.vsaas.media.controller;

import com.vsaas.common.core.BusinessException;
import com.vsaas.common.core.Result;
import com.vsaas.common.security.RequireRole;
import com.vsaas.common.tenant.TenantContext;
import com.vsaas.media.service.StreamService;
import com.vsaas.common.security.PlayTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
public class StreamController {

    private final StreamService streamService;
    private final PlayTokenService playTokenService;

    @GetMapping("/play/{streamKey}")
    public Result<Map<String, String>> getPlayUrls(@PathVariable String streamKey) {
        requireOwnStream(requireTenant(), streamKey);
        return Result.success(playTokenService.appendToken(streamService.buildPlayUrls(streamKey), streamKey));
    }

    @GetMapping("/play/channel/{channelId}")
    public Result<Map<String, String>> getPlayUrlsByChannel(@PathVariable Long channelId) {
        Long tenantId = requireTenant();
        String streamKey = tenantId + "_" + channelId;
        Map<String, String> urls = playTokenService.appendToken(streamService.buildPlayUrls(streamKey), streamKey);
        urls.put("streamKey", streamKey);
        return Result.success(urls);
    }

    @RequireRole({"TENANT_ADMIN", "OPERATOR"})
    @GetMapping("/publish/{streamKey}")
    public Result<String> getPublishUrl(@PathVariable String streamKey) {
        requireOwnStream(requireTenant(), streamKey);
        return Result.success(playTokenService.appendPublishToken(streamService.buildPublishUrl(streamKey), streamKey));
    }

    @RequireRole({"TENANT_ADMIN", "OPERATOR"})
    @GetMapping("/publish/channel/{channelId}")
    public Result<Map<String, String>> getPublishByChannel(@PathVariable Long channelId) {
        Long tenantId = requireTenant();
        String streamKey = tenantId + "_" + channelId;
        return Result.success(Map.of(
                "streamKey", streamKey,
                "rtmp", playTokenService.appendPublishToken(streamService.buildPublishUrl(streamKey), streamKey)
        ));
    }

    /** streamKey 必须带有本租户前缀（"{tenantId}_..." 或 "gb_{tenantId}_..."），否则可为任意租户的流签发令牌 */
    private static void requireOwnStream(Long tenantId, String streamKey) {
        boolean ok = streamKey != null && (streamKey.startsWith(tenantId + "_") || streamKey.startsWith("gb_" + tenantId + "_"))
                && streamKey.matches("[A-Za-z0-9_\\-]+");
        if (!ok) {
            throw new BusinessException(403, "无权访问该流");
        }
    }

    private Long requireTenant() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new BusinessException(401, "租户信息缺失");
        }
        return tenantId;
    }
}
