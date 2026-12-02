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

import com.ecolifeglobal.hop.feishu.metadata.FeishuConnection;
import com.ecolifeglobal.hop.feishu.ui.TransformDialogSupport;
import org.apache.hop.core.Const;
import org.apache.hop.core.util.Utils;
import org.apache.hop.core.variables.IVariables;
import org.apache.hop.i18n.BaseMessages;
import org.apache.hop.pipeline.PipelineMeta;
import org.apache.hop.pipeline.transform.ITransformMeta;
import org.apache.hop.ui.core.dialog.BaseDialog;
import org.apache.hop.ui.core.widget.MetaSelectionLine;
import org.apache.hop.ui.core.widget.TextVar;
import org.apache.hop.ui.pipeline.transform.BaseTransformDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FormAttachment;
import org.eclipse.swt.layout.FormData;
import org.eclipse.swt.layout.FormLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

public class FeishuBitableInputDialog extends BaseTransformDialog {

  private static final Class<?> PKG = FeishuBitableInputMeta.class;

  private final FeishuBitableInputMeta input;
  private MetaSelectionLine<FeishuConnection> wConnection;
  private TextVar wAppToken;
  private TextVar wTableId;
  private TextVar wViewId;
  private TextVar wFieldNames;
  private TextVar wUserIdType;
  private TextVar wPageSize;
  private Button wAutomaticFields;
  private Button wConvertDates;
  private Button wOutputTableFields;
  private Button wOutputFieldsJson;
  private TextVar wSortJson;
  private TextVar wFilterJson;

  public FeishuBitableInputDialog(
      Shell parent,
      IVariables variables,
      FeishuBitableInputMeta transformMeta,
      PipelineMeta pipelineMeta) {
    super(parent, variables, (ITransformMeta) transformMeta, pipelineMeta);
    this.input = transformMeta;
  }

  @Override
  public String open() {
    Shell parent = getParent();
    shell = new Shell(parent, SWT.DIALOG_TRIM | SWT.MIN | SWT.MAX | SWT.RESIZE);
    props.setLook(shell);
    setShellImage(shell, input);

    Runnable lsMod = input::setChanged;
    changed = input.hasChanged();

    FormLayout formLayout = new FormLayout();
    formLayout.marginWidth = 15;
    formLayout.marginHeight = 15;
    shell.setLayout(formLayout);
    shell.setText(BaseMessages.getString(PKG, "FeishuBitableInput.Shell.Title"));

    int middle = props.getMiddlePct();
    int margin = props.getMargin();

    wlTransformName = new Label(shell, SWT.RIGHT);
    wlTransformName.setText(BaseMessages.getString(PKG, "System.Label.TransformName"));
    props.setLook(wlTransformName);
    fdlTransformName = new FormData();
    fdlTransformName.left = new FormAttachment(0, 0);
    fdlTransformName.top = new FormAttachment(0, margin);
    fdlTransformName.right = new FormAttachment(middle, -margin);
    wlTransformName.setLayoutData(fdlTransformName);
    wTransformName = new Text(shell, SWT.SINGLE | SWT.LEFT | SWT.BORDER);
    wTransformName.setText(transformName);
    props.setLook(wTransformName);
    wTransformName.addModifyListener(e -> input.setChanged());
    fdTransformName = new FormData();
    fdTransformName.left = new FormAttachment(middle, 0);
    fdTransformName.top = new FormAttachment(wlTransformName, 0, SWT.CENTER);
    fdTransformName.right = new FormAttachment(100, 0);
    wTransformName.setLayoutData(fdTransformName);

    wOk = new Button(shell, SWT.PUSH);
    wOk.setText(BaseMessages.getString(PKG, "System.Button.OK"));
    wCancel = new Button(shell, SWT.PUSH);
    wCancel.setText(BaseMessages.getString(PKG, "System.Button.Cancel"));
    setButtonPositions(new Button[] {wOk, wCancel}, margin, null);
    wOk.addListener(SWT.Selection, e -> ok());
    wCancel.addListener(SWT.Selection, e -> cancel());

    TransformDialogSupport.ScrolledBody body =
        TransformDialogSupport.scrolledBody(shell, wTransformName, wOk, margin);
    Composite content = body.content;
    Control last = null;

    wConnection =
        TransformDialogSupport.connectionLine(
            variables, metadataProvider, content, last, margin, lsMod);
    last = wConnection;
    wAppToken =
        TransformDialogSupport.labeledText(
            variables,
            content,
            last,
            middle,
            margin,
            BaseMessages.getString(PKG, "FeishuBitableInput.AppToken.Label"),
            lsMod);
    last = wAppToken;
    wTableId =
        TransformDialogSupport.labeledText(
            variables,
            content,
            last,
            middle,
            margin,
            BaseMessages.getString(PKG, "FeishuBitableInput.TableId.Label"),
            lsMod);
    last = wTableId;
    wViewId =
        TransformDialogSupport.labeledText(
            variables,
            content,
            last,
            middle,
            margin,
            BaseMessages.getString(PKG, "FeishuBitableInput.ViewId.Label"),
            BaseMessages.getString(PKG, "FeishuBitableInput.ViewId.Tooltip"),
            lsMod);
    last = wViewId;
    wFieldNames =
        TransformDialogSupport.labeledText(
            variables,
            content,
            last,
            middle,
            margin,
            BaseMessages.getString(PKG, "FeishuBitableInput.FieldNames.Label"),
            BaseMessages.getString(PKG, "FeishuBitableInput.FieldNames.Tooltip"),
            lsMod);
    last = wFieldNames;
    wUserIdType =
        TransformDialogSupport.labeledText(
            variables,
            content,
            last,
            middle,
            margin,
            BaseMessages.getString(PKG, "FeishuBitableInput.UserIdType.Label"),
            BaseMessages.getString(PKG, "FeishuBitableInput.UserIdType.Tooltip"),
            lsMod);
    last = wUserIdType;
    wPageSize =
        TransformDialogSupport.labeledText(
            variables,
            content,
            last,
            middle,
            margin,
            BaseMessages.getString(PKG, "FeishuBitableInput.PageSize.Label"),
            BaseMessages.getString(PKG, "FeishuBitableInput.PageSize.Tooltip"),
            lsMod);
    last = wPageSize;
    wAutomaticFields =
        TransformDialogSupport.checkbox(
            content,
            last,
            middle,
            margin,
            BaseMessages.getString(PKG, "FeishuBitableInput.AutomaticFields.Label"),
            lsMod);
    last = wAutomaticFields;
    wConvertDates =
        TransformDialogSupport.checkbox(
            content,
            last,
            middle,
            margin,
            BaseMessages.getString(PKG, "FeishuBitableInput.ConvertDates.Label"),
            lsMod);
    last = wConvertDates;
    wOutputTableFields =
        TransformDialogSupport.checkbox(
            content,
            last,
            middle,
            margin,
            BaseMessages.getString(PKG, "FeishuBitableInput.OutputTableFields.Label"),
            lsMod);
    last = wOutputTableFields;
    wOutputFieldsJson =
        TransformDialogSupport.checkbox(
            content,
            last,
            middle,
            margin,
            BaseMessages.getString(PKG, "FeishuBitableInput.OutputFieldsJson.Label"),
            lsMod);
    last = wOutputFieldsJson;
    wSortJson =
        TransformDialogSupport.labeledMulti(
            variables,
            content,
            last,
            middle,
            margin,
            BaseMessages.getString(PKG, "FeishuBitableInput.SortJson.Label"),
            BaseMessages.getString(PKG, "FeishuBitableInput.SortJson.Tooltip"),
            70,
            lsMod);
    last = wSortJson;
    wFilterJson =
        TransformDialogSupport.labeledMulti(
            variables,
            content,
            last,
            middle,
            margin,
            BaseMessages.getString(PKG, "FeishuBitableInput.FilterJson.Label"),
            BaseMessages.getString(PKG, "FeishuBitableInput.FilterJson.Tooltip"),
            110,
            lsMod);
    body.finish();
    shell.setMinimumSize(560, 480);

    getData();
    input.setChanged(changed);
    BaseDialog.defaultShellHandling(shell, c -> ok(), c -> cancel());
    return transformName;
  }

