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

package io.voyager1.controller.task;

import io.voyager1.common.BaseServerController;
import io.voyager1.core.api.ApiResult;
import io.voyager1.permission.ClassFeature;
import io.voyager1.permission.Feature;
import io.voyager1.permission.MethodFeature;
import io.voyager1.core.entity.AsyncTaskEntity;
import io.voyager1.core.jpa.WorkspaceContext;
import io.voyager1.model.user.UserModel;
import io.voyager1.service.task.TaskService;
import io.voyager1.service.task.UpgradePreflightService;
import io.voyager1.service.task.UpgradeTaskService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 系统升级预检 API（只读）。
 *
 * @since 2026/10/31
 */
@RestController
@RequestMapping(value = "/system/upgrade")
@Feature(cls = ClassFeature.SYSTEM_UPGRADE)
public class SystemUpgradeController extends BaseServerController {

    private final UpgradePreflightService preflightService;
    private final UpgradeTaskService upgradeTaskService;
    private final TaskService taskService;

    public SystemUpgradeController(UpgradePreflightService preflightService,
                                   UpgradeTaskService upgradeTaskService,
                                   TaskService taskService) {
        this.preflightService = preflightService;
        this.upgradeTaskService = upgradeTaskService;
        this.taskService = taskService;
    }

    @PostMapping(value = "preflight", produces = "application/json")
    @Feature(method = MethodFeature.LIST)
    public ApiResult<Map<String, Object>> preflight(@RequestBody List<String> nodeIds) {
        return ApiResult.success("", preflightService.preflight(nodeIds));
    }

    @PostMapping(value = "execute", produces = "application/json")
    @Feature(method = MethodFeature.EXECUTE)
    public ApiResult<AsyncTaskEntity> execute(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        @SuppressWarnings("unchecked")
        List<String> nodeIds = (List<String>) body.get("nodeIds");
        if (nodeIds == null || nodeIds.isEmpty()) {
            return ApiResult.fail("请选择要升级的节点");
        }
        String protocol = String.valueOf(body.getOrDefault("protocol", "http"));
        UserModel user = getUserByThreadLocal();
        String operator = user == null || user.getId() == null ? "system" : user.getId();
        String workspaceId = WorkspaceContext.getWorkspaceId(request);
        return ApiResult.success("", upgradeTaskService.submit(nodeIds, protocol, operator, workspaceId));
    }

    @PostMapping(value = "cancel/{taskId}", produces = "application/json")
    @Feature(method = MethodFeature.EXECUTE)
    public ApiResult<Boolean> cancel(@PathVariable String taskId) {
        return taskService.requestCancel(taskId) ? ApiResult.success("已请求取消", true) : ApiResult.fail("当前状态不可取消");
    }
}
