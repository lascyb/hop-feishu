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

package com.ecolifeglobal.hop.feishu.client;

import org.apache.hop.core.exception.HopException;

/** A Feishu / Lark Open API error (non-zero business code or HTTP failure). */
public class FeishuApiException extends HopException {

  private final int code;
  private final int httpStatus;

  public FeishuApiException(String message) {
    this(message, 0, 0, null);
  }

  public FeishuApiException(String message, Throwable cause) {
    this(message, 0, 0, cause);
  }

  public FeishuApiException(String message, int code, int httpStatus, Throwable cause) {
    super(message, cause);
    this.code = code;
    this.httpStatus = httpStatus;
  }

  public int getCode() {
    return code;
  }

  public int getHttpStatus() {
    return httpStatus;
  }
}
