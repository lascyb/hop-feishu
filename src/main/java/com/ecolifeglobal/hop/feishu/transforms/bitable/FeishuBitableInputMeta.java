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

package com.ecolifeglobal.hop.feishu.transforms.bitable;

import com.ecolifeglobal.hop.feishu.client.FeishuClient;
import com.ecolifeglobal.hop.feishu.client.FeishuJson;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import org.apache.hop.core.CheckResult;
import org.apache.hop.core.ICheckResult;
import org.apache.hop.core.annotations.Transform;
import org.apache.hop.core.exception.HopTransformException;
import org.apache.hop.core.row.IRowMeta;
import org.apache.hop.core.row.IValueMeta;
import org.apache.hop.core.row.value.ValueMetaFactory;
import org.apache.hop.core.row.value.ValueMetaString;
import org.apache.hop.core.util.Utils;
import org.apache.hop.core.variables.IVariables;
import org.apache.hop.i18n.BaseMessages;
import org.apache.hop.metadata.api.HopMetadataProperty;
import org.apache.hop.metadata.api.IHopMetadataProvider;
import org.apache.hop.pipeline.PipelineMeta;
import org.apache.hop.pipeline.transform.BaseTransformMeta;
import org.apache.hop.pipeline.transform.TransformMeta;

@Getter
@Setter
@Transform(
    id = "FeishuBitableInput",
    image = "feishu-bitable-input.svg",
    name = "i18n::FeishuBitableInput.Name",
    description = "i18n::FeishuBitableInput.Description",
    categoryDescription = "i18n:org.apache.hop.pipeline.transform:BaseTransform.Category.Input",
    keywords = "i18n::FeishuBitableInput.keyword",
    documentationUrl = "https://github.com/lascyb/hop-feishu",
    classLoaderGroup = "hop-feishu")
