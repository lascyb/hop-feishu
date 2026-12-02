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

import com.ecolifeglobal.hop.feishu.metadata.FeishuConnection;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.hop.core.Const;
import org.apache.hop.core.encryption.Encr;
import org.apache.hop.core.exception.HopException;
import org.apache.hop.core.logging.ILogChannel;
import org.apache.hop.core.util.Utils;
import org.apache.hop.core.variables.IVariables;
import org.apache.hop.metadata.api.IHopMetadataProvider;

/** Minimal Feishu / Lark Open API client using the JDK HTTP client. */
public class FeishuClient {

  public static final String DEFAULT_BASE_URL = "https://open.feishu.cn";

  private final HttpClient http;
  private final String baseUrl;
  private final String appId;
  private final String appSecret;
  private final ILogChannel log;

  private String token;
  private long tokenExpireAtMillis;

  public FeishuClient(String baseUrl, String appId, String appSecret, ILogChannel log) {
    this.baseUrl = trimSlash(Utils.isEmpty(baseUrl) ? DEFAULT_BASE_URL : baseUrl);
    this.appId = appId;
    this.appSecret = appSecret;
    this.log = log;
    this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
  }

  public static FeishuClient create(
      FeishuConnection connection, IVariables variables, ILogChannel log) throws HopException {
    if (connection == null) {
      throw new HopException("Feishu connection is not set");
    }
    String baseUrl = resolve(variables, Const.NVL(connection.getBaseUrl(), DEFAULT_BASE_URL));
    String appId = resolve(variables, connection.getAppId());
    String secret = resolve(variables, connection.getAppSecret());
    if (!Utils.isEmpty(secret)) {
      secret = Encr.decryptPasswordOptionallyEncrypted(secret);
    }
    if (Utils.isEmpty(appId) || Utils.isEmpty(secret)) {
      throw new HopException("Feishu connection is missing app id or app secret");
    }
    return new FeishuClient(baseUrl, appId, secret, log);
  }

  public static FeishuConnection loadConnection(
      IHopMetadataProvider metadataProvider, IVariables variables, String name)
      throws HopException {
    if (metadataProvider == null) {
      throw new HopException("Metadata provider is not available");
    }
    String resolved = resolve(variables, name);
    if (Utils.isEmpty(resolved)) {
      throw new HopException("Feishu connection name is empty");
    }
    try {
      FeishuConnection connection =
          metadataProvider.getSerializer(FeishuConnection.class).load(resolved);
      if (connection == null) {
        throw new HopException("Feishu connection '" + resolved + "' was not found");
      }
      return connection;
    } catch (HopException e) {
      throw e;
    } catch (Exception e) {
      throw new HopException("Unable to load Feishu connection '" + resolved + "'", e);
    }
  }

  public static FeishuClient create(
      IHopMetadataProvider metadataProvider,
      IVariables variables,
      ILogChannel log,
      String connectionName)
      throws HopException {
    return create(loadConnection(metadataProvider, variables, connectionName), variables, log);
  }

  public String testConnection() throws HopException {
    tenantAccessToken();
    return "tenant_access_token ok";
  }

  public synchronized String tenantAccessToken() throws HopException {
    if (token != null && System.currentTimeMillis() < tokenExpireAtMillis) {
      return token;
    }
    Map<String, String> body = new LinkedHashMap<>();
    body.put("app_id", appId);
    body.put("app_secret", appSecret);
    JsonNode resp =
        request("POST", "/open-apis/auth/v3/tenant_access_token/internal", null, body, false);
    String accessToken = text(resp, "tenant_access_token");
    if (Utils.isEmpty(accessToken)) {
      throw new FeishuApiException("Feishu token response did not contain tenant_access_token");
    }
    int expire = resp.path("expire").asInt(7200);
    this.token = accessToken;
    this.tokenExpireAtMillis = System.currentTimeMillis() + Math.max(60, expire - 180) * 1000L;
    if (log != null && log.isDetailed()) {
      log.logDetailed("Obtained Feishu tenant access token, expires in " + expire + "s");
    }
    return token;
  }

