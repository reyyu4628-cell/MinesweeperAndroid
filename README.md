# 扫雷 Android 项目

## 游戏规则
- 棋盘为 20 × 20，共 400 格。
- 每局随机放置 16 个雷。
- 第一次点击保证不会直接踩雷（但不保证周围没有雷）。
- 踩雷后消耗 1 次复活机会；初始有 2 次。复活机会耗尽后再次踩雷，本轮失败。
- 揭开全部 384 个安全格即胜利。
- 支持插旗模式；点击“插旗：开启”后，点击格子可插旗/取消旗子。
- 点击“重新开始”开启新的一局，雷的位置重新随机。

## 用 GitHub 免费 Actions 打包 APK

1. 登录 GitHub，创建一个新的 **Public** 或 **Private** repository，例如 `MinesweeperAndroid`。
2. 将本项目 ZIP 解压到电脑。
3. 在仓库页面选择 **Add file → Upload files**，把解压后的项目内所有文件和文件夹上传到仓库根目录（注意要把 `.github` 文件夹也上传）。
   - 也可以用 GitHub Desktop：添加解压后的项目文件夹，Commit，再 Push。
4. 上传完成后，打开仓库的 **Actions** 页面。
5. 工作流 `Build Android APK` 会在 push 到 `main` 分支后自动运行。也可以点 **Run workflow** 手动运行。
6. 等待任务变成绿色勾号，点开这次运行记录。
7. 在页面下方 **Artifacts** 区域，点击 `Minesweeper-debug-APK` 下载 ZIP。
8. 解压下载的 ZIP，里面的 `app-debug.apk` 就是安装包。把 APK 传到安卓手机，允许安装来自此来源的应用后安装即可。

## 常见问题
- 如果 Actions 显示构建失败，先打开失败步骤查看日志；确认项目文件上传到了仓库根目录，并且 `.github/workflows/android.yml` 存在。
- GitHub Actions 免费额度对公开仓库通常足够；私有仓库则受账号套餐的 Actions 分钟数限制，具体以 GitHub 当前额度为准。
- 这是 Debug APK，适合个人测试和安装。若要公开发布，建议之后再配置签名并生成 Release APK。
- 当前项目使用 Android Gradle Plugin 8.7.3、Gradle 8.9 和 JDK 17。
