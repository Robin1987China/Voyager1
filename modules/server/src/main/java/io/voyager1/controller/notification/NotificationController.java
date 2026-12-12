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

package io.voyager1.controller.notification;

import io.voyager1.common.BaseServerController;
import io.voyager1.core.api.ApiResult;
import io.voyager1.core.entity.NotificationEntity;
import io.voyager1.model.PageResultDto;
import io.voyager1.model.user.UserModel;
import io.voyager1.service.notification.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 站内通知 API（用户私有，登录即可访问）。
 *
 * @since 2026/10/31
 */
@RestController
@RequestMapping(value = "/notification")
public class NotificationController extends BaseServerController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping(value = "list", produces = "application/json")
    public ApiResult<PageResultDto<NotificationEntity>> list(Integer page, Integer pageSize, Boolean unreadOnly) {
        return ApiResult.success("", notificationService.page(currentUserId(),
            page == null ? 1 : page, pageSize == null ? 20 : pageSize, Boolean.TRUE.equals(unreadOnly)));
    }

    @GetMapping(value = "unread-count", produces = "application/json")
    public ApiResult<Long> unreadCount() {
        return ApiResult.success("", notificationService.unreadCount(currentUserId()));
    }

    @PostMapping(value = "read", produces = "application/json")
    public ApiResult<Integer> read(@RequestBody List<String> ids) {
        return ApiResult.success("", notificationService.markRead(currentUserId(), ids));
    }

    @PostMapping(value = "read-all", produces = "application/json")
    public ApiResult<Integer> readAll() {
        return ApiResult.success("", notificationService.markAllRead(currentUserId()));
    }

    private String currentUserId() {
        UserModel user = BaseServerController.getUserByThreadLocal();
        return user == null || user.getId() == null ? "system" : user.getId();
    }
}
