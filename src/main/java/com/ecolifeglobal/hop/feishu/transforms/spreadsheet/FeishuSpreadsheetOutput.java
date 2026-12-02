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
import java.util.ArrayList;
import java.util.List;
import org.apache.hop.core.exception.HopException;
import org.apache.hop.core.row.IValueMeta;
import org.apache.hop.pipeline.Pipeline;
import org.apache.hop.pipeline.PipelineMeta;
import org.apache.hop.pipeline.transform.BaseTransform;
import org.apache.hop.pipeline.transform.TransformMeta;

public class FeishuSpreadsheetOutput
    extends BaseTransform<FeishuSpreadsheetOutputMeta, FeishuSpreadsheetOutputData> {

  public FeishuSpreadsheetOutput(
      TransformMeta transformMeta,
      FeishuSpreadsheetOutputMeta meta,
      FeishuSpreadsheetOutputData data,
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
    Object[] row = getRow();
    if (first) {
      first = false;
      data.inputRowMeta = getInputRowMeta();
      if (data.inputRowMeta == null && row == null) {
        setOutputDone();
        return false;
      }
      if (data.inputRowMeta != null) {
        data.outputRowMeta = data.inputRowMeta.clone();
        if (meta.isWriteHeader()) {
          List<Object> header = new ArrayList<>();
          for (int i = 0; i < data.inputRowMeta.size(); i++) {
            header.add(data.inputRowMeta.getValueMeta(i).getName());
          }
          data.buffer.add(header);
        }
      }
    }

    if (row == null) {
      flush();
      setOutputDone();
      return false;
    }

    data.buffer.add(toCells(row));
    putRow(data.outputRowMeta, row);
    incrementLinesOutput();
    return true;
  }

  private List<Object> toCells(Object[] row) throws HopException {
    List<Object> cells = new ArrayList<>(data.inputRowMeta.size());
    for (int i = 0; i < data.inputRowMeta.size(); i++) {
      IValueMeta valueMeta = data.inputRowMeta.getValueMeta(i);
      cells.add(FeishuJson.toFeishuValue(valueMeta.getNativeDataType(row[i])));
    }
    return cells;
  }

  private void flush() throws HopException {
    if (data.buffer.isEmpty()) {
      return;
    }
    data.client.putSpreadsheetValues(
        resolve(meta.getSpreadsheetToken()), resolve(meta.getRange()), data.buffer);
    if (isBasic()) {
      logBasic("Wrote " + data.buffer.size() + " rows to Feishu Spreadsheet");
    }
    data.buffer.clear();
  }

  @Override
  public void dispose() {
    try {
      if (data != null && data.buffer != null && !data.buffer.isEmpty()) {
        flush();
      }
    } catch (Exception e) {
      logError("Unable to flush remaining spreadsheet rows", e);
    }
    super.dispose();
  }
}
