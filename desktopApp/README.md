# 发布

## Windows

### msi 发布

```bash
# windows 发布
# build/compose/binaries/main/msi/xyz.xxyyzz.compress-1.0.0.msi
./gradlew :desktopApp:packageMsi
```

### 可执行文件发布

```bash
# build/compose/binaries/main/app
.\gradlew :desktopApp:createDistributable
```