public class FeishuBitableInputMeta
    extends BaseTransformMeta<FeishuBitableInput, FeishuBitableInputData> {

  private static final Class<?> PKG = FeishuBitableInputMeta.class;

  public static final String FIELD_RECORD_ID = "record_id";
  public static final String FIELD_FIELDS_JSON = "fields_json";

  @HopMetadataProperty private String connectionName;
  @HopMetadataProperty private String appToken;
  @HopMetadataProperty private String tableId;
  @HopMetadataProperty private String viewId;
  @HopMetadataProperty private String pageSize;
  /** Comma-separated field names passed to the search API as field_names. */
  @HopMetadataProperty private String fieldNames;
  /** Query parameter user_id_type: open_id, union_id or user_id. */
  @HopMetadataProperty private String userIdType;
  /** Optional sort JSON array, as documented by the search API. */
  @HopMetadataProperty private String sortJson;
  /** Optional filter JSON object, as documented by the search API. */
  @HopMetadataProperty private String filterJson;
  @HopMetadataProperty private boolean automaticFields;
  /** Null or true: convert date / time fields from millisecond timestamps to readable strings. */
  @HopMetadataProperty private Boolean convertDates;
  /** Null or true: expand Bitable fields into typed output columns. */
  @HopMetadataProperty private Boolean outputTableFields;
  /** Null or true for older pipelines: also output the raw fields_json column. New transforms default to false. */
  @HopMetadataProperty private Boolean outputFieldsJson;

  public FeishuBitableInputMeta() {
    this.pageSize = "100";
    this.userIdType = "open_id";
    this.convertDates = Boolean.TRUE;
    this.outputTableFields = Boolean.TRUE;
    // Leave outputFieldsJson null so older pipelines keep the fields_json column.
  }

  @Override
  public void setDefault() {
    pageSize = "100";
    userIdType = "open_id";
    automaticFields = false;
    convertDates = Boolean.TRUE;
    outputTableFields = Boolean.TRUE;
    outputFieldsJson = Boolean.FALSE;
  }

  public boolean isConvertDates() {
    return convertDates == null || convertDates;
  }

  public void setConvertDates(boolean convertDates) {
    this.convertDates = convertDates;
  }

  public boolean isOutputTableFields() {
    return outputTableFields == null || outputTableFields;
  }

  public void setOutputTableFields(boolean outputTableFields) {
    this.outputTableFields = outputTableFields;
  }

  public boolean isOutputFieldsJson() {
    // Older 0.1.0 / 0.2.0 pipelines only had fields_json; keep it when the flag is absent.
    return outputFieldsJson == null || outputFieldsJson;
  }

  public void setOutputFieldsJson(boolean outputFieldsJson) {
    this.outputFieldsJson = outputFieldsJson;
  }

  @Override
  public void getFields(
      IRowMeta inputRowMeta,
      String name,
      IRowMeta[] info,
      TransformMeta nextTransform,
      IVariables variables,
      IHopMetadataProvider metadataProvider)
      throws HopTransformException {
    addOutputFields(inputRowMeta, name, variables, loadBitableFields(variables, metadataProvider));
  }

  public void addOutputFields(
      IRowMeta inputRowMeta,
      String origin,
      IVariables variables,
      Map<String, FeishuJson.BitableField> fields) {
    inputRowMeta.addValueMeta(value(FIELD_RECORD_ID, origin, IValueMeta.TYPE_STRING));
    if (isOutputFieldsJson()) {
      inputRowMeta.addValueMeta(value(FIELD_FIELDS_JSON, origin, IValueMeta.TYPE_STRING));
    }
    if (!isOutputTableFields()) {
      return;
    }
    List<String> requested = FeishuJson.splitFieldNames(resolve(variables, fieldNames));
    Set<String> requestedSet = requested.isEmpty() ? Set.of() : new LinkedHashSet<>(requested);
    if (fields != null && !fields.isEmpty()) {
      for (FeishuJson.BitableField field : fields.values()) {
        if (!requestedSet.isEmpty() && !requestedSet.contains(field.name)) {
          continue;
        }
        inputRowMeta.addValueMeta(value(field.name, origin, FeishuJson.hopType(field)));
      }
    } else {
      for (String field : requested) {
        if (!containsField(inputRowMeta, field)) {
          inputRowMeta.addValueMeta(value(field, origin, IValueMeta.TYPE_STRING));
        }
      }
    }
    if (automaticFields) {
      addAutomaticField(inputRowMeta, origin, FeishuJson.AUTOMATIC_CREATED_TIME, IValueMeta.TYPE_DATE);
      addAutomaticField(inputRowMeta, origin, FeishuJson.AUTOMATIC_MODIFIED_TIME, IValueMeta.TYPE_DATE);
      addAutomaticField(inputRowMeta, origin, FeishuJson.AUTOMATIC_CREATED_BY, IValueMeta.TYPE_STRING);
      addAutomaticField(inputRowMeta, origin, FeishuJson.AUTOMATIC_MODIFIED_BY, IValueMeta.TYPE_STRING);
    }
  }

  private void addAutomaticField(IRowMeta inputRowMeta, String origin, String field, int type) {
    if (!containsField(inputRowMeta, field)) {
      inputRowMeta.addValueMeta(value(field, origin, type));
    }
  }

  private static boolean containsField(IRowMeta inputRowMeta, String field) {
    return inputRowMeta.searchValueMeta(field) != null;
  }

  private Map<String, FeishuJson.BitableField> loadBitableFields(
      IVariables variables, IHopMetadataProvider metadataProvider) {
    try {
      if (metadataProvider == null
          || Utils.isEmpty(connectionName)
          || Utils.isEmpty(appToken)
          || Utils.isEmpty(tableId)) {
        return Map.of();
      }
      FeishuClient client =
          FeishuClient.create(metadataProvider, variables, null, connectionName);
      return client.listBitableFields(resolve(variables, appToken), resolve(variables, tableId));
    } catch (Exception e) {
      return Map.of();
    }
  }

  private static String resolve(IVariables variables, String value) {
    if (variables == null) {
      return value;
    }
    return variables.resolve(value);
  }

  private IValueMeta value(String field, String origin, int type) {
    IValueMeta meta;
    try {
      meta = ValueMetaFactory.createValueMeta(field, type);
    } catch (Exception e) {
      meta = new ValueMetaString(field);
    }
    meta.setOrigin(origin);
    return meta;
  }

  @Override
  public void check(
      List<ICheckResult> remarks,
      PipelineMeta pipelineMeta,
      TransformMeta transformMeta,
      IRowMeta prev,
      String[] input,
      String[] output,
      IRowMeta info,
      IVariables variables,
      IHopMetadataProvider metadataProvider) {
    if (Utils.isEmpty(connectionName)) {
      remarks.add(
          new CheckResult(
              ICheckResult.TYPE_RESULT_ERROR,
              BaseMessages.getString(PKG, "FeishuBitableInput.Check.ConnectionMissing"),
              transformMeta));
    }
    if (Utils.isEmpty(appToken) || Utils.isEmpty(tableId)) {
      remarks.add(
          new CheckResult(
              ICheckResult.TYPE_RESULT_ERROR,
              BaseMessages.getString(PKG, "FeishuBitableInput.Check.TableMissing"),
              transformMeta));
    }
  }
}