  public Map<String, FeishuJson.BitableField> listBitableFields(String appToken, String tableId)
      throws HopException {
    Map<String, FeishuJson.BitableField> fields = new LinkedHashMap<>();
    String pageToken = null;
    do {
      Map<String, String> query = new LinkedHashMap<>();
      query.put("page_size", "100");
      if (!Utils.isEmpty(pageToken)) {
        query.put("page_token", pageToken);
      }
      JsonNode data =
          request(
                  "GET",
                  "/open-apis/bitable/v1/apps/"
                      + FeishuJson.encodePath(appToken)
                      + "/tables/"
                      + FeishuJson.encodePath(tableId)
                      + "/fields",
                  query,
                  null,
                  true)
              .path("data");
      JsonNode items = data.path("items");
      if (items.isArray()) {
        for (JsonNode item : items) {
          String name = item.path("field_name").asText("");
          if (Utils.isEmpty(name)) {
            continue;
          }
          JsonNode property = item.path("property");
          String formatter = textOrNull(property, "date_formatter");
          String timeZone = textOrNull(property, "display_time_zone");
          String uiType = textOrNull(item, "ui_type");
          fields.put(
              name,
              new FeishuJson.BitableField(
                  name, item.path("type").asInt(0), uiType, formatter, timeZone));
        }
      }
      if (data.path("has_more").asBoolean(false)) {
        pageToken = data.path("page_token").asText(null);
      } else {
        pageToken = null;
      }
    } while (!Utils.isEmpty(pageToken));
    return fields;
  }

  public List<JsonNode> searchBitableRecords(
      String appToken,
      String tableId,
      String viewId,
      List<String> fieldNames,
      JsonNode sort,
      JsonNode filter,
      boolean automaticFields,
      String userIdType,
      int pageSize)
      throws HopException {
    List<JsonNode> all = new ArrayList<>();
    String pageToken = null;
    int size = pageSize <= 0 ? 100 : Math.min(pageSize, 500);
    ObjectNode body = FeishuJson.MAPPER.createObjectNode();
    if (!Utils.isEmpty(viewId)) {
      body.put("view_id", viewId);
    }
    if (fieldNames != null && !fieldNames.isEmpty()) {
      ArrayNode names = body.putArray("field_names");
      for (String name : fieldNames) {
        if (!Utils.isEmpty(name)) {
          names.add(name);
        }
      }
      if (names.isEmpty()) {
        body.remove("field_names");
      }
    }
    if (sort != null && !sort.isNull() && !sort.isMissingNode()) {
      body.set("sort", sort);
    }
    if (filter != null && !filter.isNull() && !filter.isMissingNode()) {
      body.set("filter", filter);
    }
    body.put("automatic_fields", automaticFields);

    do {
      Map<String, String> query = new LinkedHashMap<>();
      query.put("page_size", String.valueOf(size));
      if (!Utils.isEmpty(userIdType)) {
        query.put("user_id_type", userIdType);
      }
      if (!Utils.isEmpty(pageToken)) {
        query.put("page_token", pageToken);
      }
      JsonNode data =
          request(
                  "POST",
                  "/open-apis/bitable/v1/apps/"
                      + FeishuJson.encodePath(appToken)
                      + "/tables/"
                      + FeishuJson.encodePath(tableId)
                      + "/records/search",
                  query,
                  body,
                  true)
              .path("data");
      JsonNode items = data.path("items");
      if (items.isArray()) {
        for (JsonNode item : items) {
          all.add(item);
        }
      }
      if (data.path("has_more").asBoolean(false)) {
        pageToken = data.path("page_token").asText(null);
      } else {
        pageToken = null;
      }
    } while (!Utils.isEmpty(pageToken));
    return all;
  }

  public List<JsonNode> listBitableRecords(
      String appToken, String tableId, String viewId, int pageSize) throws HopException {
    return searchBitableRecords(
        appToken, tableId, viewId, null, null, null, false, "open_id", pageSize);
  }

  private static String textOrNull(JsonNode node, String field) {
    if (node == null || node.isMissingNode() || node.isNull()) {
      return null;
    }
    JsonNode value = node.get(field);
    if (value == null || value.isMissingNode() || value.isNull()) {
      return null;
    }
    String text = value.asText();
    return Utils.isEmpty(text) ? null : text;
  }


  public JsonNode batchCreateBitableRecords(
      String appToken, String tableId, List<Map<String, Object>> records) throws HopException {
    ArrayNode array = FeishuJson.MAPPER.createArrayNode();
    for (Map<String, Object> fields : records) {
      array.add(FeishuJson.record(fields));
    }
    ObjectNode body = FeishuJson.MAPPER.createObjectNode();
    body.set("records", array);
    return request(
        "POST",
        "/open-apis/bitable/v1/apps/"
            + FeishuJson.encodePath(appToken)
            + "/tables/"
            + FeishuJson.encodePath(tableId)
            + "/records/batch_create",
        null,
        body,
        true);
  }

