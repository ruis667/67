# 开发与提交规范

## 分支模型

- `main`：始终可运行、测试全绿，不直接提交；所有改动通过 Pull Request 合并；
- `feature/<模块>` / `fix/<问题>`：一个功能或修复一个分支；
- 合并前由**另一位成员**在 GitHub 上 review 并点击 **Approve**；作者不能自己批准自己的 PR；
- PR 合并后再删除远端功能分支，提交记录和 PR 本身保留在 GitHub 上。
- 课程 2 人组要求至少 **3 个已合并 PR** 有另一位成员的 review 记录；每个 PR 都要在合并前实际完成 review 和 Approve，不能自评自合并。

```bash
git checkout -b feature/xxx
# 开发、测试
git commit -m "feat(模块): 说明"
git push -u origin feature/xxx
# 在 GitHub 创建 PR，请求另一位成员 review；对方 Approve 后再 Merge
```

仓库管理员应在 `Settings → Branches` 给 `main` 打开分支保护：

- Require a pull request before merging
- Require approvals：1
- Dismiss stale pull request approvals when new commits are pushed
- Do not allow bypassing the above settings

## Commit Message

`<type>(<scope>): <一句话说明>`

| type | 含义 |
| --- | --- |
| feat | 新功能 |
| fix | 修复 |
| refactor | 重构（不改行为） |
| test | 测试 |
| docs | 文档 |
| chore | 构建/配置 |

## 提交前检查

```bash
cd backend && mvnw.cmd test     # 必须全绿；测试前先按 README 配置 DB_PASSWORD/JWT_SECRET 和测试库
cd frontend && npm run build    # 必须能构建
git status                      # 不提交 node_modules / target / dist / .env / application-local.yml
```

## 敏感信息

数据库口令 `DB_PASSWORD` 和 JWT 密钥 `JWT_SECRET` 只能通过环境变量或本机私有 `application-local.yml` 注入（模板见 `.env.example`）；仓库和 Git 历史中都不得出现真实口令、token、密钥。
