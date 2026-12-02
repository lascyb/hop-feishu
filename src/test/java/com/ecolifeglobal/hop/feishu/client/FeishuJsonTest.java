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
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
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

  @Test
  void convertsMillisecondTimestampsToReadableDates() throws Exception {
    // 2026-12-02 12:00:00 Asia/Shanghai
    long millis = 1796184000000L;
    FeishuJson.BitableField dateOnly =
        new FeishuJson.BitableField("日期", 5, "yyyy/MM/dd", "Asia/Shanghai");
    FeishuJson.BitableField dateTime =
        new FeishuJson.BitableField("时间", 5, "yyyy-MM-dd HH:mm", "Asia/Shanghai");
    FeishuJson.BitableField text = new FeishuJson.BitableField("备注", 1, null, null);
    ObjectNode record = FeishuJson.MAPPER.createObjectNode();
    record.put("record_id", "rec1");
    ObjectNode fields = record.putObject("fields");
    fields.put("日期", millis);
    fields.put("时间", millis);
    fields.put("备注", "hello");
    fields.put("金额", 12.5);
    record.put("created_time", millis);

    ObjectNode converted =
        FeishuJson.mergeAndConvertDates(
            record, Map.of("日期", dateOnly, "时间", dateTime, "备注", text), ZoneId.of("Asia/Shanghai"), true);
    assertEquals("2026/12/02", converted.path("日期").asText());
    assertEquals("2026-12-02 12:00", converted.path("时间").asText());
    assertEquals("hello", converted.path("备注").asText());
    assertEquals(12.5, converted.path("金额").asDouble());
    assertEquals("2026-12-02 12:00:00", converted.path("created_time").asText());

    ObjectNode raw =
        FeishuJson.mergeAndConvertDates(
            record, Map.of("日期", dateOnly), ZoneId.of("Asia/Shanghai"), false);
    assertEquals(millis, raw.path("日期").asLong());
    assertEquals(millis, raw.path("created_time").asLong());
  }

  @Test
  void flattensComplexFieldValuesAndMapsHopTypes() throws Exception {
    JsonNode single = FeishuJson.readTree("{\"text\":\"进行中\"}");
    JsonNode multi = FeishuJson.readTree("[{\"text\":\"A\"},{\"text\":\"B\"}]");
    JsonNode users = FeishuJson.readTree("[{\"id\":\"ou_1\",\"name\":\"张三\"}]");
    assertEquals("进行中", FeishuJson.flattenToString(single));
    assertEquals("A, B", FeishuJson.flattenToString(multi));
    assertEquals("张三", FeishuJson.flattenToString(users));

    FeishuJson.BitableField dateField = new FeishuJson.BitableField("日期", 5, "yyyy-MM-dd", "Asia/Shanghai");
    FeishuJson.BitableField numberField = new FeishuJson.BitableField("金额", 2, null, null);
    FeishuJson.BitableField flagField = new FeishuJson.BitableField("是否优先", 7, null, null);
    assertEquals(FeishuJson.HOP_TYPE_DATE, FeishuJson.hopType(dateField));
    assertEquals(FeishuJson.HOP_TYPE_NUMBER, FeishuJson.hopType(numberField));
    assertEquals(FeishuJson.HOP_TYPE_BOOLEAN, FeishuJson.hopType(flagField));

    long millis = 1796184000000L;
    Date date = (Date) FeishuJson.toHopValue(FeishuJson.MAPPER.valueToTree(millis), FeishuJson.HOP_TYPE_DATE);
    assertEquals(millis, date.getTime());
    assertEquals(12.5, FeishuJson.toHopValue(FeishuJson.MAPPER.valueToTree(12.5), FeishuJson.HOP_TYPE_NUMBER));
    assertEquals(Boolean.TRUE, FeishuJson.toHopValue(FeishuJson.MAPPER.valueToTree(true), FeishuJson.HOP_TYPE_BOOLEAN));
    assertEquals("进行中", FeishuJson.toHopValue(single, FeishuJson.HOP_TYPE_STRING));
  }

  @Test
  void flattensOfficialBitableRecordStructures() throws Exception {
    // type 1 text segments
    assertEquals(
        "Update the company website",
        FeishuJson.flattenToString(
            FeishuJson.readTree("[{\"text\":\"Update the company website\",\"type\":\"text\"}]")));
    // type 3 / 4 choice
    assertEquals("In Progress", FeishuJson.flattenToString(FeishuJson.readTree("\"In Progress\"")));
    assertEquals(
        "Approval Integration, Office Management",
        FeishuJson.flattenToString(
            FeishuJson.readTree("[\"Approval Integration\",\"Office Management\"]")));
    // type 11 person list
    assertEquals(
        "Huang Paopao",
        FeishuJson.flattenToString(
            FeishuJson.readTree(
                "[{\"id\":\"ou_1\",\"name\":\"Huang Paopao\",\"en_name\":\"Amanda Huang\"}]")));
    // type 15 hyperlink
    assertEquals(
        "Feishu Open Platform (https://open.feishu.cn/document/home/index)",
        FeishuJson.flattenToString(
            FeishuJson.readTree(
                "{\"link\":\"https://open.feishu.cn/document/home/index\",\"text\":\"Feishu Open Platform\"}")));
    // type 17 attachment
    assertEquals(
        "58cc930b89.png",
        FeishuJson.flattenToString(
            FeishuJson.readTree("[{\"file_token\":\"J7GdbgNWWoD1fwx7oWccxdgknIe\",\"name\":\"58cc930b89.png\",\"type\":\"image/png\"}]")));
    // type 18 / 21 association
    assertEquals(
        "reclzUoBLn, rec7bYQoX1",
        FeishuJson.flattenToString(
            FeishuJson.readTree("{\"link_record_ids\":[\"reclzUoBLn\",\"rec7bYQoX1\"]}")));
    // type 19 / 20 formula or lookup
    assertEquals(
        "✅ Normal",
        FeishuJson.flattenToString(
            FeishuJson.readTree("{\"type\":1,\"value\":[{\"text\":\"✅ Normal\",\"type\":\"text\"}]}")));
    Date formulaDate =
        (Date)
            FeishuJson.toHopValue(
                FeishuJson.readTree("{\"type\":5,\"value\":[1675526400000]}"),
                FeishuJson.HOP_TYPE_DATE);
    assertEquals(1675526400000L, formulaDate.getTime());
    // type 22 location
    assertEquals(
        "ByteDance, Beijing, Haidian District, 10 Xueqing Road, Xueqing Jiachang Building",
        FeishuJson.flattenToString(
            FeishuJson.readTree(
                "{\"name\":\"ByteDance\",\"full_address\":\"ByteDance, Beijing, Haidian District, 10 Xueqing Road, Xueqing Jiachang Building\"}")));
    // type 23 group is text, not a date
    assertEquals(
        FeishuJson.HOP_TYPE_STRING,
        FeishuJson.hopType(new FeishuJson.BitableField("群组", 23, "GroupChat", null, null)));
    assertEquals(
        FeishuJson.HOP_TYPE_DATE,
        FeishuJson.hopType(new FeishuJson.BitableField("创建时间", 1001, "CreatedTime", null, null)));
  }

  @Test
  void splitsFieldNamesAndParsesOptionalJson() {
    assertEquals(List.of("备注", "文本", "日期"), FeishuJson.splitFieldNames("备注, 文本，日期"));
    assertTrue(FeishuJson.splitFieldNames("").isEmpty());
    JsonNode sort = FeishuJson.parseOptionalJson("[{\"field_name\":\"日期\",\"desc\":true}]", "sort");
    assertEquals("日期", sort.get(0).path("field_name").asText());
    assertTrue(sort.get(0).path("desc").asBoolean());
    assertEquals(null, FeishuJson.parseOptionalJson("  ", "filter"));
  }
}
