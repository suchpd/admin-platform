package com.company.admin.collab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.collab.domain.BizNotification;
import com.company.admin.collab.dto.CollabDto;
import com.company.admin.collab.mapper.BizNotificationMapper;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.framework.security.LoginHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 站内通知服务。
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final BizNotificationMapper notificationMapper;

    public void send(Long userId, String title, String content, String type, String bizType, Long bizId, String link) {
        if (userId == null) {
            return;
        }
        BizNotification n = new BizNotification();
        n.setUserId(userId);
        n.setTitle(title);
        n.setContent(content);
        n.setType(StringUtils.hasText(type) ? type : "SYSTEM");
        n.setBizType(bizType);
        n.setBizId(bizId);
        n.setLink(link);
        n.setIsRead(0);
        n.setDelFlag(0);
        notificationMapper.insert(n);
    }

    public void sendToUsers(List<Long> userIds, String title, String content, String type, String bizType, Long bizId, String link) {
        if (userIds == null) {
            return;
        }
        userIds.stream().filter(Objects::nonNull).distinct().forEach(uid ->
                send(uid, title, content, type, bizType, bizId, link));
    }

    public PageResult<BizNotification> myPage(CollabDto.NotificationQuery query) {
        Long userId = LoginHelper.getUserId();
        Page<BizNotification> page = new Page<>(query.getPageNum(), query.getPageSize());
        IPage<BizNotification> result = notificationMapper.selectPage(page, new LambdaQueryWrapper<BizNotification>()
                .eq(BizNotification::getUserId, userId)
                .eq(query.getIsRead() != null, BizNotification::getIsRead, query.getIsRead())
                .eq(StringUtils.hasText(query.getType()), BizNotification::getType, query.getType())
                .orderByDesc(BizNotification::getId));
        return PageResult.of(result.getRecords(), result.getTotal());
    }

    public long unreadCount() {
        Long userId = LoginHelper.getUserId();
        if (userId == null) {
            return 0;
        }
        return notificationMapper.selectCount(new LambdaQueryWrapper<BizNotification>()
                .eq(BizNotification::getUserId, userId)
                .eq(BizNotification::getIsRead, 0));
    }

    public void markRead(Long id) {
        Long userId = LoginHelper.getUserId();
        BizNotification n = notificationMapper.selectById(id);
        BizException.notNull(n, ResultCode.DATA_NOT_EXIST);
        if (!Objects.equals(n.getUserId(), userId)) {
            throw new BizException(ResultCode.DATA_SCOPE_DENIED);
        }
        if (n.getIsRead() != null && n.getIsRead() == 1) {
            return;
        }
        notificationMapper.update(null, new LambdaUpdateWrapper<BizNotification>()
                .eq(BizNotification::getId, id)
                .set(BizNotification::getIsRead, 1)
                .set(BizNotification::getReadTime, LocalDateTime.now()));
    }

    public void markAllRead() {
        Long userId = LoginHelper.getUserId();
        if (userId == null) {
            return;
        }
        notificationMapper.update(null, new LambdaUpdateWrapper<BizNotification>()
                .eq(BizNotification::getUserId, userId)
                .eq(BizNotification::getIsRead, 0)
                .set(BizNotification::getIsRead, 1)
                .set(BizNotification::getReadTime, LocalDateTime.now()));
    }

    public void delete(Long id) {
        BizNotification n = notificationMapper.selectById(id);
        BizException.notNull(n, ResultCode.DATA_NOT_EXIST);
        if (!Objects.equals(n.getUserId(), LoginHelper.getUserId()) && !LoginHelper.isAdmin()) {
            throw new BizException(ResultCode.DATA_SCOPE_DENIED);
        }
        notificationMapper.deleteById(id);
    }
}