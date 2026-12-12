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

import io.voyager1.model.data.K8sClusterModel;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K8s 预检测试：删除/缩容/重启/资源不存在。
 *
 * @since 2026/11/01
 */
public class K8sPreflightServiceTest {

    private final K8sService k8sService = Mockito.mock(K8sService.class);
    private final K8sPreflightService service = new K8sPreflightService(k8sService);

    @Test
    public void deleteReportsIrreversible() {
        Mockito.when(k8sService.getByKey("c1")).thenReturn(Mockito.mock(K8sClusterModel.class));
        Map<String, Object> result = service.preflight("c1", "default", "deployment", "api", "DELETE", null);
        assertEquals("DELETE", result.get("action"));
        assertTrue(riskCodes(result).contains("IRREVERSIBLE"));
    }

    @Test
    public void scaleZeroWarnsOutage() {
        Mockito.when(k8sService.getByKey("c1")).thenReturn(Mockito.mock(K8sClusterModel.class));
        Map<String, Object> result = service.preflight("c1", "default", "deployment", "api", "SCALE", 0);
        assertTrue(riskCodes(result).contains("ZERO_REPLICAS"));
    }

    @Test
    public void restartAndManifestAreSupported() {
        Mockito.when(k8sService.getByKey("c1")).thenReturn(Mockito.mock(K8sClusterModel.class));
        assertTrue(riskCodes(service.preflight("c1", "default", "deployment", "api", "RESTART", null))
            .contains("ROLLING_RESTART"));
        assertTrue(riskCodes(service.preflight("c1", "default", "deployment", "api", "MANIFEST", null))
            .contains("MANIFEST_APPLY"));
    }

    @Test
    public void missingClusterThrows() {
        Mockito.when(k8sService.getByKey("nope")).thenReturn(null);
        assertThrows(IllegalArgumentException.class,
            () -> service.preflight("nope", "default", "deployment", "api", "DELETE", null));
    }

    @SuppressWarnings("unchecked")
    private List<String> riskCodes(Map<String, Object> result) {
        return ((List<Map<String, Object>>) result.get("risks")).stream()
            .map(item -> String.valueOf(item.get("code"))).toList();
    }
}
