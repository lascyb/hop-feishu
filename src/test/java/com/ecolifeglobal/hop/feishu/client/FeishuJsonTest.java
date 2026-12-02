/*
 * Copyright 2026 lascyb
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.ecolifeglobal.hop.feishu.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FeishuJsonTest {

  @Test
  void encodesPathSegments() {
    assertEquals("Sheet1%21A1%3AD10", FeishuJson.encodePath("Sheet1!A1:D10"));
    assertEquals("", FeishuJson.encodePath(null));
  }

  @Test
  void convertsBitableFieldsAndSkipsRecordId() throws Exception {
    String[] names = {"record_id", "名称", "数量", "启用"};
    Object[] values = {"rec123", "测试", 3, true};
    Map<String, Object> fields = FeishuJson.toBitableFields(names, values, 0);
    assertFalse(fields.containsKey("record_id"));
    assertEquals("测试", fields.get("名称"));
    assertEquals(3, fields.get("数量"));
    assertEquals(true, fields.get("启用"));

    JsonNode record = FeishuJson.record(fields);
    assertEquals("测试", record.path("fields").path("名称").asText());
    assertTrue(FeishuJson.toJson(record).contains("数量"));
  }

  @Test
  void parsesFeishuSuccessPayload() throws Exception {
    JsonNode node = FeishuJson.readTree("{\"code\":0,\"msg\":\"ok\",\"data\":{\"content\":\"hello\"}}");
    assertEquals(0, node.path("code").asInt());
    assertEquals("hello", node.path("data").path("content").asText());
  }
}
