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

package com.ecolifeglobal.hop.feishu.transforms.doc;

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
    id = "FeishuDocInput",
    image = "feishu-doc-input.svg",
    name = "i18n::FeishuDocInput.Name",
    description = "i18n::FeishuDocInput.Description",
    categoryDescription = "i18n:org.apache.hop.pipeline.transform:BaseTransform.Category.Input",
    keywords = "i18n::FeishuDocInput.keyword",
    documentationUrl = "https://github.com/lascyb/hop-feishu",
    classLoaderGroup = "hop-feishu")
public class FeishuDocInputMeta extends BaseTransformMeta<FeishuDocInput, FeishuDocInputData> {

  private static final Class<?> PKG = FeishuDocInputMeta.class;

  public static final String FIELD_DOCUMENT_ID = "document_id";
  public static final String FIELD_CONTENT = "content";

  @HopMetadataProperty private String connectionName;
  @HopMetadataProperty private String documentId;

  @Override
  public void setDefault() {
    // no defaults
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
    inputRowMeta.addValueMeta(string(FIELD_DOCUMENT_ID, name));
    inputRowMeta.addValueMeta(string(FIELD_CONTENT, name));
  }

  private IValueMeta string(String field, String origin) {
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
              BaseMessages.getString(PKG, "FeishuDocInput.Check.ConnectionMissing"),
              transformMeta));
    }
    if (Utils.isEmpty(documentId)) {
      remarks.add(
          new CheckResult(
              ICheckResult.TYPE_RESULT_ERROR,
              BaseMessages.getString(PKG, "FeishuDocInput.Check.DocumentMissing"),
              transformMeta));
    }
  }
}