  public List<List<Object>> getSpreadsheetValues(String spreadsheetToken, String range)
      throws HopException {
    JsonNode data =
        request(
                "GET",
                "/open-apis/sheets/v2/spreadsheets/"
                    + FeishuJson.encodePath(spreadsheetToken)
                    + "/values/"
                    + FeishuJson.encodePath(range),
                null,
                null,
                true)
            .path("data")
            .path("valueRange")
            .path("values");
    List<List<Object>> rows = new ArrayList<>();
    if (data.isArray()) {
      for (JsonNode row : data) {
        List<Object> cells = new ArrayList<>();
        if (row.isArray()) {
          for (JsonNode cell : row) {
            cells.add(jsonValue(cell));
          }
        }
        rows.add(cells);
      }
    }
    return rows;
  }

  public void putSpreadsheetValues(String spreadsheetToken, String range, List<List<Object>> values)
      throws HopException {
    ObjectNode valueRange = FeishuJson.MAPPER.createObjectNode();
    valueRange.put("range", range);
    valueRange.set("values", FeishuJson.MAPPER.valueToTree(values));
    ObjectNode body = FeishuJson.MAPPER.createObjectNode();
    body.set("valueRange", valueRange);
    request(
        "PUT",
        "/open-apis/sheets/v2/spreadsheets/" + FeishuJson.encodePath(spreadsheetToken) + "/values",
        null,
        body,
        true);
  }

  public String getDocumentRawContent(String documentId) throws HopException {
    JsonNode data =
        request(
                "GET",
                "/open-apis/docx/v1/documents/" + FeishuJson.encodePath(documentId) + "/raw_content",
                null,
                null,
                true)
            .path("data");
    return data.path("content").asText("");
  }

  public JsonNode request(
      String method, String path, Map<String, String> query, Object body, boolean authorized)
      throws HopException {
    StringBuilder uri = new StringBuilder(baseUrl).append(path);
    if (query != null && !query.isEmpty()) {
      boolean first = !path.contains("?");
      for (Map.Entry<String, String> entry : query.entrySet()) {
        if (entry.getValue() == null) {
          continue;
        }
        uri.append(first ? '?' : '&');
        first = false;
        uri.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8))
            .append('=')
            .append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
      }
    }

    HttpRequest.Builder builder =
        HttpRequest.newBuilder(URI.create(uri.toString()))
            .timeout(Duration.ofSeconds(60))
            .header("Content-Type", "application/json; charset=utf-8");
    if (authorized) {
      builder.header("Authorization", "Bearer " + tenantAccessToken());
    }

    String payload = body == null ? null : (body instanceof String s ? s : FeishuJson.toJson(body));
    HttpRequest.BodyPublisher publisher =
        payload == null
            ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8);
    builder.method(method, publisher);

    if (log != null && log.isDebug()) {
      log.logDebug("Feishu " + method + " " + path);
    }

    HttpResponse<String> response;
    try {
      response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new FeishuApiException("Interrupted while calling Feishu API " + path, e);
    } catch (IOException e) {
      throw new FeishuApiException("Failed to call Feishu API " + path, e);
    }

    int status = response.statusCode();
    String responseBody = Const.NVL(response.body(), "");
    if (status < 200 || status >= 300) {
      throw new FeishuApiException(
          "Feishu API HTTP " + status + " for " + method + " " + path + ": " + FeishuJson.abbreviate(responseBody),
          0,
          status,
          null);
    }
    if (Utils.isEmpty(responseBody)) {
      return FeishuJson.MAPPER.createObjectNode();
    }
    JsonNode json = FeishuJson.readTree(responseBody);
    int code = json.path("code").asInt(0);
    if (code != 0) {
      String msg = json.path("msg").asText(json.path("message").asText("error"));
      throw new FeishuApiException(
          "Feishu API error " + code + " for " + method + " " + path + ": " + msg,
          code,
          status,
          null);
    }
    return json;
  }

  private static Object jsonValue(JsonNode node) {
    if (node == null || node.isNull()) {
      return null;
    }
    if (node.isNumber()) {
      if (node.isIntegralNumber()) {
        return node.longValue();
      }
      return node.doubleValue();
    }
    if (node.isBoolean()) {
      return node.booleanValue();
    }
    if (node.isTextual()) {
      return node.asText();
    }
    return node.toString();
  }

  private static String text(JsonNode node, String field) {
    JsonNode value = node.path(field);
    return value.isMissingNode() || value.isNull() ? null : value.asText(null);
  }

  private static String resolve(IVariables variables, String value) {
    if (value == null) {
      return null;
    }
    return variables == null ? value : variables.resolve(value);
  }

  private static String trimSlash(String url) {
    if (url == null) {
      return DEFAULT_BASE_URL;
    }
    String trimmed = url.trim();
    while (trimmed.endsWith("/")) {
      trimmed = trimmed.substring(0, trimmed.length() - 1);
    }
    return trimmed;
  }
}
