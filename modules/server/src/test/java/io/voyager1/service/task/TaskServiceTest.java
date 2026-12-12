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

package io.voyager1.service.task;

import io.voyager1.core.entity.AsyncTaskEntity;
import io.voyager1.core.repository.AsyncTaskRepository;
import io.voyager1.core.repository.AsyncTaskStepRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 任务状态机测试：创建、取消、完成、幂等。
 *
 * @since 2026/10/31
 */
public class TaskServiceTest {

    private final AsyncTaskRepository taskRepository = Mockito.mock(AsyncTaskRepository.class);
    private final AsyncTaskStepRepository stepRepository = Mockito.mock(AsyncTaskStepRepository.class);
    private final TaskEventBus eventBus = Mockito.mock(TaskEventBus.class);
    private final TaskService service = new TaskService(taskRepository, stepRepository, eventBus);

    private void stubSave() {
        Mockito.when(taskRepository.save(Mockito.any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    public void createStartsAsPending() {
        stubSave();
        AsyncTaskEntity task = service.create(TaskService.TYPE_UPGRADE, "升级 2 个节点", "{}", "admin", "default");
        assertNotNull(task.getId());
        assertEquals(TaskService.STATUS_PENDING, task.getStatus());
        assertEquals(0, task.getProgress());
        Mockito.verify(eventBus).publish(task.getId(), task);
    }

    @Test
    public void startMovesToRunningOnce() {
        stubSave();
        AsyncTaskEntity task = service.create(TaskService.TYPE_UPGRADE, "升级", null, "admin", "default");
        Mockito.when(taskRepository.findById(task.getId())).thenReturn(Optional.of(task));

        service.start(task.getId());
        assertEquals(TaskService.STATUS_RUNNING, task.getStatus());

        service.start(task.getId());
        assertEquals(TaskService.STATUS_RUNNING, task.getStatus());
    }

    @Test
    public void cancelPendingIsImmediate() {
        stubSave();
        AsyncTaskEntity task = service.create(TaskService.TYPE_UPGRADE, "升级", null, "admin", "default");
        Mockito.when(taskRepository.findById(task.getId())).thenReturn(Optional.of(task));

        assertTrue(service.requestCancel(task.getId()));
        assertEquals(TaskService.STATUS_CANCELED, task.getStatus());
    }

    @Test
    public void cancelRunningIsCooperative() {
        stubSave();
        AsyncTaskEntity task = service.create(TaskService.TYPE_UPGRADE, "升级", null, "admin", "default");
        task.setStatus(TaskService.STATUS_RUNNING);
        Mockito.when(taskRepository.findById(task.getId())).thenReturn(Optional.of(task));

        assertTrue(service.requestCancel(task.getId()));
        assertEquals(TaskService.STATUS_CANCELING, task.getStatus());
        assertTrue(service.isCancelRequested(task.getId()));
    }

    @Test
    public void cancelFinishedTaskIsRejected() {
        stubSave();
        AsyncTaskEntity task = service.create(TaskService.TYPE_UPGRADE, "升级", null, "admin", "default");
        task.setStatus(TaskService.STATUS_SUCCEEDED);
        Mockito.when(taskRepository.findById(task.getId())).thenReturn(Optional.of(task));

        assertFalse(service.requestCancel(task.getId()));
        assertEquals(TaskService.STATUS_SUCCEEDED, task.getStatus());
    }

    @Test
    public void succeedSetsProgressAndResult() {
        stubSave();
        AsyncTaskEntity task = service.create(TaskService.TYPE_UPGRADE, "升级", null, "admin", "default");
        Mockito.when(taskRepository.findById(task.getId())).thenReturn(Optional.of(task));

        service.succeed(task.getId(), "{\"ok\":2}");
        assertEquals(TaskService.STATUS_SUCCEEDED, task.getStatus());
        assertEquals(100, task.getProgress());
        assertEquals("{\"ok\":2}", task.getResult());
    }
}
