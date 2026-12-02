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
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.custom.ScrolledComposite;
import org.eclipse.swt.layout.FormAttachment;
import org.eclipse.swt.layout.FormData;
import org.eclipse.swt.layout.FormLayout;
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
    fd.top = top(above, margin);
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
    return labeledText(variables, parent, above, middle, margin, label, null, modify);
  }

  public static TextVar labeledText(
      IVariables variables,
      Composite parent,
      Control above,
      int middle,
      int margin,
      String label,
      String tooltip,
      Runnable modify) {
    Label wl = new Label(parent, SWT.RIGHT | SWT.WRAP);
    PropsUi.setLook(wl);
    wl.setText(label);
    if (tooltip != null && !tooltip.isBlank()) {
      wl.setToolTipText(tooltip);
    }
    FormData fdl = new FormData();
    fdl.left = new FormAttachment(0, 0);
    fdl.top = top(above, margin);
    fdl.right = new FormAttachment(middle, -margin);
    wl.setLayoutData(fdl);

    TextVar text = new TextVar(variables, parent, SWT.SINGLE | SWT.LEFT | SWT.BORDER);
    PropsUi.setLook(text);
    if (tooltip != null && !tooltip.isBlank()) {
      text.setToolTipText(tooltip);
    }
    FormData fd = new FormData();
    fd.left = new FormAttachment(middle, 0);
    fd.top = top(above, margin);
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
    return labeledMulti(variables, parent, above, middle, margin, label, null, height, modify);
  }

  public static TextVar labeledMulti(
      IVariables variables,
      Composite parent,
      Control above,
      int middle,
      int margin,
      String label,
      String tooltip,
      int height,
      Runnable modify) {
    Label wl = new Label(parent, SWT.RIGHT | SWT.WRAP);
    PropsUi.setLook(wl);
    wl.setText(label);
    if (tooltip != null && !tooltip.isBlank()) {
      wl.setToolTipText(tooltip);
    }
    FormData fdl = new FormData();
    fdl.left = new FormAttachment(0, 0);
    fdl.top = top(above, margin);
    fdl.right = new FormAttachment(middle, -margin);
    wl.setLayoutData(fdl);

    TextVar text =
        new TextVar(variables, parent, SWT.MULTI | SWT.LEFT | SWT.BORDER | SWT.V_SCROLL | SWT.WRAP);
    PropsUi.setLook(text);
    if (tooltip != null && !tooltip.isBlank()) {
      text.setToolTipText(tooltip);
    }
    FormData fd = new FormData();
    fd.left = new FormAttachment(middle, 0);
    fd.top = top(above, margin);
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
    fd.top = top(above, margin);
    fd.right = new FormAttachment(100, 0);
    button.setLayoutData(fd);
    if (modify != null) {
      button.addListener(SWT.Selection, e -> modify.run());
    }
    return button;
  }

  public static Button radio(
      Composite parent, Control above, int middle, int margin, String label, Runnable modify) {
    Button button = new Button(parent, SWT.RADIO);
    PropsUi.setLook(button);
    button.setText(label);
    FormData fd = new FormData();
    fd.left = new FormAttachment(middle, 0);
    fd.top = top(above, margin);
    fd.right = new FormAttachment(100, 0);
    button.setLayoutData(fd);
    if (modify != null) {
      button.addListener(SWT.Selection, e -> modify.run());
    }
    return button;
  }


  public static final class ScrolledBody {
    public final ScrolledComposite scrolled;
    public final Composite content;

    public ScrolledBody(ScrolledComposite scrolled, Composite content) {
      this.scrolled = scrolled;
      this.content = content;
    }

    public void finish() {
      content.layout(true, true);
      content.pack();
      Rectangle bounds = content.getBounds();
      scrolled.setMinWidth(Math.max(bounds.width, 400));
      scrolled.setMinHeight(bounds.height);
    }
  }

  /**
   * Scrollable body between a top control and bottom buttons, so Hop Web dialogs can shrink
   * without clipping fields.
   */
  public static ScrolledBody scrolledBody(Shell shell, Control top, Control bottom, int margin) {
    ScrolledComposite scrolled = new ScrolledComposite(shell, SWT.V_SCROLL | SWT.H_SCROLL);
    PropsUi.setLook(scrolled);
    FormData fd = new FormData();
    fd.left = new FormAttachment(0, 0);
    fd.top = new FormAttachment(top, margin);
    fd.right = new FormAttachment(100, 0);
    fd.bottom = new FormAttachment(bottom, -margin);
    scrolled.setLayoutData(fd);
    scrolled.setLayout(new FillLayout());

    Composite content = new Composite(scrolled, SWT.NONE);
    PropsUi.setLook(content);
    FormLayout layout = new FormLayout();
    layout.marginWidth = 0;
    layout.marginHeight = 0;
    content.setLayout(layout);
    scrolled.setContent(content);
    scrolled.setExpandHorizontal(true);
    scrolled.setExpandVertical(true);
    return new ScrolledBody(scrolled, content);
  }

  private static FormAttachment top(Control above, int margin) {
    if (above == null) {
      return new FormAttachment(0, 0);
    }
    return new FormAttachment(above, margin);
  }

  public static void nameRow(Shell shell, Label wlTransformName, org.eclipse.swt.widgets.Text wTransformName, Label spacer) {
    // placeholder kept for compatibility; dialogs layout this themselves
  }
}
