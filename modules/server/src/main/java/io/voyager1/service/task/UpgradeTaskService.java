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

import com.alibaba.fastjson2.JSONObject;
import io.voyager1.core.entity.AsyncTaskEntity;
import io.voyager1.core.entity.AsyncTaskStepEntity;
import io.voyager1.func.assets.model.MachineNodeModel;
import io.voyager1.func.assets.server.MachineNodeServer;
import io.voyager1.service.agent.AgentUpgradeService;
import io.voyager1.service.notification.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 升级任务执行器：创建任务并异步驱动 {@link AgentUpgradeService}。
 *
 * @since 2026/11/01
 */
@Service
@Slf4j
public class UpgradeTaskService {

    private final TaskService taskService;
    private final AgentUpgradeService agentUpgradeService;
    private final MachineNodeServer machineNodeServer;
    private final NotificationService notificationService;
    private final ThreadPoolTaskExecutor executor;

    public UpgradeTaskService(TaskService taskService,
                              AgentUpgradeService agentUpgradeService,
                              MachineNodeServer machineNodeServer,
                              NotificationService notificationService,
                              @Qualifier("taskExecutor") ThreadPoolTaskExecutor executor) {
        this.taskService = taskService;
        this.agentUpgradeService = agentUpgradeService;
        this.machineNodeServer = machineNodeServer;
        this.notificationService = notificationService;
        this.executor = executor;
    }

    public AsyncTaskEntity submit(List<String> nodeIds, String protocol, String operator, String workspaceId) {
        JSONObject payload = new JSONObject();
        payload.put("nodeIds", nodeIds);
        payload.put("protocol", protocol);
        AsyncTaskEntity task = taskService.create(TaskService.TYPE_UPGRADE,
            "升级 " + nodeIds.size() + " 个节点", payload.toJSONString(), operator, workspaceId);
        executor.execute(() -> run(task.getId(), nodeIds, protocol, operator));
        return task;
    }

    private void run(String taskId, List<String> nodeIds, String protocol, String operator) {
        taskService.start(taskId);
        Map<String, AsyncTaskStepEntity> steps = new HashMap<>();
        for (String nodeId : nodeIds) {
            MachineNodeModel node = machineNodeServer.getByKey(nodeId);
            String name = node == null ? nodeId : node.getName();
            steps.put(nodeId, taskService.addStep(taskId, "节点 " + name));
        }

        final int total = nodeIds.size();
        final int[] done = {0};
        AgentUpgradeService.Sink sink = new AgentUpgradeService.Sink() {
            @Override
            public void status(String nodeId, String phase, int percent, String message) {
                if ("SUCCEEDED".equals(phase) || "FAILED".equals(phase)) {
                    AsyncTaskStepEntity step = steps.get(nodeId);
                    if (step != null) {
                        taskService.finishStep(step.getId(), phase, message);
                    }
                    done[0]++;
                    taskService.progress(taskId, Math.min(100, done[0] * 100 / Math.max(1, total)));
                } else {
                    int overall = (done[0] * 100 + percent) / Math.max(1, total);
                    taskService.progress(taskId, Math.min(99, overall));
                }
            }

            @Override
            public void error(String nodeId, String message) {
                AsyncTaskStepEntity step = steps.get(nodeId);
                if (step != null) {
                    taskService.finishStep(step.getId(), "FAILED", message);
                }
            }
        };

        try {
            Map<String, Object> result = agentUpgradeService.upgrade(nodeIds, protocol, sink,
                () -> taskService.isCancelRequested(taskId));
            boolean canceled = Boolean.TRUE.equals(result.get("canceled"));
            String resultJson = JSONObject.toJSONString(result);
            if (canceled) {
                taskService.canceled(taskId, "用户取消，已完成 " + result.get("succeeded"));
            } else if (((List<?>) result.get("failed")).isEmpty()) {
                taskService.succeed(taskId, resultJson);
            } else {
                taskService.fail(taskId, "部分节点升级失败：" + result.get("failed"));
            }
            notify(operator, taskId, canceled, (List<?>) result.get("succeeded"), (List<?>) result.get("failed"));
        } catch (Exception e) {
            log.error("升级任务失败 {}", taskId, e);
            taskService.fail(taskId, String.valueOf(e.getMessage()));
            notify(operator, taskId, false, List.of(), nodeIds);
        }
    }

    private void notify(String operator, String taskId, boolean canceled, List<?> succeeded, List<?> failed) {
        try {
            String title = canceled ? "升级已取消" : (failed.isEmpty() ? "升级完成" : "升级部分失败");
            String content = "成功 " + succeeded.size() + " 个，失败 " + failed.size() + " 个";
            notificationService.create(operator, "UPGRADE", failed.isEmpty() && !canceled ? "SUCCESS" : "WARNING",
                title, content, "/system/upgrade?taskId=" + taskId);
        } catch (Exception e) {
            log.warn("升级通知写入失败 {}", taskId, e);
        }
    }
}
