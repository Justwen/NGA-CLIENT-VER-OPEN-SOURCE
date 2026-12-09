# Changelog

本文件记录本项目的所有重要变更。格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

## [未发布]

### 新增（Added）

- `LikeTask.OnLikeCallback` 回调新增 `delta`（服务端权威赞数变动）与 `finalVote`（操作后最终状态：1 赞 / -1 踩 / 0 取消）两个参数，操作结果可完整回传到 UI。
- 楼层列表新增赞踩状态渲染：已赞/已踩按钮以主题强调色高亮，未操作显示灰色。
- `ArticleListAdapter` 新增 `SparseIntArray mVoteStates`，按楼层记录当前用户的赞踩状态。

### 变更（Changed）

- 默认论坛域名由 `bbs.nga.cn` 改为 `ngabbs.com`，设置页与 `ForumUtils` 默认值同步调整。
- 登录 URL 不再硬编码，改为按当前选中域名动态生成；登录成功判断改为域名前缀匹配。
- `X-User-Agent` 由 `Nga_Official` 升级为 `Nga_Official/80024(Android12)`；Retrofit 与 POST 请求均补充 `Referer` 请求头。
- POST 请求输出流编码显式指定为 UTF-8。

### 修复（Fixed）

- 修正 `arrays.xml` 中 `https://nga.178.com"` 多余的引号，避免该域名拼接后非法。
- `ForumUtils.getAvailableDomain()` 增加域名索引越界保护，避免数组越界崩溃。
- 搜索版块、子版面订阅、头像发帖、个人资料等接口不再硬编码旧域名，统一使用当前选中域名，消除域名与 Cookie 域不一致导致的「网络错误」。
- `ErrorConvertFactory` 与 `ForumParseUtils` 优先解析服务端 `error.0` 字段，兼容 `data.__MESSAGE.1`，不再把业务错误一律兜底成「网络错误」。
- `ErrorConvertFactory.getErrorMessage(Throwable)` 改为按 `IOException` 兜底网络错误，空消息不再返回 null。
- 点赞/踩成功后楼层分数即时刷新，不再只弹 Toast 而不更新列表。
- 点赞/踩按钮高亮状态与实际状态一致。
- 先赞后踩、取消赞等 toggle 场景分数与状态正确：改用服务端 `data.1` 返回的权威 delta，结合提交方向推导最终状态，不再本地写死 ±1。
- `LikeTask` 补充 `onError` 回调，网络异常走统一错误解析。

## [5.0.2] - 2026-12-09

- 原始发布基线。本次修正均基于该版本，尚未纳入正式发布。

[未发布]: https://github.com/Justwen/NGA-CLIENT-VER-OPEN-SOURCE/compare/5.0.2...HEAD
[5.0.2]: https://github.com/Justwen/NGA-CLIENT-VER-OPEN-SOURCE/releases/tag/5.0.2
