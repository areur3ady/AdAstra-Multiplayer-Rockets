# Ad Astra: Multiplayer Rockets

一个面向 **Minecraft 1.21.4 (Fabric)** 的独立 Ad Astra 附属模组，为 Ad Astra 的火箭与着陆器增加**可配置多人同乘**以及**驯服宠物/生物乘舱与太空防护**能力。

A standalone **Minecraft 1.21.4 (Fabric)** addon for **Ad Astra** that adds configurable multi-player seating and tamed pet transport to rockets and landers.

---

## 主要特性 / Features

- **可配置多人同乘**：火箭与着陆器默认支持最多 `4` 名乘客（可通过配置调整为 `1`–`64`），多乘客时自动圆周错开舱内站位与下车落点，单人保持原版居中。
- **主驾驶权限隔离**：舱内首位玩家担任主驾驶，负责点火、转向、选择目标星球/空间站及着陆器减速；副驾驶控制包自动拦截，不干扰操控。
- **跨维度共乘着陆器**：主驾在大气层顶部选定星球、已有空间站或新建空间站后，所有乘客（含宠物）自动记录返程坐标、跨维度同步传送并共同坐入同一架着陆器降落；副驾自动停止引擎轰鸣并收到等待提示。
- **尾焰保护**：火箭起飞尾焰灼伤检测排除舱内所有乘客，不会误伤副驾或宠物。
- **宠物乘舱与落地释放**：
  - **自动登舱**：火箭点火倒计时开始时，自动将周围 6 格内属于舱内玩家、处于站立跟随状态的驯服宠物（狼、猫、鹦鹉、驯服马/驴/骡/羊驼等）安置进空位；右键坐下的宠物留在原地。
  - **拴绳手动装卸**：牵着驯服宠物（或已允许的生物）右键未发射火箭可直接登舱；未牵外部生物时直接右键火箭即可正常登舱；手持拴绳并按住 `Shift + 右键` 未发射火箭可将舱内生物逐只牵出。
  - **落地自动放出**：着陆器触地后，玩家离舱时自动将自己的宠物安全放出，也可右键已着陆的着陆器放出剩余非玩家乘客。
- **太空环境防护**：默认保护火箭/着陆器内的非玩家乘客及驯服宠物免受无氧、极寒/极热和酸雨伤害（玩家宇航服机制不受影响）。

---

## 运行环境 / Requirements

- Minecraft `1.21.4`
- Fabric Loader `>= 0.16.0`
- Fabric API (`0.119.4+1.21.4`)
- Ad Astra (`1.21.4` Fabric 适配版及其前置 `Common Storage Lib`、`ResourcefulLib`、`ResourcefulConfig`)
- 联机说明：需在**服务端（房主）与所有客户端同时安装**。

---

## 配置文件 / Configuration

首次启动游戏后会自动生成 `config/adastra_multiplayer_rockets.json`：

```json
{
  "maxPassengers": 4,
  "allowTamedPets": true,
  "allowAnyMobWithLead": false,
  "autoBoardFollowingPets": true,
  "autoBoardPetRadius": 6.0,
  "autoDismountPetsOnLanding": true,
  "protectPassengersInVehicles": true,
  "protectTamedPetsInSpace": true,
  "showPassengerStatusMessages": true
}
```

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `maxPassengers` | `4` | 单架火箭/着陆器最大乘客数（玩家 + 宠物/生物，范围 `1`–`64`） |
| `allowTamedPets` | `true` | 是否允许驯服宠物乘舱 |
| `allowAnyMobWithLead` | `false` | 是否允许用拴绳将任意活体生物带入火箭 |
| `autoBoardFollowingPets` | `true` | 点火时是否自动登舱附近站立跟随的驯服宠物 |
| `autoBoardPetRadius` | `6.0` | 自动登舱搜索半径（方块，范围 `1.0`–`24.0`） |
| `autoDismountPetsOnLanding` | `true` | 着陆器落地后玩家下车时是否自动放出自己的宠物 |
| `protectPassengersInVehicles` | `true` | 是否保护火箭/着陆器内非玩家乘客免受太空环境伤害 |
| `protectTamedPetsInSpace` | `true` | 是否保护驯服宠物在太空维度免受缺氧/温差/酸雨伤害 |
| `showPassengerStatusMessages` | `true` | 是否在快捷栏上方显示登舱、满员与等待提示 |

---

## 从源码构建 / Building from Source

需要 **JDK 21** 以及编译依赖的 4 个 1.21.4 Fabric 模组 JAR（`adastra-*.jar`、`common-storage-lib-*.jar`、`ResourcefulLib-*.jar`、`resourcefulconfig-*.jar`）：

1. 将上述 4 个 JAR 放入项目根目录的 `libs/` 目录，或在项目根目录新建 `local.properties` 指定其所在目录：
   ```properties
   adAstraModsDir=/path/to/your/1.21.4/mods
   ```
   也可通过环境变量 `AD_ASTRA_MODS_DIR` 或 Gradle 参数 `-PadAstraModsDir=...` 指定。
2. 执行构建：
   ```bash
   ./gradlew remapJar
   ```
3. 产物位于 `build/libs/adastra-multiplayer-rockets-<version>+mc1.21.4.jar`。

---

## License

[MIT](LICENSE)
