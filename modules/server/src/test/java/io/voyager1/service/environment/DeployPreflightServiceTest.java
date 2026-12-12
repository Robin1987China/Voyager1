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
import io.voyager1.service.version.VersionService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 部署预检测试：无目标、需审批、重复部署、环境不存在。
 *
 * @since 2026/11/01
 */
public class DeployPreflightServiceTest {

    private final EnvironmentService environmentService = Mockito.mock(EnvironmentService.class);
    private final DeploymentService deploymentService = Mockito.mock(DeploymentService.class);
    private final VersionService versionService = Mockito.mock(VersionService.class);
    private final DeployPreflightService service =
        new DeployPreflightService(environmentService, deploymentService, versionService);

    private EnvironmentModel env(boolean approval) {
        return EnvironmentModel.builder().name("test").type("test").strategy("CI_CD")
            .enabled(1).approvalRequired(approval).build();
    }

    private VersionModel version(String v, int status) {
        VersionModel model = VersionModel.builder().build();
        model.setId("v1");
        model.setVersion(v);
        model.setStatus(status);
        return model;
    }

    @Test
    public void noTargetProducesRisk() {
        Mockito.when(environmentService.getByName("test")).thenReturn(env(false));
        Mockito.when(versionService.getByKey("v1")).thenReturn(version("v1.0.0", 1));
        Mockito.when(environmentService.listTargets(Mockito.any())).thenReturn(Collections.emptyList());

        Map<String, Object> result = service.preflight("v1", "test");
        assertEquals(0, result.get("targetCount"));
        assertTrue(risks(result).contains("NO_TARGET"));
    }

    @Test
    public void approvalAndDuplicateDeployProduceRisks() {
        Mockito.when(environmentService.getByName("test")).thenReturn(env(true));
        Mockito.when(versionService.getByKey("v1")).thenReturn(version("v1.0.0", 1));
        EnvironmentTargetModel target = EnvironmentTargetModel.builder().build();
        target.setTargetType("NODE");
        Mockito.when(environmentService.listTargets(Mockito.any())).thenReturn(List.of(target));
        DeploymentRecordModel current = DeploymentRecordModel.builder().build();
        current.setVersion("v1.0.0");
        Mockito.when(deploymentService.currentVersion("test")).thenReturn(current);

        Map<String, Object> result = service.preflight("v1", "test");
        assertTrue(risks(result).contains("APPROVAL_REQUIRED"));
        assertTrue(risks(result).contains("ALREADY_DEPLOYED"));
        assertEquals(1, ((Map<?, ?>) result.get("targetTypes")).get("NODE"));
    }

    @Test
    public void missingEnvironmentThrows() {
        Mockito.when(environmentService.getByName("nope")).thenReturn(null);
        Mockito.when(environmentService.getByKey("nope")).thenReturn(null);
        assertThrows(IllegalArgumentException.class, () -> service.preflight("v1", "nope"));
    }

    @SuppressWarnings("unchecked")
    private List<String> risks(Map<String, Object> result) {
        return ((List<Map<String, Object>>) result.get("risks")).stream()
            .map(item -> String.valueOf(item.get("code"))).toList();
    }
}
