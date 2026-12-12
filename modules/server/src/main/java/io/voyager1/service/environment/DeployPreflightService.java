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

package io.voyager1.service.environment;

import io.voyager1.model.data.DeploymentRecordModel;
import io.voyager1.model.data.EnvironmentModel;
import io.voyager1.model.data.EnvironmentTargetModel;
import io.voyager1.model.data.VersionModel;
import io.voyager1.model.enums.VersionStatus;
import io.voyager1.service.version.VersionService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 部署预检：只读返回环境、目标、版本与回滚信息，不触发部署。
 *
 * @since 2026/11/01
 */
@Service
public class DeployPreflightService {

    private final EnvironmentService environmentService;
    private final DeploymentService deploymentService;
    private final VersionService versionService;

    public DeployPreflightService(EnvironmentService environmentService,
                                  DeploymentService deploymentService,
                                  VersionService versionService) {
        this.environmentService = environmentService;
        this.deploymentService = deploymentService;
        this.versionService = versionService;
    }

    public Map<String, Object> preflight(String versionId, String environment) {
        EnvironmentModel env = environmentService.getByName(environment);
        if (env == null) {
            env = environmentService.getByKey(environment);
        }
        if (env == null) {
            throw new IllegalArgumentException("环境不存在：" + environment);
        }
        VersionModel version = versionService.getByKey(versionId);
        if (version == null) {
            throw new IllegalArgumentException("版本不存在：" + versionId);
        }

        List<EnvironmentTargetModel> targets = environmentService.listTargets(env.getId());
        DeploymentRecordModel current = deploymentService.currentVersion(env.getName());
        List<Map<String, Object>> risks = new ArrayList<>();

        if (targets == null || targets.isEmpty()) {
            risks.add(risk("NO_TARGET", "环境未绑定部署目标，部署会失败"));
        }
        if (env.getEnabled() != null && env.getEnabled() == 0) {
            risks.add(risk("ENV_DISABLED", "环境已停用"));
        }
        Integer status = version.getStatus();
        if (status != null && status == VersionStatus.Developing.getCode()) {
            risks.add(risk("VERSION_DEVELOPING", "版本仍在开发中，建议提测后再部署"));
        }
        if (status != null && status == VersionStatus.Returned.getCode()) {
            risks.add(risk("VERSION_RETURNED", "版本已被打回，部署前请确认修复已完成"));
        }
        if (current != null && version.getVersion() != null && version.getVersion().equals(current.getVersion())) {
            risks.add(risk("ALREADY_DEPLOYED", "当前环境已是该版本，重复部署可能造成无谓重启"));
        }
        if (Boolean.TRUE.equals(env.getApprovalRequired())) {
            risks.add(risk("APPROVAL_REQUIRED", "该环境需要人工审批，提交后进入待审批"));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("environment", env.getName());
        result.put("environmentType", env.getType());
        result.put("strategy", env.getStrategy());
        result.put("approvalRequired", Boolean.TRUE.equals(env.getApprovalRequired()));
        result.put("currentVersion", current == null ? null : current.getVersion());
        result.put("rollbackVersion", current == null ? null : current.getVersion());
        result.put("targetCount", targets == null ? 0 : targets.size());
        result.put("targetTypes", targetTypeCount(targets));
        result.put("version", version.getVersion());
        result.put("versionStatus", status);
        result.put("risks", risks);
        result.put("estimatedSeconds", Math.max(30, (targets == null ? 0 : targets.size()) * 30));
        return result;
    }

    private Map<String, Integer> targetTypeCount(List<EnvironmentTargetModel> targets) {
        Map<String, Integer> map = new LinkedHashMap<>();
        if (targets == null) {
            return map;
        }
        for (EnvironmentTargetModel target : targets) {
            map.merge(target.getTargetType(), 1, Integer::sum);
        }
        return map;
    }

    private Map<String, Object> risk(String code, String message) {
        Map<String, Object> risk = new LinkedHashMap<>();
        risk.put("code", code);
        risk.put("message", message);
        return risk;
    }
}
