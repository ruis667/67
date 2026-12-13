# 开发与提交规范

## 分支模型

- `main`：始终可运行、测试全绿；不直接在上面写新功能；
- `feature/<模块>`：一个功能一个分支（如 `feature/docs-cleanup`），完成后合并回 `main`；
- 合并使用 `--no-ff`，保留分支记录，便于追溯。

```bash
git checkout -b feature/xxx
# 开发、测试
git commit -m "feat(模块): 说明"
git checkout main && git merge --no-ff feature/xxx
```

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
cd backend && mvnw.cmd test     # 必须全绿
cd frontend && npm run build    # 必须能构建
git status                      # 不提交 node_modules / target / dist / .env
```

## 敏感信息

数据库口令通过环境变量注入（见 `.env.example`），仓库里不出现真实口令、token、密钥。