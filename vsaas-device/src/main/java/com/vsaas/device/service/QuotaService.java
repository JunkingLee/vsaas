package com.vsaas.device.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vsaas.common.core.BusinessException;
import com.vsaas.device.entity.DeviceChannel;
import com.vsaas.device.entity.DeviceInfo;
import com.vsaas.device.mapper.DeviceChannelMapper;
import com.vsaas.device.mapper.DeviceInfoMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuotaService {

    private final DeviceInfoMapper deviceInfoMapper;
    private final DeviceChannelMapper channelMapper;
    private final JdbcTemplate jdbcTemplate;

    /** 租户尚未绑定套餐时使用的兜底路数。生产环境建议设为 0，由开通流程强制绑定套餐。 */
    @Value("${vsaas.device.default-max-channels:100}")
    private int defaultMaxChannels;

    @Value("${vsaas.billing.overdue-days:15}")
    private int overdueDays;

    public void checkCanAddDevice(Long tenantId) {
        checkNotInArrears(tenantId);
        int maxChannels = resolveMaxChannels(tenantId);
        long current = channelMapper.selectCount(
                new LambdaQueryWrapper<DeviceChannel>().eq(DeviceChannel::getTenantId, tenantId));
        long devices = deviceInfoMapper.selectCount(
                new LambdaQueryWrapper<DeviceInfo>().eq(DeviceInfo::getTenantId, tenantId));
        if (current >= maxChannels || devices >= maxChannels) {
            throw new BusinessException(403, "已达租户最大路数配额: " + maxChannels);
        }
    }

    public void checkCanAddChannel(Long tenantId) {
        checkNotInArrears(tenantId);
        int maxChannels = resolveMaxChannels(tenantId);
        long current = channelMapper.selectCount(
                new LambdaQueryWrapper<DeviceChannel>().eq(DeviceChannel::getTenantId, tenantId));
        if (current >= maxChannels) {
            throw new BusinessException(403, "已达租户最大路数配额: " + maxChannels);
        }
    }

    /**
     * 查询失败必须 fail-closed：原来的 catch-and-default 会在数据库抖动时
     * 把任何租户都当成"配额充足"，等于配额与欠费管控整体失效。
     */
    private int resolveMaxChannels(Long tenantId) {
        try {
            Integer max = jdbcTemplate.query(
                    """
                    SELECT p.max_channels FROM billing_tenant_package tp
                    JOIN billing_package p ON p.id = tp.package_id
                    WHERE tp.tenant_id = ? AND tp.status = 1
                    ORDER BY tp.id DESC LIMIT 1
                    """,
                    rs -> rs.next() ? rs.getInt(1) : null,
                    tenantId
            );
            if (max != null && max > 0) {
                return max;
            }
        } catch (Exception e) {
            log.error("查询租户配额失败 tenantId={}", tenantId, e);
            throw new BusinessException(503, "配额查询失败，请稍后重试");
        }
        log.warn("租户 {} 未绑定有效套餐，使用兜底路数 {}", tenantId, defaultMaxChannels);
        return defaultMaxChannels;
    }

    private void checkNotInArrears(Long tenantId) {
        try {
            Integer cnt = jdbcTemplate.query(
                    """
                    SELECT COUNT(*) FROM billing_bill
                    WHERE tenant_id = ? AND status = 0
                      AND created_at < NOW() - (? || ' days')::interval
                    """,
                    rs -> rs.next() ? rs.getInt(1) : 0,
                    tenantId, overdueDays
            );
            if (cnt != null && cnt > 0) {
                throw new BusinessException(402, "账户存在逾期未付账单，请先结清后再新增设备/通道");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("查询租户欠费状态失败 tenantId={}", tenantId, e);
            throw new BusinessException(503, "欠费状态查询失败，请稍后重试");
        }
    }
}
