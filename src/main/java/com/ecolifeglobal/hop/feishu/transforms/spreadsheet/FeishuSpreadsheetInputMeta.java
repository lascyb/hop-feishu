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

package com.ecolifeglobal.hop.feishu.transforms.spreadsheet;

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
    id = "FeishuSpreadsheetInput",
    image = "feishu-spreadsheet-input.svg",
    name = "i18n::FeishuSpreadsheetInput.Name",
    description = "i18n::FeishuSpreadsheetInput.Description",
    categoryDescription = "i18n:org.apache.hop.pipeline.transform:BaseTransform.Category.Input",
    keywords = "i18n::FeishuSpreadsheetInput.keyword",
    documentationUrl = "https://github.com/lascyb/hop-feishu",
    classLoaderGroup = "hop-feishu")
public class FeishuSpreadsheetInputMeta
    extends BaseTransformMeta<FeishuSpreadsheetInput, FeishuSpreadsheetInputData> {

  private static final Class<?> PKG = FeishuSpreadsheetInputMeta.class;

  public static final String FIELD_ROW_JSON = "row_json";

  @HopMetadataProperty private String connectionName;
  @HopMetadataProperty private String spreadsheetToken;
  @HopMetadataProperty private String range;
  @HopMetadataProperty private String fieldNames;
  @HopMetadataProperty private boolean includeHeader;

  @Override
  public void setDefault() {
    includeHeader = true;
  }

  public String[] resolvedFieldNames(IVariables variables) {
    String raw = fieldNames;
    if (variables != null && raw != null) {
      raw = variables.resolve(raw);
    }
    if (Utils.isEmpty(raw)) {
      return new String[0];
    }
    String[] parts = raw.split(",");
    List<String> names = new java.util.ArrayList<>();
    for (String part : parts) {
      String name = part.trim();
      if (!name.isEmpty()) {
        names.add(name);
      }
    }
    return names.toArray(new String[0]);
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
    String[] names = resolvedFieldNames(variables);
    if (names.length == 0) {
      IValueMeta json = new ValueMetaString(FIELD_ROW_JSON);
      json.setOrigin(name);
      inputRowMeta.addValueMeta(json);
      return;
    }
    for (String field : names) {
      IValueMeta valueMeta = new ValueMetaString(field);
      valueMeta.setOrigin(name);
      inputRowMeta.addValueMeta(valueMeta);
    }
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
              BaseMessages.getString(PKG, "FeishuSpreadsheetInput.Check.ConnectionMissing"),
              transformMeta));
    }
    if (Utils.isEmpty(spreadsheetToken) || Utils.isEmpty(range)) {
      remarks.add(
          new CheckResult(
              ICheckResult.TYPE_RESULT_ERROR,
              BaseMessages.getString(PKG, "FeishuSpreadsheetInput.Check.RangeMissing"),
              transformMeta));
    }
  }
}
