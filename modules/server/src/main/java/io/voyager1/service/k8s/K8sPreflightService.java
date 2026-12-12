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

package io.voyager1.service.k8s;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * K8s 资源操作预检：返回动作影响面与风险，供前端二次确认。
 *
 * @since 2026/11/01
 */
@Service
public class K8sPreflightService {

    private final K8sService k8sService;

    public K8sPreflightService(K8sService k8sService) {
        this.k8sService = k8sService;
    }

    public Map<String, Object> preflight(String clusterId, String namespace, String type, String name,
                                         String action, Integer replicas) {
        if (clusterId == null || k8sService.getByKey(clusterId) == null) {
            throw new IllegalArgumentException("集群不存在：" + clusterId);
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("资源名称不能为空");
        }
        String normalized = action == null ? "" : action.toUpperCase();
        List<Map<String, Object>> risks = new ArrayList<>();
        boolean requiresConfirm = true;

        switch (normalized) {
            case "DELETE":
                risks.add(risk("IRREVERSIBLE", "删除后不可恢复，除非有 manifest / GitOps 备份"));
                risks.add(risk("PODS_TERMINATED", "关联 Pod 将被终止，服务可能中断"));
                break;
            case "SCALE":
                if (replicas == null) {
                    throw new IllegalArgumentException("缩容必须指定副本数");
                }
                if (replicas == 0) {
                    risks.add(risk("ZERO_REPLICAS", "缩容到 0 将停止服务"));
                } else {
                    risks.add(risk("CAPACITY_CHANGE", "副本数将变为 " + replicas + "，容量与成本随之变化"));
                }
                break;
            case "RESTART":
                risks.add(risk("ROLLING_RESTART", "滚动重启期间副本会短暂波动"));
                break;
            case "MANIFEST":
                risks.add(risk("MANIFEST_APPLY", "manifest 将递归 apply，可能覆盖现有配置"));
                break;
            default:
                throw new IllegalArgumentException("不支持的动作：" + action);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("clusterId", clusterId);
        result.put("namespace", namespace);
        result.put("type", type);
        result.put("name", name);
        result.put("action", normalized);
        result.put("replicas", replicas);
        result.put("risks", risks);
        result.put("requiresConfirm", requiresConfirm);
        result.put("rollbackHint", "删除/缩容前请确认已备份 manifest；扩缩容可通过反向调整副本数恢复");
        return result;
    }

    private Map<String, Object> risk(String code, String message) {
        Map<String, Object> risk = new LinkedHashMap<>();
        risk.put("code", code);
        risk.put("message", message);
        return risk;
    }
}
