# hop-feishu

为 [Apache Hop](https://hop.apache.org/) 提供飞书 / Lark 连接，以及多维表、电子表格、云文档的输入输出组件。

- 插件版本：`0.3.1`
- 编译并验证的 Hop 版本：`2.20.0`（需要 JDK 21）
- 源码：https://github.com/lascyb/hop-feishu

本插件不是飞书官方应用，也不会代替在[飞书开放平台](https://open.feishu.cn/)创建应用。使用前需要自备应用的 App ID 和 App Secret。

## 功能

| 类型 | 名称 | 说明 |
| --- | --- | --- |
| 元数据 | 飞书连接 | App ID / App Secret，默认 `https://open.feishu.cn`，国际版可改为 `https://open.larksuite.com` |
| 输入 | 飞书多维表输入 | 使用「查询记录」search 接口读取多维表，默认按字段输出表格列（日期为日期类型，单选/多选/人员等展成文本）；可选同时输出 `fields_json` |
| 输出 | 飞书多维表输出 | 将输入流字段写入多维表（批量创建），字段名需与多维表列名一致 |
| 输入 | 飞书电子表格输入 | 按范围读取单元格；可指定列名，或输出整行 `row_json` |
| 输出 | 飞书电子表格输出 | 将输入流写成表格，可从指定起始单元格写入表头 |
| 输入 | 飞书云文档输入 | 读取文档纯文本（`raw_content`），输出 `document_id` 和 `content` |

调用使用 JDK `HttpClient` 和 Hop 已有的 Jackson，不捆绑飞书官方 SDK。密钥按 Hop 元数据密码字段保存，可使用变量。

## 构建

```bash
mvn -DskipTests package
```

产物是可安装的 Marketplace zip：`target/hop-feishu-0.3.1.zip`。解压后的布局：

```
plugins/tech/feishu/
  hop-feishu-0.3.1.jar
  version.xml
  lib/
```

zip 里不会包含 `hop-core` / `hop-engine` / `hop-ui`。

## 安装

### 方式一：解压到 Hop 安装目录

把 `hop-feishu-0.3.1.zip` 解压到 Hop 根目录（使文件落到 `plugins/tech/feishu/`），然后重启 Hop GUI 或 Hop Web。

### 方式二：Hop Marketplace + Maven 仓库

仓库按 Maven 布局放置文件：

```
com/ecolifeglobal/hop-feishu/0.3.1/hop-feishu-0.3.1.zip
com/ecolifeglobal/hop-feishu/0.3.1/hop-feishu-0.3.1.pom
com/ecolifeglobal/hop-feishu/maven-metadata.xml
```

发布示例（把 `REPO` 换成静态仓库或 Nexus 地址）：

```bash
mvn deploy:deploy-file \
  -DgroupId=com.ecolifeglobal \
  -DartifactId=hop-feishu \
  -Dversion=0.3.1 \
  -Dpackaging=zip \
  -Dfile=target/hop-feishu-0.3.1.zip \
  -DpomFile=pom.xml \
  -Durl=file:///path/to/repo \
  -DrepositoryId=hop-feishu
```

内部 Marketplace 仓库的导入地址是 https://hop-plugins.ecolifeglobal.cn/hop-marketplace-repo.yaml 。该域名目前没有公网 DNS，开发机需要在 hosts 里把 `hop-plugins.ecolifeglobal.cn` 指向 `10.11.0.211`。发布到镜像服务器可用 `/usr/local/hop-plugins/publish-plugin.sh`。

在 Hop 中添加该仓库后，安装 `com.ecolifeglobal:hop-feishu:0.3.1`。

## 使用前准备

1. 在飞书开放平台创建企业自建应用，拿到 App ID、App Secret。
2. 为应用开通并发布所需权限，按实际读写勾选，例如：
   - 多维表：`bitable:app`、`bitable:app:readonly`
   - 电子表格：`sheets:spreadsheet`、`sheets:spreadsheet:readonly`
   - 云文档：`docx:document:readonly`
3. 把应用添加到目标文档 / 表格 / 多维表所在的协作者中，否则接口会返回无权限。
4. 在 Hop 元数据里新建「飞书连接」，填写 App ID、App Secret，可用「测试连接」确认租户访问令牌是否能签发。

多维表的 `app_token`、`table_id`，电子表格的 `spreadsheetToken` 和范围（如 `Sheet1!A1:D100`），以及云文档的 `document_id`，都可以从飞书打开对应文件后的 URL 里取得，也支持 Hop 变量。

多维表输入调用的是 [查询记录](https://open.feishu.cn/document/docs/bitable-v1/app-table-record/search)（`POST /open-apis/bitable/v1/apps/:app_token/tables/:table_id/records/search`），配置项对应接口参数：

- 查询参数：`user_id_type`、`page_size`（最大 500，分页由组件自动跟随 `page_token`）
- 请求体：`view_id`、`field_names`（逗号分隔）、`sort`、`filter`、`automatic_fields`

`sort` 和 `filter` 填写官方文档中的 JSON。例如排序：

```json
[{"field_name": "日期", "desc": true}]
```

默认会按多维表字段输出表格列，取值按[多维表格记录数据结构](https://open.feishu.cn/document/docs/bitable-v1/app-table-record/bitable-record-data-structure-overview)处理：文本、数字、复选框、日期使用对应 Hop 类型；单选 / 多选、人员、附件、关联、地理位置、公式 / 查找引用等按官方结构展成文本。新建组件默认不再输出 `fields_json`，如需保留可勾选「同时输出 fields_json」。已有 0.1.0 / 0.2.0 管道会继续带上 `fields_json`，以免下游 JSON 输入立刻失效。

表格中的日期列是日期类型。若仍输出 `fields_json`，其中的日期、创建时间、修改时间默认会按字段时区格式化成可读字符串（如 `yyyy-MM-dd` 或 `yyyy-MM-dd HH:mm:ss`）。勾选「返回系统字段」时，创建/修改时间与人员会作为表格列（并在启用时写入 `fields_json`）。

## 说明与限制

- 当前版本的多维表输出只做**批量创建**，不会按 `record_id` 更新已有记录。
- 多维表字段类型需与飞书列类型大致匹配；复杂类型（人员、附件、关联等）请先以文本或 JSON 验证。
- 电子表格输入若未填写「字段名」，每行会输出一个 JSON 数组字段 `row_json`。勾选「首行为表头」时会跳过第一行。
- 已在 Hop 2.20.0 上编译；更早或更新的小版本未经逐一验证。
