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
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 通知服务测试：落库字段、按用户已读隔离。
 *
 * @since 2026/10/31
 */
public class NotificationServiceTest {

    private final NotificationRepository repository = Mockito.mock(NotificationRepository.class);
    private final NotificationService service = new NotificationService(repository);

    @Test
    public void createFillsDefaults() {
        Mockito.when(repository.save(Mockito.any())).thenAnswer(invocation -> invocation.getArgument(0));
        NotificationEntity entity = service.create("u1", "UPGRADE", "SUCCESS", "升级完成", "2/2 成功", "/system/upgrade");
        assertNotNull(entity.getId());
        assertEquals("u1", entity.getUserId());
        assertEquals(0, entity.getReadFlag());
        assertNotNull(entity.getCreatedAt());
    }

    @Test
    public void markReadSkipsOtherUsers() {
        NotificationEntity mine = new NotificationEntity();
        mine.setId("n1");
        mine.setUserId("u1");
        mine.setReadFlag(0);
        NotificationEntity other = new NotificationEntity();
        other.setId("n2");
        other.setUserId("u2");
        other.setReadFlag(0);
        List<NotificationEntity> list = Arrays.asList(mine, other);
        Mockito.when(repository.findAllById(Mockito.anyCollection())).thenReturn(list);

        int changed = service.markRead("u1", Arrays.asList("n1", "n2"));
        assertEquals(1, changed);
        assertEquals(1, mine.getReadFlag());
        assertEquals(0, other.getReadFlag());
    }
}
