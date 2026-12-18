package app.cairn.frontend

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode { LIGHT, DARK, AMOLED, SYSTEM }

/** How Cairn starts a game with an emulator. */
@Serializable
enum class LaunchKind { DIRECT, SHORTCUT, LEARNED, OPEN_ONLY }

@Serializable
data class Extra(val key: String, val value: String, val type: String = "s") // s = string, z = boolean, i = int

/** An Android intent, written as data. Never run through a shell. */
@Serializable
data class LaunchSpec(
    val packageName: String = "{pkg}",
    val activity: String? = null,
    val action: String? = null,
    val data: String? = null,
    val mime: String? = null,
    val extras: List<Extra> = emptyList(),
    val flags: List<String> = emptyList(),
)

@Serializable
data class EmulatorDef(
    val id: String,
    val name: String,
    val packages: List<String> = emptyList(),
    /** Exact app names, used to find forks whose package name is not known. */
    val labels: List<String> = emptyList(),
    val kind: LaunchKind = LaunchKind.DIRECT,
    val spec: LaunchSpec? = null,
    val systems: List<String> = emptyList(),
    val verified: Boolean = false,
    val note: String = "",
    val custom: Boolean = false,
)

@Serializable
data class SystemCfg(
    val id: String,
    val name: String,
    val folder: String,
    val extensions: List<String>,
    val emulatorId: String,
    val customLaunch: LaunchSpec? = null,
    val artRatio: String = "3:4",
    val multiDisc: Boolean = true,
    val catalogId: String? = null,
)

@Serializable
data class GameEntry(
    val id: String,
    val systemId: String,
    val title: String,
    val path: String,
    val discs: Int = 1,
    /** Free value for virtual systems, for example a Steam app id. */
    val extra: String? = null,
)

@Serializable
data class GameMeta(
    val favorite: Boolean = false,
    val hidden: Boolean = false,
    val emulatorId: String? = null,
    val lastPlayed: Long = 0,
    val plays: Int = 0,
    val cover: String? = null,
    /** "package|shortcutId" learned from a pinned shortcut. */
    val learned: String? = null,
    /** Details from the scraper. Any of them can be missing. */
    val released: String? = null,
    val genre: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    val summary: String? = null,
)

@Serializable
data class LogEntry(
    val time: Long,
    val game: String,
    val emulator: String,
    val ok: Boolean,
    val message: String,
    val command: String,
)

@Serializable
data class Settings(
    val theme: ThemeMode = ThemeMode.DARK,
    val accent: Int = 0,
    val bgImage: String? = null,
    val bgBlur: Int = 12,
    val platformGrid: Boolean = false,
    val gameGrid: Boolean = false,
    /** The swipeable card view of a platform. Wins over [gameGrid] when on. */
    val gameCards: Boolean = false,
    val appsGrid: Boolean = true,
    /** 0 small, 1 default, 2 large. */
    val uiSize: Int = 1,
    /** 0 name, 1 last played, 2 year. */
    val sort: Int = 0,
    val cleanNames: Boolean = true,
    val nintendoLayout: Boolean = true,
    val haptics: Boolean = true,
    val sounds: Boolean = false,
    val animations: Boolean = true,
    /** 0 platforms, 1 last platform, 2 continue. */
    val openAt: Int = 0,
    val returnToGame: Boolean = true,
    val perGameEmulator: Boolean = true,
    /** 0 SteamGridDB, 1 ScreenScraper, 2 TheGamesDB. */
    val scraper: Int = 0,
    val autoCover: Boolean = true,
    val keepCovers: Boolean = true,
    val steamGridKey: String = "",
    val gamesDbKey: String = "",
    val prerelease: Boolean = false,
    val autoUpdate: Boolean = true,
    val weeklyBackup: Boolean = true,
    val backupKeys: Boolean = false,
    val lastBackup: Long = 0,
    val firstRunDone: Boolean = false,
    val romRoot: String = "",
    val lastGameId: String? = null,
    val lastSystemId: String? = null,
    val repo: String = "",
)

@Serializable
data class AppData(
    val settings: Settings = Settings(),
    val systems: List<SystemCfg> = emptyList(),
    val games: Map<String, List<GameEntry>> = emptyMap(),
    val meta: Map<String, GameMeta> = emptyMap(),
    val customEmulators: List<EmulatorDef> = emptyList(),
    val onlineProfiles: List<EmulatorDef> = emptyList(),
    val log: List<LogEntry> = emptyList(),
)
