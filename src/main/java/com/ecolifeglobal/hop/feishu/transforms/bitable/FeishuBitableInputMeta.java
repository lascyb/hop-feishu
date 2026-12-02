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

import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.apache.hop.core.CheckResult;
import org.apache.hop.core.ICheckResult;
import org.apache.hop.core.annotations.Transform;
import org.apache.hop.core.exception.HopTransformException;
import org.apache.hop.core.row.IRowMeta;
import org.apache.hop.core.row.IValueMeta;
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

  public FeishuBitableInputMeta() {
    this.pageSize = "100";
    this.userIdType = "open_id";
    this.convertDates = Boolean.TRUE;
  }

  @Override
  public void setDefault() {
    pageSize = "100";
    userIdType = "open_id";
    automaticFields = false;
    convertDates = Boolean.TRUE;
  }

  public boolean isConvertDates() {
    return convertDates == null || convertDates;
  }

  public void setConvertDates(boolean convertDates) {
    this.convertDates = convertDates;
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
    inputRowMeta.addValueMeta(value(FIELD_RECORD_ID, name));
    inputRowMeta.addValueMeta(value(FIELD_FIELDS_JSON, name));
  }

  private IValueMeta value(String field, String origin) {
    IValueMeta meta = new ValueMetaString(field);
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
