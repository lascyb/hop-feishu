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

package com.ecolifeglobal.hop.feishu.metadata;

import com.ecolifeglobal.hop.feishu.client.FeishuClient;
import java.io.Serializable;
import lombok.Getter;
import lombok.Setter;
import org.apache.hop.core.gui.plugin.GuiElementType;
import org.apache.hop.core.gui.plugin.GuiPlugin;
import org.apache.hop.core.gui.plugin.GuiWidgetElement;
import org.apache.hop.metadata.api.HopMetadata;
import org.apache.hop.metadata.api.HopMetadataBase;
import org.apache.hop.metadata.api.HopMetadataCategory;
import org.apache.hop.metadata.api.HopMetadataProperty;
import org.apache.hop.metadata.api.IHopMetadata;

/** Named Feishu / Lark application credentials used by the Feishu transforms. */
@Getter
@Setter
@GuiPlugin(classLoaderGroup = "hop-feishu")
@HopMetadata(
    key = "feishu-connection",
    name = "i18n::FeishuConnection.Name",
    description = "i18n::FeishuConnection.Description",
    image = "feishu-connection.svg",
    category = HopMetadataCategory.CONNECTIONS,
    documentationUrl = "https://github.com/lascyb/hop-feishu",
    classLoaderGroup = "hop-feishu")
public class FeishuConnection extends HopMetadataBase implements Serializable, IHopMetadata {

  private static final String PARENT = FeishuConnectionEditor.GUI_WIDGETS_PARENT_ID;

  @GuiWidgetElement(
      id = "10000-description",
      parentId = PARENT,
      type = GuiElementType.TEXT,
      label = "i18n::FeishuConnection.Description.Label",
      toolTip = "i18n::FeishuConnection.Description.Tooltip")
  @HopMetadataProperty
  private String description;

  @GuiWidgetElement(
      id = "10010-app-id",
      parentId = PARENT,
      type = GuiElementType.TEXT,
      label = "i18n::FeishuConnection.AppId.Label",
      toolTip = "i18n::FeishuConnection.AppId.Tooltip")
  @HopMetadataProperty
  private String appId;

  @GuiWidgetElement(
      id = "10020-app-secret",
      parentId = PARENT,
      type = GuiElementType.TEXT,
      password = true,
      label = "i18n::FeishuConnection.AppSecret.Label",
      toolTip = "i18n::FeishuConnection.AppSecret.Tooltip")
  @HopMetadataProperty(password = true)
  private String appSecret;

  @GuiWidgetElement(
      id = "10030-base-url",
      parentId = PARENT,
      type = GuiElementType.TEXT,
      label = "i18n::FeishuConnection.BaseUrl.Label",
      toolTip = "i18n::FeishuConnection.BaseUrl.Tooltip")
  @HopMetadataProperty
  private String baseUrl;

  public FeishuConnection() {
    this.baseUrl = FeishuClient.DEFAULT_BASE_URL;
  }
}
