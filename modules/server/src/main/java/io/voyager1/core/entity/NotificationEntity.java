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
 * 用户通知：构建/部署/审批/升级完成等事件的站内信。
 *
 * @since 2026/10/31
 */
@Entity
@Table(name = "NOTIFICATION")
@Data
@NoArgsConstructor
public class NotificationEntity {

    @Id
    @Column(name = "id", length = 50)
    private String id;

    @Column(name = "userId", length = 50)
    private String userId;

    /**
     * BUILD / DEPLOY / APPROVAL / UPGRADE / SYSTEM
     */
    @Column(name = "type", length = 30)
    private String type;

    /**
     * INFO / SUCCESS / WARNING / ERROR
     */
    @Column(name = "level", length = 10)
    private String level;

    @Column(name = "title", length = 200)
    private String title;

    @Column(name = "content", columnDefinition = "TEXT")
    private String content;

    @Column(name = "link", length = 500)
    private String link;

    /**
     * 0 未读 / 1 已读
     */
    @Column(name = "readFlag")
    private Integer readFlag;

    @Column(name = "createdAt")
    private Long createdAt;
}
