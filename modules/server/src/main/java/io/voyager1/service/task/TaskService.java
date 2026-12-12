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
import io.voyager1.core.entity.AsyncTaskStepEntity;
import io.voyager1.core.repository.AsyncTaskRepository;
import io.voyager1.core.repository.AsyncTaskStepRepository;
import io.voyager1.model.PageResultDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * 异步任务服务：统一的任务生命周期与步骤记录。
 *
 * <p>状态机：PENDING → RUNNING → SUCCEEDED / FAILED；取消为协作式：
 * RUNNING → CANCELING → CANCELED，由执行方在步骤间检查 {@link #isCancelRequested(String)}。</p>
 *
 * @since 2026/10/31
 */
@Service
@Slf4j
public class TaskService {

    public static final String TYPE_UPGRADE = "UPGRADE";
    public static final String TYPE_DEPLOY = "DEPLOY";
    public static final String TYPE_K8S = "K8S";

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_RUNNING = "RUNNING";
    public static final String STATUS_CANCELING = "CANCELING";
    public static final String STATUS_SUCCEEDED = "SUCCEEDED";
    public static final String STATUS_FAILED = "FAILED";
    public static final String STATUS_CANCELED = "CANCELED";

    private final AsyncTaskRepository taskRepository;
    private final AsyncTaskStepRepository stepRepository;
    private final TaskEventBus eventBus;

    public TaskService(AsyncTaskRepository taskRepository, AsyncTaskStepRepository stepRepository, TaskEventBus eventBus) {
        this.taskRepository = taskRepository;
        this.stepRepository = stepRepository;
        this.eventBus = eventBus;
    }

    @Transactional
    public AsyncTaskEntity create(String type, String title, String payload, String operator, String workspaceId) {
        long now = System.currentTimeMillis();
        AsyncTaskEntity entity = new AsyncTaskEntity();
        entity.setId(UUID.randomUUID().toString());
        entity.setType(type);
        entity.setTitle(title);
        entity.setStatus(STATUS_PENDING);
        entity.setProgress(0);
        entity.setPayload(payload);
        entity.setOperator(operator);
        entity.setWorkspaceId(workspaceId);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        AsyncTaskEntity saved = taskRepository.save(entity);
        publish(saved);
        return saved;
    }

    @Transactional
    public AsyncTaskEntity start(String taskId) {
        AsyncTaskEntity task = require(taskId);
        if (!STATUS_PENDING.equals(task.getStatus())) {
            return task;
        }
        task.setStatus(STATUS_RUNNING);
        task.setUpdatedAt(System.currentTimeMillis());
        AsyncTaskEntity saved = taskRepository.save(task);
        publish(saved);
        return saved;
    }

    @Transactional
    public AsyncTaskStepEntity addStep(String taskId, String name) {
        long now = System.currentTimeMillis();
        List<AsyncTaskStepEntity> steps = stepRepository.findByTaskIdOrderBySeqAsc(taskId);
        AsyncTaskStepEntity step = new AsyncTaskStepEntity();
        step.setId(UUID.randomUUID().toString());
        step.setTaskId(taskId);
        step.setSeq(steps.size() + 1);
        step.setName(name);
        step.setStatus(STATUS_RUNNING);
        step.setStartedAt(now);
        AsyncTaskStepEntity saved = stepRepository.save(step);
        publish(require(taskId));
        return saved;
    }

    @Transactional
    public void finishStep(String stepId, String status, String message) {
        AsyncTaskStepEntity step = stepRepository.findById(stepId).orElse(null);
        if (step == null) {
            return;
        }
        step.setStatus(status);
        step.setMessage(message);
        step.setEndedAt(System.currentTimeMillis());
        stepRepository.save(step);
        publish(require(step.getTaskId()));
    }

    @Transactional
    public void progress(String taskId, int progress) {
        AsyncTaskEntity task = require(taskId);
        task.setProgress(Math.max(0, Math.min(100, progress)));
        task.setUpdatedAt(System.currentTimeMillis());
        publish(taskRepository.save(task));
    }

    @Transactional
    public void succeed(String taskId, String result) {
        AsyncTaskEntity task = require(taskId);
        task.setStatus(STATUS_SUCCEEDED);
        task.setProgress(100);
        task.setResult(result);
        task.setUpdatedAt(System.currentTimeMillis());
        publish(taskRepository.save(task));
    }

    @Transactional
    public void fail(String taskId, String error) {
        AsyncTaskEntity task = require(taskId);
        task.setStatus(STATUS_FAILED);
        task.setError(error);
        task.setUpdatedAt(System.currentTimeMillis());
        publish(taskRepository.save(task));
    }

    /**
     * 请求取消：PENDING 直接取消；RUNNING 置为 CANCELING 由执行方协作退出。
     *
     * @return true 表示取消请求已接受
     */
    @Transactional
    public boolean requestCancel(String taskId) {
        AsyncTaskEntity task = require(taskId);
        if (STATUS_PENDING.equals(task.getStatus())) {
            task.setStatus(STATUS_CANCELED);
            task.setUpdatedAt(System.currentTimeMillis());
            publish(taskRepository.save(task));
            return true;
        }
        if (STATUS_RUNNING.equals(task.getStatus())) {
            task.setStatus(STATUS_CANCELING);
            task.setUpdatedAt(System.currentTimeMillis());
            publish(taskRepository.save(task));
            return true;
        }
        return false;
    }

    /**
     * 执行方在每个节点/步骤前调用；返回 true 时应尽快停止并调用 {@link #canceled(String)}。
     */
    public boolean isCancelRequested(String taskId) {
        AsyncTaskEntity task = taskRepository.findById(taskId).orElse(null);
        return task != null && (STATUS_CANCELING.equals(task.getStatus()) || STATUS_CANCELED.equals(task.getStatus()));
    }

    @Transactional
    public void canceled(String taskId, String message) {
        AsyncTaskEntity task = require(taskId);
        task.setStatus(STATUS_CANCELED);
        task.setError(message);
        task.setUpdatedAt(System.currentTimeMillis());
        publish(taskRepository.save(task));
    }

    public AsyncTaskEntity get(String taskId) {
        return taskRepository.findById(taskId).orElse(null);
    }

    public List<AsyncTaskStepEntity> steps(String taskId) {
        return stepRepository.findByTaskIdOrderBySeqAsc(taskId);
    }

    public PageResultDto<AsyncTaskEntity> page(int page, int pageSize, String status) {
        PageRequest pageable = PageRequest.of(Math.max(0, page - 1), Math.min(Math.max(pageSize, 1), 100),
            Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<AsyncTaskEntity> result = (status == null || status.isEmpty())
            ? taskRepository.findAll(pageable)
            : taskRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
        PageResultDto<AsyncTaskEntity> dto = new PageResultDto<>(page, pageSize, (int) result.getTotalElements());
        dto.setResult(result.getContent());
        return dto;
    }

    private AsyncTaskEntity require(String taskId) {
        return taskRepository.findById(taskId)
            .orElseThrow(() -> new IllegalArgumentException("任务不存在：" + taskId));
    }

    private void publish(AsyncTaskEntity task) {
        try {
            eventBus.publish(task.getId(), task);
        } catch (Exception e) {
            log.warn("任务事件推送失败: {}", task.getId(), e);
        }
    }
}
