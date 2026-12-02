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
import org.apache.hop.core.row.IRowMeta;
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
    id = "FeishuBitableOutput",
    image = "feishu-bitable-output.svg",
    name = "i18n::FeishuBitableOutput.Name",
    description = "i18n::FeishuBitableOutput.Description",
    categoryDescription = "i18n:org.apache.hop.pipeline.transform:BaseTransform.Category.Output",
    keywords = "i18n::FeishuBitableOutput.keyword",
    documentationUrl = "https://github.com/lascyb/hop-feishu",
    classLoaderGroup = "hop-feishu")
public class FeishuBitableOutputMeta
    extends BaseTransformMeta<FeishuBitableOutput, FeishuBitableOutputData> {

  private static final Class<?> PKG = FeishuBitableOutputMeta.class;

  @HopMetadataProperty private String connectionName;
  @HopMetadataProperty private String appToken;
  @HopMetadataProperty private String tableId;
  @HopMetadataProperty private String recordIdField;
  @HopMetadataProperty private String batchSize;

  public FeishuBitableOutputMeta() {
    this.recordIdField = "record_id";
    this.batchSize = "100";
  }

  @Override
  public void setDefault() {
    recordIdField = "record_id";
    batchSize = "100";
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
              BaseMessages.getString(PKG, "FeishuBitableOutput.Check.ConnectionMissing"),
              transformMeta));
    }
    if (Utils.isEmpty(appToken) || Utils.isEmpty(tableId)) {
      remarks.add(
          new CheckResult(
              ICheckResult.TYPE_RESULT_ERROR,
              BaseMessages.getString(PKG, "FeishuBitableOutput.Check.TableMissing"),
              transformMeta));
    }
  }
}
