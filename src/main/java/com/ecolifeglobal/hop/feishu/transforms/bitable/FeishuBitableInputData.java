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
import java.util.Iterator;
import java.util.Map;
import org.apache.hop.core.row.IRowMeta;
import org.apache.hop.pipeline.transform.BaseTransformData;
import org.apache.hop.pipeline.transform.ITransformData;

public class FeishuBitableInputData extends BaseTransformData implements ITransformData {
  public FeishuClient client;
  public IRowMeta outputRowMeta;
  public Iterator<JsonNode> records;
  public Map<String, FeishuJson.BitableField> fieldMetas;
  public boolean convertDates;
}
