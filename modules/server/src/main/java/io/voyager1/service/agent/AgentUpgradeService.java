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

package io.voyager1.service.agent;

import com.alibaba.fastjson2.JSONObject;
import io.voyager1.common.Voyager1Manifest;
import io.voyager1.common.forward.NodeForward;
import io.voyager1.common.forward.NodeUrl;
import io.voyager1.configuration.NodeConfig;
import io.voyager1.core.AppType;
import io.voyager1.core.api.ApiResult;
import io.voyager1.func.assets.model.MachineNodeModel;
import io.voyager1.func.assets.server.MachineNodeServer;
import io.voyager1.model.AgentFileModel;
import io.voyager1.model.UploadFileModel;
import io.voyager1.model.WebSocketMessageModel;
import io.voyager1.service.system.SystemParametersServer;
import io.voyager1.transport.DataContentType;
import io.voyager1.transport.INodeInfo;
import io.voyager1.transport.IProxyWebSocket;
import io.voyager1.transport.IUrlItem;
import io.voyager1.transport.TransportServerFactory;
import io.voyager1.util.FileUtil;
import io.voyager1.util.Tuple;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;

import java.io.File;
import java.io.FileInputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * Agent 升级服务（headless）：不依赖浏览器 WebSocketSession，供 REST 任务调用。
 *
 * <p>支持 HTTP 分片上传与 WebSocket 分片两种通道；进度通过 {@link Sink} 回传，
 * 取消由调用方在每个节点/轮询点通过 {@link BooleanSupplier} 协作判断。</p>
 *
 * @since 2026/11/01
 */
@Service
@Slf4j
public class AgentUpgradeService {

    private static final int INIT_WAIT_MILLIS = 10_000;
    private static final int CHECK_COUNT = 120;

    private final MachineNodeServer machineNodeServer;
    private final SystemParametersServer systemParametersServer;
    private final NodeConfig nodeConfig;

    public AgentUpgradeService(MachineNodeServer machineNodeServer,
                               SystemParametersServer systemParametersServer,
                               NodeConfig nodeConfig) {
        this.machineNodeServer = machineNodeServer;
        this.systemParametersServer = systemParametersServer;
        this.nodeConfig = nodeConfig;
    }

    /** 进度回调：phase = CONNECTING / UPLOADING / RESTARTING / SUCCEEDED / FAILED */
    public interface Sink {
        void status(String nodeId, String phase, int percent, String message);

        void error(String nodeId, String message);
    }

    public Map<String, Object> upgrade(List<String> nodeIds, String protocol, Sink sink, BooleanSupplier cancelled) {
        AgentFileModel agentFile = systemParametersServer.getConfig(AgentFileModel.ID, AgentFileModel.class);
        if (agentFile == null || agentFile.getSavePath() == null || !FileUtil.exist(agentFile.getSavePath())) {
            throw new IllegalStateException("Agent 升级包不存在，请先在升级页上传");
        }
        ApiResult<Tuple> check = Voyager1Manifest.checkVoyager1Jar(agentFile.getSavePath(), AppType.Agent, false);
        if (!check.success()) {
            throw new IllegalStateException("Agent JAR 损坏：" + check.getMsg());
        }

        boolean http = "http".equalsIgnoreCase(protocol);
        List<String> succeeded = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        int total = nodeIds == null ? 0 : nodeIds.size();
        int index = 0;

        if (nodeIds != null) {
            for (String nodeId : nodeIds) {
                if (cancelled != null && cancelled.getAsBoolean()) {
                    return result(succeeded, failed, true);
                }
                MachineNodeModel node = machineNodeServer.getByKey(nodeId);
                if (node == null) {
                    failed.add(nodeId);
                    sink.error(nodeId, "节点不存在");
                    index++;
                    continue;
                }
                sink.status(nodeId, "CONNECTING", percent(index, total), "连接节点");
                boolean success;
                try {
                    success = http
                        ? upgradeByHttp(node, agentFile, sink, cancelled)
                        : upgradeByWebSocket(node, agentFile, sink, cancelled);
                } catch (Exception e) {
                    log.error("节点升级失败 {}", nodeId, e);
                    sink.error(nodeId, String.valueOf(e.getMessage()));
                    success = false;
                }
                if (success) {
                    succeeded.add(nodeId);
                    sink.status(nodeId, "SUCCEEDED", percent(index + 1, total), "升级完成");
                } else {
                    failed.add(nodeId);
                    sink.status(nodeId, "FAILED", percent(index + 1, total), "升级失败或重连超时");
                }
                index++;
            }
        }
        return result(succeeded, failed, false);
    }

