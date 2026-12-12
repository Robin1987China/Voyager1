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

import io.voyager1.func.assets.model.MachineNodeModel;
import io.voyager1.func.assets.server.MachineNodeServer;
import io.voyager1.model.AgentFileModel;
import io.voyager1.service.system.SystemParametersServer;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 升级预检：只读盘点目标节点、Agent 包与风险，不触发任何变更。
 *
 * <p>当前不承诺自动回滚（{@code rollbackSupported=false}），UI 需明示并提示备份。</p>
 *
 * @since 2026/10/31
 */
@Service
public class UpgradePreflightService {

    private final MachineNodeServer machineNodeServer;
    private final SystemParametersServer systemParametersServer;

    public UpgradePreflightService(MachineNodeServer machineNodeServer, SystemParametersServer systemParametersServer) {
        this.machineNodeServer = machineNodeServer;
        this.systemParametersServer = systemParametersServer;
    }

    public Map<String, Object> preflight(List<String> nodeIds) {
        AgentFileModel agentFile = systemParametersServer.getConfig(AgentFileModel.ID, AgentFileModel.class);
        boolean agentJarReady = agentFile != null && agentFile.getSavePath() != null
            && Files.exists(Path.of(agentFile.getSavePath()));
        String targetVersion = agentFile == null ? null : agentFile.getVersion();

        List<Map<String, Object>> nodes = new ArrayList<>();
        int offline = 0;
        int unknownVersion = 0;
        int upToDate = 0;
        int missing = 0;

        if (nodeIds != null) {
            for (String id : nodeIds) {
                MachineNodeModel node = machineNodeServer.getByKey(id);
                if (node == null) {
                    missing++;
                    continue;
                }
                boolean isOffline = node.getStatus() == null || node.getStatus() != 1;
                boolean isUnknown = node.getVoyager1Version() == null || node.getVoyager1Version().isEmpty();
                boolean isUpToDate = targetVersion != null && targetVersion.equals(node.getVoyager1Version());
                if (isOffline) {
                    offline++;
                }
                if (isUnknown) {
                    unknownVersion++;
                }
                if (isUpToDate) {
                    upToDate++;
                }
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", node.getId());
                item.put("name", node.getName());
                item.put("status", node.getStatus());
                item.put("voyager1Version", node.getVoyager1Version());
                item.put("offline", isOffline);
                item.put("unknownVersion", isUnknown);
                item.put("upToDate", isUpToDate);
                nodes.add(item);
            }
        }

        List<Map<String, Object>> risks = new ArrayList<>();
        if (!agentJarReady) {
            risks.add(risk("AGENT_JAR_MISSING", "Agent 升级包不存在或不可读，请先在升级页上传"));
        }
        if (offline > 0) {
            risks.add(risk("OFFLINE_NODES", "离线节点 " + offline + " 个，升级会失败或超时"));
        }
        if (unknownVersion > 0) {
            risks.add(risk("UNKNOWN_VERSION", "版本未知节点 " + unknownVersion + " 个，无法判断是否需要升级"));
        }
        if (upToDate > 0) {
            risks.add(risk("UP_TO_DATE", "已是最新版本节点 " + upToDate + " 个，可跳过"));
        }
        if (missing > 0) {
            risks.add(risk("NODE_MISSING", "节点不存在 " + missing + " 个"));
        }

        Map<String, Object> result = new HashMap<>();
        result.put("targetVersion", targetVersion);
        result.put("agentJarReady", agentJarReady);
        result.put("nodes", nodes);
        result.put("risks", risks);
        result.put("rollbackSupported", false);
        result.put("estimatedSeconds", Math.max(1, nodes.size()) * 8);
        return result;
    }

    private Map<String, Object> risk(String code, String message) {
        Map<String, Object> risk = new LinkedHashMap<>();
        risk.put("code", code);
        risk.put("message", message);
        return risk;
    }
}
