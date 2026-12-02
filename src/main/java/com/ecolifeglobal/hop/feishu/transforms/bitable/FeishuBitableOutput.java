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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.hop.core.exception.HopException;
import org.apache.hop.core.row.IValueMeta;
import org.apache.hop.core.util.Utils;
import org.apache.hop.pipeline.Pipeline;
import org.apache.hop.pipeline.PipelineMeta;
import org.apache.hop.pipeline.transform.BaseTransform;
import org.apache.hop.pipeline.transform.TransformMeta;

public class FeishuBitableOutput
    extends BaseTransform<FeishuBitableOutputMeta, FeishuBitableOutputData> {

  public FeishuBitableOutput(
      TransformMeta transformMeta,
      FeishuBitableOutputMeta meta,
      FeishuBitableOutputData data,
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
      if (!Utils.isEmpty(meta.getBatchSize())) {
        data.batchSize = Integer.parseInt(resolve(meta.getBatchSize()).trim());
      }
      if (data.batchSize <= 0) {
        data.batchSize = 100;
      }
      data.batchSize = Math.min(data.batchSize, 500);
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
        String recordIdField = resolve(meta.getRecordIdField());
        if (!Utils.isEmpty(recordIdField)) {
          data.recordIdIndex = data.inputRowMeta.indexOfValue(recordIdField);
        }
      }
    }

    if (row == null) {
      flush();
      setOutputDone();
      return false;
    }

    data.buffer.add(toFields(row));
    if (data.buffer.size() >= data.batchSize) {
      flush();
    }
    putRow(data.outputRowMeta, row);
    incrementLinesOutput();
    return true;
  }

  private Map<String, Object> toFields(Object[] row) throws HopException {
    int size = data.inputRowMeta.size();
    String[] names = new String[size];
    Object[] values = new Object[size];
    for (int i = 0; i < size; i++) {
      IValueMeta valueMeta = data.inputRowMeta.getValueMeta(i);
      names[i] = valueMeta.getName();
      values[i] = valueMeta.getNativeDataType(row[i]);
    }
    return FeishuJson.toBitableFields(names, values, data.recordIdIndex);
  }

  private void flush() throws HopException {
    if (data.buffer.isEmpty()) {
      return;
    }
    List<Map<String, Object>> batch = new ArrayList<>(data.buffer);
    data.buffer.clear();
    data.client.batchCreateBitableRecords(
        resolve(meta.getAppToken()), resolve(meta.getTableId()), batch);
    if (isBasic()) {
      logBasic("Wrote " + batch.size() + " records to Feishu Bitable");
    }
  }

  @Override
  public void dispose() {
    try {
      if (data != null && data.buffer != null && !data.buffer.isEmpty()) {
        flush();
      }
    } catch (Exception e) {
      logError("Unable to flush remaining Bitable records", e);
    }
    super.dispose();
  }
}