    private boolean upgradeByHttp(MachineNodeModel node, AgentFileModel agentFile, Sink sink, BooleanSupplier cancelled)
        throws Exception {
        File file = FileUtil.file(agentFile.getSavePath());
        ApiResult<String> upload = NodeForward.requestSharding(node, NodeUrl.SystemUploadJar, new JSONObject(), file,
            jsonObject -> NodeForward.request(node, NodeUrl.SystemUploadJarMerge, jsonObject),
            (total, progressSize) -> {
                int percent = total == null || total <= 0 ? 0 : (int) (progressSize * 100 / total);
                UploadFileModel model = new UploadFileModel();
                model.setSize(total);
                model.setCompleteSize(progressSize);
                model.setId(node.getId());
                model.setVersion(agentFile.getVersion());
                sink.status(node.getId(), "UPLOADING", percent, "上传 Agent 包");
            });
        if (upload == null || !upload.success()) {
            sink.status(node.getId(), "FAILED", 100, upload == null ? "上传失败" : upload.getMsg());
            return false;
        }
        sink.status(node.getId(), "RESTARTING", 100, "等待插件端重启");
        return waitReconnectByHttp(node, cancelled);
    }

    private boolean waitReconnectByHttp(MachineNodeModel node, BooleanSupplier cancelled) {
        sleep(INIT_WAIT_MILLIS);
        for (int i = 0; i <= CHECK_COUNT; i++) {
            if (cancelled != null && cancelled.getAsBoolean()) {
                return false;
            }
            try {
                ApiResult<Object> info = NodeForward.request(node, "", NodeUrl.Info, "nodeId", node.getId());
                if (info != null && info.success()) {
                    return true;
                }
            } catch (Exception e) {
                log.debug("节点 {} 重连检查失败: {}", node.getId(), e.getMessage());
            }
            sleep(1000L);
        }
        return false;
    }

    private boolean upgradeByWebSocket(MachineNodeModel node, AgentFileModel agentFile, Sink sink,
                                       BooleanSupplier cancelled) throws Exception {
        INodeInfo nodeInfo = NodeForward.coverNodeInfo(node);
        IUrlItem urlItem = NodeForward.parseUrlItem(node, "", NodeUrl.NodeUpdate, DataContentType.FORM_URLENCODED);
        try (IProxyWebSocket client = TransportServerFactory.get().websocket(nodeInfo, urlItem)) {
            if (!client.reconnectBlocking()) {
                sink.status(node.getId(), "FAILED", 0, "连接插件端失败");
                return false;
            }
            WebSocketMessageModel upload = new WebSocketMessageModel("upload", node.getId());
            upload.setNodeId(node.getId());
            upload.setParams(agentFile);
            client.send(upload.toString());

            long total = new File(agentFile.getSavePath()).length();
            long sent = 0;
            int sliceSize = nodeConfig.getUploadFileSliceSize();
            byte[] buffer = new byte[(int) DataSize.ofMegabytes(sliceSize).toBytes()];
            try (FileInputStream fis = new FileInputStream(agentFile.getSavePath())) {
                int len;
                while ((len = fis.read(buffer)) > 0) {
                    if (cancelled != null && cancelled.getAsBoolean()) {
                        return false;
                    }
                    client.send(ByteBuffer.wrap(buffer, 0, len));
                    sent += len;
                    int percent = total <= 0 ? 0 : (int) (sent * 100 / total);
                    sink.status(node.getId(), "UPLOADING", Math.min(percent, 99), "上传 Agent 包");
                }
            }
            WebSocketMessageModel restart = new WebSocketMessageModel("restart", node.getId());
            client.send(restart.toString());
            sink.status(node.getId(), "RESTARTING", 100, "等待插件端重启");

            sleep(INIT_WAIT_MILLIS);
            for (int i = 0; i <= CHECK_COUNT; i++) {
                if (cancelled != null && cancelled.getAsBoolean()) {
                    return false;
                }
                try {
                    if (client.reconnect()) {
                        return true;
                    }
                } catch (Exception e) {
                    log.debug("节点 {} WebSocket 重连失败: {}", node.getId(), e.getMessage());
                }
                sleep(1000L);
            }
            return false;
        }
    }

    private Map<String, Object> result(List<String> succeeded, List<String> failed, boolean cancelled) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("succeeded", succeeded);
        map.put("failed", failed);
        map.put("canceled", cancelled);
        return map;
    }

    private int percent(int done, int total) {
        return total <= 0 ? 0 : Math.min(100, done * 100 / total);
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
