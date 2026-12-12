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
 * 异步任务：升级、部署、K8s 变更等长任务的统一载体。
 *
 * @since 2026/10/31
 */
@Entity
@Table(name = "ASYNC_TASK")
@Data
@NoArgsConstructor
public class AsyncTaskEntity {

    @Id
    @Column(name = "id", length = 50)
    private String id;

    /**
     * UPGRADE / DEPLOY / K8S
     */
    @Column(name = "type", length = 30)
    private String type;

    @Column(name = "title", length = 200)
    private String title;

    /**
     * PENDING / RUNNING / CANCELING / SUCCEEDED / FAILED / CANCELED
     */
    @Column(name = "status", length = 20)
    private String status;

    @Column(name = "progress")
    private Integer progress;

    @Column(name = "payload", columnDefinition = "TEXT")
    private String payload;

    @Column(name = "result", columnDefinition = "TEXT")
    private String result;

    @Column(name = "error", columnDefinition = "TEXT")
    private String error;

    @Column(name = "operator", length = 50)
    private String operator;

    @Column(name = "workspaceId", length = 50)
    private String workspaceId;

    /**
     * 关联审计记录（WebAopLog / AGENT_AUDIT）
     */
    @Column(name = "auditId", length = 50)
    private String auditId;

    @Column(name = "createdAt")
    private Long createdAt;

    @Column(name = "updatedAt")
    private Long updatedAt;
}
