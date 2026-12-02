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
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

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

  /** Feishu date / created-time / modified-time field types. */
  private static final Set<Integer> DATE_TYPES = Set.of(5, 23, 24, 1001, 1002);

  public static final class BitableField {
    public final String name;
    public final int type;
    public final String dateFormatter;
    public final String timeZone;

    public BitableField(String name, int type, String dateFormatter, String timeZone) {
      this.name = name;
      this.type = type;
      this.dateFormatter = dateFormatter;
      this.timeZone = timeZone;
    }

    public boolean isDateType() {
      return DATE_TYPES.contains(type);
    }

    public boolean hasTime() {
      if (dateFormatter == null) {
        // Type 5 is a date field: default to date-only when no formatter is given.
        return type != 5;
      }
      return dateFormatter.contains("HH")
          || dateFormatter.contains("hh")
          || dateFormatter.contains("mm")
          || dateFormatter.contains("ss")
          || dateFormatter.contains("H:");
    }
  }

  public static ObjectNode mergeAndConvertDates(
      JsonNode record, Map<String, BitableField> fieldsByName, ZoneId defaultZone) {
    return mergeAndConvertDates(record, fieldsByName, defaultZone, true);
  }

  public static ObjectNode mergeAndConvertDates(
      JsonNode record,
      Map<String, BitableField> fieldsByName,
      ZoneId defaultZone,
      boolean convertDates) {
    ObjectNode out = MAPPER.createObjectNode();
    JsonNode fields = record == null ? null : record.path("fields");
    if (fields != null && fields.isObject()) {
      fields.fields()
          .forEachRemaining(entry -> out.set(entry.getKey(), entry.getValue()));
    }
    if (record != null) {
      copyIfPresent(record, out, "created_time");
      copyIfPresent(record, out, "last_modified_time");
      copyIfPresent(record, out, "created_by");
      copyIfPresent(record, out, "last_modified_by");
    }
    if (convertDates) {
      convertDateFields(out, fieldsByName, defaultZone);
    }
    return out;
  }

  public static java.util.List<String> splitFieldNames(String raw) {
    java.util.List<String> names = new java.util.ArrayList<>();
    if (raw == null || raw.isBlank()) {
      return names;
    }
    for (String part : raw.split("[,，\n\r]+")) {
      String name = part.trim();
      if (!name.isEmpty()) {
        names.add(name);
      }
    }
    return names;
  }

  public static JsonNode parseOptionalJson(String raw, String label) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    try {
      JsonNode node = MAPPER.readTree(raw);
      if (node == null || node.isNull() || node.isMissingNode()) {
        return null;
      }
      return node;
    } catch (JsonProcessingException e) {
      throw new IllegalArgumentException("Invalid " + label + " JSON: " + e.getOriginalMessage(), e);
    }
  }

  private static void copyIfPresent(JsonNode source, ObjectNode target, String name) {
    JsonNode value = source.get(name);
    if (value != null && !value.isNull() && !value.isMissingNode()) {
      target.set(name, value);
    }
  }

  public static void convertDateFields(
      ObjectNode fields, Map<String, BitableField> fieldsByName, ZoneId defaultZone) {
    if (fields == null || fieldsByName == null) {
      return;
    }
    java.util.Iterator<String> names = fields.fieldNames();
    java.util.List<String> keys = new java.util.ArrayList<>();
    names.forEachRemaining(keys::add);
    for (String name : keys) {
      JsonNode value = fields.get(name);
      if (value == null || !value.isNumber()) {
        continue;
      }
      BitableField meta = fieldsByName.get(name);
      boolean automaticTime = "created_time".equals(name) || "last_modified_time".equals(name);
      if (meta == null && !automaticTime) {
        continue;
      }
      if (meta != null && !meta.isDateType() && !automaticTime) {
        continue;
      }
      ZoneId zone =
          meta != null && meta.timeZone != null && !meta.timeZone.isBlank()
              ? ZoneId.of(meta.timeZone)
              : defaultZone;
      boolean withTime = automaticTime || meta == null || meta.hasTime();
      fields.put(name, formatBitableDate(value.asLong(), zone, withTime, meta == null ? null : meta.dateFormatter));
    }
  }

  public static String formatBitableDate(
      long epochMillis, ZoneId zone, boolean withTime, String feishuFormatter) {
    ZonedDateTime zoned = Instant.ofEpochMilli(epochMillis).atZone(zone == null ? ZoneId.of("Asia/Shanghai") : zone);
    if (feishuFormatter != null && !feishuFormatter.isBlank()) {
      try {
        return zoned.format(DateTimeFormatter.ofPattern(toJavaPattern(feishuFormatter)));
      } catch (RuntimeException ignored) {
        // fall through to a stable default
      }
    }
    DateTimeFormatter formatter =
        withTime
            ? DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            : DateTimeFormatter.ofPattern("yyyy-MM-dd");
    return zoned.format(formatter);
  }

  static String toJavaPattern(String feishuFormatter) {
    // Feishu uses yyyy-MM-dd / yyyy/MM/dd HH:mm style patterns already close to Java.
    return feishuFormatter.replace('Y', 'y').replace('D', 'd');
  }

  public static String abbreviate(String text) {
    if (text == null) {
      return "";
    }
    String trimmed = text.replaceAll("\s+", " ").trim();
    return trimmed.length() <= 400 ? trimmed : trimmed.substring(0, 400) + "...";
  }
}
