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
import io.voyager1.core.entity.AsyncTaskEntity;
import io.voyager1.core.entity.AsyncTaskStepEntity;
import io.voyager1.model.PageResultDto;
import io.voyager1.permission.ClassFeature;
import io.voyager1.permission.Feature;
import io.voyager1.permission.MethodFeature;
import io.voyager1.service.task.TaskEventBus;
import io.voyager1.service.task.TaskService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 异步任务中心 API：列表 / 详情 / SSE 进度 / 取消。
 *
 * @since 2026/10/31
 */
@RestController
@RequestMapping(value = "/task")
@Feature(cls = ClassFeature.SYSTEM_UPGRADE)
public class TaskController extends BaseServerController {

    private final TaskService taskService;
    private final TaskEventBus eventBus;

    public TaskController(TaskService taskService, TaskEventBus eventBus) {
        this.taskService = taskService;
        this.eventBus = eventBus;
    }

    @PostMapping(value = "list", produces = "application/json")
    @Feature(method = MethodFeature.LIST)
    public ApiResult<PageResultDto<AsyncTaskEntity>> list(Integer page, Integer pageSize, String status) {
        return ApiResult.success("", taskService.page(page == null ? 1 : page, pageSize == null ? 20 : pageSize, status));
    }

    @PostMapping(value = "{id}", produces = "application/json")
    @Feature(method = MethodFeature.LIST)
    public ApiResult<Map<String, Object>> get(@PathVariable String id) {
        AsyncTaskEntity task = taskService.get(id);
        if (task == null) {
            return ApiResult.fail("任务不存在");
        }
        List<AsyncTaskStepEntity> steps = taskService.steps(id);
        Map<String, Object> data = new HashMap<>();
        data.put("task", task);
        data.put("steps", steps);
        return ApiResult.success("", data);
    }

    /**
     * SSE 进度流：前端用 fetch 携带 Authorization 头读取；不支持流式时回退轮询详情接口。
     */
    @GetMapping(value = "{id}/stream")
    @Feature(method = MethodFeature.LIST)
    public SseEmitter stream(@PathVariable String id) {
        SseEmitter emitter = eventBus.subscribe(id);
        AsyncTaskEntity task = taskService.get(id);
        if (task != null) {
            try {
                emitter.send(SseEmitter.event().name("task").data(task));
            } catch (IOException e) {
                emitter.completeWithError(e);
            }
        }
        return emitter;
    }

    @PostMapping(value = "{id}/cancel", produces = "application/json")
    @Feature(method = MethodFeature.EXECUTE)
    public ApiResult<Boolean> cancel(@PathVariable String id) {
        boolean accepted = taskService.requestCancel(id);
        return accepted ? ApiResult.success("已请求取消", true) : ApiResult.fail("当前状态不可取消");
    }
}
