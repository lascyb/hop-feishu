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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

/** Small JSON and value helpers shared by the Feishu client and unit tests. */
public final class FeishuJson {

  public static final ObjectMapper MAPPER = new ObjectMapper();

  private FeishuJson() {}

  public static String toJson(Object value) {
    try {
      return MAPPER.writeValueAsString(value);
    } catch (JsonProcessingException e) {
      throw new IllegalArgumentException("Unable to serialize JSON", e);
    }
  }

  public static JsonNode readTree(String json) throws FeishuApiException {
    try {
      return MAPPER.readTree(json);
    } catch (JsonProcessingException e) {
      throw new FeishuApiException("Unable to parse Feishu response as JSON: " + abbreviate(json), e);
    }
  }

  public static String encodePath(String raw) {
    if (raw == null) {
      return "";
    }
    return URLEncoder.encode(raw, StandardCharsets.UTF_8).replace("+", "%20");
  }

  public static Map<String, Object> toBitableFields(
      String[] fieldNames, Object[] values, int skipIndex) {
    Map<String, Object> fields = new LinkedHashMap<>();
    if (fieldNames == null || values == null) {
      return fields;
    }
    int n = Math.min(fieldNames.length, values.length);
    for (int i = 0; i < n; i++) {
      if (i == skipIndex) {
        continue;
      }
      String name = fieldNames[i];
      if (name == null || name.isBlank()) {
        continue;
      }
      Object converted = toFeishuValue(values[i]);
      if (converted != null) {
        fields.put(name, converted);
      }
    }
    return fields;
  }

  public static Object toFeishuValue(Object hopValue) {
    if (hopValue == null) {
      return null;
    }
    if (hopValue instanceof Number || hopValue instanceof Boolean || hopValue instanceof String) {
      return hopValue;
    }
    if (hopValue instanceof Date date) {
      return date.getTime();
    }
    return hopValue.toString();
  }

  public static ObjectNode record(Map<String, Object> fields) {
    ObjectNode node = MAPPER.createObjectNode();
    node.set("fields", MAPPER.valueToTree(fields));
    return node;
  }

  public static String abbreviate(String text) {
    if (text == null) {
      return "";
    }
    String trimmed = text.replaceAll("\s+", " ").trim();
    return trimmed.length() <= 400 ? trimmed : trimmed.substring(0, 400) + "...";
  }
}