  public void getData() {
    if (wConnection != null) {
      wConnection.setText(Const.NVL(input.getConnectionName(), ""));
    }
    wAppToken.setText(Const.NVL(input.getAppToken(), ""));
    wTableId.setText(Const.NVL(input.getTableId(), ""));
    wViewId.setText(Const.NVL(input.getViewId(), ""));
    wFieldNames.setText(Const.NVL(input.getFieldNames(), ""));
    wUserIdType.setText(Const.NVL(input.getUserIdType(), "open_id"));
    wPageSize.setText(Const.NVL(input.getPageSize(), "100"));
    wAutomaticFields.setSelection(input.isAutomaticFields());
    wConvertDates.setSelection(input.isConvertDates());
    wOutputTableFields.setSelection(input.isOutputTableFields());
    wOutputFieldsJson.setSelection(input.isOutputFieldsJson());
    wSortJson.setText(Const.NVL(input.getSortJson(), ""));
    wFilterJson.setText(Const.NVL(input.getFilterJson(), ""));
    wTransformName.selectAll();
    wTransformName.setFocus();
  }

  private void ok() {
    if (Utils.isEmpty(wTransformName.getText())) {
      return;
    }
    input.setConnectionName(wConnection.getText());
    input.setAppToken(wAppToken.getText());
    input.setTableId(wTableId.getText());
    input.setViewId(wViewId.getText());
    input.setFieldNames(wFieldNames.getText());
    input.setUserIdType(wUserIdType.getText());
    input.setPageSize(wPageSize.getText());
    input.setAutomaticFields(wAutomaticFields.getSelection());
    input.setConvertDates(wConvertDates.getSelection());
    input.setOutputTableFields(wOutputTableFields.getSelection());
    input.setOutputFieldsJson(wOutputFieldsJson.getSelection());
    input.setSortJson(wSortJson.getText());
    input.setFilterJson(wFilterJson.getText());
    transformName = wTransformName.getText();
    dispose();
  }

  private void cancel() {
    transformName = null;
    input.setChanged(changed);
    dispose();
  }
}
