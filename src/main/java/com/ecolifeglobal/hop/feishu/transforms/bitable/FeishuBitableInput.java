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
import com.fasterxml.jackson.databind.JsonNode;
import java.time.ZoneId;
import java.util.List;
import org.apache.hop.core.exception.HopException;
import org.apache.hop.core.row.IValueMeta;
import org.apache.hop.core.row.RowDataUtil;
import org.apache.hop.core.util.Utils;
import org.apache.hop.pipeline.Pipeline;
import org.apache.hop.pipeline.PipelineMeta;
import org.apache.hop.pipeline.transform.BaseTransform;
import org.apache.hop.pipeline.transform.TransformMeta;

public class FeishuBitableInput
    extends BaseTransform<FeishuBitableInputMeta, FeishuBitableInputData> {

  public FeishuBitableInput(
      TransformMeta transformMeta,
      FeishuBitableInputMeta meta,
      FeishuBitableInputData data,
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
      int pageSize = 100;
      if (!Utils.isEmpty(meta.getPageSize())) {
        try {
          pageSize = Integer.parseInt(resolve(meta.getPageSize()).trim());
        } catch (NumberFormatException e) {
          throw new HopException("Invalid page size: " + meta.getPageSize(), e);
        }
      }
      String appToken = resolve(meta.getAppToken());
      String tableId = resolve(meta.getTableId());
      String viewId = resolve(meta.getViewId());
      String userIdType = resolve(meta.getUserIdType());
      if (Utils.isEmpty(userIdType)) {
        userIdType = "open_id";
      }
      List<String> fieldNames = FeishuJson.splitFieldNames(resolve(meta.getFieldNames()));
      JsonNode sort;
      JsonNode filter;
      try {
        sort = FeishuJson.parseOptionalJson(resolve(meta.getSortJson()), "sort");
        filter = FeishuJson.parseOptionalJson(resolve(meta.getFilterJson()), "filter");
      } catch (IllegalArgumentException e) {
        throw new HopException(e.getMessage(), e);
      }
      data.convertDates = meta.isConvertDates();
      data.fieldMetas = data.client.listBitableFields(appToken, tableId);
      data.outputRowMeta = new org.apache.hop.core.row.RowMeta();
      meta.addOutputFields(data.outputRowMeta, getTransformName(), this, data.fieldMetas);
      data.records =
          data.client
              .searchBitableRecords(
                  appToken,
                  tableId,
                  viewId,
                  fieldNames,
                  sort,
                  filter,
                  meta.isAutomaticFields(),
                  userIdType,
                  pageSize)
              .iterator();
    }

    if (data.records == null || !data.records.hasNext()) {
      setOutputDone();
      return false;
    }

    JsonNode record = data.records.next();
    Object[] row = RowDataUtil.allocateRowData(data.outputRowMeta.size());
    JsonNode convertedFields =
        FeishuJson.mergeAndConvertDates(
            record,
            data.fieldMetas,
            ZoneId.of("Asia/Shanghai"),
            data.convertDates);
    for (int i = 0; i < data.outputRowMeta.size(); i++) {
      IValueMeta valueMeta = data.outputRowMeta.getValueMeta(i);
      String name = valueMeta.getName();
      if (FeishuBitableInputMeta.FIELD_RECORD_ID.equals(name)) {
        row[i] = record.path("record_id").asText(null);
      } else if (FeishuBitableInputMeta.FIELD_FIELDS_JSON.equals(name)) {
        row[i] =
            convertedFields.isMissingNode() || convertedFields.isNull()
                ? "{}"
                : convertedFields.toString();
      } else {
        JsonNode raw = record.path("fields").path(name);
        if (raw.isMissingNode() || raw.isNull()) {
          raw = record.path(name);
        }
        row[i] = FeishuJson.toHopValue(raw, valueMeta.getType());
      }
    }
    putRow(data.outputRowMeta, row);
    incrementLinesInput();
    return true;
  }
}
