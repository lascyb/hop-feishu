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

import com.ecolifeglobal.hop.feishu.client.FeishuClient;
import org.apache.hop.core.exception.HopException;
import org.apache.hop.core.row.RowDataUtil;
import org.apache.hop.pipeline.Pipeline;
import org.apache.hop.pipeline.PipelineMeta;
import org.apache.hop.pipeline.transform.BaseTransform;
import org.apache.hop.pipeline.transform.TransformMeta;

public class FeishuDocInput extends BaseTransform<FeishuDocInputMeta, FeishuDocInputData> {

  public FeishuDocInput(
      TransformMeta transformMeta,
      FeishuDocInputMeta meta,
      FeishuDocInputData data,
      int copyNr,
      PipelineMeta pipelineMeta,
      Pipeline pipeline) {
    super(transformMeta, meta, data, copyNr, pipelineMeta, pipeline);
  }

  @Override
  public boolean init() {
    if (!super.init()) {
      return false;
    }
    try {
      data.client =
          FeishuClient.create(getMetadataProvider(), this, getLogChannel(), meta.getConnectionName());
    } catch (Exception e) {
      logError("Unable to initialize the Feishu client", e);
      return false;
    }
    return true;
  }

  @Override
  public boolean processRow() throws HopException {
    if (data.done) {
      setOutputDone();
      return false;
    }
    data.done = true;
    data.outputRowMeta = new org.apache.hop.core.row.RowMeta();
    meta.getFields(
        data.outputRowMeta, getTransformName(), null, null, this, getMetadataProvider());
    String documentId = resolve(meta.getDocumentId());
    String content = data.client.getDocumentRawContent(documentId);
    Object[] row = RowDataUtil.allocateRowData(data.outputRowMeta.size());
    row[0] = documentId;
    row[1] = content;
    putRow(data.outputRowMeta, row);
    incrementLinesInput();
    return true;
  }
}
