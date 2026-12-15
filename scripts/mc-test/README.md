# 无头测试：server.jar + 模拟客户端

没有图形界面也能验证「服务端逻辑 + 网络包」这一大块（方块渲染、轮盘、规则面板
等纯客户端界面除外）。做法是：

1. 用 Forge 安装器装一个真实服务端；
2. 装上本模组的 jar；
3. 用 [mineflayer](https://github.com/PrismarineJS/mineflayer)（Node 的无头 MC 客户端）
   连进去，用聊天命令和自定义包驱动服务端逻辑；
4. 控制台侧用 RCON（`rcon.js`）查方块/实体/数值。

## 1. 装 Forge 服务端

```powershell
New-Item -ItemType Directory -Force D:\code\mcserver | Out-Null
cd D:\code\mcserver
# 国内用 BMCLAPI 镜像，官方 maven 很慢
curl.exe -L -o forge-installer.jar "https://bmclapi2.bangbang93.com/maven/net/minecraftforge/forge/1.20.1-47.4.28/forge-1.20.1-47.4.28-installer.jar"
# -Djava.io.tmpdir 指到工作目录，避免沙箱里 Java 建不了用户临时目录
java "-Djava.io.tmpdir=D:\code\mcserver\tmp" -jar forge-installer.jar --installServer --mirror https://bmclapi2.bangbang93.com/maven/
```

## 2. 准备配置

`eula.txt`：`eula=true`

`server.properties` 关键项：

```
online-mode=false              # 离线模式，机器人才能不登录连入
enable-rcon=true
rcon.password=heircon
rcon.port=25575
spawn-protection=0
```

`mods/` 放本模组的 jar；`user_jvm_args.txt` 里给 `-Xmx2G`。

## 3. 启动服务端（带测试开关）

```powershell
cd D:\code\mcserver
java -Djava.io.tmpdir=D:\code\mcserver\tmp -Dhei.acceptVanillaClients=true ^
     -Xmx2G @libraries/net/minecraftforge/forge/1.20.1-47.4.28/win_args.txt nogui
```

`-Dhei.acceptVanillaClients=true` 是**仅用于测试**的开关：它让 `hei:main` 通道接受
缺少该通道的客户端（即原版协议的无头机器人）。默认关闭——没装模组的客户端缺少
方块/物品注册，进来只会看到错乱内容。

## 4. 机器人

```powershell
cd scripts/mc-test
npm install mineflayer
node smoke.js HeiSmoke
```

`smoke.js` 会按顺序验证：

- `/hei ling`、`/hei works`、`/hei radius`、`/hei mastery`（后两个需 OP）
- `/hei select hei:lift`（带命名空间 id）
- `/hei work hei:lift` 与 `CastWorkPacket` 的失败反馈
- `/hei space enter`：维度切换、自动搭建白色房间
- 规则面板：`SpaceRuleSetPacket` LOW+UP → NORMAL+DOWN
- 传送门：释放起点 → 转身 → 释放终点 → 关闭
- 金系：`MetalModePacket` 发射/变形/编阵/引导/追踪/召回
- `/hei space leave`

每个断言超时 5 秒，最后输出 `PASS=n FAIL=n`，所以适合当回归脚本。

`stay.js` 是「连上就挂着」的最小机器人，配合 RCON 做手工排查：

```powershell
node stay.js HeiTester 120 "/hei ling" "/hei space enter"
# 另开一个终端
node rcon.js "list" "execute in hei:lingzhi_space if block 0 63 0 hei:void_floor"
```

## 5. 测试玩家要先拿好数据

- **OP**：`/hei radius`、`/hei mastery` 需要权限 2。离线服务器上 `/op` 用名字时可能
  按小写算出不同的离线 UUID；稳妥做法是**玩家连上后**在控制台 `op <名字>`，
  或者手动把 `ops.json` 里的 UUID 改成 `UUID.nameUUIDFromBytes("OfflinePlayer:名字")`。
- **空间亲和**：默认 1% 随机。要稳定复现传送门/规则面板，可新建一个玩家，
  登录前在控制台执行 `gamerule heiSpaceAffinity 1000`（等价 100%）。
- **半径**：测试规则门槛可以直接 `gamerule` / 配置 `radiusDefault`，或玩家 OP 后
  `/hei radius 30`。

## 6. 已知坑（都踩过）

| 现象 | 原因 / 解法 |
| --- | --- |
| `Channels [hei:main] rejected vanilla connections` | Forge 默认拒绝缺通道的客户端 → 加 `-Dhei.acceptVanillaClients=true` |
| 安装器 `AccessDeniedException ...\Temp\forge_installer...` | Java 写不了用户临时目录 → `-Djava.io.tmpdir=<工作目录>` |
| 镜像下载 404 | `--mirror` 结尾要有 `/` |
| `execute if block ...` 提示 not loaded | 先 `execute in <维度> run forceload add <x> <z>`，或让玩家在该维度里（区块随玩家加载） |
| `/op` 之后机器人仍是普通玩家 | 离线模式下按小写名字算出的 UUID 与实际登录的 UUID 可能不同；玩家在线时 `op` 或手改 ops.json |
| 机器人读不到自定义方块 | 正常：无头客户端没有本模组的注册表，`bot.blockAt` 会得到空名字；用 RCON 的 `execute if block` 在服务端验证 |
