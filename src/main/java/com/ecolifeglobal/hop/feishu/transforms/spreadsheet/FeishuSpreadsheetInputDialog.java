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
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

public class FeishuSpreadsheetInputDialog extends BaseTransformDialog {

  private static final Class<?> PKG = FeishuSpreadsheetInputMeta.class;

  private final FeishuSpreadsheetInputMeta input;
  private MetaSelectionLine<FeishuConnection> wConnection;
  private TextVar wSpreadsheetToken;
  private TextVar wRange;
  private TextVar wFieldNames;
  private Button wIncludeHeader;

  public FeishuSpreadsheetInputDialog(
      Shell parent,
      IVariables variables,
      FeishuSpreadsheetInputMeta transformMeta,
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
    shell.setText(BaseMessages.getString(PKG, "FeishuSpreadsheetInput.Shell.Title"));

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
    Control last = wTransformName;

    wConnection =
        TransformDialogSupport.connectionLine(
            variables, metadataProvider, shell, last, margin, lsMod);
    last = wConnection;
    wSpreadsheetToken =
        TransformDialogSupport.labeledText(
            variables, shell, last, middle, margin,
            BaseMessages.getString(PKG, "FeishuSpreadsheetInput.SpreadsheetToken.Label"), lsMod);
    last = wSpreadsheetToken;
    wRange =
        TransformDialogSupport.labeledText(
            variables, shell, last, middle, margin,
            BaseMessages.getString(PKG, "FeishuSpreadsheetInput.Range.Label"), lsMod);
    last = wRange;
    wFieldNames =
        TransformDialogSupport.labeledText(
            variables, shell, last, middle, margin,
            BaseMessages.getString(PKG, "FeishuSpreadsheetInput.FieldNames.Label"), lsMod);
    last = wFieldNames;
    wIncludeHeader =
        TransformDialogSupport.checkbox(
            shell, last, middle, margin,
            BaseMessages.getString(PKG, "FeishuSpreadsheetInput.IncludeHeader.Label"), lsMod);

    wOk = new Button(shell, SWT.PUSH);
    wOk.setText(BaseMessages.getString(PKG, "System.Button.OK"));
    wCancel = new Button(shell, SWT.PUSH);
    wCancel.setText(BaseMessages.getString(PKG, "System.Button.Cancel"));
    setButtonPositions(new Button[] {wOk, wCancel}, margin, null);
    wOk.addListener(SWT.Selection, e -> ok());
    wCancel.addListener(SWT.Selection, e -> cancel());

    getData();
    input.setChanged(changed);
    BaseDialog.defaultShellHandling(shell, c -> ok(), c -> cancel());
    return transformName;
  }

  public void getData() {
    wConnection.setText(Const.NVL(input.getConnectionName(), ""));
    wSpreadsheetToken.setText(Const.NVL(input.getSpreadsheetToken(), ""));
    wRange.setText(Const.NVL(input.getRange(), ""));
    wFieldNames.setText(Const.NVL(input.getFieldNames(), ""));
    wIncludeHeader.setSelection(input.isIncludeHeader());
    wTransformName.selectAll();
    wTransformName.setFocus();
  }

  private void ok() {
    if (Utils.isEmpty(wTransformName.getText())) {
      return;
    }
    input.setConnectionName(wConnection.getText());
    input.setSpreadsheetToken(wSpreadsheetToken.getText());
    input.setRange(wRange.getText());
    input.setFieldNames(wFieldNames.getText());
    input.setIncludeHeader(wIncludeHeader.getSelection());
    transformName = wTransformName.getText();
    dispose();
  }

  private void cancel() {
    transformName = null;
    input.setChanged(changed);
    dispose();
  }
}
