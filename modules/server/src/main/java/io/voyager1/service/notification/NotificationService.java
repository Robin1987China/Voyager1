/*
 * Copyright (c) 2026 Voyager1
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.voyager1.service.notification;

import io.voyager1.core.entity.NotificationEntity;
import io.voyager1.core.repository.NotificationRepository;
import io.voyager1.model.PageResultDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * 站内通知服务：构建/部署/审批/升级等事件的通知落库与查询。
 *
 * @since 2026/10/31
 */
@Service
public class NotificationService {

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public NotificationEntity create(String userId, String type, String level, String title, String content, String link) {
        NotificationEntity entity = new NotificationEntity();
        entity.setId(UUID.randomUUID().toString());
        entity.setUserId(userId);
        entity.setType(type);
        entity.setLevel(level);
        entity.setTitle(title);
        entity.setContent(content);
        entity.setLink(link);
        entity.setReadFlag(0);
        entity.setCreatedAt(System.currentTimeMillis());
        return repository.save(entity);
    }

    public PageResultDto<NotificationEntity> page(String userId, int page, int pageSize, boolean unreadOnly) {
        PageRequest pageable = PageRequest.of(Math.max(0, page - 1), Math.min(Math.max(pageSize, 1), 100),
            Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<NotificationEntity> result = unreadOnly
            ? repository.findByUserIdAndReadFlagOrderByCreatedAtDesc(userId, 0, pageable)
            : repository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        PageResultDto<NotificationEntity> dto = new PageResultDto<>(page, pageSize, (int) result.getTotalElements());
        dto.setResult(result.getContent());
        return dto;
    }

    public long unreadCount(String userId) {
        return repository.countByUserIdAndReadFlag(userId, 0);
    }

    @Transactional
    public int markRead(String userId, List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        List<NotificationEntity> list = repository.findAllById(ids);
        int changed = 0;
        for (NotificationEntity entity : list) {
            if (userId != null && !userId.equals(entity.getUserId())) {
                continue;
            }
            if (entity.getReadFlag() == null || entity.getReadFlag() == 0) {
                entity.setReadFlag(1);
                changed++;
            }
        }
        repository.saveAll(list);
        return changed;
    }

    @Transactional
    public int markAllRead(String userId) {
        Page<NotificationEntity> unread = repository.findByUserIdAndReadFlagOrderByCreatedAtDesc(
            userId, 0, PageRequest.of(0, 200));
        for (NotificationEntity entity : unread.getContent()) {
            entity.setReadFlag(1);
        }
        repository.saveAll(unread.getContent());
        return unread.getNumberOfElements();
    }
}
