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
  /** Official record types whose value is a millisecond timestamp: date, created time, modified time. */
  private static final Set<Integer> DATE_TYPES = Set.of(5, 1001, 1002);

  public static final class BitableField {
    public final String name;
    public final int type;
    public final String uiType;
    public final String dateFormatter;
    public final String timeZone;

    public BitableField(String name, int type, String dateFormatter, String timeZone) {
      this(name, type, null, dateFormatter, timeZone);
    }

    public BitableField(String name, int type, String uiType, String dateFormatter, String timeZone) {
      this.name = name;
      this.type = type;
      this.uiType = uiType;
      this.dateFormatter = dateFormatter;
      this.timeZone = timeZone;
    }

    public boolean isDateType() {
      if (uiType != null) {
        if ("DateTime".equals(uiType) || "CreatedTime".equals(uiType) || "ModifiedTime".equals(uiType)) {
          return true;
        }
      }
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
      if (value == null || value.isNull() || value.isMissingNode()) {
        continue;
      }
      BitableField meta = fieldsByName.get(name);
      boolean automaticTime = "created_time".equals(name) || "last_modified_time".equals(name);
      int formulaType = peekFormulaType(value);
      boolean isDate =
          automaticTime
              || (meta != null && meta.isDateType())
              || isDateType(formulaType);
      if (!isDate) {
        continue;
      }
      JsonNode unwrapped = unwrapFormula(value);
      if (unwrapped != null && unwrapped.isArray() && unwrapped.size() == 1) {
        unwrapped = unwrapped.get(0);
      }
      if (unwrapped == null || !unwrapped.isNumber()) {
        continue;
      }
      ZoneId zone =
          meta != null && meta.timeZone != null && !meta.timeZone.isBlank()
              ? ZoneId.of(meta.timeZone)
              : defaultZone;
      boolean withTime = automaticTime || meta == null || meta.hasTime() || formulaType != 5;
      fields.put(
          name,
          formatBitableDate(
              unwrapped.asLong(), zone, withTime, meta == null ? null : meta.dateFormatter));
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

  public static final String AUTOMATIC_CREATED_TIME = "created_time";
  public static final String AUTOMATIC_MODIFIED_TIME = "last_modified_time";
  public static final String AUTOMATIC_CREATED_BY = "created_by";
  public static final String AUTOMATIC_MODIFIED_BY = "last_modified_by";

  /** Hop value type: 2=String, 3=Number, 4=Date, 5=Boolean, 6=Integer. */
  public static final int HOP_TYPE_STRING = 2;
  public static final int HOP_TYPE_NUMBER = 1;
  public static final int HOP_TYPE_DATE = 3;
  public static final int HOP_TYPE_BOOLEAN = 4;
  public static final int HOP_TYPE_INTEGER = 5;

  public static int hopType(BitableField field) {
    if (field == null) {
      return HOP_TYPE_STRING;
    }
    if (field.uiType != null) {
      int fromUi =
          switch (field.uiType) {
            case "Number", "Progress", "Currency", "Rating" -> HOP_TYPE_NUMBER;
            case "DateTime", "CreatedTime", "ModifiedTime" -> HOP_TYPE_DATE;
            case "Checkbox" -> HOP_TYPE_BOOLEAN;
            default -> -1;
          };
      if (fromUi != -1) {
        return fromUi;
      }
    }
    return switch (field.type) {
      case 2 -> HOP_TYPE_NUMBER;
      case 5, 1001, 1002 -> HOP_TYPE_DATE;
      case 7 -> HOP_TYPE_BOOLEAN;
      default -> HOP_TYPE_STRING;
    };
  }

  public static boolean isDateType(int fieldType) {
    return DATE_TYPES.contains(fieldType);
  }

  public static boolean isFormulaWrapper(JsonNode value) {
    return value != null
        && value.isObject()
        && value.path("type").isNumber()
        && value.has("value")
        && value.get("value").isArray();
  }

  public static int peekFormulaType(JsonNode value) {
    return isFormulaWrapper(value) ? value.get("type").asInt() : -1;
  }

  /**
   * Unwraps formula / lookup values ({@code type} + {@code value}) as described in the official
   * Bitable record data structure. Scalar result types are stored as a one-element list.
   */
  public static JsonNode unwrapFormula(JsonNode value) {
    if (!isFormulaWrapper(value)) {
      return value;
    }
    int type = value.get("type").asInt();
    JsonNode inner = value.get("value");
    if (isScalarRecordType(type) && inner != null && inner.isArray() && inner.size() == 1) {
      return inner.get(0);
    }
    return inner;
  }

  /** Official value types that are not themselves a list (formula wraps them in a one-element list). */
  private static boolean isScalarRecordType(int type) {
    return switch (type) {
      case 2, 3, 5, 7, 13, 15, 18, 21, 22, 1001, 1002, 1005 -> true;
      default -> false;
    };
  }

  public static int hopTypeForAutomaticField(String name) {
    if (AUTOMATIC_CREATED_TIME.equals(name) || AUTOMATIC_MODIFIED_TIME.equals(name)) {
      return HOP_TYPE_DATE;
    }
    return HOP_TYPE_STRING;
  }

  public static Object toHopValue(JsonNode value, int hopType) {
    if (value == null || value.isNull() || value.isMissingNode()) {
      return null;
    }
    int formulaType = peekFormulaType(value);
    JsonNode unwrapped = unwrapFormula(value);
    if (unwrapped != null
        && unwrapped.isArray()
        && unwrapped.size() == 1
        && (hopType == HOP_TYPE_BOOLEAN
            || hopType == HOP_TYPE_INTEGER
            || hopType == HOP_TYPE_NUMBER
            || hopType == HOP_TYPE_DATE
            || isDateType(formulaType))) {
      unwrapped = unwrapped.get(0);
    }
    try {
      if (hopType == HOP_TYPE_STRING && isDateType(formulaType)) {
        Date date = toDate(unwrapped);
        return date == null
            ? null
            : formatBitableDate(date.getTime(), ZoneId.of("Asia/Shanghai"), formulaType != 5, null);
      }
      return switch (hopType) {
        case HOP_TYPE_BOOLEAN -> toBoolean(unwrapped);
        case HOP_TYPE_INTEGER -> toLong(unwrapped);
        case HOP_TYPE_NUMBER -> toDouble(unwrapped);
        case HOP_TYPE_DATE -> toDate(unwrapped);
        default -> flattenToString(unwrapped);
      };
    } catch (RuntimeException e) {
      return flattenToString(unwrapped);
    }
  }

  /**
   * Flatten a field value to display text, following the official record data structure:
   * https://open.feishu.cn/document/docs/bitable-v1/app-table-record/bitable-record-data-structure-overview
   */
  public static String flattenToString(JsonNode value) {
    value = unwrapFormula(value);
    if (value == null || value.isNull() || value.isMissingNode()) {
      return null;
    }
    if (value.isTextual() || value.isNumber() || value.isBoolean()) {
      return value.asText();
    }
    if (value.isArray()) {
      java.util.List<String> parts = new java.util.ArrayList<>();
      for (JsonNode item : value) {
        String part = flattenToString(item);
        if (part != null && !part.isBlank()) {
          parts.add(part);
        }
      }
      return parts.isEmpty() ? null : String.join(", ", parts);
    }
    if (value.isObject()) {
      if (value.has("link_record_ids")) {
        return flattenToString(value.get("link_record_ids"));
      }
      if (value.hasNonNull("full_address")) {
        return flattenToString(value.get("full_address"));
      }
      if (value.hasNonNull("text")) {
        String text = flattenToString(value.get("text"));
        if (value.hasNonNull("link")) {
          String link = flattenToString(value.get("link"));
          if (link != null
              && !link.isBlank()
              && !link.equals(text)
              && !link.regionMatches(true, 0, "mailto:", 0, 7)) {
            return text == null || text.isBlank() ? link : text + " (" + link + ")";
          }
        }
        return text;
      }
      if (value.hasNonNull("name")) {
        return flattenToString(value.get("name"));
      }
      if (value.hasNonNull("link")) {
        return flattenToString(value.get("link"));
      }
      return value.toString();
    }
    return value.toString();
  }

  private static Boolean toBoolean(JsonNode value) {
    if (value.isBoolean()) {
      return value.asBoolean();
    }
    if (value.isNumber()) {
      return value.asInt() != 0;
    }
    String text = flattenToString(value);
    if (text == null) {
      return null;
    }
    if ("true".equalsIgnoreCase(text) || "是".equals(text) || "1".equals(text)) {
      return true;
    }
    if ("false".equalsIgnoreCase(text) || "否".equals(text) || "0".equals(text)) {
      return false;
    }
    return value.asBoolean();
  }

  private static Long toLong(JsonNode value) {
    if (value.isNumber()) {
      return value.asLong();
    }
    String text = flattenToString(value);
    if (text == null || text.isBlank()) {
      return null;
    }
    return Long.parseLong(text.trim());
  }

  private static Double toDouble(JsonNode value) {
    if (value.isNumber()) {
      return value.asDouble();
    }
    String text = flattenToString(value);
    if (text == null || text.isBlank()) {
      return null;
    }
    return Double.parseDouble(text.trim());
  }

  private static Date toDate(JsonNode value) {
    if (value == null || value.isNull() || value.isMissingNode()) {
      return null;
    }
    if (value.isArray() && value.size() == 1) {
      return toDate(value.get(0));
    }
    if (value.isNumber()) {
      return new Date(value.asLong());
    }
    String text = flattenToString(value);
    if (text == null || text.isBlank()) {
      return null;
    }
    try {
      return new Date(Long.parseLong(text.trim()));
    } catch (NumberFormatException ignored) {
      // fall through and parse formatted dates
    }
    java.time.format.DateTimeFormatter[] formatters =
        new java.time.format.DateTimeFormatter[] {
          java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
          java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
          java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss"),
          java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd"),
          java.time.format.DateTimeFormatter.ISO_LOCAL_DATE
        };
    ZoneId zone = ZoneId.of("Asia/Shanghai");
    for (int i = 0; i < formatters.length; i++) {
      try {
        java.time.format.DateTimeFormatter formatter = formatters[i];
        if (i == 3 || i == 4) {
          return java.util.Date.from(
              java.time.LocalDate.parse(text.trim(), formatter).atStartOfDay(zone).toInstant());
        }
        return java.util.Date.from(
            java.time.LocalDateTime.parse(text.trim(), formatter).atZone(zone).toInstant());
      } catch (RuntimeException ignored) {
        // try the next pattern
      }
    }
    throw new IllegalArgumentException("Unable to parse date: " + text);
  }

  public static String abbreviate(String text) {
    if (text == null) {
      return "";
    }
    String trimmed = text.replaceAll("\s+", " ").trim();
    return trimmed.length() <= 400 ? trimmed : trimmed.substring(0, 400) + "...";
  }
}
