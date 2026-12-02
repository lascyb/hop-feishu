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

import com.ecolifeglobal.hop.feishu.client.FeishuClient;
import com.ecolifeglobal.hop.feishu.client.FeishuJson;
import java.util.List;
import org.apache.hop.core.exception.HopException;
import org.apache.hop.core.row.RowDataUtil;
import org.apache.hop.pipeline.Pipeline;
import org.apache.hop.pipeline.PipelineMeta;
import org.apache.hop.pipeline.transform.BaseTransform;
import org.apache.hop.pipeline.transform.TransformMeta;

public class FeishuSpreadsheetInput
    extends BaseTransform<FeishuSpreadsheetInputMeta, FeishuSpreadsheetInputData> {

  public FeishuSpreadsheetInput(
      TransformMeta transformMeta,
      FeishuSpreadsheetInputMeta meta,
      FeishuSpreadsheetInputData data,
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
    if (first) {
      first = false;
      data.outputRowMeta = new org.apache.hop.core.row.RowMeta();
      meta.getFields(
          data.outputRowMeta, getTransformName(), null, null, this, getMetadataProvider());
      data.fieldNames = meta.resolvedFieldNames(this);
      List<List<Object>> values =
          data.client.getSpreadsheetValues(
              resolve(meta.getSpreadsheetToken()), resolve(meta.getRange()));
      int start = 0;
      if (meta.isIncludeHeader() && !values.isEmpty()) {
        start = 1;
      }
      data.rows = values.subList(start, values.size()).iterator();
    }

    if (data.rows == null || !data.rows.hasNext()) {
      setOutputDone();
      return false;
    }

    List<Object> cells = data.rows.next();
    Object[] row = RowDataUtil.allocateRowData(data.outputRowMeta.size());
    if (data.fieldNames == null || data.fieldNames.length == 0) {
      row[0] = FeishuJson.toJson(cells);
    } else {
      for (int i = 0; i < data.fieldNames.length; i++) {
        row[i] = i < cells.size() && cells.get(i) != null ? String.valueOf(cells.get(i)) : null;
      }
    }
    putRow(data.outputRowMeta, row);
    incrementLinesInput();
    return true;
  }
}
