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

package io.voyager1.core.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 任务步骤：只追加，用于进度抽屉的时间线。
 *
 * @since 2026/10/31
 */
@Entity
@Table(name = "ASYNC_TASK_STEP")
@Data
@NoArgsConstructor
public class AsyncTaskStepEntity {

    @Id
    @Column(name = "id", length = 50)
    private String id;

    @Column(name = "taskId", length = 50)
    private String taskId;

    @Column(name = "seq")
    private Integer seq;

    @Column(name = "name", length = 200)
    private String name;

    /**
     * PENDING / RUNNING / SUCCEEDED / FAILED / SKIPPED
     */
    @Column(name = "status", length = 20)
    private String status;

    @Column(name = "message", columnDefinition = "TEXT")
    private String message;

    @Column(name = "startedAt")
    private Long startedAt;

    @Column(name = "endedAt")
    private Long endedAt;
}
