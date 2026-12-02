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

package com.ecolifeglobal.hop.feishu.ui;

import com.ecolifeglobal.hop.feishu.metadata.FeishuConnection;
import org.apache.hop.core.variables.IVariables;
import org.apache.hop.i18n.BaseMessages;
import org.apache.hop.metadata.api.IHopMetadataProvider;
import org.apache.hop.ui.core.PropsUi;
import org.apache.hop.ui.core.dialog.ErrorDialog;
import org.apache.hop.ui.core.widget.MetaSelectionLine;
import org.apache.hop.ui.core.widget.TextVar;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FormAttachment;
import org.eclipse.swt.layout.FormData;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;

/** Shared SWT helpers for Feishu transform dialogs. */
public final class TransformDialogSupport {

  private static final Class<?> PKG = TransformDialogSupport.class;

  private TransformDialogSupport() {}

  public static MetaSelectionLine<FeishuConnection> connectionLine(
      IVariables variables,
      IHopMetadataProvider metadataProvider,
      Composite parent,
      Control above,
      int margin,
      Runnable modify) {
    MetaSelectionLine<FeishuConnection> line =
        new MetaSelectionLine<>(
            variables,
            metadataProvider,
            FeishuConnection.class,
            parent,
            SWT.NONE,
            BaseMessages.getString(PKG, "FeishuDialog.Connection.Label"),
            BaseMessages.getString(PKG, "FeishuDialog.Connection.Tooltip"));
    PropsUi.setLook(line);
    FormData fd = new FormData();
    fd.left = new FormAttachment(0, 0);
    fd.right = new FormAttachment(100, 0);
    fd.top = new FormAttachment(above, margin);
    line.setLayoutData(fd);
    try {
      line.fillItems();
    } catch (Exception e) {
      new ErrorDialog(
          parent.getShell(),
          BaseMessages.getString(PKG, "FeishuDialog.Connection.Error.Title"),
          BaseMessages.getString(PKG, "FeishuDialog.Connection.Error.Message"),
          e);
    }
    if (modify != null) {
      line.addModifyListener(e -> modify.run());
    }
    return line;
  }

  public static TextVar labeledText(
      IVariables variables,
      Composite parent,
      Control above,
      int middle,
      int margin,
      String label,
      Runnable modify) {
    Label wl = new Label(parent, SWT.RIGHT);
    PropsUi.setLook(wl);
    wl.setText(label);
    FormData fdl = new FormData();
    fdl.left = new FormAttachment(0, 0);
    fdl.top = new FormAttachment(above, margin);
    fdl.right = new FormAttachment(middle, -margin);
    wl.setLayoutData(fdl);

    TextVar text = new TextVar(variables, parent, SWT.SINGLE | SWT.LEFT | SWT.BORDER);
    PropsUi.setLook(text);
    FormData fd = new FormData();
    fd.left = new FormAttachment(middle, 0);
    fd.top = new FormAttachment(wl, 0, SWT.CENTER);
    fd.right = new FormAttachment(100, 0);
    text.setLayoutData(fd);
    if (modify != null) {
      text.addModifyListener(e -> modify.run());
    }
    return text;
  }

  public static TextVar labeledMulti(
      IVariables variables,
      Composite parent,
      Control above,
      int middle,
      int margin,
      String label,
      int height,
      Runnable modify) {
    Label wl = new Label(parent, SWT.RIGHT);
    PropsUi.setLook(wl);
    wl.setText(label);
    FormData fdl = new FormData();
    fdl.left = new FormAttachment(0, 0);
    fdl.top = new FormAttachment(above, margin);
    fdl.right = new FormAttachment(middle, -margin);
    wl.setLayoutData(fdl);

    TextVar text =
        new TextVar(variables, parent, SWT.MULTI | SWT.LEFT | SWT.BORDER | SWT.V_SCROLL | SWT.WRAP);
    PropsUi.setLook(text);
    FormData fd = new FormData();
    fd.left = new FormAttachment(middle, 0);
    fd.top = new FormAttachment(wl, 0, SWT.TOP);
    fd.right = new FormAttachment(100, 0);
    fd.height = height;
    text.setLayoutData(fd);
    if (modify != null) {
      text.addModifyListener(e -> modify.run());
    }
    return text;
  }

  public static Button checkbox(
      Composite parent, Control above, int middle, int margin, String label, Runnable modify) {
    Button button = new Button(parent, SWT.CHECK);
    PropsUi.setLook(button);
    button.setText(label);
    FormData fd = new FormData();
    fd.left = new FormAttachment(middle, 0);
    fd.top = new FormAttachment(above, margin);
    fd.right = new FormAttachment(100, 0);
    button.setLayoutData(fd);
    if (modify != null) {
      button.addListener(SWT.Selection, e -> modify.run());
    }
    return button;
  }

  public static void nameRow(Shell shell, Label wlTransformName, org.eclipse.swt.widgets.Text wTransformName, Label spacer) {
    // placeholder kept for compatibility; dialogs layout this themselves
  }
}
