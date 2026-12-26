@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.tuxunopen.android.ui

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.platform.LocalClipboardManager
import com.tuxunopen.android.data.AutoUpdatePolicy
import com.tuxunopen.android.data.BatchOperationStore
import com.tuxunopen.android.data.CatalogSnapshotStore
import com.tuxunopen.android.data.CatalogSource
import com.tuxunopen.android.data.CatalogSubscriptionStore
import com.tuxunopen.android.data.DownloadRecord
import com.tuxunopen.android.data.FavoriteGroup
import com.tuxunopen.android.data.FavoriteGroups
import com.tuxunopen.android.data.FavoritesStore
import com.tuxunopen.android.data.HomeSectionsStore
import com.tuxunopen.android.data.InstalledInfo
import com.tuxunopen.android.data.NotificationInboxStore
import com.tuxunopen.android.data.PersonalNotesStore
import com.tuxunopen.android.data.SavedSearches
import com.tuxunopen.android.data.SearchHistoryStore
import com.tuxunopen.android.data.StorageCleaner
import com.tuxunopen.android.data.StorageManager
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection

import com.tuxunopen.android.data.applyAuthHeaderGitHubAuthEntry
import com.tuxunopen.android.data.cachedUserGitHubAuthEntry
import com.tuxunopen.android.data.clearAppLogEntry
import com.tuxunopen.android.data.logBytesAppLogEntry
import com.tuxunopen.android.data.logClearSubtitleText
import com.tuxunopen.android.data.logClearConfirmText
import com.tuxunopen.android.data.logClearDoneText
import com.tuxunopen.android.data.logClearEmptyText
import com.tuxunopen.android.data.feedbackInfoText
import com.tuxunopen.android.data.appSizeSortKey
import com.tuxunopen.android.data.feedbackInfoFeedbackText
import com.tuxunopen.android.data.aboutUpdateOfflineText
import com.tuxunopen.android.data.clearDownloadRecordsEntry
import com.tuxunopen.android.data.clearLastCrashAppLogEntry
import com.tuxunopen.android.data.countDownloadRecordsEntry
import com.tuxunopen.android.data.containsEntry
import com.tuxunopen.android.data.deleteDownloadRecordsEntry
import com.tuxunopen.android.data.lastCrashAppLogEntry
import com.tuxunopen.android.data.listDownloadRecordsEntry
import com.tuxunopen.android.data.tokenGitHubAuthEntry

import com.tuxunopen.android.data.hasUpdateEntry
import com.tuxunopen.android.data.compareVersionsEntry

import com.tuxunopen.android.data.todayEpochDayEntry
import com.tuxunopen.android.data.formatDateTimeEntry
import com.tuxunopen.android.data.recordRowStatusText
import com.tuxunopen.android.data.recordRowButtonText
import com.tuxunopen.android.data.recordQueuedText
import com.tuxunopen.android.data.emptyGoHomeButtonText
import com.tuxunopen.android.data.installedBigTitleText
import com.tuxunopen.android.data.installedBigSummaryText
import com.tuxunopen.android.data.installedBigRowText
import com.tuxunopen.android.data.installedBigHintText
import com.tuxunopen.android.data.installedBigPickButtonText
import com.tuxunopen.android.data.installedFavoriteButtonText
import com.tuxunopen.android.data.installedFavoriteConfirmTitleText
import com.tuxunopen.android.data.installedFavoriteConfirmText
import com.tuxunopen.android.data.installedFavoriteConfirmButtonText
import com.tuxunopen.android.data.installedFavoriteFeedbackText
import com.tuxunopen.android.data.installedUpdateSplitText
import com.tuxunopen.android.data.nonCatalogInstalledCollapseText
import com.tuxunopen.android.data.nonCatalogInstalledCopiedText
import com.tuxunopen.android.data.nonCatalogInstalledCopyFailedText
import com.tuxunopen.android.data.nonCatalogInstalledExpandText
import com.tuxunopen.android.data.nonCatalogInstalledHintText
import com.tuxunopen.android.data.nonCatalogInstalledMoreText
import com.tuxunopen.android.data.nonCatalogInstalledOpenFailedText
import com.tuxunopen.android.data.nonCatalogInstalledRowText
import com.tuxunopen.android.data.nonCatalogInstalledTitleText
import com.tuxunopen.android.data.nonCatalogInstalledTotalText
import com.tuxunopen.android.data.nonCatalogUninstallTitleText
import com.tuxunopen.android.data.nonCatalogUninstallConfirmText
import com.tuxunopen.android.data.nonCatalogUninstallFailedText
import com.tuxunopen.android.data.recordsDistributionTitleText
import com.tuxunopen.android.data.recordsDistributionHintText
import com.tuxunopen.android.data.recordsDistributionRowLabelText
import com.tuxunopen.android.data.recordsDistributionRowValueText
import com.tuxunopen.android.data.recordsDistributionFoundText
import com.tuxunopen.android.data.recordsDistributionEmptyTitleText
import com.tuxunopen.android.data.recordsDistributionEmptySubtitleText
import com.tuxunopen.android.data.recordsDistributionEmptyActionText
import com.tuxunopen.android.data.recordsHeaderText
import com.tuxunopen.android.data.recordsMenuSubtitleText
import com.tuxunopen.android.data.recordsClearAllButtonText
import com.tuxunopen.android.data.recordsClearAllTitleText
import com.tuxunopen.android.data.recordsClearAllConfirmText
import com.tuxunopen.android.data.recordsClearAllConfirmButtonText
import com.tuxunopen.android.data.recordsClearAllFeedbackText
import com.tuxunopen.android.data.recordsClearSucceededFeedbackText
import com.tuxunopen.android.data.recordsClearFailedFeedbackText
import com.tuxunopen.android.data.recordsDayBucket
import com.tuxunopen.android.data.recordsDayHeaderText
import com.tuxunopen.android.data.recordsDeleteFeedbackText
import com.tuxunopen.android.data.recordsDeleteGoneText
import com.tuxunopen.android.data.favDownloadSummaryText
import com.tuxunopen.android.data.favScopeLabelText
import com.tuxunopen.android.data.favRandomSummaryText
import com.tuxunopen.android.data.favDownloadButtonText
import com.tuxunopen.android.data.clearFinishedButtonText
import com.tuxunopen.android.data.queueInstallReadyButtonText
import com.tuxunopen.android.data.queueInstallReadyConfirmText
import com.tuxunopen.android.data.queueInstallReadyFeedbackText
import com.tuxunopen.android.data.queueInstallReadyNoPermissionText
import com.tuxunopen.android.data.clearFinishedConfirmText
import com.tuxunopen.android.data.clearFinishedConfirmButtonText
import com.tuxunopen.android.data.downloadCacheCleanConfirmText
import com.tuxunopen.android.data.resetSettingsConfirmText
import com.tuxunopen.android.data.resetSettingsDoneText
import com.tuxunopen.android.data.resetSettingsRowSubtitleText
import com.tuxunopen.android.data.offlineOrphanButtonText
import com.tuxunopen.android.data.offlineOrphanDialogText
import com.tuxunopen.android.data.offlineOrphanFeedbackText
import com.tuxunopen.android.data.offlineInstallButtonText
import com.tuxunopen.android.data.offlineInstallConfirmText
import com.tuxunopen.android.data.offlineInstallFeedbackText
import com.tuxunopen.android.data.offlineHeaderBreakdownText
import com.tuxunopen.android.data.offlineVerifyButtonText
import com.tuxunopen.android.data.offlineVerifyBusyText
import com.tuxunopen.android.data.offlineVerifyOkText
import com.tuxunopen.android.data.offlineVerifyProblemText
import com.tuxunopen.android.data.offlineVerifyErrorText
import com.tuxunopen.android.data.offlineDeleteOneTitleText
import com.tuxunopen.android.data.offlineDeleteOneDialogText
import com.tuxunopen.android.data.offlineDeleteOneFeedbackText
import com.tuxunopen.android.data.tagRenameRowText
import com.tuxunopen.android.data.tagRenameDialogText
import com.tuxunopen.android.data.tagRenameFeedbackText
import com.tuxunopen.android.data.tagDeleteConfirmButtonText
import com.tuxunopen.android.data.tagDeleteConfirmText
import com.tuxunopen.android.data.tagDeleteConfirmTitleText
import com.tuxunopen.android.data.tagDeleteFeedbackText
import com.tuxunopen.android.data.tagDeleteManageHintText
import com.tuxunopen.android.data.ungroupedMoveButtonText
import com.tuxunopen.android.data.favoriteGroupCapText
import com.tuxunopen.android.data.favoriteGroupMoveButtonText
import com.tuxunopen.android.data.favoriteGroupMoveFeedbackText
import com.tuxunopen.android.data.favoriteGroupMergeButtonText
import com.tuxunopen.android.data.favoriteGroupMergeConfirmButtonText
import com.tuxunopen.android.data.favoriteGroupMergeConfirmText
import com.tuxunopen.android.data.favoriteGroupMergeConfirmTitleText
import com.tuxunopen.android.data.favoriteGroupMergeFeedbackText
import com.tuxunopen.android.data.favoriteGroupMergePickHintText
import com.tuxunopen.android.data.favoriteGroupMergePickTitleText
import com.tuxunopen.android.data.favoritePinButtonText
import com.tuxunopen.android.data.favoritePinFeedbackText
import com.tuxunopen.android.data.ungroupedMoveFeedbackText
import com.tuxunopen.android.data.groupMoveFullText
import com.tuxunopen.android.data.ungroupedMoveGroupRowText
import com.tuxunopen.android.data.ungroupedMoveHintText
import com.tuxunopen.android.data.healthDigestGapTitleText
import com.tuxunopen.android.data.healthDigestGapNoteText
import com.tuxunopen.android.data.healthSizeGapTitleText
import com.tuxunopen.android.data.healthSizeGapNoteText
import com.tuxunopen.android.data.ungroupedMoveNoGroupText
import com.tuxunopen.android.data.ungroupedMoveSummaryText
import com.tuxunopen.android.data.ungroupedMoveTitleText
import com.tuxunopen.android.data.staleFavoriteButtonText
import com.tuxunopen.android.data.staleFavoriteConfirmButtonText
import com.tuxunopen.android.data.staleFavoriteConfirmText
import com.tuxunopen.android.data.staleFavoriteConfirmTitleText
import com.tuxunopen.android.data.staleFavoriteFeedbackText
import com.tuxunopen.android.data.staleFavoriteHintText
import com.tuxunopen.android.data.staleFavoriteListText
import com.tuxunopen.android.data.staleFavoriteTitleText
import com.tuxunopen.android.data.downloadQueueSnapshotEntry
import com.tuxunopen.android.data.queueProgressText
import com.tuxunopen.android.data.queuePositionText
import com.tuxunopen.android.data.queuePrioritizeFeedbackText
import com.tuxunopen.android.data.queuePauseOneButtonText
import com.tuxunopen.android.data.queuePauseOneFeedbackText
import com.tuxunopen.android.data.queueSingleRemoveFeedbackText
import com.tuxunopen.android.data.queueBatchRemoveFeedbackText
import com.tuxunopen.android.data.favDownloadConfirmText
import com.tuxunopen.android.data.favDownloadConfirmButtonText
import com.tuxunopen.android.data.favDownloadQueuedText
import com.tuxunopen.android.data.favUpdateSummaryText
import com.tuxunopen.android.data.favUpdateButtonText
import com.tuxunopen.android.data.favUpdateConfirmText
import com.tuxunopen.android.data.favUpdateConfirmButtonText
import com.tuxunopen.android.data.favUpdateQueuedText
import com.tuxunopen.android.data.backupImportPreviewText
import com.tuxunopen.android.data.backupImportPreviewInvalidText
import com.tuxunopen.android.data.arrayOfDirect
import com.tuxunopen.android.data.backupFileNameText
import com.tuxunopen.android.data.backupFileSaveButtonText
import com.tuxunopen.android.data.licenseAppsHintText
import com.tuxunopen.android.data.licenseSplitText
import com.tuxunopen.android.data.recordHistoryTitleText
import com.tuxunopen.android.data.recordHistorySubtitleText
import com.tuxunopen.android.data.startTabTitleText
import com.tuxunopen.android.data.startTabSubtitleText
import com.tuxunopen.android.data.keepAwakeTitleText
import com.tuxunopen.android.data.keepAwakeSubtitleText
import com.tuxunopen.android.data.updateBadgeTitleText
import com.tuxunopen.android.data.updateBadgeSubtitleText
import com.tuxunopen.android.data.rowStarsTitleText
import com.tuxunopen.android.data.rowStarsSubtitleText
import com.tuxunopen.android.data.licenseAppsMoreButtonText
import com.tuxunopen.android.data.statsSummaryFeedbackText
import com.tuxunopen.android.data.statsSummaryText
import com.tuxunopen.android.data.statsOriginBreakdownText
import com.tuxunopen.android.data.statsDownloadBreakdownText
import com.tuxunopen.android.data.statsStarsBasisText
import com.tuxunopen.android.data.statsAvgSizeBasisText
import com.tuxunopen.android.data.statsSizeMedianBasisText
import com.tuxunopen.android.data.statsEstimatedBytesBasisText
import com.tuxunopen.android.data.backupFilePickButtonText
import com.tuxunopen.android.data.backupFileSavedText
import com.tuxunopen.android.data.backupFileNoPlaceText
import com.tuxunopen.android.data.backupFileSaveFailedText
import com.tuxunopen.android.data.backupFileTooLongText
import com.tuxunopen.android.data.backupFileEmptyText
import com.tuxunopen.android.data.backupFileReadFailedText
import com.tuxunopen.android.data.newlyFavoriteButtonText
import com.tuxunopen.android.data.newlyFavoriteConfirmText
import com.tuxunopen.android.data.newlyFavoriteFeedbackText
import com.tuxunopen.android.data.newlyRemoveButtonText
import com.tuxunopen.android.data.newlyRemoveFeedbackText
import com.tuxunopen.android.data.newlyLogHeaderText
import com.tuxunopen.android.data.newlyDownloadSummaryText
import com.tuxunopen.android.data.newlyDownloadButtonText
import com.tuxunopen.android.data.newlyDownloadConfirmText
import com.tuxunopen.android.data.newlyDownloadConfirmButtonText
import com.tuxunopen.android.data.newlyDownloadQueuedText
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.recordOfflineText
import com.tuxunopen.android.data.messageEntry
import com.tuxunopen.android.data.getValueEntry
import com.tuxunopen.android.data.writeEntry
import com.tuxunopen.android.data.SharedDownloadIdle
import com.tuxunopen.android.data.SharedDownloadQueued
import com.tuxunopen.android.data.SharedDownloadVerifying

import com.tuxunopen.android.data.hashMapEntry
import com.tuxunopen.android.data.linkedHashMapEntry
import com.tuxunopen.android.data.linkedHashSetEntry
import com.tuxunopen.android.data.valuesEntry
import com.tuxunopen.android.data.entriesEntry
import com.tuxunopen.android.data.intArrayEntry

import com.tuxunopen.android.data.arrayListEntry
import com.tuxunopen.android.data.hashSetEntry
import com.tuxunopen.android.data.intentEntry
import com.tuxunopen.android.data.tripleEntry
import com.tuxunopen.android.data.urlEntry

import com.tuxunopen.android.data.dpEntry
import com.tuxunopen.android.data.secondEntry
import com.tuxunopen.android.data.appendEntry
import com.tuxunopen.android.data.appendLineEntry
import com.tuxunopen.android.data.SharedSdkInt
import com.tuxunopen.android.data.SharedVersionCodeTiramisu
import com.tuxunopen.android.data.SharedIntMaxValue
import com.tuxunopen.android.data.SharedJsonNull
import com.tuxunopen.android.data.SharedUtf8
import com.tuxunopen.android.data.SharedAppVersionName
import com.tuxunopen.android.data.SharedIntentExtraText
import com.tuxunopen.android.data.SharedIntentActionSend
import com.tuxunopen.android.data.SharedIntentFlagGrantRead
import com.tuxunopen.android.data.createChooserEntry
import com.tuxunopen.android.data.getSystemServiceEntry
import com.tuxunopen.android.data.addFlagsEntry
import com.tuxunopen.android.data.openConnectionEntry
import com.tuxunopen.android.data.disconnectEntry
import com.tuxunopen.android.data.keysEntry
import com.tuxunopen.android.data.hasNextEntry
import com.tuxunopen.android.data.nextEntry
import com.tuxunopen.android.data.showEntry
import com.tuxunopen.android.data.absolutePathEntry
import com.tuxunopen.android.data.responseCodeEntry
import com.tuxunopen.android.data.inputStreamEntry
import com.tuxunopen.android.data.addEntry
import com.tuxunopen.android.data.addAllEntry
import com.tuxunopen.android.data.clearEntry
import com.tuxunopen.android.data.deleteEntry
import com.tuxunopen.android.data.hasEntry
import com.tuxunopen.android.data.sizeEntry
import com.tuxunopen.android.data.toIntEntry
import com.tuxunopen.android.data.toFloatEntry

import com.tuxunopen.android.data.putEntry
import com.tuxunopen.android.data.lengthEntry
import com.tuxunopen.android.data.toStringEntry
import com.tuxunopen.android.data.jsonObjectEntry
import com.tuxunopen.android.data.jsonArrayEntry
import com.tuxunopen.android.data.jsonArrayOfEntry
import com.tuxunopen.android.data.mutableStateEntry
import com.tuxunopen.android.data.launchIoEntry
import com.tuxunopen.android.data.withMainEntry

import com.tuxunopen.android.data.nowMillisEntry
import com.tuxunopen.android.data.optStringEntry
import com.tuxunopen.android.data.optIntEntry
import com.tuxunopen.android.data.optLongEntry
import com.tuxunopen.android.data.optBooleanEntry
import com.tuxunopen.android.data.optJSONArrayEntry
import com.tuxunopen.android.data.optJSONObjectEntry
import androidx.compose.runtime.Immutable
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.PowerManager
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.core.content.FileProvider
import kotlinx.coroutines.launch
import org.json.JSONArray
import com.tuxunopen.android.R
import com.tuxunopen.android.data.AppLog
import com.tuxunopen.android.data.GitHubAuth
import com.tuxunopen.android.data.USER_AGENT
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.NonCatalogInstalledApp
import com.tuxunopen.android.data.firstEntry
import com.tuxunopen.android.data.joinEntry
import com.tuxunopen.android.data.takeCachedEntry
import com.tuxunopen.android.data.takeEntry
import com.tuxunopen.android.data.dropEntry
import com.tuxunopen.android.data.DownloadRecords
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.formatDateTime
import com.tuxunopen.android.data.formatMonthDay
import com.tuxunopen.android.data.maxOfEntry
import com.tuxunopen.android.data.firstDirectOrNull
import com.tuxunopen.android.data.lowercaseEntry
import com.tuxunopen.android.data.sortByDescendingEntry
import com.tuxunopen.android.data.sortByEntry
import com.tuxunopen.android.data.sortByIntDescendingEntry
import com.tuxunopen.android.data.lastEntry
import com.tuxunopen.android.data.trimEntry
import com.tuxunopen.android.data.uppercaseEntry
import com.tuxunopen.android.data.splitTagEntry
import com.tuxunopen.android.data.splitImportEntry
import com.tuxunopen.android.data.importIdsEntry
import com.tuxunopen.android.data.isBlankEntry
import com.tuxunopen.android.data.isNotBlankEntry
import com.tuxunopen.android.data.isNullOrBlankEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.isNotEmptyEntry
import com.tuxunopen.android.data.randomAvoidingEntry
import com.tuxunopen.android.data.isNullOrEmptyEntry
import com.tuxunopen.android.data.startsWithEntry
import com.tuxunopen.android.data.removePrefixEntry
import com.tuxunopen.android.data.indexOfEntry
import com.tuxunopen.android.data.lastIndexOfEntry
import com.tuxunopen.android.data.ifBlankDirect
import com.tuxunopen.android.data.trimCharsEntry
import com.tuxunopen.android.data.coerceInEntry
import com.tuxunopen.android.data.coerceAtLeastEntry
import com.tuxunopen.android.data.takeIfEntry
import com.tuxunopen.android.data.forEachEntry
import com.tuxunopen.android.data.substringEntry
import com.tuxunopen.android.data.letEntry
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.sortEntry
import com.tuxunopen.android.data.sortWithEntry
import com.tuxunopen.android.data.clearRangeEntry
import com.tuxunopen.android.data.emptyListEntry
import com.tuxunopen.android.data.emptySetEntry
import com.tuxunopen.android.data.mutableListOfEntry
import com.tuxunopen.android.data.listOfEntry
import com.tuxunopen.android.data.runEntry
import com.tuxunopen.android.data.coerceAtMostEntry

/**
 * One-pass group summary for the stats rankings
 * (v6.41.0): count, star total and the first three
 * representative names, accumulated without building
 * a full list per group.
 */
// Perf (v10.66.0): the About version history
// (252 pairs) was built inside the composable
// on every recomposition; hoisted verbatim to
// one top-level list built once. Contents,
// order and text unchanged.
// whats-new (v10.552.0): the upgrade note
// reads the newest history entry itself,
// so the dialog and the About page can
// never tell two different stories.
internal fun latestAboutHistoryText(): String =
    ABOUT_HISTORY[0].second

private val ABOUT_HISTORY = listOfEntry(
    "v10.556.0 · 7574" to "大瘦身：顶部空白压低，标题紧贴状态栏下方；首页精选只留一排四个，删今日推荐叠加和分类页精选排；旁白删减，更新页只留数字和动作，删分享待更新名单。分类默认打开全部，滑几百个进详情再返回（按钮或手势）回到原位置。",
    "v10.555.0 · 7574" to "打开商店的启动屏跟随深浅色了：以前冷启动时系统启动屏不管手机深浅色都是纯黑底，浅色模式下先黑闪一下，黑猫图标还和黑底融成一片。现在启动屏底色跟着手机深浅色走，浅色是商店浅色背景、深色是商店深色背景，中央黑猫图标带黑色底板，浅底上是黑圆牌、深底上也分得清，进店不再闪；最近任务里的商店卡片也写明名字、图标和跟深浅色一致的底色。如实说：启动屏由系统在商店代码跑起来之前摆好，跟的是系统深浅色，店内选死了另一档时那一瞬按系统档、进店按设置档；动态颜色下启动屏是商店固定背景色，接近但不逐像素一样。商店不把启动屏停住等加载，热启动照旧直接回原页。没有单独开关，不联网，离线照常。另外目录刷新内存溢出修好了：商店改拉瘦身目录、分批解析，7574 个应用刷新不再卡在旧目录。",
    "v10.554.0 · 7510" to "充电时屏幕上能显示更新和推荐了：以前手机充电放着不动，系统屏保列表里没有 TuxunOpen，想瞄一眼有几个更新、推荐了什么，只能解锁打开商店。现在在系统设置里把屏保选成「TuxunOpen 更新与推荐」，充电闲置时黑底全屏显示几个应用有新版、最多五行名单和数据更新时间，数字和桌面小部件同一口径；更新和推荐都有时每 15 秒轮换一页，内容还会小幅移位防烧屏。点按任意处退出屏保。只读本机已有的数据，不联网、不新增权限，离线照常；还没打开过商店时只显示打开商店看看，不编造更新数。",
    "v10.553.0 · 7510" to "更新说明按作者原样排版了：以前详情页的「更新说明」把作者写的标题、加粗和链接全洗成一坨纯文本，标题和正文长一个样，作者放的链接点不了、连地址都看不到。现在标题行加粗成小标题、加粗真加粗、代码用等宽字，链接带下划线能点，点按走和详情页其它链接同一条路（先校验、店内标签页打开）；版本历史里的旧说明和更新日志页展开的说明同样排版。显示的文字和以前逐字一样，只是多了样式；没有标题链接的纯文本说明样子不变；不是网页地址的链接只显示文字不做成可点。展开收起、长按选字、朗读照旧，朗读读的仍是纯文本。纯本地排版，不联网，离线照常。",
    "v10.552.0 · 7510" to "升级后第一次打开会讲清这一版改了什么了：以前覆盖安装新版后打开，界面和上一版长得一样，这一版改了什么只能自己去「我的 → 关于 → 版本历程」翻第一条。现在升级后第一次打开主界面会弹一个框，标题写清当前版本，正文就是关于页版本历程第一条的原文，长了能在框里滑到底；点「知道了」关掉，同版本再打开不再弹，点「看版本历程」直达关于页看全部，点框外或按返回关掉也算看过。全新安装不弹，先看新手引导；从通知、小部件、分享进来照常先落到该去的那一页，关掉弹窗就停在那一页。没有单独开关，每版只弹一次，想再看去关于页版本历程。只在本机记一个版本号，不联网，离线照常。",
    "v10.551.0 · 7510" to "分类页能换成网格看法了：以前分类页名单永远是一行一个的长列表，一个分类几千个 App，想靠图标快速扫、一次多看几个，只能一行行往下刷。现在名单上方排序按钮旁边有「网格」按钮，点一下变成图标网格，每格是图标、名字和一行状态小字：官方外链写明外链，装了且有更新写有更新，装了写已装，没装写安装包大小，收藏过的有爱心；点格子进详情和点行一样。手机竖屏一排 3 个，横屏大屏一排 4 到 6 个。再点「列表」换回原样，网格和列表同一份名单同一个顺序，排序、搜索、展开全部照旧。看法只在本次打开期间记住，冷启动回列表。纯本地换排版，不联网。",
    "v10.550.0 · 7510" to "读屏时应用行有自己的动作菜单了：以前开着 TalkBack 逛名单，想收藏一个 App、加进对比、复制应用名或包名，只能逐个摸行尾小按钮的焦点，或者进详情页再办；鼠标右键菜单里那套动作，读屏的动作菜单里一项都没有。现在聚焦到任意应用行，打开读屏的动作菜单就有收藏或取消收藏、加入或移出对比、复制应用名、复制包名，最近看过的行还有移出最近看过，名字跟着当前状态走，和行尾按钮、右键菜单是同一套动作。动作里没有下载，官方外链照旧去官方页；没开读屏时界面和以前一模一样，没有单独的开关，纯本地不联网。",
    "v10.549.0 · 7510" to "详情页能查已装应用的第三方组件了：打开一个已装应用的详情，权限区下面多一块「第三方组件」，商店在本机读它声明的全部组件（活动、服务、接收器、内容提供者），对上已知的统计分析、广告、崩溃上报、推送 SDK 就逐个列出来，写清名字、类别和命中几个组件，区头写清查了几个组件、发现几个已知 SDK。没发现时明说只查了组件名、查不到不等于绝对没有；读不到清单时明说查不了；没装的应用没有这一块，不装作干净。纯本机读取，不联网，离线照常，没有单独的开关。",
    "v10.548.0 · 7510" to "搜索结果里命中的词高亮了：在「搜索」输入关键词，结果名单里每个 App 的名字和简介中、和搜索词一模一样的那几个字带上底色并加粗，一眼看出这个 App 为什么被搜出来，不用逐行自己找。搜多个词每个词都标，出现几次标几次，不分大小写；改词底色当场跟着变，清空恢复原样。拼音首字母、打错字模糊搜出来的，原文里没有一模一样的字就不标，不假装。首页、分类、收藏这些普通名单没有底色，只有搜索结果有；官方外链同样只标文字。底色跟深浅色走，没有单独的开关，纯本机计算不联网。",
    "v10.547.0 · 7510" to "网页链接在店内标签页打开了：以前点详情页的官方仓库、官方来源、发布页，就跳出商店进浏览器整页，看完回来要切任务或一路按返回，商店页面还可能被系统回收。现在这些链接在店内以标签页打开，顶栏有关闭叉和页面标题，菜单里一般有分享和在浏览器中打开，下滑阅读地址栏收起；关掉标签页直接回到刚才那一页，滚动位置都还在。标签页用的是你默认浏览器自己的页面和登录态，商店不加东西也不读内容；默认浏览器不支持标签页时照旧整页跳浏览器，不会打不开，也不替你改默认浏览器。官方外链应用照旧去作者官方页下载，链接安全检查照旧拦空链接和伪装主机。没有单独的开关。",
    "v10.546.0 · 7510" to "应用行能左右滑了：以前在长名单里想收藏一个 App 或把它加进对比，每行都得瞄准行尾那个小爱心、小对比图标。现在任意应用行向右滑露出「收藏/取消收藏」、向左滑露出「加入对比/移出对比」，底图写的就是松手会做的事，滑够松手生效、行弹回原位不消失，滑一半反悔什么都不执行。和行尾小按钮是同一套动作，点行进详情、竖滑名单、边缘滑返回照旧；没有收藏或对比按钮的行那个方向滑不动，最近看过的移出不进滑动防误删。滑动里没有下载，官方外链应用照旧去官方页下载。没有单独开关，纯本地手势不联网。",
    "v10.545.0 · 7510" to "分屏时能把文字和安装包拖进商店了：以前上半屏文件管理器里拖一个 APK 到下半屏商店，商店不亮框、松手什么都不发生，浏览器里拖一段包名过来也一样。现在拖纯文字或安装包悬在商店上，整页边缘亮一圈边框，松手就落进来：文字包名或仓库唯一对上直接开详情，对不上进搜索页填好并写明是拖进来的；安装包打开查看页在本机解析不上传。图片和普通文件不亮框不接收，不假装什么都能拖；文件管理器把 APK 报成普通文件时改用「用 TuxunOpen 打开」。新手引导没走完不接收，离线照常只用本地目录，官方外链照旧去官方页。没有单独开关，不分屏时一切照旧。",
    "v10.544.0 · 7510" to "鼠标右键点应用行出菜单了：以前接蓝牙鼠标或用平板触控板，右键点一行什么都不发生，想收藏、加对比、复制包名还得瞄准行尾小按钮或进详情页。现在右键点任意应用行就弹出菜单：打开详情、收藏或取消收藏、加入或移出对比、复制应用名、复制包名，最近看过的行还能移出最近看过；菜单和行尾小按钮是同一套动作，复制成没成当场明说。点菜单外或按 Esc 关掉不执行，右键不会顺手打开详情；左键、触摸、滚轮、长按选字照旧。菜单里没有下载项，官方外链应用照旧去官方页下载。没有单独开关，纯本地操作不联网，没接鼠标时一切照旧。",
    "v10.543.0 · 7510" to "接上键盘能用快捷键逛商店了：以前接蓝牙键盘或用平板键盘套，店里一个快捷键都没有，搜 App 还得伸手点搜索框，切页签只能点，Esc 按下去没反应。现在 Ctrl+K 或 Ctrl+F 直达搜索，Ctrl+1 到 Ctrl+4 切首页、分类、更新、我的，Ctrl+, 直达设置，Ctrl+/ 直达帮助中心，Esc 按返回规矩退一层；跳转会关掉压在上面的详情、对比页，已经在搜索页按 Ctrl+K 不清字。输入框里的 Ctrl+A、Ctrl+C、Ctrl+V 照旧能用，商店不抢编辑键；新手引导和打开的安装包页上 Ctrl 组合不生效。没有单独开关，纯本地按键不联网，没接键盘时一切照旧。",
    "v10.542.0 · 7510" to "边缘滑返回时页面跟着手指走了：以前在详情、搜索、对比这些页面从屏幕边缘滑返回，页面纹丝不动，松手才突然切走，滑到一半想反悔也看不出会不会退。现在慢慢滑，当前页会跟着手指移开、轻微缩小，滑一半松手或滑回去，页面弹回原位停在原页；滑满松手才真退一层，一次只退一层，规矩和以前一样。四个主入口滑返回照旧回桌面，弹窗和全屏截图照旧先关它们；三键导航点返回键照旧直接退。没有单独开关，这是系统手势，商店不冒充能改它。",
    "v10.541.0 · 7510" to "横屏和大屏时导航去左边了：以前四个主入口只有底部导航栏，手机横过来、平板或折叠屏展开时屏幕宽了高却变矮，底部栏还占一整条高度，名单能看的行数更少。现在窗口宽到 600dp 以上，首页、分类、更新、我的挪到左边竖着排，名单用满整个高度；图标、文字、选中样子和更新角标都和底部时一样，点法不变。竖回来导航回底部，旋转不丢当前页和滚动位置。详情、搜索、对比页照旧藏起整条导航。没有单独开关，由窗口宽度决定。",
    "v10.540.0 · 7510" to "桌面图标能跟系统主题配色走了：安卓 13 起桌面开了「主题图标」后，图标按壁纸和系统配色统一染色，以前 TuxunOpen 没带单色层，会被套一层灰底、原图标缩在里面。现在图标带上了从原图提取的黑猫剪影单色层，开了主题图标就是猫剪影按系统配色显示，换壁纸跟着换；没开或桌面不支持时还是原来的黑白图标，一点不变。开关在桌面自己的设置里，商店里不冒充能控制它。",
    "v10.539.0 · 7510" to "别的 App 的商店链接能用 TuxunOpen 打开了：很多 App 里「给我们评分」「更多应用」「去商店更新」点下去是安卓标准商店链接，以前店里接不住，没装 Play 商店时这类链接要么没人接、要么只能去别的商店。现在点这类链接，系统选商店的框里有 TuxunOpen，选它就进店：包名在目录里唯一对得上直接开详情页，对不上落搜索页把词填好，框下面写明是从商店链接打开的。链接只在本机读包名或词，不当网址打开、不上传；离线模式照旧只用本地目录。",
    "v10.538.0 · 7510" to "选中文字能直接在店里搜了：以前在浏览器、聊天或 GitHub 页面里看到一个应用名，想在店里找它，只能复制、切到商店、打开搜索、粘贴。现在长按选中那段文字，工具栏里点「在 TuxunOpen 搜索」就直接进店：选中的是仓库名或包名、目录里唯一对得上时直接打开详情页，对不上就打开搜索页把词填好，结果和打字搜完全一样，框下面会写明是从选中的文字打开的。选中的文字只在本机解析，不当链接打开、不上传；离线模式照旧只用本地目录。",
    "v10.537.0 · 7510" to "搜索能说话填词了：以前搜索只能打字，英文名长、拼写拿不准时最难受。现在搜索框右边有麦克风按钮，点一下打开系统语音识别，说出应用名、作者或包名，识别出的字直接填进框里，结果和打字搜完全一样，分类筛选、热门、最近搜过都照旧，识别错了能直接改。商店不需要录音权限，识别走系统服务；离线模式开着点麦克风不会偷偷联网，会明说先关掉或直接打字，手机没有语音识别、取消没说话也会照实说清，原来的字不动。",
    "v10.536.0 · 7510" to "桌面小部件能选显示什么了：以前小部件只有一种样子，更新优先、没更新才露推荐，放几个到桌面全都一模一样。现在新放一个时系统先问这个显示什么：更新优先（原来的样子）、只看更新（只列等着更新的，都最新明说都最新）、只看推荐（只列推荐，点标题进为你推荐页）。每个单独选，放两个可以各看一类；旧小部件不用重放、还是原来的样子，支持的桌面长按能改。三种读同一份本机快照，待更新数和店里、磁贴同一个数；选择只存本机、不联网。",
    "v10.535.0 · 7510" to "收藏二维码能从图片识别导入了：以前店里只能生成收藏二维码，朋友把二维码图发过来，收到的人还得用别的扫码工具扫出短码、复制、再回收藏夹分享页粘贴。现在「导入别人的收藏夹」卡里多了「从图片识别二维码」，选那张图，商店在本机识别出短码填进导入框，点预览看清有几个再决定导不导，确认前现有收藏不动。识别不联网、不上传图片，离线照样能用，也不用给相册或相机权限；图里是链接或别的文字、没认出二维码、图读不出来，都会照实说清，导入框不会被乱填。",
    "v10.534.0 · 7510" to "全屏截图能设为壁纸了：以前看中一张 App 截图想当壁纸，只能先保存到相册、退出商店、再去相册或系统壁纸设置里翻出来设。现在点详情页任意一张截图进全屏，底栏页码下面多了「把这张设为壁纸」，点开选只设主屏幕、只设锁屏还是两个都设，确认框先写清这是第几张、会换掉现在的壁纸、系统会按屏幕比例居中裁切；设好当场回音设到哪了，没设上照实说原因。拉的是原图不是缩略图，不往相册存副本；离线模式开着设不了，会明说先关掉或先保存到相册。分享、复制链接、保存到相册照旧，翻页按钮自动指向当前这张。",
    "v10.533.0 · 7510" to "设置页有「系统」区了：下载在后台跑，但系统电池优化会不会把商店暂停、下载切后台变慢是不是被它拦的，以前店里看不见也无处可改。现在设置页「通知」区下面多了「系统」区，第一行「电池优化」写清系统现在是已把商店放行、还是管着商店可能暂停后台下载，点开直达系统电池优化名单页，放不放行你在系统页自己定，改完返回状态当场对上。第二行「TuxunOpen 应用信息」直达商店自己的系统应用信息页，清缓存、改权限、强行停止、看占用不用再退出去系统设置翻名单——已装 App 早就能这样跳，商店自己以前反而没有。",
    "v10.532.0 · 7510" to "通知分类在店里能看能改了：商店的通知分四类——下载进度、下载完成、更新提醒、订阅提醒，以前在通知栏长按把某一类关掉，设置页还写着提醒能发出来，那一类却永远收不到，店里也无处可改。现在设置页「通知」区把四类逐行摆出来，每行写清系统里是已开启、已关闭还是还没发过这类；点一行直达系统里这一类的设置页，关掉的能打开、响铃震动能调，改完返回店里状态当场对上。系统通知总权限没开时四行会明说这一类也发不出来，不冒充已开启。店里的通知开关照旧管发不发，系统分类管发出来什么样，两层互不冒充。",
    "v10.531.0 · 7510" to "下载有进度通知了：以前下载一开始切到别的 App，下拉通知栏什么都看不到，下到百分之几、想暂停或取消都得切回商店。现在通知栏有一条下载进度，百分比、已下大小和速度都写清，还带「暂停/继续」和「取消下载」两个按钮，点通知本体直达下载队列；校验时写明正在校验，下完照旧发完成通知，没下载成会换一条写清原因。跟设置里「下载完成提醒」同一个开关，关掉就没有进度通知。外链 App 不在店内下载，不产生这条通知。",
    "v10.530.0 · 7510" to "能用 TuxunOpen 打开安装包了：朋友发来的包、文件管理器里的 .apk，点开选图寻开源商店，先看清它叫什么、版本多大、申请哪些权限，比手机里已装的新还是旧、签名对不对得上，目录里有没有这个 App、目录记的版本和这个文件谁新谁旧，全写在一页上；看完点「安装这个包」才进系统安装确认。比已装旧或签名不一样会先明说系统会拒，不假装能装；目录里没有的明说不认识。复制解析全程本机、不联网，离线照样能看能装。",
    "v10.529.0 · 7510" to "店内能生成二维码了：详情页小按钮排多了「二维码」，点开就是这个 App 官方链接的二维码，朋友扫一下直达官方页，还能保存到相册或复制链接；外链 App 编的也是官方链接，下载照旧在官方页办。收藏夹分享页多了「生成收藏二维码」，编的是和复制短码逐字同一条短码，朋友扫到粘贴进收藏分享页就能导入；收藏太多超过二维码容量时会明说生成不了、改用复制短码，不摆糊成一团的假码。",
    "v10.528.0 · 7510" to "详情页能打印了：小按钮排里多了「打印这一页」，点一下把这个 App 的版本、许可证、权限、介绍和更新说明排成一份干净的资料页，打开系统打印预览，在里面选打印机真打，或选「另存为 PDF」存成文件。打印稿不带截图和你的评分笔记；外链 App 同样能打资料页，稿上写清去官方页下载。没记大小、没收集权限都会在稿上明说，不编数。",
    "v10.527.0 · 7510" to "介绍和更新说明能朗读了：详情页「介绍」下面和「更新说明」卡里各有一个朗读按钮，点一下系统语音就从头读全文，折叠着也读全；读的时候按钮变「停止朗读」，点它立刻停，读着介绍点朗读更新说明会先停介绍再读说明。离开详情页自动停。手机没有语音引擎或没有中文语音时会明说没读成和去哪检查，不假装在读。",
    "v10.526.0 · 7510" to "长文能长按选字复制了：详情页的介绍、更新说明、版本历史每版说明、更新日志聚合展开的说明、帮助中心的答案、许可证说明和关于页版本历程，长按就能选中一段复制，不用截图抄。名单行和按钮字照旧不能选，长按名单不会和点行打架。",
    "v10.525.0 · 7510" to "下拉栏更新磁贴来了：从屏幕顶部下拉打开快捷设置，就能看见几个应用有新版，点磁贴直达更新页，不用先开商店。去「我的 → 桌面小部件」点「加到下拉栏」就能添加，数字和桌面小部件同一个数、只读本机快照不联网。",
    "v10.524.0 · 7510" to "桌面小部件每行能直接点开了：以前小部件下面三行待更新或推荐的 App 名是一整块，点哪一行都跳到「为你推荐」页，写的是待更新也一样，想看写着的那个 App 还得自己再找。现在点哪一行就进那个 App 的详情，和小部件页预览卡逐行点开同一个去向；点标题照旧进更新页，右上刷新照旧只刷新。",
    "v10.523.0 · 7510" to "详情页能分享已装的安装包了：以前只有商店自己下过、还留在离线安装包里的包能分享，App 从别处装的或离线包早清掉了，装好的这一版没法发给朋友。现在打开已装 App 的详情页，「应用设置」下面有「分享已装的安装包」，确认框写清装好的版本和包大小，复制一份到商店缓存就打开系统分享；拆分安装的会明说只能分享主包。官方外链不摆这个按钮，照旧去官方页。",
    "v10.522.0 · 7510" to "系统通知点开直达它说的那一页了：以前更新提醒正文写着去「更新」页装、订阅提醒写着去通知中心看，点开却只把商店拉到打开先到的那一页，还得自己再找。现在点更新提醒直接进更新页，点订阅提醒直接进「我的 → 通知中心」，和长按快捷方式、小部件点开同一条路；商店已经开着时点通知也会重新落地。下载完成通知点开照旧直接安装。",
    "v10.521.0 · 7510" to "能把链接分享进商店了：以前商店不在系统分享面板里，在浏览器或 GitHub 里看到开源 App，只能复制仓库名再打开商店搜索。现在点分享选图寻开源商店，GitHub 仓库链接、F-Droid 链接或包名对上目录里的 App 就直达它的详情页；对不上就落到搜索页把词填好，搜索框下面写清是从分享打开的。分享的文字只在本机解析，不打开链接、不发请求，离线也能查；官方外链对上了进详情、下载仍去官方页。",
    "v10.520.0 · 7510" to "更新批量不再把没记大小的当小包了：以前更新页「只更新小包」按大小不超过 50MB 筛，没记大小的店内 App 大小记的是 0，被当成 0 字节小包一起排进下载，按钮个数也算它。现在小包只认记了大小的，没记大小的留在全部更新里、逐个更新照旧，按钮下面和确认弹窗都会写清另有几个没记大小没排进来。更新页、更新日志页和更新策略页的批量合计也写清几个没记大小、合计没算它们，不再看着像全部加起来的。",
    "v10.519.0 · 7510" to "分类、搜索和收藏的名单能按包最小排了：以前排序只有默认、星标最高、最近更新和名称，流量紧、空间紧想先下小包，只能逐行看大小自己比。现在排序菜单多一档「包最小」，记了大小的从小到大排；没记大小的（官方外链和少数没记的）整批排在最后，不会假装成 0 字节排最前面。名单个数和筛选都不受影响。",
    "v10.518.0 · 7510" to "详情页的许可证标签能点了：以前分类标签能点直达分类页，紧挨着的许可证标签却点了没反应，想看这个许可证允许什么、还有哪些 App 同许可证，只能退出详情去「我的」翻许可证说明再逐个找。现在点「许可证：GPL-3.0 ›」直达许可证说明页，那一种排最前面并已展开它那批 App，讲解、个数和店内/官方外链拆分与正常进来同一份；返回回「我的」首页。许可证为空的 App 照旧不摆这个标签。",
    "v10.517.0 · 7510" to "剩下的名单行也能直接收藏了：详情页同一作者和同类推荐、更新日志、分类深度榜单、更新策略等着更新的行，以前能下载能对比、已收藏也只露小红心，想收藏必须点进详情再返回。现在这五处行右上角也有同一颗心，点一下当场收藏、再点取消，分组和标签记录不删；官方外链照样能收藏、下载仍去官方页。我的收藏名单行下照旧用「取消收藏」按钮。",
    "v10.516.0 · 7510" to "「我星标的」能搜了：以前星标几十上百个只能逐行翻，收藏、更新、通知这些长名单早都能搜，就这页漏了。现在汇总下面有搜索框，按名称、作者、包名或仓库名搜，店里有的和店里没有的一起过滤，找到几个、两边各几个写清；搜不到有空状态一键清空。汇总和「下载这几个」「一次全收藏」仍管整份名单，不受搜索影响。",
    "v10.515.0 · 7510" to "记下的对比能记更多了：以前最多记 20 组，保存的搜索能存 200 个、收藏分组能建 200 个，常拿同类 App 两两对比记到第 21 组最旧一组就被挤掉，选 App 页的区头还不写上限。现在最多记 100 组，旧记下的原样保留、顺序不变；区头下面写明最多记最近 100 组、满了最旧一组会被挤掉。左右顺序、同一组不重复、已下架的行照摆能移掉都照旧，记下的对比仍不在设置备份里。",
    "v10.514.0 · 7510" to "下载记录进设置备份了：以前备份卡明写下载记录不在里面，换手机或重装导入后下载记录全没，详情页「你下过这个」和月报分析都从零开始。现在导出备份带上记着的下载记录（最多 200 条），导入弹窗预览会先报这份备份里有几条，导入后整份恢复、回音报真存下的条数；老备份没有这一节就不动现有记录。置顶收藏、藏起的推荐、记下的对比和 GitHub 登录仍不在备份里。",
    "v10.513.0 · 7510" to "保存的搜索能存更多了：以前最多存 50 个，订阅能订 1000 个、分组能建 200 个，按题材或用途存常用筛选存到第 51 个就被拒，保存弹窗和管理弹窗还事先不写上限，备份里超过 50 个导入时超出的还悄悄丢掉。现在最多存 200 个，旧保存的搜索原样保留；保存弹窗和管理弹窗都写清现在存了几个、最多存 200 个。",
    "v10.512.0 · 7510" to "收藏分组能建更多了：以前最多建 50 个组，收藏能存 20000 个、每组能装 10000 个，按作者或题材细分收藏建到第 51 个就被拒，三个建组入口还事先不写上限，备份里超过 50 个组导入时超出的还悄悄丢掉。现在最多建 200 个，旧分组原样保留；收藏页、详情页、批量管理三处建组入口都写清现在有几个、最多建 200 个。",
    "v10.511.0 · 7510" to "一个 App 能打的标签变多了：以前最多打 6 个、每个最多 12 个字，第 7 个保存时悄悄丢掉、太长的悄悄截断，收藏页的编辑框还只写最多 6 个、连字数都没写。现在最多打 12 个、每个最多 20 个字，旧标签原样保留；收藏页、详情页、批量打标签、标签改名四处说明和上限一起改，批量打标签满 12 个才跳过、不会挤掉旧标签。",
    "v10.510.0 · 7510" to "评分和笔记能存更多了：以前一共最多存 2000 条（一个 App 一条），目录里有 7510 个 App，给超过 2000 个打过分或写过笔记以后，再给新 App 存就存不上，报错还不写上限是多少，备份导入超过的那截也被悄悄跳过。现在最多存 10000 条，旧评分和笔记原样保留；「我的评分」汇总卡下面写明上限，存满时的报错也写清满了会怎样、改已有的一条不受影响。每条笔记最多 2000 字不变。",
    "v10.509.0 · 7510" to "收藏分组每组能装更多了：以前一个组最多装 1000 个，收藏能存 20000 个、导入能导 10000 个，想把一大批收藏整批放进一个组，1000 以后全装不下；更坑的是单个往满组里移，回音还假报「已移到」，其实它落在了未分组、原来的组也丢了。现在一个组最多装 10000 个，旧分组原样保留；真装满了再移会明说这次没有放进去、还留在原来的组或未分组，批量整批放也写清真放进几个、还剩几个。分组个数上限当时是 50 个，v10.512.0 起提到 200 个。",
    "v10.508.0 · 7510" to "收藏分享能导入更多了：以前一次最多导入 1000 个，自己收藏超过 1000 个时，分享出去的整份清单朋友导不回来、自己也导不回来，短码还会悄悄只剩前 1000 个不报错。现在一次最多导入 10000 个，和设置备份一个口径，装得下整个目录的收藏；粘贴上限也从 100 万字提到 400 万字，大清单粘进来不再被截断。超了 10000 个会明说整份不导入。",
    "v10.507.0 · 7510" to "分类和作者订阅能订更多了：以前两样一共最多 200 个，界面上还从没写过这个上限，订满了再订新的，开关弹回去、回音还假报「已取消订阅」，明明从没订过。现在一共最多 1000 个，旧订阅原样保留；订阅管理汇总卡下面写明上限和满了会怎样，五处订阅入口满了都明说这次没有订上、先取消几个不用的再订。单应用更新订阅不在这个数里。",
    "v10.506.0 · 7510" to "目录变更历史能记更多了：以前只留最近 50 次，目录每次刷新带出增删或更新就记一条，第 51 次把最旧一次悄悄挤掉，标题还写「记了 N 次」像一共见证过多少次，只有空状态写了上限。现在最多记 200 次，旧记录原样保留；标题下面写明「最多记最近 200 次，满了最旧的一次会被挤掉」，空状态小字同步改成 200 次。订阅管理的最近命中扫的也是这份历史，更早的命中能留更久。",
    "v10.505.0 · 7510" to "通知中心能记更多了：以前只留最近 100 条，更新提醒、下载完成、目录变更和订阅命中都往这里记，装的 App 多时很快满，没来得及看的未读会被新通知悄悄挤掉，页头还从没写过上限。现在最多记 500 条，旧通知原样保留；汇总卡下面写明「最多记最近 500 条，满了最旧的会被挤掉，未读的也一样」。备份导入的回音改数真存下的条数。",
    "v10.504.0 · 7510" to "流量记录能记更多了：以前只留最近 500 条，第 501 次下载把最旧一条挤掉，流量统计页头还写「一共下载了 N 次」，下超过 500 次次数和总流量都是假数，近 30 天上限、月报和导出里更早的下载也悄悄没了。现在最多记 2000 条，旧记录原样保留；页头改成「记着最近 N 次下载流量，一共多少（最多记 2000 条，满了最旧的会被挤掉）」，导出卡也改成记着最近几条。备份导入的回音改数真存下的条数。",
    "v10.503.0 · 7510" to "新收录日志能记更多了：以前最多记 80 条，可目录一批新增经常超过 80 个，一次刷新靠后的新 App 当场就不记进日志，已知名单还照常更新，以后也不会再算新收录，悄悄丢了无处可查。现在最多记 300 条，旧记录原样保留；日志页名单上方写清记着最近几条、最多记 300 条、其中几条已不在目录里，「我的」页入口也改成记着最近几条，不再把条数冒充 App 个数。",
    "v10.502.0 · 7510" to "应用对比的快捷选能看全了：选 App 时收藏和以前看过的摆在上面，以前只露前 10 个，第 11 个以后只能去搜索框逐个搜，最近看过能记 50 个以后够不着的那截更长；收藏或最近看过里已经不在目录的还被悄悄排除。现在名单下点「展开全部」就能逐行看完再收起，表头写清共几个、先列几个或已全部列出，另有几个已不在目录没列也写明。顺序和选法不变，官方外链照旧只能比事实、不在店内下载。",
    "v10.501.0 · 7510" to "下载记录能记更多了：以前只留最近 50 条，第 51 条把最旧的挤掉，记录页页头和「我的」页还写「一共下载过 N 次」，下超过 50 次就是假数，流量统计和月报里更早的下载也悄悄没了。现在最多记 200 条，旧记录原样保留；页头改成「记着最近 N 条：成功几条、没下成几条（最多记 200 条，满了最旧的会被挤掉）」，「我的」页也改成记着最近几条。商店统计、详情页「你下过这个」的说明同步改成 200 条。",
    "v10.500.0 · 7510" to "首页「最近看过」能看全了：以前只记 10 个、首页只摆最近 5 个，标题还写「最近看过 · 5 个」，记着的后 5 个无处可看，第 11 个看过的把最旧的挤掉也不说。现在最多记 50 个，标题写清前 5 个、共记几个，名单下点「展开全部」逐行看完再收起；标题下写清满 50 个挤掉最旧的、几个已不在目录没摆出来，暂停记录时也当场说明。一次全收藏改数全部记着的，不再只数摆出来的 5 个。",
    "v10.499.0 · 7510" to "商店统计的合计和平均写清按几个算了：以前头卡「平均安装包」只按记了大小的算、星标总数把没记星标的按零加，大小分布卡还写「全部加起来」，其实没记大小的根本没算进去。现在这几行都写清记了几个、另有几个没记没算进来，复制和分享的统计摘要也一样；下载记录的估算大小也写清几次能估、几次的 App 已不在目录或没记大小估不出，一次都估不出时也会明说，不再整行消失。",
    "v10.498.0 · 7510" to "月报里「占地方的离线包」真按体积排了：以前摆的是最新下的 5 个，最大的包可能不在里面，标题也不带总数。现在先露体积最大的 5 个，标题写清共几个，合计多大、可离线安装和还没下完各占多少、其余几个合计多少都写清，点展开能看全。",
    "v10.497.0 · 7510" to "目录分布里合并的「其他」能展开了：许可证和分类只列前 11 类、其余合并成「其他」，以前点开只写一句细项在完整分布里，可根本没有那个入口，被合并的类和 App 看不到。现在点开「其他」逐行列出是哪几类、各几个，名单下面能展开全部类、逐类点开看 App，再收起折回去。",
    "v10.496.0 · 7510" to "详情页「同类推荐」能多看一倍、个数也说实话了：以前这里只留评分最高的 12 个，展开按钮还写「共 12 个」，其实目录里相符的成百上千。现在标题写清相符共几个，只列评分最高的 24 个、先露 4 个，其余几个没列进来也写清，展开按钮改成「展开评分最高的 24 个」；同一作者的单独成组、不算进相符数。",
    "v10.495.0 · 7510" to "目录变化页「这台手机见证的新收录」能看全了：以前这组只摆前 10 个，标题也不写共几个，一批新收录超过 10 个时第 11 个以后根本看不到，同一页其他几组却都能展开。现在标题写清共几个、没展开时写前 10 个共几个，名单下点「展开全部」看全这一批，还能收起只看前十个；其中几个已不在目录里也写清，目录没加载完时不乱报。",
    "v10.494.0 · 7510" to "恢复默认设置补齐了：以前设置页点「恢复默认设置」，写着所有开关回到出厂样子，其实近 30 天流量上限、记录搜索词和最近看过、打开先到哪页、下载常亮、底部更新数字、列表星标数和下载计划都没恢复，点完还留着原样。现在这几样也一起回到默认，确认框写清恢复哪几类、收藏记录订阅和首页区块不动，离线模式会关掉也先说清。",
    "v10.493.0 · 7510" to "GitHub 账号页「不在本店目录里的星标」能往后看了：以前这份名单只列前 20 个，第 21 个以后点不进去、也点不到取消星标，只能去 GitHub 网站处理。现在名单下面点「再看 40 个」一段段往后展开，按钮写清已看几个、共几个，展开过后能收起只看前 20 个；每一行照旧点开 GitHub 仓库页、点「取消星标」先确认再取消。共 20 个以内时样子不变。",
    "v10.492.0 · 7510" to "首页货架的标题说清了：以前精选推荐、大家都在用、截图齐全精选这些货架每张只摆前 5 个，标题却写「· 5 个」，看着像符合条件的总共只有 5 个，其实池子有几百上千个。现在十四张货架的标题都写清「前 5 个（共几个符合）」，官方外链、自动发现新货、最近更新还写清各自的口径；符合的不超过 5 个时直接写共几个，不假装截断。摆哪几个、排什么顺序都没变。",
    "v10.491.0 · 7510" to "流量统计和月报的最费流量榜说清了：以前流量页只列前 10 名、月报只列前 5 名，标题都不写只列了前几名，共下过几个 App、其余的合计花了多少流量全看不到，流量页那个「展开全部」按钮还永远不会出现。现在三张榜的标题都写清前几名、共几个，榜下面多一行其余合计多大、多少次、占约百分之几；下得最多的日子也写清共几天有下载、其余天合计多少。导出文本里的名单同样写清前 10 名和其余合计。",
    "v10.490.0 · 7510" to "分类深度的四张榜能往后看了：以前活跃榜、质量榜、人气榜、轻量榜每张只列前 8 名，标题也不写只列了前几名、第 9 名以后根本看不到。现在标题写清前几名、这个分类共几个可上榜，榜下点「再看 16 名」一段段往后展开，最多列到前 64 名；可上榜的比 64 个还多时会明说只列前 64 名、其余去分类名单逛。四张榜各自展开，切换分类回到前 8 名。",
    "v10.489.0 · 7510" to "为你推荐里藏起来的能逐个恢复了：以前只写隐藏了几个、只能全部恢复，想只放回一个得全部恢复再重藏，或自己搜到它进详情。现在点「逐个看」列出藏起来的全部，每行点「恢复这个」只放回它一个，目录里已经没有的单独列 id 写清；全藏完时这页也直接列名单，不再只有一个全部恢复按钮。",
    "v10.488.0 · 7510" to "设置备份补齐了：以前卡上写把全部设置打包，自动更新策略、下载计划、流量上限、记录搜索词、打开先到哪页、下载常亮、底部更新数字、列表星标数其实都没带，换手机导入后全回默认。现在导出真带上这些，导入后当场恢复；旧备份没有这些项时导入不动你现在的设置。置顶收藏、藏起的推荐、记下的对比和 GitHub 登录仍不在这份备份里，卡上也写清了；下载记录后来也带进来了。",
    "v10.487.0 · 7510" to "更新策略页的「手动更新全部」先确认了：以前一点就把等着更新的全塞进队列，已经在下、甚至已经下好待安装的也算进去报已排队，待安装的还会被重新下载。现在确认框写清这次真排几个、合计多大、已在路上的几个不重复排，官方外链和被忽略的更新也写清没算进待更新数；离线时点它不会开始、也不会把它们标成没下成，目录没加载时不再假报都是最新版。",
    "v10.486.0 · 7510" to "商店统计的计数分清两个维度了：以前头卡把人工精选、自动发现、官方外链摆成一排，精选里的外链被数两遍、自动发现又少报了外链那批，三个数加起来比共收录还多。现在收录方式（人工精选/自动发现）和下载方式（店内直下/官方外链）分开两行写，每行相加正好等于总数；收录构成条和复制/分享的统计摘要也是同一口径。",
    "v10.485.0 · 7510" to "收藏夹分享页计数对齐了：以前页头只数目录里找得到的收藏，分享出去的清单却带全部收藏，两边对不上；收藏全是目录里没有的（或目录还没加载）时按钮还全变灰、摆假空状态。现在页头数全部收藏并拆清目录里找到几个、没有几个，目录外的照样能分享、复制和复制短码（只写 id），分组行也改数还在收藏里的成员，标题留言超了分享上限会当场提示。",
    "v10.484.0 · 7510" to "桌面小部件页点「立即刷新」说实话了：以前刷新失败也报已刷新、桌面还是旧数字。现在刷好了会报真实数字——几个待更新、几个推荐、目录共几个、什么时候生成的；没刷好就明说还是旧的那份、没被改动。这次刷新只用本机目录，不联网。",
    "v10.483.0 · 7510" to "搜索页「最近搜过」清空先弹确认了：共记了几个、清掉找不回来、收藏和最近看过不动都写清，确认了才清，清完和删单个都有回音；标题带个数，最多记 12 个、满了挤掉最旧的也写清，暂停记录时这页会当场说明。",
    "v10.482.0 · 7510" to "已装清单里「目录里没有的已装 App」也能看安装包多大了：每行多写安装包大小，卡头多一行全部合计，读不到大小的明说几个没读到；大小只算安装包本身，不含拆分包和应用数据。",
    "v10.481.0 · 7510" to "在目录变更中心、目录覆盖报告和设置里点刷新目录，结果当场显示在这一页了：离线模式开着会写清没刷新、关掉再点，在线刷完新增几个、更新几个或失败原因也当场能看到，不用回首页找。",
    "v10.480.0 · 7510" to "下载队列里取消、先放着、清除点了有回音了：取消的进度不保留、先放着的安装包还留着、清除的进度没删，都写清，还剩几条也写清；清到最后一行回音还在。",
    "v10.479.0 · 7510" to "下载记录单条删除点了有回音了：删掉哪条、还剩几条都写清，有一模一样的另一条留着也明说；这条已经不在了也不会假装删成功。",
    "v10.478.0 · 7510" to "GitHub 账号页和关于页查新版离线时真拦住了：离线开着进账号页不再自动联网拉星标名单，刷新和登录按钮变灰写明原因，关于页点取得更新也不再偷偷查。",
    "v10.477.0 · 7510" to "详情页「加入对比」点了有回音：加入第一个还差几个、凑满两个点哪看都写清；已满两个再加第三个时，最早选的谁被换下去也明说，不再默默换人。",
    "v10.476.0 · 7510" to "详情页「更新提醒」和「关注作者」点了有回音：写清订阅或取消了谁，眼前这版不会再提醒也说清，没写作者的 App 不假装关注成功。",
    "v10.475.0 · 7510" to "详情页星标按钮离线时真拦住了：离线开着按钮变灰写明先不能点，进详情也不再自动联网查星标状态，和星标货架一个口径。",
    "v10.474.0 · 7510" to "详情页截图能一次全存相册了：截图两张以上时横滑行下面多了「保存全部截图到相册」按钮，逐张存原图，存上几张、没存上几张都写清。",
    "v10.473.0 · 7510" to "名单行后面的星标数能关了：设置「外观与反馈」里多了「列表行显示星标数」开关，关掉名单行只剩版本、大小和更新时间，详情页、对比和精选卡里的星标照常。",
    "v10.472.0 · 7510" to "底部栏的更新数字能关了：设置「外观与反馈」里多了「底部栏显示更新数字」开关，关掉只藏底栏那颗数字，首页和更新页的个数、更新提醒照常。目录也同步到 7510 个。",
    "v10.471.0 · 7426" to "详情页也能订阅分类了：介绍下面「关注作者」后面多了「订阅本分类」，看中哪个 App 就能顺手订它那一类，有新收录就提醒，不用退出去找分类页。",
    "v10.470.0 · 7426" to "官方外链的应用装好了也能直接打开了：详情页和名单行里「前往官方 GitHub」旁边多了「打开」，有新版时写「打开已装的」，不用退出商店找图标；获取新版照旧去官方页。",
    "v10.469.0 · 7426" to "设置里多了「下载时保持屏幕常亮」：默认关，打开后有下载在排队、下载或校验时屏幕不自己熄，全部停下就恢复，盯大包不用反复点亮。",
    "v10.468.0 · 7426" to "设置里能选「打开商店先到哪一页」：首页、分类、更新、我的任选，改完下次打开生效，长按快捷方式照旧直达。",
    "v10.467.0 · 7426" to "设置里多了「记录搜索词和最近看过」开关：关掉后新搜的词和新看的 App 不再记，旧记录还在、照常能清。",
    "v10.466.0 · 7426" to "流量统计能定近 30 天下载流量上限了：500 MB 到 5 GB 五档，还剩多少、超了多少一眼看清；只是这页提醒，不发通知、不拦下载。",
    "v10.465.0 · 7426" to "应用对比能记下这组了：结果表底部点「记下这组对比」，以后在选 App 的页面点一组直接再看，最多记 20 组、每组能移掉，清空重选不清记下的。",
    "v10.464.0 · 7426" to "我的收藏常用的能置顶了：每行点「置顶」就排到默认顺序最前面，多个置顶按置顶先后排，取消置顶回到原来的位置；按星标等排序时照所选规则排。",
    "v10.463.0 · 7426" to "订阅管理最近命中的新应用能逐条移掉了：看过不感兴趣的点「看过了，移掉这条」就走，订阅本身不动，以后同分类同作者的新应用还会提醒。",
    "v10.462.0 · 7426" to "我的收藏的分组能合并了：选中一个组点「合并到…」，选好目标组确认后整组 App 一次并过去、源组删掉，收藏和标签都不动，不用逐个移动。",
    "v10.461.0 · 7426" to "下载队列里下载中的能单独暂停了：点「暂停这个」只停这一个、其它照常下，已下部分留着，点「继续这个」从停下的地方接着下，不用全部停或取消重下。",
    "v10.460.0 · 7426" to "离线安装包单个删除先弹确认：写清删哪个、多大、已装的 App 不动，确认了才删；删没删成照实说，删光最后一个回音也不丢。",
    "v10.459.0 · 7426" to "我的评分每行能直接改笔记了：有笔记的点「改笔记」、只有评分的点「写笔记」，不用进详情；目录里已经没有的那种也能改，星数不动。",
    "v10.458.0 · 7426" to "下载队列待安装的能逐个装了：汇总卡多了「逐个安装待安装的」，系统逐个弹确认，装好一个自动弹下一个，取消就停、剩下的留在队列里。",
    "v10.457.0 · 7426" to "「我星标的」货架每行能直接取消星标：不用先点进详情页，目录里没有的星标仓库也不用跳去 GitHub 网页，确认后行当场消失并回音还剩几个。",
    "v10.456.0 · 7426" to "新收录日志每条能单独移掉：看过不感兴趣的点「看过了，移掉这条」就走，不用等它被挤出日志，老 App 也不会重新算新收录。",
    "v10.455.0 · 7426" to "更新日志聚合每行能直接跳过或恢复提醒：不用先展开说明，点完行还在原地，汇总个数当场跟着变。",
    "v10.454.0 · 7426" to "我的评分多了一区「已装还没评分」：装了还没打星的列出来，点星直接打分，不用逐个进详情补。",
    "v10.453.0 · 7426" to "下载记录按天分组了：今天、昨天、近一周、更早各一组，组头写清这一组几条，找昨天下的不用逐行对日期。",
    "v10.452.0 · 7426" to "订阅管理能一次全取消单应用更新订阅了：单应用区下面点「清空单应用更新订阅」，先确认个数，目录里找不到的也一起取消，分类与作者订阅不动。",
    "v10.451.0 · 7426" to "批量管理能一次恢复勾选 App 的更新提醒了：勾好被忽略的几个，点「勾选的恢复提醒」就全恢复，没勾选的一个不碰。",
    "v10.450.0 · 7426" to "收藏分组能自己排顺序了：选中一个分组，那一行多了「往前挪」「往后挪」，点一下和相邻组换一位，芯片顺序立刻跟着变并存下来。",
    "v10.449.0 · 7426" to "详情页版本历史里的长说明能展开看完了：超过 300 字被截断的那条，下面多一个「展开看完这条说明」按钮，点开原地看完，再点收起。",
    "v10.448.0 · 7426" to "下载队列、离线安装包、下载记录三页空着的时候，正文下面多了「去首页逛逛」按钮，点一下直达首页，不用自己退回再切页。",
    "v10.447.0 · 7426" to "分类深度头卡加去逛这个分类按钮：看完概览和榜单点一下直达分类名单并选好分类，不用退回再自己选一遍。",
    "v10.446.0 · 7426" to "通知中心目录变更通知点开直达目录变更中心：行尾提前写清点开看目录变更，App 已不在目录的也提前写明，不再只提示自己去找。",
    "v10.445.0 · 7426" to "存储占用分项行能跳去细看：离线安装包、半成品、本地记录三行多一个按钮，直达对应管理页，不用退回我的页再找。",
    "v10.444.0 · 7426" to "详情页能把 App 固定到桌面：介绍下面点一下请启动器放好，点桌面图标直达这个 App 的详情，没装的也能钉。",
    "v10.443.0 · 7426" to "目录里没有的 App 也能直接卸载：已装清单那组每行多一个垃圾桶，先确认、再走系统卸载，卸掉下不回来会先说清。",
    "v10.442.0 · 7426" to "我的评分名单里点星直接改分：每行一排五颗星，点一下改好存上，笔记不动，只写笔记的也能补打分。",
    "v10.441.0 · 7426" to "名单行里直接收藏：首页、分类、搜索、更新等名单右上角多一颗心，点一下收藏好，不用点进详情再返回。",
    "v10.440.0 · 7426" to "订阅命中的新应用卡里就能直接下载：介绍下面就是下载按钮，装好的能打开、有新版能更新，外链去官方页，不用逐个点进详情。",
    "v10.439.0 · 7426" to "我的评分里有新版的当场就能更新：页头先报几个能直接更新，名单行写清已装和新版版本，点按钮就排队。",
    "v10.438.0 · 7426" to "目录变更中心的下架名单标出和你有关的：收藏过、订过更新提醒、打过分的行尾都有标记，说明行先报个数。",
    "v10.437.0 · 7426" to "目录覆盖报告的重复条目改成逐行可点，每行带分类、作者、版本和来源，点进去就能核对哪条对哪条。",
    "v10.436.0 · 7426" to "批量管理勾选后头卡直接报这一批安装包共占多大、批量卸载完大约腾多少，卸载确认框里也是同一句，不用逐个加。",
    "v10.435.0 · 7426" to "关于页侦错组能复制反馈信息：商店版本、目录个数、安卓版本和机型一段话复制好，反馈问题不用逐个报，不含账号和名单。",
    "v10.434.0 · 7426" to "应用对比头卡能直接收藏：比完不用进详情，安装按钮下面点一下就收藏，已收藏的也能当场取消，两边各自独立。",
    "v10.433.0 · 7426" to "我的收藏能随机挑一个看：从现在筛出的这批收藏里抽，个数写清、不连着重复，抽中直接打开详情，返回筛选不变。",
    "v10.432.0 · 7426" to "详情版本历史标出你装的是哪一版：卡顶写清落后几条记录，名单里那行也标出来，藏在收起部分会提醒展开，记不到就明说标不出来。",
    "v10.431.0 · 7426" to "应用对比小结写清两边各占优哪几项：名字直接摆出来不用逐行找勾，其余几项没分出高下也写明，分享导出的小结带同一句。",
    "v10.430.0 · 7426" to "我的收藏按标签筛时，下载还没装和更新新版会写清只管这个标签，分组和标签一起选也都写出来，不再像要动全部收藏。",
    "v10.429.0 · 7426" to "目录里没有的已装 App 每行也能直接进应用设置了：清缓存、强行停止、改权限不用再去系统设置里找。",
    "v10.428.0 · 7426" to "有新版时详情页里就能先不更新了：已忽略的也能在详情里恢复提醒，不用退回更新页找行。",
    "v10.427.0 · 7426" to "详情页里就能给收藏打标签了：按钮摆出现有标签，点开改，常用待试一键加，还没收藏的打上标签顺带收藏。",
    "v10.426.0 · 7426" to "首页区块能一次全部隐藏了：想从空白首页重排不用逐个关开关，先确认个数，顺序保留、全部显示能全回来。",
    "v10.425.0 · 7426" to "详情页里就能隐藏推荐：看完不想要不用退回去找推荐卡，已隐藏的也能在详情里恢复，收藏评分不动。",
    "v10.424.0 · 7426" to "下载记录补齐「只清下成的」：想只留没下成的慢慢重试不用逐条删成功的；只清哪一类都报实际清掉几条。",
    "v10.423.0 · 7426" to "离线安装包页头把五类包拆开写清：还没装的、已经装好的、没下完的、目录里找不到的、正在下载的，个数和占用都对得上总数。",
    "v10.422.0 · 7426" to "存储占用页头拆分补全六项，目录缓存和调试日志不再藏着，几项加起来对得上总数。",
    "v10.421.0 · 7426" to "分类深度趋势句补上近 180 天那一档，前四档是累计数、短的含在长的里写清，不再看着像能加起来。",
    "v10.420.0 · 7426" to "应用健康体检页头问题拆分补全七类：权限偏多、体积对不上、质量分偏低不再漏，项数和个数口径写清。",
    "v10.419.0 · 7426" to "首页最近看过清空先弹确认：名单一共记了几个、没摆出来的也一起清先说清，确认了才清，清完有回音。",
    "v10.418.0 · 7426" to "GitHub 星标页批量下载先弹确认：几个、共多大、已装和外链几个不动先说清，确认了才排队，不再一点全排上。",
    "v10.417.0 · 7426" to "搜索页搜到的这批先说清构成：几个你已装、几个没装能在店内下、几个没装是官方外链要去官方页下，不用逐行翻徽标。",
    "v10.416.0 · 7426" to "已装清单页头把三类拆开写：几个有新版、几个有新版但被你忽略了、几个已是最新，不再把忽略了的更新说成没有新版。",
    "v10.415.0 · 7426" to "应用对比表多一行校验值：目录里有没有官方校验值、下完能不能核对文件，两个 App 并排一眼看清，不用逐个进详情翻。",
    "v10.414.0 · 7426" to "详情页版本历史多一行包体积变化：现在多大、比最早一条有大小记录的旧版大了还是小了多少，一眼看清这个 App 是越更新越臃肿还是瘦下来了。",
    "v10.413.0 · 7426" to "收藏夹分享里未分组的收藏也能单独分享、单独复制，不用先建个组塞进去，也不用连已分组的一起发。",
    "v10.412.0 · 7426" to "更新日志聚合先说清几个写了说明、几个没写，还能只展开有说明的，不用在一堆占位卡里找。",
    "v10.411.0 · 7426" to "通知中心未读按类拆开写清，还能只标一类已读，其它类的未读不动。",
    "v10.410.0 · 7426" to "性能页耗时趋势给准数：最近平均比之前快慢百分之多少直接摆出来。",
    "v10.409.0 · 7426" to "桌面小部件页写清更新数没算哪两类：你忽略的更新和外链 App 的新版。",
    "v10.408.0 · 7426" to "存储与流量月报页头拆开写这个月下成了几次花多少、没下成白花多少。",
    "v10.407.0 · 7426" to "许可证说明页每种许可证拆开写店内能下几个、官方外链几个，点开名单前先看清。",
    "v10.406.0 · 7426" to "详情页摆出资料完整度，目录收集到了多少、还缺什么下载前先看清。",
    "v10.405.0 · 7426" to "详情页写清包大小在同分类里排第几大，不用只看一个绝对数字猜。",
    "v10.404.0 · 7426" to "应用对比多一行链接健康，链接坏的那个摆一起一眼看清。",
    "v10.403.0 · 7426" to "详情页权限没收集到就明说没收集，不再整区藏起来装没事。",
    "v10.402.0 · 7426" to "详情页写清更新怎么判，目录和手机上的版本代码摆出来对。",
    "v10.401.0 · 7426" to "更新策略等着更新的合计写清算了几个、几个没标大小，不再装全。",
    "v10.400.0 · 7426" to "详情页版本历史多一行更新节奏，平均隔多久、最长隔多久一眼看清。",
    "v10.399.0 · 7426" to "目录健康度补上缺校验值和缺体积信息的名单，点一行进详情。",
    "v10.398.0 · 7426" to "目录分布最大包和最小包摆成能点的行，点一行直接进详情。",
    "v10.397.0 · 7426" to "流量统计近 14 天的柱子能点了，点一天看那天下载几次、占多少。",
    "v10.395.0 · 7426" to "商店统计顶部数字能一键复制成摘要，发给朋友不用截图。",
    "v10.394.0 · 7426" to "许可证展开的名单能再看三十个一次往下翻，不再只能看前十五个。",
    "v10.393.0 · 7426" to "设置备份能存成文件、也能从文件选回来恢复。",
    "v10.392.0 · 7426" to "详情页更新前能看新版包比已装的大多少、小多少。",
    "v10.391.0 · 7426" to "离线安装包能先验一验，包名和校验值对不对得上目录先看清。",
    "v10.390.0 · 7426" to "下载重试等待预览，每次等多久、合计最多等多久先看清。",
    "v10.389.0 · 7426" to "性能页一键档位加均衡档，并标清现在是哪一档。",
    "v10.388.0 · 7142" to "关于页侦错清空日志先确认多大，崩溃记录不动，清完有回音。",
    "v10.387.0 · 7142" to "存储与流量月报和上月比一比，流量和次数多了少了一眼看清。",
    "v10.386.0 · 7142" to "下载记录清空全部先确认个数，成功和没下成分开写清，不再一点全没。",
    "v10.385.0 · 7105" to "首页区块能点「置顶」「置底」一次到位了。",
    "v10.384.0 · 7105" to "批量管理里勾选的 App 能一次关更新提醒了。",
    "v10.383.0 · 7105" to "详情技术细节里的校验值和签名指纹能一键复制了。",
    "v10.382.0 · 7105" to "详情页分类标签能点了，点一下直达这个分类的名单。",
    "v10.381.0 · 7105" to "未分组的收藏能一次全放进一个组，已分组和标签不动。",
    "v10.380.0 · 7105" to "详情信息卡写清已装 App 的首次安装和最近更新时间。",
    "v10.379.0 · 7105" to "管理标签里能整批删掉一个标签，收藏本身、分组和其它标签不动。",
    "v10.378.0 · 7105" to "手机上装了目录里没有的 App 也列出来，点开就能用，还能复制包名。",
    "v10.377.0 · 7105" to "评分里不在当前目录的单独列出来，能一次清掉，目录没加载时不误报。",
    "v10.376.0 · 7105" to "收藏里不在当前目录的单独列出来，能一次清掉，目录没加载时不误报。",
    "v10.375.0 · 7105" to "订阅命中的新应用还没收藏的一次全收进我的收藏，先确认个数、已收藏的不动。",
    "v10.374.0 · 7105" to "从分类深度、为你推荐或应用对比点进详情，返回回到来处，不再掉回页签重新找入口。",
    "v10.373.0 · 7105" to "已装清单里还没收藏的一次全收进我的收藏，先确认个数、已收藏的不动，换机前好导出。",
    "v10.372.0 · 7105" to "为你推荐不感兴趣就隐藏这个，以后不再推它，能撤销也能全部恢复。",
    "v10.371.0 · 7105" to "我星标的里还没收藏的一次全收进我的收藏，先确认个数、已收藏的不动。",
    "v10.370.0 · 7105" to "桌面小部件预览卡里的更新和推荐逐行能点进详情，不用再往下翻列表找同一行。",
    "v10.369.0 · 7105" to "更新日志聚合全部更新先确认个数与总大小，已在路上的不重复排、排完有回音。",
    "v10.368.0 · 7105" to "下载队列排队第几个看得见，想先下的点「下一个先下它」插到队首。",
    "v10.367.0 · 7105" to "已装清单多一张占地方大户卡，最大的三个共占多少一眼看清，一键勾选进批量卸载。",
    "v10.366.0 · 7105" to "订阅管理作者行能展开看他的全部 App，不用只看前三个名字猜，点一行进详情。",
    "v10.365.0 · 7105" to "下载记录多一张结果分布卡，下成了和没下成各几条一眼看清，点一行只看这一类。",
    "v10.364.0 · 7105" to "我的评分多一张星级分布卡，几星各有几个一眼看清，点一行只看这一星。",
    "v10.363.0 · 7105" to "更新页全部更新和只更新小包先确认个数与总大小，已在路上的不重复排、排完有回音。",
    "v10.362.0 · 7105" to "为你推荐顶部多一张你的口味卡，偏爱分类、常看作者和推算依据一眼看清。",
    "v10.361.0 · 7105" to "月报里这个月最费流量的 App 和最大的一次下载能点进详情，不用退回去搜名字。",
    "v10.360.0 · 7105" to "应用健康体检每条问题下面有下一步按钮，去更新、关权限、看替代品一点就到。",
    "v10.359.0 · 7105" to "目录变更中心「这次更新」里已装有新版的能一次全更新，先确认个数与总大小。",
    "v10.358.0 · 7105" to "商店统计里最大、最小、最近更新的 App 能点进详情，不用退回去搜名字。",
    "v10.357.0 · 7105" to "新收录日志这一页还没收藏的 App 能一次全收藏，先确认个数，已收藏和目录里找不到的不动。",
    "v10.356.0 · 7105" to "截图全屏页能把正在看的这张原图存到相册，存的是原图不是缩略图，没存上会写清原因。",
    "v10.355.0 · 7105" to "首页最近看过还没收藏的 App 能一次全收藏，先确认个数，已收藏的不动、不塞分组不打标签。",
    "v10.354.0 · 7103" to "离线安装包还没装的完整包能逐个装，系统逐个弹确认，取消一个就停、剩下的不动。",
    "v10.353.0 · 7103" to "详情页同一作者还没装的 App 能一次全下载，先确认个数与总大小，已装、外链和正在下的不动。",
    "v10.352.0 · 7103" to "GitHub 星标里不在本店目录的项目也列出来，点一下去 GitHub 看，不再只报个数。",
    "v10.351.0 · 7103" to "通知中心下载通知能直接去安装、打开或重新下载，不用点进详情。",
    "v10.350.0 · 7069" to "应用对比选 App 时收藏和最近看过的直接摆在上面选，不用逐个搜名字。",
    "v10.349.0 · 7069" to "通知中心更新通知能直接更新，不用点进详情，已忽略和外链的不催。",
    "v10.348.0 · 7069" to "详情页信息卡能看你下没下过这个 App，最近一次时间、版本和下成没下成都写清。",
    "v10.347.0 · 7069" to "收藏里有新版的一次全更新，已忽略、外链和正在下的不动。",
    "v10.346.0 · 7069" to "详情页更新前能看权限变化，目录版比已装版多要少要哪些写清。",
    "v10.345.0 · 7069" to "批量管理能让勾选的先不更新，有新版的一次全忽略，没勾选的不碰。",
    "v10.344.0 · 7069" to "详情页信息卡能看链接状态，目录检查发现的问题点下载之前就写清。",
    "v10.343.0 · 7069" to "紧急修复：升级后目录数不再被旧缓存压住，官方源拉不到自动换镜像，手动刷新必有回音，我的页签去掉通知数字。",
    "v10.342.0 · 7069" to "订阅管理能一次清掉失效订阅，目录里找不到的单应用和作者订阅清掉、还在的一个不动。",
    "v10.341.0 · 7069" to "下载队列汇总卡能看整队进度和约还要多久，已下还剩多少一条看清。",
    "v10.340.0 · 7069" to "批量管理能一次给勾选的开更新提醒，还没开的一次全开，已经开着的不关掉。",
    "v10.339.0 · 7069" to "分类页头部卡能直接订阅本分类，有新收录就提醒，不用绕去订阅管理找开关。",
    "v10.338.0 · 7069" to "收藏标签能整批改名，带这个标签的收藏一次全改，改成已有标签就合并、不重复。",
    "v10.337.0 · 7069" to "离线安装包能一次清掉目录里找不到的完整包，个数与占多少先确认，目录里有的一个不动。",
    "v10.336.0 · 7069" to "保存的搜索能在管理里改名，条件、置顶和用过次数都不动，重名当场说清。",
    "v10.335.0 · 7069" to "批量管理能给勾选的一次打上同一个标签，还没收藏的自动收藏，满6个的不挤旧标签。",
    "v10.334.0 · 7069" to "目录变更中心「这次新增」能一次收藏还没收藏的，原来已收藏和找不到的个数写清。",
    "v10.333.0 · 7069" to "详情页能直接放进收藏分组，没收藏自动收藏，也能新建组，按钮写清现在在哪个组。",
    "v10.332.0 · 7069" to "设置清理下载缓存先确认，写清会删下好的安装包，只清图标有更轻的一路。",
    "v10.331.0 · 7069" to "批量管理勾选的一次放进收藏分组，还没收藏的自动收藏，也能新建组整批放进去。",
    "v10.330.0 · 7069" to "首页区块恢复默认先确认，写清显示和藏着几个，顺序不会被误触丢掉。",
    "v10.329.0 · 7069" to "批量管理能一次取消收藏勾选的，先确认个数，没收藏的不误伤，标签分组留着。",
    "v10.328.0 · 7069" to "导入设置备份前先看清这份备份里有什么，粘错或拿旧备份当场能发现，不用导入完才知道。",
    "v10.327.0 · 7069" to "新收录日志能一次下载这一页还没装的，先确认个数与总大小，已在路上的不重复排。",
    "v10.326.0 · 7069" to "存储占用管理能复制占用清单，七项分项和总数对得上。",
    "v10.325.0 · 7069" to "下载队列清除已结束先确认个数，待安装和没下成分开写清。",
    "v10.324.0 · 7069" to "更新页整批先不更新或全部恢复提醒先确认个数，搜索过滤时不误伤没显示的。",
    "v10.323.0 · 7069" to "收藏全部下载先确认个数与总大小，正在下的不重复排。",
    "v10.322.0 · 7069" to "批量管理勾选后能一次把还没收藏的全收藏。",
    "v10.321.0 · 7069" to "我的评分能只清评分留笔记，或只清笔记留评分。",
    "v10.320.0 · 7069" to "收藏的单个分组能直接复制清单，粘贴给朋友就能导入。",
    "v10.319.0 · 7069" to "通知能逐条标已读，也能标回未读留着回头看。",
    "v10.318.0 · 7069" to "订阅的单个 App 能看出有没有新版，有新版能直接在订阅页下载。",
    "v10.317.0 · 7069" to "下载记录每一行能看出装没装，下成过又卸载的能直接再下载。",
    "v10.316.0 · 7069" to "我星标的每一行能看出装没装、装的哪一版，汇总数字也对得上了。",
    "v10.315.0 · 7069" to "分类页能一次下载这一页没装的，不用逐行点下载了。",
    "v10.314.0 · 7069" to "我的收藏每一行能取消收藏，不用点进详情，清旧收藏快多了。",
    "v10.313.0 · 7069" to "更新页能分享待更新名单，有新版的 App 整份发给朋友。",
    "v10.312.0 · 7067" to "离线安装包每一行能分享这个包，下好的 APK 直接发给朋友。",
    "v10.311.0 · 7067" to "已装清单每一行能直达应用设置，清缓存、改权限不用先点进详情。",
    "v10.310.0 · 7067" to "截图全屏页能分享和复制当前这张截图的链接，翻页自动指向新的一张。",
    "v10.309.0 · 7067" to "详情页已装时能直达应用设置，清缓存、改权限不用去系统设置里翻名单。",
    "v10.308.0 · 7029" to "离线安装包能按占空间最大或名称排序，默认最近下载顺序不变，清空间先删最大的。",
    "v10.307.0 · 7029" to "搜索结果能一次下载这一页没装的，先确认个数和总大小，已装和外链不动。",
    "v10.306.0 · 6802" to "我的收藏能只看还没装的，和汇总里还没装的个数同一个口径，搜索分组标签排序都能一起用。",
    "v10.305.0 · 6802" to "详情页已装时能直接卸载这个 App，不用绕去已装清单。",
    "v10.304.0 · 6802" to "有新版时「更新」旁也能打开已装的旧版，不用先更新。",
    "v10.303.0 · 6802" to "下载队列全部取消带个数、先确认，校验中的不误取消。",
    "v10.302.0 · 6744" to "通知中心清掉已读带个数、先确认，未读不动。",
    "v10.301.0 · 6744" to "下载记录没下成的能全部重新下载，不用逐条点。",
    "v10.300.0 · 6744" to "保存的搜索能清掉没置顶的，置顶常用的一个不丢。",
    "v10.299.0 · 6532" to "下载记录能只清没下成的，成功的历史一条不丢。",
    "v10.298.0 · 6532" to "应用对比能只看不一样的项，一样的项先藏起来，找差别不用逐行对。",
    "v10.297.0 · 6532" to "离线安装包能只清理已装好的完整包腾空间，还没装的离线包和没下完的包不动。",
    "v10.296.0 · 6532" to "首页区块能一次全部显示回来，自己排的顺序保留，恢复默认原样。",
    "v10.295.0 · 6532" to "更新页能只更新 50MB 以内的小包，大包留到 Wi-Fi，全部更新口径不变。",
    "v10.294.0 · 6532" to "已装清单能按占空间、名称或有新版优先排序，默认占空间顺序不变，汇总与批量口径不变。",
    "v10.293.0 · 6532" to "关于页版本历程能按版本号或改动关键词搜，找到几条写清楚，清空回到默认五条。",
    "v10.292.0 · 6495" to "许可证说明里每种许可证能展开看它有哪些 App，按星标从高到低先看十五个，点行进详情。",
    "v10.291.0 · 6495" to "分类页能在本分类里按名称、作者或包名搜，和四种排序叠加，展开个数按搜到的算。",
    "v10.290.0 · 6495" to "批量管理能按名称、作者或包名搜已装 App，全选和反选只作用于搜出来的名单。",
    "v10.289.0 · 6474" to "详情页权限卡顶部先汇总要留意的几项，精确位置、读通讯录这类逐项点名，没有就明说。",
    "v10.288.0 · 6474" to "为你推荐可以换一批，每批十五个按原顺序往后看，第一批和以前一样。",
    "v10.287.0 · 6265" to "新收录日志可以只看还能下载的，和搜索能一起用，顺序和收录时间不变。",
    "v10.286.0 · 6265" to "订阅作者可以只看已订阅的，和搜索能一起用，顺序和开关口径不变。",
    "v10.285.0 · 6224" to "下载记录里没下成的行内就能重新下载，不用再去搜索重找。",
    "v10.284.0 · 6044" to "更新日志聚合的全部更新只更新店内的，外链单独明说去官方页下。",
    "v10.283.0 · 6044" to "我的评分和笔记可以一次复制带走，搜索不影响、复制永远是全部。",
    "v10.282.0 · 6044" to "GitHub 星标的 App 没装的可以一次下齐，已装和外链的不算。",
    "v10.281.0 · 6044" to "离线安装包可以只清理没下完的残包，下完整的包一个不动。",
    "v10.280.0 · 6024" to "已装清单可以只看有新版的，和搜索能一起用，大小顺序和汇总数字不变。",
    "v10.279.0 · 6024" to "下载队列没下成的可以一次全部重试，正在下载、排队和待安装的都不受影响。",
    "v10.278.0 · 6024" to "通知中心可以按标题或 App 名搜索，和只看未读能一起用，顺序和未读数字不变。",
    "v10.277.0 · 5740" to "新收录日志可以按名称或作者搜索，新在前顺序和展开全部不变，没搜到可一键清空。",
    "v10.276.0 · 5740" to "我的评分可以按名称或笔记搜索，顺序和汇总数字不变，没搜到可一键清空。",
    "v10.275.0 · 5740" to "我的收藏名单可以按星标、最近更新或名称排序，默认顺序不变，搜索标签分组口径不变。",
    "v10.274.0 · 5717" to "首页「最近看过」每行可以单条移除，不用整表清空，其余顺序不变。",
    "v10.273.0 · 5717" to "分类页名单可以按星标、最近更新或名称排序，默认顺序不变，换分类选择保留。",
    "v10.272.0 · 5637" to "详情页竖屏底部常驻安装条，滑到截图、介绍或版本历史时不用滑回顶部就能装。",
    "v10.271.0 · 5637" to "更新页可以搜索，待更新、已忽略和已是最新版一起过滤，汇总与全部更新不变。",
    "v10.270.0 · 5637" to "包内离线目录追平在线 5637 个，断网也能搜新收录；包内版本历史只留最近三条，联网刷新看完整。",
    "v10.269.0 · 5356" to "搜索结果可以按星标、最近更新或名称排序，默认相关程度顺序不变。",
    "v10.268.0 · 5356" to "下载记录和离线安装包都可以搜索，汇总与清理口径不变。",
    "v10.267.0 · 5356" to "我的收藏可以按名称、作者或包名搜索，分组标签与导出导入口径不变。",
    "v10.266.0 · 5356" to "已装清单可以按名称、作者或包名搜索，汇总与批量卸载口径不变。",
    "v10.265.0 · 5356" to "搜索页可以下拉刷新目录，和首页下拉同一动作；关键词和筛选状态不变。",
    "v10.264.0 · 5356" to "分类页可以下拉刷新目录，和首页下拉同一动作；选中分类和展开状态不变。",
    "v10.263.0 · 5356" to "更新页可以下拉重新检测，和右上角刷新按钮同一动作；名单顺序和展开状态不变。",
    "v10.262.0 · 5356" to "首页各精选分区和分类精选标题带真实显示计数，滑之前就知道每区几行；名单顺序不变。",
    "v10.261.0 · 5356" to "详情页长介绍先露一段可展开全文，更新说明与版本历史展开入口提前到内容上面；文字顺序不变。",
    "v10.260.0 · 5356" to "长名单滑远后右下角浮出回到顶部按钮，点一下平滑滚回顶部；名单顺序内容不变。",
    "v10.259.0 · 5356" to "详情页同一作者收全量可展开、同类推荐扩到评分前十二个可展开，标题计数改真实总数；顺序评分不变。",
    "v10.258.0 · 5356" to "我的页收藏/下载记录/离线安装包三名单展开入口提前到名单上面，底部按钮保留；名单顺序不变。",
    "v10.257.0 · 5356" to "更新页待更新/已忽略/已是最新版三区展开入口提前到名单上面，底部按钮保留；名单顺序不变。",
    "v10.256.0 · 5356" to "首页分类名单标题带真实计数、展开入口提前到名单上面，更新页已忽略/已是最新版标题带计数；名单顺序不变。",
    "v10.255.0 · 5356" to "详情页权限、版本历史、同一作者、同类推荐分区标题带真实计数；名单顺序不变。",
    "v10.254.0 · 5356" to "分类和搜索的展开全部入口提前到名单顶部、详情数据条补星标和许可证；名单顺序不变。",
    "v10.253.0 · 5356" to "首页新收录进默认首页（标题带个数、行下带日期），详情截图提前到介绍前并标张数。",
    "v10.252.0 · 5356" to "新加六十六条关键词查询、离线目录第一百三十六轮瘦身、短标记单趟还原第七十批；样子不变。",
    "v10.251.0 · 5356" to "离线目录结构瘦身重新同步、第一百三十五轮瘦身、短标记单趟还原第六十九批；样子不变。",
    "v10.250.0 · 5038" to "离线目录第一百三十四轮瘦身、短标记单趟还原第六十八批；样子不变。",
    "v10.249.0 · 5038" to "离线目录第一百三十三轮瘦身、短标记单趟还原第六十七批；样子不变。",
    "v10.248.0 · 5038" to "离线目录第一百三十二轮瘦身、短标记单趟还原第六十六批；样子不变。",
    "v10.247.0 · 5038" to "新加六十六条关键词查询、离线目录第一百三十一轮瘦身、短标记单趟还原第六十五批；样子不变。",
    "v10.246.0 · 5038" to "离线目录第一百三十轮瘦身、短标记单趟还原第六十四批；样子不变。",
    "v10.245.0 · 5038" to "离线目录第一百二十九轮瘦身、短标记单趟还原第六十三批；样子不变。",
    "v10.244.0 · 5038" to "离线目录第一百二十八轮瘦身、短标记单趟还原第六十二批；样子不变。",
    "v10.243.0 · 5038" to "新加六十六条关键词查询、离线目录第一百二十七轮瘦身、短标记单趟还原第六十一批；样子不变。",
    "v10.242.0 · 4907" to "离线目录第一百二十六轮瘦身、短标记单趟还原第六十批；样子不变。",
    "v10.241.0 · 4907" to "离线目录第一百二十五轮瘦身、短标记单趟还原第五十九批；样子不变。",
    "v10.240.0 · 4907" to "新加六十六条关键词查询、离线目录第一百二十四轮瘦身、短标记单趟还原第五十八批；样子不变。",
    "v10.239.0 · 4907" to "离线目录第一百二十三轮瘦身、短标记单趟还原第五十七批；样子不变。",
    "v10.238.0 · 4802" to "离线目录第一百二十二轮瘦身、短标记单趟还原第五十六批；样子不变。",
    "v10.237.0 · 4802" to "新加六十六条关键词查询、离线目录第一百二十一轮瘦身、短标记单趟还原第五十五批；样子不变。",
    "v10.236.0 · 4802" to "离线目录第一百二十轮瘦身、短标记单趟还原第五十四批；样子不变。",
    "v10.235.0 · 4802" to "新加六十六条关键词查询、离线目录第一百一十九轮瘦身、短标记单趟还原第五十三批；样子不变。",
    "v10.234.0 · 4775" to "发现转化 topic 放宽重试、离线目录第一百一十八轮瘦身、短标记单趟还原第五十二批；样子不变。",
    "v10.233.0 · 4775" to "离线目录第一百一十七轮瘦身、短标记单趟还原第五十一批；样子不变。",
    "v10.232.0 · 4734" to "新加六十六条发现查询、离线目录第一百一十六轮瘦身、短标记单趟还原第五十批；样子不变。",
    "v10.231.0 · 4734" to "离线目录第一百一十五轮瘦身、短标记单趟还原第四十九批；样子不变。",
    "v10.230.0 · 4734" to "离线目录第一百一十四轮瘦身、短标记单趟还原第四十八批；样子不变。",
    "v10.229.0 · 4712" to "离线目录结构瘦身第四轮、新加六十六条查询、离线目录第一百一十三轮瘦身、短标记单趟还原第四十七批；样子不变。",
    "v10.228.0 · 4634" to "发现星数带兜底探针、新加六十六条查询、离线目录第一百一十二轮瘦身、短标记单趟还原第四十六批；样子不变。",
    "v10.227.0 · 4634" to "离线目录第一百一十一轮瘦身、短标记单趟还原第四十五批；样子不变。",
    "v10.226.0 · 4634" to "离线目录第一百一十轮瘦身、短标记单趟还原第四十四批、发现查询扩圈六十六条；样子不变。",
    "v10.225.0 · 4634" to "离线目录第一百零九轮瘦身、短标记单趟还原第四十三批、发现查询扩圈六十六条；样子不变。",
    "v10.224.0 · 4634" to "发现走页未知排除近期拒过仓库、离线目录第一百零八轮瘦身、短标记单趟还原第四十二批；样子不变。",
    "v10.223.0 · 4574" to "离线目录第一百零七轮瘦身、短标记单趟还原第四十一批；样子不变。",
    "v10.222.0 · 4532" to "离线目录第一百零六轮瘦身、短标记单趟还原第四十批、发现查询扩圈六十六条；样子不变。",
    "v10.221.0 · 4473" to "发现转化：搜索走页查满未知仓库再停、被拦原因按 anti-feature 名字拆开报；离线目录第一百零五轮瘦身、短标记单趟还原第三十九批；样子不变。",
    "v10.220.0 · 4473" to "精简性能：离线目录第一百零四轮瘦身、短标记单趟还原第三十八批；样子不变。",
    "v10.219.0 · 4473" to "精简性能：离线目录第一百零三轮瘦身、短标记单趟还原第三十七批；样子不变。",
    "v10.218.0 · 4473" to "精简性能：离线目录第一百零二轮瘦身、短标记单趟还原第三十六批、发现查询第二十七批；样子不变。",
    "v10.217.0 · 4473" to "精简性能：离线目录第一百零一轮瘦身、短标记单趟还原第三十五批；样子不变。",
    "v10.216.0 · 4473" to "精简性能：离线目录第一百轮瘦身、短标记单趟还原第三十四批、发现查询第二十六批；样子不变。",
    "v10.215.0 · 4473" to "爬虫转化与队列修复、离线目录第九十九轮瘦身、短标记单趟还原第三十三批；样子不变。",
    "v10.214.0 · 4473" to "精简性能：离线目录第九十八轮瘦身、短标记单趟还原第三十二批；样子不变。",
    "v10.213.0 · 4453" to "精简性能：离线目录第九十七轮瘦身、短标记单趟还原第三十一批、发现查询第二十五批；样子不变。",
    "v10.212.0 · 4370" to "精简性能：离线目录第九十六轮瘦身、短标记单趟还原第三十批、发现查询第二十四批；样子不变。",
    "v10.211.0 · 4370" to "精简性能：离线目录第九十五轮瘦身、短标记单趟还原第二十九批；样子不变。",
    "v10.210.0 · 4370" to "精简性能：离线目录第九十四轮瘦身、短标记单趟还原第二十八批、发现查询第二十三批；样子不变。",
    "v10.209.0 · 4370" to "精简性能：离线目录第九十三轮瘦身、短标记单趟还原第二十七批、发现查询第二十二批；样子不变。",
    "v10.208.0 · 4370" to "精简性能：离线目录第九十二轮瘦身、短标记单趟还原第二十六批；样子不变。",
    "v10.207.0 · 4370" to "精简性能：离线目录第九十一轮瘦身、短标记单趟还原第二十五批、发现查询第二十一批；样子不变。",
    "v10.206.0 · 4370" to "精简性能：离线目录第九十轮瘦身、短标记单趟还原第二十四批、发现查询第二十批；样子不变。",
    "v10.205.0 · 4370" to "精简性能：离线目录第八十九轮瘦身加结构瘦身第三轮、短标记单趟还原第二十三批、发现查询第十九批；样子不变。",
    "v10.204.0 · 3965" to "精简性能：离线目录第八十八轮瘦身、短标记单趟还原第二十二批；样子不变。",
    "v10.203.0 · 3965" to "精简性能：离线目录第八十七轮瘦身、短标记单趟还原第二十一批、发现查询第十八批；样子不变。",
    "v10.202.0 · 3965" to "精简性能：离线目录第八十六轮瘦身加结构瘦身第二轮、短标记单趟还原第二十批、发现查询第十七批；样子不变。",
    "v10.201.0 · 3965" to "精简性能：离线目录第八十五轮瘦身、短标记单趟还原第十九批；样子不变。",
    "v10.200.0 · 3965" to "精简性能：离线目录第八十四轮瘦身、短标记单趟还原第十八批；样子不变。",
    "v10.199.0 · 3965" to "精简性能：离线目录第八十三轮瘦身加结构瘦身、短标记单趟还原第十七批、发现查询第十六批；样子不变。",
    "v10.198.0 · 3965" to "精简性能：离线目录第八十二轮瘦身、短标记单趟还原第十六批；样子不变。",
    "v10.197.0 · 3965" to "精简性能：离线目录第八十一轮瘦身、短标记单趟还原第十五批；样子不变。",
    "v10.196.0 · 3965" to "精简性能：离线目录第八十轮瘦身、短标记单趟还原第十四批、发现查询第十五批；样子不变。",
    "v10.195.0 · 3965" to "精简性能：离线目录第七十九轮瘦身、短标记单趟还原第十三批；样子不变。",
    "v10.194.0 · 3965" to "精简性能：离线目录第七十八轮瘦身、短标记单趟还原第十二批；样子不变。",
    "v10.193.0 · 3965" to "精简性能：离线目录第七十七轮瘦身、发现搜索词扩圈第十四批；样子不变。",
    "v10.192.0 · 3965" to "精简性能：离线目录第七十六轮瘦身、短标记单趟还原第十一批；样子不变。",
    "v10.191.0 · 3965" to "安装包瘦身：安全重开代码与资源压缩，包从约 56MB 降到约 9MB；构建检查拦截一切无条件递归循环，样子和目录不变。",
    "v10.190.0 · 3965" to "精简性能：离线目录第七十五轮瘦身、短标记单趟还原第十批；样子不变。",
    "v10.189.0 · 3965" to "精简性能：离线目录第七十四轮瘦身、发现搜索词扩圈第十三批；样子不变。",
    "v10.188.0 · 3965" to "精简性能：离线目录第七十三轮瘦身、短标记单趟还原第九批；样子不变。",
    "v10.187.0 · 3965" to "精简性能：离线目录第七十二轮瘦身、短标记单趟还原第八批；样子不变。",
    "v10.186.0 · 3965" to "紧急修复：上一版还没修住，构建工具又生成了两个函数互相无限调用。已彻底关掉代码压缩混淆、去掉相关工具函数，并加构建检查拦截一切此类循环，目录 3965 个不变。",
    "v10.185.0 · 3965" to "紧急修复：进店几秒崩溃的真正根源找到了，构建优化把一个小工具函数变成了自己调用自己，无限递归爆栈。已去掉该工具函数并关掉这项优化，目录 3965 个不变。",
    "v10.184.0 · 3965" to "紧急修复：进店约五秒崩溃。刷新后的后台工作加兜底；更新后首启安全模式只显示本地目录；崩溃记录自动存到下载文件夹并复制，下次打开先显示可复制的崩溃页。",
    "v10.181.0 · 3965" to "精简性能：离线目录第七十一轮瘦身、发现搜索词扩圈第十二批；样子不变。",
    "v10.180.0 · 3965" to "精简性能：离线目录第七十轮瘦身、发现搜索词扩圈第十一批；样子不变。",
    "v10.179.0 · 3965" to "紧急修复：进店约五秒崩溃循环。已安装查询改一次快照、启动后台工作加兜底、崩溃提示读后即清、图标预载延后。",
    "v10.178.0 · 3965" to "精简性能：离线目录第六十九轮瘦身、发现搜索词扩圈第十批；样子不变。",
    "v10.177.0 · 3965" to "精简性能：离线目录第六十八轮瘦身、发现搜索词扩圈第九批；样子不变。",
    "v10.176.0 · 3965" to "精简性能：离线目录第六十七轮瘦身、短标记单趟还原第六批；样子不变。",
    "v10.175.0 · 3965" to "精简性能：离线目录第六十六轮瘦身、发现搜索词扩圈第八批；样子不变。",
    "v10.174.0 · 3965" to "精简性能：离线目录第六十五轮瘦身、发现搜索词扩圈第七批；样子不变。",
    "v10.173.0 · 3965" to "精简性能：离线目录第六十四轮瘦身、短标记单趟还原第五批；样子不变。",
    "v10.172.0 · 3965" to "精简性能：离线目录第六十三轮瘦身、发现搜索词扩圈第六批；样子不变。",
    "v10.171.0 · 3965" to "精简性能：离线目录第六十二轮瘦身、发现搜索词扩圈第五批；样子不变。",
    "v10.170.0 · 3965" to "精简性能：离线目录第六十一轮瘦身、短标记单趟还原第四批；样子不变。",
    "v10.169.0 · 3965" to "精简性能：离线目录第六十轮瘦身、发现搜索词扩圈第四批；样子不变。",
    "v10.168.0 · 3965" to "精简性能：离线目录第五十九轮瘦身、短标记单趟还原第三批；样子不变。",
    "v10.167.0 · 3965" to "精简性能：离线目录第五十八轮瘦身、短标记单趟还原第二批；样子不变。",
    "v10.166.0 · 3928" to "精简性能：离线目录第五十七轮瘦身、短标记单趟还原；样子不变。",
    "v10.165.0 · 3928" to "精简性能：离线目录第五十六轮瘦身、发现搜索词扩圈第三批；样子不变。",
    "v10.164.0 · 3928" to "精简性能：离线目录第五十五轮瘦身、发现搜索词扩圈第二批；样子不变。",
    "v10.163.0 · 3928" to "精简性能：离线目录第五十四轮瘦身、冗余类型说明清理；样子不变。",
    "v10.162.0 · 3928" to "精简性能：离线目录第五十三轮瘦身、发现搜索词扩圈；样子不变。",
    "v10.161.0 · 3928" to "精简性能：离线目录第五十二轮瘦身、文字模板花括号清理；样子不变。",
    "v10.160.0 · 3928" to "精简性能：离线目录第五十一轮瘦身、行尾多余逗号清理；样子不变。",
    "v10.159.0 · 3928" to "精简性能：离线目录第五十轮瘦身、未用异常参数清理；样子不变。",
    "v10.158.0 · 3928" to "目录转化：新发现应用全部入目录、离线目录第四十九轮瘦身；样子不变。",
    "v10.157.0 · 3457" to "精简性能：离线目录第四十八轮瘦身、同名参数省名字；样子不变。",
    "v10.156.0 · 3457" to "精简性能：离线目录第四十七轮瘦身、单字符换字符写法；样子不变。",
    "v10.155.0 · 3457" to "精简性能：离线目录第四十六轮瘦身、文字拼接换模板；样子不变。",
    "v10.154.0 · 3457" to "精简性能：离线目录第四十五轮瘦身、多余 this 清理；样子不变。",
    "v10.153.0 · 3457" to "精简性能：离线目录第四十四轮瘦身、重复参数名清理；样子不变。",
    "v10.152.0 · 3457" to "精简性能：离线目录第四十三轮瘦身、全限定名缩短；样子不变。",
    "v10.151.0 · 3457" to "精简性能：离线目录第四十二轮瘦身、冗余类型标注再清理；样子不变。",
    "v10.150.0 · 3457" to "精简性能：离线目录第四十一轮瘦身、冗余类型标注再清理；样子不变。",
    "v10.149.0 · 3457" to "精简性能：离线目录第四十轮瘦身；样子不变。",
    "v10.148.0 · 3457" to "精简性能：离线目录第三十九轮瘦身、冗余类型标注清理与声明收窄；样子不变。",
    "v10.147.0 · 3457" to "精简性能：离线目录第三十八轮瘦身、本文件类型与成员收成私有；样子不变。",
    "v10.146.0 · 3457" to "精简性能：离线目录第三十七轮瘦身；样子不变。",
    "v10.145.0 · 3457" to "精简性能：离线目录第三十六轮瘦身、类型收成内部可见与本文件声明收成私有；样子不变。",
    "v10.144.0 · 3457" to "精简性能：离线目录第三十五轮瘦身、应用内声明收成内部可见；样子不变。",
    "v10.143.0 · 3457" to "精简性能：离线目录第三十四轮瘦身、小部件小函数直接展开；样子不变。",
    "v10.142.0 · 3457" to "精简性能：离线目录第三十三轮瘦身、嵌套成员收窄与冗余标注清理；样子不变。",
    "v10.141.0 · 3457" to "精简性能：离线目录第三十二轮瘦身、只在本文件用的声明再收窄；样子不变。",
    "v10.140.0 · 3457" to "精简性能：离线目录第三十一轮瘦身；发现已恢复增长、向 6500 个推进；样子不变。",
    "v10.139.0 · 3457" to "精简性能：离线目录第三十轮瘦身、展开先查标记、集合小函数直接展开；样子不变。",
    "v10.138.0 · 3457" to "精简性能：离线目录第二十九轮瘦身、只在本文件用的声明收窄；样子不变。",
    "v10.137.0 · 3457" to "发现修复：搜索空页往浅翻、离线目录第二十八轮瘦身小函数直接展开；样子不变。",
    "v10.136.0 · 3457" to "精简性能：离线目录第二十七轮瘦身；样子不变。",
    "v10.135.0 · 3457" to "精简性能：离线目录第二十六轮瘦身、一批带分支小函数直接展开；样子不变。",
    "v10.134.0 · 3457" to "精简性能：离线目录第二十五轮瘦身、一批带分支小函数直接展开；样子不变。",
    "v10.133.0 · 3457" to "精简性能：离线目录第二十四轮瘦身、一批带分支小函数直接展开；样子不变。",
    "v10.132.0 · 3457" to "精简性能：离线目录第二十三轮瘦身、一批带分支小函数直接展开；样子不变。",
    "v10.131.0 · 3457" to "爬虫卡死修复：搜索星标分段、限速平滑重试、目录刷新与发现解耦；离线目录第二十二轮瘦身。",
    "v10.130.0 · 3457" to "精简性能：离线目录第二十一轮瘦身、一批小函数直接展开；样子不变。",
    "v10.129.0 · 3457" to "修搜索翻页越界白查的毛病、补真 OSI 许可证；离线目录第二十轮瘦身。",
    "v10.128.0 · 3457" to "爬虫第十一波：星标门槛降到 10、查询检查再扩向 6500；离线目录第十九轮瘦身。",
    "v10.127.0 · 3457" to "精简性能：离线目录第十八轮瘦身、内部小函数再少绕一层；样子不变。",
    "v10.126.0 · 3457" to "爬虫第十波：星标门槛降到 12、查询检查再扩向 6500；离线目录第十七轮瘦身。",
    "v10.125.0 · 3457" to "爬虫第九波：星标门槛降到 15、查询检查再扩向 6500；离线目录第十六轮瘦身。",
    "v10.124.0 · 3457" to "精简性能：两百多处内部小函数改成直接展开、少绕一层；样子不变。",
    "v10.123.0 · 3457" to "爬虫第八波薄分类查询填满名额、离线目录第十五轮瘦身；样子不变。",
    "v10.122.0 · 3457" to "爬虫第七波扩张向 6500 推进、离线目录第十四轮瘦身；样子不变。",
    "v10.121.0 · 3457" to "精简性能：几百处内部转发写法改成直接展开、少绕一层；样子不变。",
    "v10.120.0 · 3457" to "爬虫第六波放宽门槛扩大查询、离线目录第十三轮瘦身；样子不变。",
    "v10.119.0 · 3457" to "爬虫第五波放宽门槛扩大查询、界面层内部转发改直接展开；样子不变。",
    "v10.118.0 · 3457" to "精简性能：数据层三百多处内部转发写法改成直接展开、少绕一层；样子不变。",
    "v10.117.0 · 3457" to "爬虫第三波扩张向 6500 推进，清掉一百多处没用引用；样子不变。",
    "v10.116.0 · 3457" to "精简性能：离线目录第十二轮瘦身、上一轮短写还原补齐；样子不变。",
    "v10.114.0 · 3457" to "精简性能：重复的文件遍历与分组写法各合并一份、全参数界面写法收齐，离线目录第十轮瘦身；样子不变。",
    "v10.113.0 · 3457" to "精简性能：两百多处剩余内部写法收进共享入口，离线目录同步；样子不变。",
    "v10.112.0 · 3457" to "精简性能：一千五百多处内联、尾随与泛型调用写法收进共享入口，离线目录同步；样子不变。",
    "v10.111.0 · 3457" to "精简性能：一千二百多处多包同名写法收进共享入口，离线目录第九轮瘦身；样子不变。",
    "v10.110.0 · 3457" to "精简性能：六千三百多处数据层直达写法收进共享入口；目录与样子不变。",
    "v10.109.0 · 3457" to "超大打包精简性能：一千七百多处界面直达写法收进共享入口，离线目录同步到 3457 个并新增第八轮瘦身；样子不变。",
    "v10.108.0 · 3457" to "精简性能：四百八十多处商店内部调用、来源判断与主题缓存写法收进共享入口；目录与样子不变。",
    "v10.107.0 · 3356" to "超大打包精简性能：一千多处状态、对象商店与屏幕辅助写法收进共享入口；目录与样子不变。",
    "v10.106.0 · 3356" to "超大打包精简性能：五百一十多处列表权重、滚动条、主题缓存、顶栏与状态写法收进共享入口；目录与样子不变。",
    "v10.105.0 · 3356" to "精简性能：四百八十多处建数据、页面小组件与数据处理写法收进共享入口；目录与样子不变。",
    "v10.104.0 · 3356" to "超大打包精简性能：一千一百多处颜色、形状、配色、样式、状态与格式写法收进共享入口；目录与样子不变。",
    "v10.103.0 · 3356" to "超大打包精简性能：两千三百多处自家文字、图标、按钮、卡片与间隔等写法收进共享入口；目录与样子不变。",
    "v10.102.0 · 3356" to "精简性能：近六百处列表条目、文字与下载状态等写法收进共享入口；目录与样子不变。",
    "v10.101.0 · 3356" to "精简性能：六百四十多处问答条目、自家行组件、内容切换与状态保存写法收进共享入口；目录与样子不变。",
    "v10.100.0 · 3356" to "精简性能：四百多处集合构造、键值与颜色尺寸写法收进共享入口；目录与样子不变。",
    "v10.99.0 · 3356" to "精简性能：六百一十处名单、集合、报错、跳转与网址等新建写法收进共享入口；目录 3356，样子不变。",
    "v10.98.0 · 3356" to "超大打包精简性能：七百多处尺寸单位、修饰拼接、内边距高宽点击、成对数据、文字拼接与加锁写法收进共享入口，离线目录同步最新；样子不变。",
    "v10.97.0 · 3340" to "精简性能：一千二百多处数个数、量长度与遍历位置写法收进共享入口；目录与样子不变。",
    "v10.96.0 · 3340" to "精简性能：八百一十多处页面与功能标记、轻震动、系统版本与计时等写法收进共享入口；目录与样子不变。",
    "v10.95.0 · 3340" to "超大打包精简性能：四百七十多处平台常量、文件与网络等剩余高频写法收进共享入口，离线目录同步最新；样子不变。",
    "v10.94.0 · 3340" to "精简性能：千余处名单增删、文字拼接、本地设置读写、目录读取与数字转换写法收进共享入口；目录与样子不变。",
    "v10.93.0 · 3240" to "精简性能：普通文字、只带修饰的列/盒子、居中盒子、整套规格按钮、底栏条目、带说明图标、角标与空白间隔收进共享入口，五百四十多处少重复规格；目录与样子不变。",
    "v10.92.0 · 3240" to "精简性能：两百七十多处主题取值、文字溢出与字重等剩余高频规格收进共享入口，离线目录同步最新；样子不变。",
    "v10.91.0 · 3240" to "精简性能：近千处数据写入、长度读取、转文字、构造、状态与协程写法收进共享入口；目录与样子不变。",
    "v10.90.0 · 3240" to "紧急修复 GitHub 登录：轮询遇一次网络抖动不再判死作废验证码，自动重试到验证码到期；报错写清超时/解析/中断/GitHub 错误码，令牌存不下当场说清。",
    "v10.89.0 · 3240" to "精简性能：带修饰的列/行/标签排、带状态的整页列表、带说明图标与剩余文字样式收进共享入口，一百四十多处少重复规格；目录与样子不变。",
    "v10.88.0 · 3240" to "精简性能：七百多处取时间、记住状态、副作用、条目动画与数据读取收进共享入口；目录与样子不变。",
    "v10.87.0 · 3240" to "爬虫第二波扩张：星标门槛更低、每轮查询更多、搜索翻得更深，离线目录同步到最新；输入框共用颜色形状收进共享入口，样子不变。",
    "v10.86.0 · 3140" to "精简性能：标签流式排版、整页列表、淡入展开与加载圈的共用参数收进共享入口，一百多处少重复规格；目录与样子不变。",
    "v10.85.0 · 3140" to "大包：六百多处空白间距与整页排版收进共享入口，尺寸只写一份；目录与样子不变。",
    "v10.84.0 · 3140" to "大包：爬虫撒网更宽，星标门槛放宽、搜索翻页更深、每轮多扫十二个角落，目录向 6500 个加速；硬门槛一条没松。",
    "v10.83.0 · 3140" to "精简性能：文字、图标、居中行、开关勾选单选顶栏芯片的共用参数收进共享入口，八百多处少重复规格；目录与样子不变。",
    "v10.82.0 · 3140" to "大包：四百多处拼文字、算大小、切网址、转小写改走直接写法，少绕圈少复制；目录与样子不变。",
    "v10.81.0 · 3140" to "大包：离线目录第七次瘦身，重复图标地址、包名开头的权限名、校验值和历史空位不再重复存，包更小；目录内容与下载不变。",
    "v10.80.0 · 3140" to "精简性能：按钮、芯片、卡片、图标按钮、弹窗和进度条的共用参数收进共享入口，几百处调用只留各自不同的部分；当天日期走共享入口，帮助中心常见跳转改默认。样子、文字、顺序不变，目录继续向 6500 推进。",
    "v10.79.0 · 3130" to "大包：离线目录第六次瘦身，能推出来的安装包名、下载地址和日期不再重复存，包更小；目录内容与下载不变。",
    "v10.78.0 · 3130" to "名单集合按条数预留位置，少反复扩容",
    "v10.77.0 · 3130" to "导出数组按条数预留位置，开关状态走共享入口，删无用代码",
    "v10.76.0 · 3130" to "离线目录第五次瘦身，apk 与来源数组化、截图共用路径只存一份、权限字典扩到前四百，目录内容不变。",
    "v10.75.0 · 3130" to "大包：剩余六十六个数据类全标只读，全 App 九十九个数据类齐了，页面少做无用刷新；样子与文字不变。",
    "v10.74.0 · 3130" to "精简性能：日历每线程只建一份，数字状态不装箱，备份导出数组预留位置；统计与文字不变。",
    "v10.73.0 · 3130" to "离线目录第四次瘦身：默认值只存一份、作者名单、截图计数与历史数组，内容链接不变，断网打开更快、包更小。",
    "v10.72.0 · 3130" to "大包：全 App 四百五十余处图标只读一份共享，删无用引用；样子与文字不变。",
    "v10.71.0 · 3130" to "精简性能：七处排序比较器只记一份，星标数字走标签缓存，大段文字预留位置，删无人调用的旧函数；顺序与文字不变。",
    "v10.70.0 · 3130" to "离线目录第三次瘦身：包名相对网址记号、分类与许可证字典，内容链接不变，断网打开更快、包更小。",
    "v10.69.0 · 3130" to "共享尺寸边距组合只建一份，裁剪组合按主题缓存。",
    "v10.68.0 · 3130" to "多行主题令牌补走共享入口，边框与分享卡颜色只记一份。",
    "v10.67.0 · 3130" to "离线目录二次瘦身约 6.4MB 降到约 4.9MB，图标无损转 WebP，安装包再小约 200KB，目录内容不变",
    "v10.66.0 · 3130" to "关于历程表只建一份，列表单项各归各的复用池。",
    "v10.65.0 · 3130" to "占位权重与字形共享，删死代码，滚动更顺。",
    "v10.64.0 · 3130" to "离线目录瘦身，安装包大减，目录内容不变。",
    "v10.63.0 · 3130" to "主题颜色字形圆角只记一份，脚手架内容边距补齐。",
    "v10.62.0 · 3130" to "最后一批写死尺寸改共享，列表卡片不再现建。",
    "v10.61.0 · 3130" to "弹窗、进度条、顶栏与底栏默认参数只建一份共享。",
    "v10.60.0 · 3130" to "芯片与图标按钮补上官方形状变形，漏网默认颜色与形状补齐。",
    "v10.59.0 · 3130" to "按钮内边距只建一份共享，底栏颜色按主题缓存。",
    "v10.58.0 · 3121" to "卡片、按钮、芯片的默认阴影高度与边框只建一份共享。",
    "v10.57.0 · 3121" to "按钮芯片开关等组件默认颜色按主题缓存，数百处不再现建。",
    "v10.56.0 · 3121" to "链式重复尺寸边距改接共享值，剩余卡片颜色按主题缓存。",
    "v10.55.0 · 3121" to "文字样式与粗细预先合并只建一份，裁剪与背景修饰按主题缓存。",
    "v10.54.0 · 3096" to "列表项动画弹簧规格只建一份，剩余尺寸链共享，状态工厂补齐。",
    "v10.53.0 · 3077" to "常用记住状态改共用工厂，剩余重复尺寸边距 Modifier 只建一份共享。",
    "v10.52.0 · 3077" to "常用尺寸与边距 Modifier 只建一份共享，九百余处调用点复用。",
    "v10.51.0 · 3054" to "按钮形状与卡片颜色按主题记一份，间距排布全共享。",
    "v10.50.0 · 3054" to "淡入淡出与展开收起过渡只建一份，进度弹簧与骨架脉冲规格复用，滚动条尺寸按密度记一份。",
    "v10.49.0 · 3054" to "页面内边距与十距纵排只建一份，滚动条动画规格复用。",
    "v10.48.0 · 3054" to "版本解析与日期标签去装箱、世纪年日期标签修复、图片解码复用选项、图标修饰链记住。",
    "v10.47.0 · 3054" to "三十三个带名单字段的数据类标不可变，整行重组能跳过。",
    "v10.46.0 · 3001" to "十九处排序比较器只建一份，名单顺序逐条不变。",
    "v10.45.0 · 3001" to "下载进度源头合并推送、进度键去字符串、搜索建议距离与体积中位数去装箱。",
    "v10.44.0 · 3001" to "读写缓冲每线程复用一份、目录 gzip 换大缓冲、崩溃记录只量一次大小。",
    "v10.43.0 · 3001" to "本地名单与备份解析扫描封顶，坏条目不再扫完整段。",
    "v10.42.0 · 3001" to "目录解析共享版本字符串与空串、每 App 四张小表压紧、名单还回预留空位。",
    "v10.41.0 · 3001" to "网络重定向地址只解析一次、目录抓取重复判断提前算、冗余小写拷贝去掉。",
    "v10.40.0 · 3001" to "备份/收藏导入与目录变动解析上限对齐、拆分早停、报错回显封顶。",
    "v10.39.0 · 3001" to "小域标签静态表：补零/年龄/星级/限速/保留/时段/百分比/重试说明不再现拼。",
    "v10.38.0 · 3001" to "版本解析记一份、有界读取早停、下载超限写前拦、图片解码与临时文件设防。",
    "v10.37.0 · 3001" to "引导页静态表只建一次，三十余处集合按来源/上限预设容量。",
    "v10.36.0 · 3001" to "星标/日期/许可证/月份/耗时标签记一份，本地午夜与日月标签算术直出。",
    "v10.35.0 · 3001" to "三十多处前几条名单再进页缓存，问答筛选与覆盖缺口记一份。",
    "v10.34.0 · 3001" to "目录分布/收藏分享/订阅作者/推荐/月报再进页缓存，集合预设容量。",
    "v10.33.0 · 3001" to "收藏标签/分组、下载记录分析、更新分区、搜索前三十、全功能清单再进页缓存。",
    "v10.32.0 · 3001" to "对比/存储/详情/批量确认/GitHub星标/小组件再进页缓存。",
    "v10.31.0 · 3001" to "单调时钟全套、未来时间钳制、坏图不毒化缓存、元数据原子写、日志读锁、小部件串行。",
    "v10.30.0 · 3001" to "分享主题封顶、崩溃记录复制设防、通知正文早停、星标分页与导出文件名封顶。",
    "v10.29.0 · 3001" to "更新计数/名单只查版本、图片缓存名记满目录、搜索预备按名单、大小标签记一份。",
    "v10.28.0 · 3001" to "首页/分类/订阅/收藏导入/分类深度/覆盖报告/目录趋势再进页缓存。",
    "v10.27.0 · 3001" to "外链私有地址守卫修好、图片同图合并竞态、截断不切坏表情、日志并发加锁。",
    "v10.26.0 · 3001" to "界面开关/字号/下载计划记一份、存储统计一趟走完、系统服务对象复用。",
    "v10.25.0 · 3001" to "详情权限/说明/历史、已装清单、下载队列、批量管理、体检、月报、对比表再进页缓存。",
    "v10.24.0 · 3001" to "主题方案记一份、快捷方式免重装、小部件后台刷新、图片临时文件防竞态、剪贴板上限明说。",
    "v10.23.0 · 3001" to "设置整份记一份（限速/离线/日志等单字段读缓存）、派生选项存值、目录源/预加载策略 id 快路径。",
    "v10.22.0 · 3001" to "GitHub 密钥/账号缓存、功能清单搜索与导出缓存、评分/收件箱/更新日志缓存。",
    "v10.21.0 · 3001" to "只查用得上的 id（推荐/订阅提醒/收藏分享导入/分组/下载队列/收藏导出免建整目录表）、预加载排序记一份、下载记录计数读缓存。",
    "v10.20.0 · 3001" to "目录快照/搜索历史/最近看过/忽略与订阅/批量选择与操作/小部件快照/已提醒名单解析缓存。",
    "v10.19.0 · 3001" to "收藏导入查中央包名表、分组/保存搜索/笔记/收件箱/订阅/月报快照/性能样本/标签/首页区块解析缓存。",
    "v10.18.0 · 3001" to "离线包/图标计数/GitHub星标查缓存表、目录快照一遍扫完、月报免重复量存储、下载记录解析缓存。",
    "v10.17.0 · 3001" to "搜索结果/推荐/覆盖统计切页不重算、分类切片中央缓存、对比选人记一份、备份导入免建 id 集。",
    "v10.16.0 · 3001" to "已装清单/分享清单/订阅名单查中央索引、首页健康精选与月报明细/分布展开切页不重算。",
    "v10.15.0 · 3001" to "统计/健康页切页不重算、待更新名单缓存、下载队列查索引、离线包只数总数。",
    "v10.14.0 · 3001" to "更新四名单中央缓存、体检/推荐复用已装名单、分类深度/订阅/收藏切页不重算。",
    "v10.13.0 · 3001" to "对比查中央索引、分布/覆盖/收藏名单切页不重算、流量记录解析缓存。",
    "v10.12.0 · 3001" to "首页货架/分类名单/详情推荐/已装与更新名单中央缓存，切页回来不重算。",
    "v10.11.0 · 3001" to "更新数与分类计数中央缓存、订阅命中索引只建一次、星标匹配挪后台。",
    "v10.10.0 · 3001" to "目录索引中央缓存、离线包与图标计数直读、网络状态一趟快照。",
    "v10.9.0 · 2927" to "令牌不跟重定向、下载通知不串号、文件分享收窄、备份排除登录态、超长分享说人话。",
    "v10.8.0 · 2927" to "帮助搜索预计算、功能清单查询只备一次、对比候选封顶收集、顶栏滚动免装箱。",
    "v10.7.0 · 2927" to "图片失败负缓存、同图并发合并、图标计数一趟列目录、分享卡并行加载。",
    "v10.6.0 · 2927" to "复制防崩、输入封顶、收藏/通知/小组件/分享卡封顶。",
    "v10.5.0 · 2927" to "未装状态负缓存、久未更新徽标免重算、搜索命中免装箱、覆盖报告一趟扫完。",
    "v10.4.0 · 2927" to "重定向逐跳守卫、自更新判定修正、登录轮询封顶。",
    "v10.3.0 · 2927" to "id 名单与目录快照分段扫描封顶、最近浏览去重限量、冷启动入口白名单。",
    "v10.2.0 · 2927" to "下载进度推状态节流、限速读缓存、常数名单提顶层、徽标滚动条免分配。",
    "v10.1.0 · 2927" to "未来时间防毒、已装清单导入封顶去重、GitHub 登录回包封顶。",
    "v10.0.0 · 2927" to "本地小记录解析封顶补齐、小组件快照钳制、下载计划口径一致。",
    "v9.9.0 · 2919" to "列表行类型补齐复用、删未用引用、已装状态只查一次。",
    "v9.8.0 · 2919" to "下载/图片主机守卫补绕过口、目录生成时间防毒、粘贴导入封顶。",
    "v9.6.0 · 2919" to "目录剩余字段封顶、数字钳制、下载 8GB 绝对上限、内网主机拦截。",
    "v9.5.0 · 2919" to "精简性能：分类计数不再随顶栏重算、批量卡不建全目录映射、更新尾巴缓存、删死函数",
    "v9.4.0 · 2919" to "设置类型损坏不崩、登录坏数据拦截、日志崩溃封顶、设置极端值钳制。",
    "v9.3.0 · 2919" to "下载多发早停、续传校验、目录字段上限、图片只走 https、降级包提前拦。",
    "v9.2.0 · 2919" to "首页计数并入分桶，隐藏区块不占地方。",
    "v9.1.0 · 2919" to "星标路径严格检查，令牌只走 https，本地记录有上限。",
    "v9.0.0 · 2919" to "刷新失败能重试，下载只认 https，长文有上限。",
    "v8.9.0 · 2919" to "搜索判定存好复用，分桶预先开好。",
    "v8.8.0 · 2919" to "旧目录、残缺目录不再覆盖本地，校验值必查。",
    "v8.7.0 · 2919" to "分类与下载方式认错时往安全侧归。",
    "v8.6.0 · 2919" to "列表钥匙只算一次，查表预先开好。",
    "v8.5.0 · 2919" to "版本比较认测试后缀，不再误报更新。",
    "v8.4.0 · 2919" to "解析空格清理+外链空主机拦截+状态恢复。",
    "v8.3.0 · 2919" to "界面数字排序不装箱+预分配。",
    "v8.2.0 · 2829" to "截图画廊双指/双击放大+拖动。",
    "v8.1.0 · 2829" to "重复 id 不闪退+状态保留打包。",
    "v8.0.0 · 2829" to "数字排序不装箱+预分配。",
    "v7.9.0 · 2829" to "搜索状态保留、分类计数、图标不裁切、外链更严。",
    "v7.8.0 · 2829" to "我的页更简去重复。",
    "v7.7.0 · 2690" to "详情展开状态保留。",
    "v7.6.0 · 2690" to "分类头卡去重复数。",
    "v7.5.0 · 2690" to "首页更简去重复。",
    "v7.4.0 · 2690" to "排序不装箱提速。",
    "v7.3.0 · 2690" to "随机不重复+分类随机。",
    "v7.2.0 · 2690" to "滚动全保留+记录计数。",
    "v7.1.0 · 2690" to "更新/" +
        "队列大换新，状态恢复。",
    "v7.0.0 · 2690" to "爬虫" +
        "15分钟一轮。",
    "v6.99.0" to "目录：" +
        "离线 2690，" +
        "启动预分配提速。",
    "v6.98.0 · 2690" to "详情页" +
        "大换新。",
    "v6.97.0 · 2690" to "首页/分类" +
        "大换新。",
    "v6.96.0 · 2290" to "目录：" +
        "离线 2290，" +
        "搜索缓存防清仓。",
    "v6.95.0 · 2290" to "搜索/关于：" +
        "大换新第五波、" +
        "超长词防卡。",
    "v6.94.0 · 2290" to "滚动恢复+" +
        "随机App+全部时间序。",
    "v6.93.0 · 2168" to "目录：" +
        "离线 2168，" +
        "搜索推荐有界选取。",
    "v6.92.0 · 2168" to "目录：离线 2168，" +
        "并发刷新急修+详情换新。",
    "v6.91.0 · 2168" to "首页：" +
        "大卡真数字、" +
        "图标换新。",
    "v6.90.0 · 2168" to "目录：离线 2168，" +
        "列表卡大换新第二波。",
    "v6.89.0 · 1760" to "目录：" +
        "离线 1760，" +
        "推荐有界选取。",
    "v6.88.0 · 1760" to "目录：离线 1760，" +
        "刷新急修+我的页大换新。",
    "v6.87.0 · 1760" to "目录：" +
        "离线 1760，" +
        "缓存预分配。",
    "v6.86.0 · 1760" to "目录：" +
        "离线 1760，" +
        "索引预分配。",
    "v6.85.0 · 1760" to "GitHub：" +
        "登录点星标、" +
        "我星标的。",
    "v6.84.0 · 1760" to "目录：" +
        "离线 1760，" +
        "切换不拉伸。",
    "v6.83.0 · 1360" to "目录：" +
        "离线 1360，" +
        "统计提速。",
    "v6.82.0 · 1360" to "目录：" +
        "离线 1360，" +
        "更新加固。",
    "v6.81.0" to "目录：" +
        "离线 1360，" +
        "索引直查。",
    "v6.80.0" to "目录：" +
        "离线 960，" +
        "本地读缓存。",
    "v6.79.0" to "目录：" +
        "离线 960，" +
        "查盘一查。",
    "v6.78.0" to "目录" +
        "545个，更" +
        "顺。",
    "v6.77.0" to "目录" +
        "425个，读写" +
        "更顺。",
    "v6.76.0" to "更顺：" +
        "日志尾读缓" +
        "存直走。",
    "v6.75.0" to "修复：" +
        "目录读不" +
        "出已修。",
    "v6.74.0" to "更顺：" +
        "建单排序直" +
        "走。",
    "v6.73.0" to "更顺：" +
        "遍历取位一" +
        "趟。",
    "v6.72.0" to "更顺：" +
        "兜底钳制一" +
        "趟。",
    "v6.71.0" to "更顺：" +
        "空白前后" +
        "缀直扫。",
    "v6.70.0" to "更顺：" +
        "正则复制一" +
        "趟。",
    "v6.69.0" to "更顺：" +
        "排序校验一" +
        "趟。",
    "v6.68.0" to "更顺：" +
        "上限名单一" +
        "趟。",
    "v6.67.0" to "更顺：" +
        "剩余查找一" +
        "趟。",
    "v6.66.0" to "更顺：" +
        "查找批量一" +
        "趟。",
    "v6.65.0" to "更顺：" +
        "搜索月报一" +
        "趟。",
    "v6.64.0" to "更顺：" +
        "导入提醒一" +
        "趟。",
    "v6.63.0" to "更顺：" +
        "订阅搜索一" +
        "趟，目录 385。",
    "v6.62.0" to "更顺：" +
        "对比收藏一" +
        "趟。",
    "v6.61.0" to "更顺：" +
        "排行记录一" +
        "趟。",
    "v6.60.0" to "更顺：" +
        "统计导入一" +
        "趟。",
    "v6.59.0" to "更顺：" +
        "订阅帮助一" +
        "趟。",
    "v6.58.0" to "更顺：" +
        "导入对比一" +
        "趟。",
    "v6.57.0" to "更顺：" +
        "说明通知一" +
        "趟。",
    "v6.56.0" to "更顺：" +
        "筛选分组一" +
        "趟。",
    "v6.55.0" to "更顺：" +
        "本地名单直" +
        "建。",
    "v6.54.0" to "更顺：" +
        "标签导入一" +
        "趟。",
    "v6.53.0" to "更顺：" +
        "搜索词预" +
        "备一次。",
    "v6.52.0" to "更顺：" +
        "队列原地" +
        "排，已装" +
        "一趟算。",
    "v6.51.0" to "更顺：" +
        "历史一趟" +
        "截，尾数" +
        "免复制。",
    "v6.50.0" to "更顺：" +
        "首页分类" +
        "一趟拼，覆" +
        "盖一趟算。",
    "v6.49.0" to "更顺：" +
        "分类计数" +
        "收口，暂" +
        "停只看表。",
    "v6.48.0" to "更顺：" +
        "历史共用" +
        "长文，清" +
        "理报实数。",
    "v6.47.0" to "更顺：" +
        "清理共用" +
        "名单，恢" +
        "复一趟好。",
    "v6.46.0" to "更顺：" +
        "图标键记" +
        "住，清理" +
        "共用名单。",
    "v6.45.0" to "更顺：" +
        "重复文字" +
        "共用，搜" +
        "索不重查。",
    "v6.44.0" to "更顺：" +
        "离线包名" +
        "单只整理" +
        "一次。",
    "v6.43.0" to "更顺：" +
        "存储占用" +
        "一趟扫，" +
        "查表只规" +
        "范一次。",
    "v6.42.0" to "更顺：" +
        "月报流量" +
        "一趟扫，" +
        "词表只建" +
        "一次。",
    "v6.41.0" to "更稳：" +
        "批量页防" +
        "闪退、统" +
        "计一趟扫。",
    "v6.40.0" to "更顺：" +
        "筛选条件" +
        "只算一次，" +
        "扫目录不" +
        "重算。",
    "v6.39.0" to "更顺：" +
        "截图与分" +
        "类统计一" +
        "趟扫完。",
    "v6.38.0" to "更顺：" +
        "搜索长文" +
        "免复制，标" +
        "签手动拼" +
        "小数。",
    "v6.37.0" to "更顺：" +
        "目录三百" +
        "四十二，截" +
        "断名单缓" +
        "存不复制。",
    "v6.36.0" to "更顺：" +
        "首页分拣" +
        "去重复，目" +
        "录二百二" +
        "不卡。",
    "v6.35.0" to "更顺：" +
        "日期格式" +
        "化器复用，" +
        "月报统计" +
        "刷得更快。",
    "v6.34.0" to "更顺：" +
        "更新说明" +
        "只洗前六" +
        "十行，正" +
        "则只编一" +
        "次。",
    "v6.33.0" to "更顺：" +
        "搜索切词" +
        "只切一次，" +
        "文本快路" +
        "径免复制。",
    "v6.32.0" to "更顺：" +
        "分类榜单" +
        "只挑前几" +
        "名，详情" +
        "文本只算" +
        "一次。",
    "v6.31.0" to "更顺：" +
        "搜索去重复" +
        "计算，打字" +
        "更跟手。",
    "v6.30.0" to "更顺：" +
        "图标缓存" +
        "直出不闪" +
        "占位，行" +
        "信息只算" +
        "一次。",
    "v6.29.0" to "更全：" +
        "新分类自动" +
        "出按钮，搜" +
        "索只算一遍。",
    "v6.28.0" to "更稳：" +
        "作者/变更/" +
        "分布编号防" +
        "撞，订阅勾" +
        "选查表。",
    "v6.27.0" to "更稳：" +
        "列表编号防" +
        "撞号，旧函" +
        "数清掉。",
    "v6.26.0" to "更小：" +
        "数据层不再" +
        "整包保留，" +
        "旧函数清掉。",
    "v6.25.0" to "更准：" +
        "帮助改对旧" +
        "筛选说法，" +
        "旧代码清干" +
        "净。",
    "v6.24.0" to "更小：" +
        "旧卡片旧存" +
        "档整链清掉，" +
        "名单不再重算。",
    "v6.23.0" to "更顺：" +
        "闪退记录后" +
        "台读，旧排" +
        "序残留清干" +
        "净。",
    "v6.22.0" to "更顺：" +
        "首页藏起来" +
        "的区块不白" +
        "算，旧筛选" +
        "残留清干净。",
    "v6.21.0" to "剩余页面" +
        "精简：评分、" +
        "推荐、通知删" +
        "无用筛选排序" +
        "与旁白。",
    "v6.20.0" to "打开更" +
        "快：15 份存" +
        "档后台读，不" +
        "堵首帧。",
    "v6.19.0" to "分类归位：" +
        "自动发现改" +
        "「全部」，爬虫" +
        "App 进真实分" +
        "类，筛选大删。",
    "v6.18.0" to "更顺：" +
        "收件箱后台" +
        "读，自动更新" +
        "没开不查电量" +
        "网络，记录加锁。",
    "v6.17.0" to "更顺：" +
        "清理整理放" +
        "后台，目录" +
        "没变不算差" +
        "异，首页只" +
        "挑前几个。",
    "v6.16.0" to "更顺：目录" +
        "没变不重排，坏" +
        "图标不反复等，" +
        "反复重算改记住。",
    "v6.15.0" to "打开更快：" +
        "目录先上屏，" +
        "图标预加载和" +
        "记录整理放后" +
        "台，不堵加载。",
    "v6.14.0" to "继续精简：" +
        "目录变更、批" +
        "量操作、通知" +
        "中心与对比查" +
        "找合并成索引" +
        "，样子不变。",
    "v6.13.0" to "继续精简：" +
        "应用对比、首" +
        "页新收录、月" +
        "报、小部件与" +
        "下载记录合并" +
        "重复查找，样" +
        "子不变。",
    "v6.12.0" to "继续精简：" +
        "下载队列、目" +
        "录分布、按名" +
        "排序与趋势图" +
        "合并重复计算，" +
        "样子不变。",
    "v6.11.0" to "继续精简：" +
        "离线目录同步" +
        "136 个，我的" +
        "页、作者排行" +
        "与批量确认合" +
        "并重复计算，" +
        "样子不变。",
    "v6.10.0" to "继续精简：更" +
        "新页分拣筛选、" +
        "统计页尾数星标" +
        "与目录变化对比" +
        "合并成单趟计" +
        "算，样子不变。",
    "v6.9.0" to "继续精简：体" +
        "检、权限风险、" +
        "覆盖报告与分类" +
        "榜计数合并成单" +
        "趟计算，打开更" +
        "顺，样子不变。",
    "v6.8.0" to "继续精简：评" +
        "分、收藏导入、" +
        "月报与对比表的" +
        "重复计算合并缓" +
        "存，切换滚动更" +
        "顺，样子不变。",
    "v6.7.0" to "继续精简：我" +
        "的页队列、离线" +
        "包、对比胜负、" +
        "预加载与趋势计" +
        "数合并成单趟计" +
        "算，下载刷新更" +
        "轻，样子不变。",
    "v6.6.0" to "继续精简：批" +
        "量管理、收藏标" +
        "签分组、详情推" +
        "荐与搜索计数合" +
        "并成单趟计算，" +
        "勾选切换更顺，" +
        "样子内容不变。",
    "v6.5.0" to "继续精简：首" +
        "页分区、目录刷" +
        "新差分与订阅索" +
        "引合并成单趟计" +
        "算，打开和滚动" +
        "更顺，样子内容" +
        "不变。",
    "v6.4.0" to "继续精简：更" +
        "新页分拣、批量" +
        "进度汇总与分类" +
        "深度计数合并成" +
        "单趟计算，刷新" +
        "和滚动更顺，样" +
        "子内容不变。",
    "v6.3.0" to "继续精简：下" +
        "载记录分析、收" +
        "录构成与流量统" +
        "计计数合并成单" +
        "趟计算，刷新和" +
        "滚动更顺，样子" +
        "内容不变。",
    "v6.2.0" to "继续精简：更" +
        "新筛选、通知中" +
        "心与目录健康度" +
        "计数合并成单趟" +
        "计算，刷新和滚" +
        "动更顺，样子内" +
        "容不变。",
    "v6.1.0" to "继续精简：分" +
        "类、搜索筛选计" +
        "数与商店统计合" +
        "并成单趟计算，" +
        "切换和滚动更" +
        "顺，样子内容不" +
        "变。",
    "v6.0.0" to "继续精简：下" +
        "载队列、商店统" +
        "计、目录健康度" +
        "的重复计数合并" +
        "并缓存，刷新和" +
        "滚动更顺，样子" +
        "内容不变。",
    "v5.9.0" to "继续精简：详" +
        "情截图滑到哪加" +
        "载到哪、收藏标" +
        "签默认前十二个" +
        "能展开看全；统" +
        "计与标签计数做" +
        "了缓存，进页面" +
        "更顺。",
    "v5.8.0" to "继续精简：更" +
        "新页主列表默认" +
        "前十五个、对比" +
        "搜索默认前二十" +
        "个，能展开看" +
        "全；全部更新仍" +
        "按全部算，分类" +
        "精选与更新计数" +
        "做了缓存。",
    "v5.7.0" to "继续精简：应" +
        "用健康体检、月" +
        "报下载明细、已" +
        "装清单默认都只" +
        "露前十五个，能" +
        "展开看全；导出" +
        "与批量卸载仍按" +
        "全部算。",
    "v5.6.0" to "继续精简：首" +
        "页分类列表每类" +
        "默认前五个，目" +
        "录变更新增/更新" +
        "前十五个、下架" +
        "前十个、历史前" +
        "十五次，为你推" +
        "荐前十五个，都" +
        "能展开看全。",
    "v5.5.0" to "继续精简：批" +
        "量更新已装列表、" +
        "通知中心默认前十" +
        "五个，收藏导入预" +
        "览新增前十五个、" +
        "重复前十个，都能" +
        "展开看全；批量与" +
        "通知计算缓存。",
    "v5.4.0" to "继续精简：下" +
        "载队列、更新日" +
        "志聚合、等着更" +
        "新的 App、我的" +
        "订阅默认前十五" +
        "个，最近命中前" +
        "十个，都能展开" +
        "看全；更新日志" +
        "计算缓存。",
    "v5.3.0" to "继续精简：分" +
        "类默认前二十个、" +
        "搜索结果前三十" +
        "个、流量榜前十" +
        "五个、收藏分享" +
        "清单前二十个，" +
        "都能展开看全；" +
        "分类计算缓存。",
    "v5.2.0" to "继续精简：我" +
        "的收藏默认只露" +
        "前二十个、订阅" +
        "作者默认前十二" +
        "位，都能展开看" +
        "全；筛选与计数" +
        "计算缓存。",
    "v5.1.0" to "继续精简：离" +
        "线安装包与新收" +
        "录日志默认各十" +
        "五、都能展开看" +
        "全；离线扫描与" +
        "已装清单计算缓" +
        "存。",
    "v5.0.0" to "继续精简：更" +
        "新页已忽略/已是" +
        "最新版默认各十" +
        "个、评分笔记默认" +
        "十五条，都能展开" +
        "看全；筛选与排序" +
        "计算缓存。",
    "v4.9.0" to "继续精简：版" +
        "本历史默认只露最" +
        "近三条、分布名单" +
        "默认十二个，都能" +
        "展开看全；首页可" +
        "选区块计算缓存，" +
        "滚动更顺。",
    "v4.8.0" to "继续精简：对比" +
        "选 App 默认只露前二" +
        "十个、搜了全显；订" +
        "阅名单可展开看全；" +
        "缺口名单可收起；统" +
        "计页删重复说明、计" +
        "数缓存滚动更顺。",
    "v4.7.0" to "继续精简：商店" +
        "统计的许可证与作者" +
        "排行默认只露前五可" +
        "展开全部；下载记录" +
        "默认只露最近十五条" +
        "可展开，分组排序缓" +
        "存滚动更顺。",
    "v4.6.0" to "继续精简：许可证" +
        "说明页默认只显目录里" +
        "真有的许可证、其余常" +
        "见的折叠可展开；详情" +
        "权限每组超过六项默认" +
        "收短可展开，计数缓存" +
        "滚动更顺。",
    "v4.5.0" to "继续精简：帮助" +
        "中心与全功能清单默认" +
        "每组只露前几条可展开" +
        "全部，搜索筛选全显；" +
        "清单英雄区删重复总数" +
        "，两页分组计算缓存。",
    "v4.4.0" to "继续精简：关于" +
        "页版本历程默认只露最" +
        "近五条可展开，侦错区" +
        "不再被埋；为你推荐卡" +
        "限高整齐，详情同类推" +
        "荐收短，首页默认区计" +
        "算缓存。",
    "v4.3.0" to "继续精简：详情" +
        "信息卡问号收成小图标，" +
        "权限区删重复计数，版本" +
        "历史发布页收成小按钮；" +
        "列表外链字样去重，评分" +
        "笔记卡变矮。",
    "v4.2.0" to "继续精简：详情" +
        "英雄区删质量分、来源名" +
        "和外链重复徽章，版本历" +
        "史不再重复当前版本，长" +
        "更新说明默认折叠可展开" +
        "，评分卡旁白缩短。",
    "v4.1.0" to "继续精简：详情" +
        "没截图、没权限记录时整" +
        "区不出现，官方外链技术" +
        "细节不写空白行，信息片" +
        "删重复的外链字样；首页" +
        "今日推荐删许可证名、星" +
        "标简写，精选池与详情计" +
        "算缓存，滚动更顺。",
    "v4.0.0" to "继续精简：详情介绍" +
        "不再和顶部短介绍重复一" +
        "遍，首页目录卡与精选大" +
        "卡变短，为你推荐删画像" +
        "旁白、理由收成两条；搜" +
        "索筛选计数缓存，打字更" +
        "顺。",
    "v3.9.0" to "继续精简：App" +
        " 卡片介绍收成两行、删质" +
        "量徽标和重复提示，卡片变" +
        "矮；详情技术细节删长链接" +
        "行，宽屏不再两边重复介绍" +
        "；更新与分类计数缓存。",
    "v3.8.0" to "继续精简：首页" +
        "顶部目录卡只剩一行；详情" +
        "版本、大小、更新、分类不" +
        "再出现两遍，外链说明和没" +
        "截图的占位都收成一行；分" +
        "类头和更新页旁白删掉。",
    "v3.7.0" to "继续精简：详情" +
        "版本历史不再重复当前版本" +
        "信息，没历史记录就不出现" +
        "；设置页存储与数据管理收" +
        "进更多设置。",
    "v3.4.0" to "精简重构：首页默认" +
        "只剩精选大卡、最近更新、" +
        "大家都在用、分类宫格四组" +
        "（其余可在排首页区块打开）" +
        "，欢迎卡和区块旁白删掉；" +
        "搜索、分类、更新筛选收进" +
        "更多筛选，排序只露常用四" +
        "个；详情页旁白卡全删，介绍" +
        "全文、截图、信息、权限在" +
        "前；关于页去掉紫色渐变。",
    "v3.3.0" to "资料齐全与介绍清楚" +
        "双主题全站统一" +
        "口径——首页资料齐全精选、" +
        "分类与搜索资料齐全筛选、" +
        "更新只看资料齐全、详情资" +
        "料齐全吗逐项列缺项；分类" +
        "精选卡不再固定宽度，空链" +
        "接拦下明说。",
    "v3.2.0" to "截图齐全全站统一" +
        "口径——首页截图齐全精选、" +
        "分类与搜索截图齐全筛选、" +
        "更新只看截图齐全、详情截" +
        "图齐全吗；并入点卡片闪退" +
        "修复，安装器打不开明说。",
    "v3.1.1" to "修复点卡片闪退：星标排序" +
        "混用整数与长整数比较崩溃，" +
        "全站统一长整数；关于页顶部" +
        "卡改紫色渐变。",
    "v3.1.0" to "人气高全站统一口径" +
        "——首页大家都在用改星标过" +
        "万门槛并说明、分类与搜索人" +
        "气高筛选、更新只看人气高、" +
        "详情人气高吗；离线包安装权" +
        "限设置打不开明说不装成功。",
    "v3.0.0" to "里程碑版：小体积全站" +
        "统一口径——首页轻量小应用、" +
        "分类与搜索小体积筛选、更新" +
        "只看小体积、详情小体积吗；" +
        "功能清单破百；安装权限与通知" +
        "设置跳转失败明说不装成功。",
    "v2.9.0" to "首页许可证宽松精选、分类与" +
        "搜索许可证宽松筛选、更新只看" +
        "许可证宽松、详情许可证宽松吗、" +
        "卸载包名校验、目录收集查询" +
        "分片并行与共享限流预算落地。",
    "v2.8.1" to "点卡片闪退家族审计：页面" +
        "切换不再双开详情、截图列表限量" +
        "去重、异常图片链接拦下、日志有界" +
        "读取；关于页可看上次崩溃记录；" +
        "目录爬虫改多路并行收集。",
    "v2.8.0" to "首页权限克制精选、分类与" +
        "搜索权限克制筛选、更新只看" +
        "权限克制、详情权限克制吗、" +
        "异常链接与导出防护再加强。",
    "v2.7.1" to "闪退防护加强：图片预加载" +
        "坏链接拦下、下载文件名清理。",
    "v2.7.0" to "首页本周新版、分类与搜索" +
        "本周更新筛选、更新只看本周发布、" +
        "详情和同类比大小、快捷入口换行" +
        "全可见、异常链接拦下不跳。",
    "v2.6.0" to "全 App 按钮行换行全可见不再" +
        "横滑藏字、首页维护活跃精选、分类" +
        "只看收藏、搜索只看有截图。",
    "v2.5.0" to "筛选行换行全可见不再横滑藏字、" +
        "首页状态健康精选、分类与搜索只看" +
        "没装过、更新只看收藏、详情装前" +
        "检查卡、关于版本历程不再挤压。",
    "v2.4.0" to "分类内筛选、搜不到救援、" +
        "更新分店内/外链、截图完整显示" +
        "与画廊箭头圆点、首页截图齐全" +
        "精选、详情信息行不再挤压。",
    "v2.3.0" to "真机反馈家族审计：卡片文字不再被" +
        "按钮和徽章挤压、顶栏空白收掉、所有" +
        "链接分享打不开不退出；官方外链三步" +
        "引导、搜索只看外链、下载空间预检。",
    "v2.2.0" to "热修复：外链卡片按钮移到文字" +
        "下方、动画只淡入淡出不拉伸、官方" +
        "链接防护、标签页顶栏收高。",
    "v2.1.0" to "分类补齐、图片缓存与目录解析" +
        "提速、功能清单扩充。",
    "v2.0.0" to "里程碑总审计：帮助中心扩充、" +
        "目录覆盖报告、全功能清单，" +
        "新手引导扩到四页。",
    "v1.9.0" to "详情分享卡图片导出、" +
        "分类与作者订阅提醒、性能与内存页。",
    "v1.8.0" to "桌面小部件（更新数+推荐）、" +
        "对比导出、存储与流量月报、" +
        "收藏短码、详情链接健康、全局审计修复。",
    "v1.7.0" to "收藏夹分享与导入预览、更新策略、" +
        "目录分布可视化、桌面长按快捷方式。",
    "v1.6.0" to "应用健康体检、本地智能推荐、" +
        "流量统计与导出、分类深度榜。",
    "v1.5.0" to "批量管理、通知中心、拼音与模糊搜索、" +
        "权限风险解读、图片预加载。",
    "v1.4.0" to "本地评分笔记、下载计划、" +
        "目录变更中心、首页区块自定义。",
    "v1.3.0" to "目录镜像源、收藏分组、" +
        "更新日志聚合、存储占用管理、保存搜索。",
    "v1.2.0" to "应用对比、下载限速、" +
        "单应用更新订阅、离线模式。",
    "v1.1.0" to "真暂停、精选行、搜索组合筛选、" +
        "目录差异提示、横屏双栏详情。",
    "v1.0.0" to "正式版里程碑：质量分与按质量排序、" +
        "首次启动引导、批量卸载多选、" +
        "下载队列暂停全部/继续、统计质量分布、" +
        "首页骨架屏、久未更新标注。",
    "v0.9.0" to "下载队列统一管理、详情分享、" +
        "已装占用排行、更新提醒通知、收藏批量下载。",
    "v0.8.0" to "截图全屏画廊、同作者/同类推荐、" +
        "搜索拼音、收藏标签、目录健康度、" +
        "下载完成自动安装、AMOLED 深色。",
    "v0.7.0" to "批量更新总进度、权限大白话分组、" +
        "精选大卡、离线包管理、新收录日志、" +
        "统计趋势、无障碍字号。",
    "v0.6.0" to "下载断点续传与自动重试、版本历史、" +
        "收藏导出导入、统计图表扩容。",
    "v0.5.0" to "超大版打包：下载取消、刷新增量提示、" +
        "搜索筛选与历史、更新忽略、详情信息补齐。",
    "v0.1.0" to "首版：GitHub 与 F-Droid 开源精选，" +
        "店内直连官方渠道下载，安装前核对。"
)

// Perf (v10.2.0): constant chip lists hoisted out
// of composition; contents and order unchanged.
private val THEME_MODES = listOfEntry(
    0 to "跟随系统", 1 to "浅色", 2 to "深色"
)
// start-tab (v10.468.0): the four
// bottom pages a plain launch can
// land on, in bottom-bar order.
private val START_TABS = listOfEntry(
    "home" to "首页", "category" to "分类",
    "updates" to "更新", "my" to "我的"
)
private val TAG_PRESETS = listOfEntry(
    "常用", "待试", "工具", "影音", "游戏"
)
private val KNOWN_SPDX = listOfEntry(
    "MIT", "Apache-2.0", "GPL-2.0", "GPL-3.0", "LGPL-2.1",
    "LGPL-3.0", "AGPL-3.0", "MPL-2.0", "BSD-2-Clause",
    "BSD-3-Clause", "EPL-1.0", "EPL-2.0", "EUPL-1.2",
    "ISC", "Zlib", "Unlicense", "CC0-1.0"
)

@Immutable
private data class GroupSummary(
    val label: String,
    val count: Int,
    val stars: Long,
    val representatives: String
)

internal enum class MyPage {
    ROOT, QUEUE, RECORDS, INSTALLED, FAVORITES, OFFLINE, NEWLY,
    STATS, HEALTH, LICENSES, SETTINGS, ABOUT, STORAGE, CHANGELOG,
    RATINGS, CHANGES, HOME_LAYOUT, BATCH, INBOX,
    APP_HEALTH, TRAFFIC, RECOMMEND,
    FAV_SHARE, UPDATE_POLICY, CATALOG_VIZ, MONTHLY, WIDGET,
    SUBSCRIPTIONS, PERFORMANCE,
    HELP, COVERAGE, FEATURES, GITHUB,
}

// Perf (v6.60.0): the four stat spreads (top apps,
// failure notes, source/category) each ran groupingBy
// + eachCount + entries + sortedByDescending, building
// several lists. Count in one pass into a linked map
// (first-seen order kept), sort entries in place
// (stable, ties keep first-seen order) and trim to the
// limit. A null key skips the item, as the old filter
// did. Same labels, counts and order.
private fun <T> countDesc(
    items: List<T>,
    limit: Int,
    key: (T) -> String?,
): List<Map.Entry<String, Int>> {
    val counts = linkedHashMapEntry<String, Int>(64)
    for (item in items) {
        val label = key(item) ?: continue
        counts[label] = (counts[label] ?: 0) + 1
    }
    val out = arrayListEntry(counts.entriesEntry())
    out.sortByIntDescendingEntry { it.value }
    if (limit in 1 until out.sizeEntry()) {
        out.clearRangeEntry(limit, out.sizeEntry())
    }
    return out
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MyScreen(
    state: StoreState,
    page: MyPage,
    initialLicense: String? = null,
    onPage: (MyPage) -> Unit,
    onApp: (CatalogApp) -> Unit,
    onCompare: () -> Unit = {},
    onCategoryDepth: () -> Unit = {},
    onOpenTab: (String) -> Unit = {},
) {
    when (page) {
        MyPage.ROOT -> MyRoot(state, onPage, onCompare, onCategoryDepth, onApp)
        MyPage.QUEUE -> DownloadQueueScreen(
            state, onApp,
            onGoHome = { onOpenTab("home") },
        ) { onPage(SharedMyPageRoot) }
        MyPage.RECORDS -> RecordsScreen(
            state, onApp,
            onGoHome = { onOpenTab("home") },
            onBack = { onPage(SharedMyPageRoot) },
        )
        MyPage.INSTALLED -> InstalledScreen(state, onApp) { onPage(SharedMyPageRoot) }
        MyPage.FAVORITES -> FavoritesScreen(state, onApp) { onPage(SharedMyPageRoot) }
        MyPage.OFFLINE -> OfflineScreen(
            state, onApp,
            onGoHome = { onOpenTab("home") },
        ) { onPage(SharedMyPageRoot) }
        MyPage.NEWLY -> NewlyScreen(state, onApp) { onPage(SharedMyPageRoot) }
        MyPage.STATS -> StatsScreen(state, onApp) { onPage(SharedMyPageRoot) }
        MyPage.HEALTH -> CatalogHealthScreen(state, onApp) {
            onPage(SharedMyPageRoot)
        }
        MyPage.LICENSES -> LicensesScreen(
            state, onApp,
            initialLicense = initialLicense,
        ) { onPage(SharedMyPageRoot) }
        MyPage.SETTINGS -> SettingsScreen(
            state,
            onBack = { onPage(SharedMyPageRoot) },
            onOpenStorage = { onPage(SharedMyPageStorage) },
            onOpenInbox = { onPage(SharedMyPageInbox) },
            onOpenUpdatePolicy = { onPage(SharedMyPageUpdatePolicy) }
        )
        MyPage.BATCH -> BatchManageScreen(state, onApp) {
            onPage(SharedMyPageRoot)
        }
        MyPage.INBOX -> NotificationCenterScreen(
            state,
            onApp,
            onBack = { onPage(SharedMyPageRoot) },
            onOpenChanges = { onPage(SharedMyPageChanges) },
        )
        MyPage.ABOUT -> AboutScreen(state, onPage) {
            onPage(SharedMyPageRoot)
        }
        MyPage.STORAGE -> StorageScreen(
            state,
            onBack = { onPage(SharedMyPageRoot) },
            onOpenOffline = { onPage(SharedMyPageOffline) },
            onOpenRecords = { onPage(SharedMyPageRecords) },
        )
        MyPage.CHANGELOG -> ChangelogScreen(state, onApp) {
            onPage(SharedMyPageRoot)
        }
        MyPage.RATINGS -> RatingsScreen(state, onApp) {
            onPage(SharedMyPageRoot)
        }
        MyPage.CHANGES -> CatalogChangesScreen(state, onApp) {
            onPage(SharedMyPageRoot)
        }
        MyPage.HOME_LAYOUT -> HomeLayoutScreen(state) {
            onPage(SharedMyPageRoot)
        }
        MyPage.APP_HEALTH -> AppHealthScreen(state, onApp) {
            onPage(SharedMyPageRoot)
        }
        MyPage.TRAFFIC -> TrafficStatsScreen(state, onApp) {
            onPage(SharedMyPageRoot)
        }
        MyPage.RECOMMEND -> SmartRecommendScreen(state, onApp) {
            onPage(SharedMyPageRoot)
        }
        MyPage.FAV_SHARE -> FavoritesShareScreen(state, onApp) {
            onPage(SharedMyPageRoot)
        }
        MyPage.UPDATE_POLICY -> UpdatePolicyScreen(state, onApp) {
            onPage(SharedMyPageRoot)
        }
        MyPage.CATALOG_VIZ -> CatalogVizScreen(state, onApp) {
            onPage(SharedMyPageRoot)
        }
        MyPage.MONTHLY -> MonthlyReportScreen(state, onApp) {
            onPage(SharedMyPageRoot)
        }
        MyPage.WIDGET -> WidgetScreen(state, onApp) {
            onPage(SharedMyPageRoot)
        }
        MyPage.SUBSCRIPTIONS -> SubscriptionManageScreen(
            state, onApp,
        ) { onPage(SharedMyPageRoot) }
        MyPage.PERFORMANCE -> PerformanceScreen(state) {
            onPage(SharedMyPageRoot)
        }
        MyPage.HELP -> HelpCenterScreen(
            state, onPage, onOpenTab, onCompare, onCategoryDepth,
        ) { onPage(SharedMyPageRoot) }
        MyPage.COVERAGE -> CatalogCoverageScreen(state, onApp) {
            onPage(SharedMyPageRoot)
        }
        MyPage.FEATURES -> FeatureListScreen(
            state, onPage, onOpenTab, onCompare, onCategoryDepth,
        ) { onPage(SharedMyPageRoot) }
        MyPage.GITHUB -> GitHubScreen(state, onApp) {
            onPage(SharedMyPageRoot)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyRoot(
    state: StoreState,
    onPage: (MyPage) -> Unit,
    onCompare: () -> Unit = {},
    onCategoryDepth: () -> Unit = {},
    onApp: (CatalogApp) -> Unit = {},
) {
    AppColumnFillMaxSize {
        AppTopAppBarEntry( title = { AppBoldTextEntry("我的") }, windowInsets = appTopAppBarWindowInsetsEntry())
        AppColumnSpaced10Entry(modifier = SharedFillMaxSize
                .verticalScrollWithScrollbarEntry()
                .thenEntry(SharedPaddingH16V12)) {
            CatalogFreshness(state)
            // 大换新第一波 (v6.88.0): overview hero with
            // real counts, official M3E tokens only.
            CardEntry(
                modifier = SharedFillMaxWidth,
                shape = appExtraLargeShapeEntry(),
                colors = appCardColorsEntry(appPrimaryContainerColorEntry(), appOnPrimaryContainerColorEntry()), elevation = appCardElevationEntry(),
            ) {
                AppColumnSpaced12Entry(modifier = SharedPadding20) {
                    AppHeadlineSmallBoldTextEntry("我的开源商店")
                    // Simpler (v7.8.0): counts live on
                    // their own rows below (收藏/通知/
                    // 记录) and in the freshness card;
                    // hero no longer repeats them.
                    AppBodyTextEntry(
                        "收藏、下载、记录和设置都在这里。"
                    )
                }
            }
            AppTitleBoldTextEntry(
                "常用",
                modifier = SharedPaddingStart4Top4
            )
            GroupCard {
                // Slim (v6.7.0): this built a filtered list
                // just for its size, then counted it again,
                // on every recomposition (each progress
                // tick). One loop counts both; wording
                // unchanged.
                var queueTotal = 0
                var queueActive = 0
                for (download in state.downloads.valuesEntry()) {
                    if (download is DownloadState.Idle) continue
                    queueTotal++
                    if (download is DownloadState.Downloading ||
                        download is DownloadState.Verifying ||
                        download == SharedDownloadQueued
                    ) {
                        queueActive++
                    }
                }
                MenuRowEntry(
                    IconQueue,
                    "下载队列",
                    when {
                        queueTotal == 0 ->
                            "排队、下载、待安装的 App 都在这里管"
                        queueActive > 0 ->
                            "正在处理 $queueActive 个，共 $queueTotal 个"
                        else -> "有 $queueTotal 个等你处理"
                    },
                ) {
                    onPage(SharedMyPageQueue)
                }
                // History count (v7.2.0): real record
                // count on the row, cheap count() scan.
                val recordsContext = appContextEntry()
                val recordsCount = rememberEntry {
                    DownloadRecords.countDownloadRecordsEntry(recordsContext)
                }
                MenuRowEntry(
                    IconHistory,
                    "下载记录",
                    if (recordsCount == 0) {
                        "还没下载过，下过的 App 记在这里"
                    } else {
                        recordsMenuSubtitleText(recordsCount)
                    },
                ) {
                    onPage(SharedMyPageRecords)
                }
                MenuRowEntry(IconApps, "已装清单", "目录里你装了哪些") {
                    onPage(SharedMyPageInstalled)
                }
                MenuRowEntry(
                    IconNotifications,
                    "通知中心",
                    when {
                        state.inbox.isEmptyEntry() ->
                            "更新、下载完成、目录变更都记在这里"
                        state.inboxUnread > 0 ->
                            "有 ${state.inboxUnread} 条未读，" +
                                "共 ${state.inbox.sizeEntry()} 条"
                        else ->
                            "共 ${state.inbox.sizeEntry()} 条，都读完了"
                    },
                ) {
                    onPage(SharedMyPageInbox)
                }
                MenuRowEntry(
                    IconQueue,
                    "批量管理",
                    if (state.batchSelection.isEmptyEntry()) {
                        "已装 App 批量更新、卸载、导出清单"
                    } else {
                        "已勾选 ${state.batchSelection.sizeEntry()} 个，" +
                            "点进去批量更新、卸载或导出"
                    },
                ) {
                    onPage(SharedMyPageBatch)
                }
                MenuRowEntry(
                    IconFavorite,
                    "我的收藏",
                    "收藏了 ${state.favorites.sizeEntry()} 个 App",
                ) {
                    onPage(SharedMyPageFavorites)
                }
                val ghContext = appContextEntry()
                val ghUser = rememberEntry {
                    GitHubAuth.cachedUserGitHubAuthEntry(ghContext)
                }
                val ghSignedIn = rememberEntry {
                    GitHubAuth.tokenGitHubAuthEntry(ghContext) != null
                }
                MenuRowEntry(
                    IconStar,
                    "GitHub 账号",
                    when {
                        ghSignedIn && ghUser != null ->
                            "已登录 @${ghUser.login}，看我星标的"
                        ghSignedIn -> "已登录，看我星标的"
                        else -> "登录后能给 App 点星标"
                    },
                ) {
                    onPage(SharedMyPageGithub)
                }
                var lastMyRandomId by rememberSaveableEntry {
                    mutableStateEntry<String?>(null)
                }
                MenuRowEntry(
                    IconAutoAwesome,
                    "随机 App",
                    "从 ${state.apps.sizeEntry()}" +
                        " 个里随机抽一个，不连着重复",
                ) {
                    val picked = state.apps
                        .randomAvoidingEntry(
                            lastMyRandomId,
                        ) { it.id }
                    if (picked != null) {
                        lastMyRandomId = picked.id
                        onApp(picked)
                    }
                }
                MenuRowEntry(IconSettings, "设置", "刷新、下载、提醒") {
                    onPage(SharedMyPageSettings)
                }
                MenuRowEntry(IconInfo, "关于", "版本、源码、日志") {
                    onPage(SharedMyPageAbout)
                }
            }
            var moreTools by rememberSaveableFalseStateEntry()
            GroupCard {
                MenuRowEntry(
                    if (moreTools) IconExpandLess
                    else IconExpandMore,
                    "更多工具",
                    if (moreTools) "收起不常用的入口"
                    else "对比、统计、报告、分享等都在这里",
                ) {
                    moreTools = !moreTools
                    hapticsTickEntry()
                }
            }
            AppExpandVisibilityEntry(moreTools) {
                AppColumnSpaced10 {
            GroupCard {
                MenuRowEntry(
                    IconShare,
                    "收藏夹分享",
                    if (state.favorites.isEmptyEntry()) {
                        "把收藏夹分享给朋友，或粘贴导入别人的"
                    } else {
                        "分享 ${state.favorites.sizeEntry()} 个收藏，" +
                            "导入前先预览勾选"
                    },
                ) {
                    onPage(SharedMyPageFavShare)
                }
                MenuRowEntry(
                    IconStar,
                    "我的评分",
                    if (state.ratingNotes.isEmptyEntry()) {
                        "给 App 打星、写笔记，只存在这台手机上"
                    } else {
                        "已记录 ${state.ratingNotes.sizeEntry()} 个，星高的排前面"
                    },
                ) {
                    onPage(SharedMyPageRatings)
                }
                MenuRowEntry(
                    IconCompareArrows,
                    "应用对比",
                    if (state.compareIds.isEmptyEntry()) {
                        "选两个 App 并排比体积、星标、权限"
                    } else {
                        "已选 ${state.compareIds.sizeEntry()} 个，" +
                            if (state.compareIds.sizeEntry() >= 2) {
                                "点进去看对比表"
                            } else {
                                "再选一个就能比"
                            }
                    },
                ) {
                    onCompare()
                }
                val offlineContext = appContextEntry()
                // Perf (v10.15.0): this row shows only
                // the count and total size; totals()
                // skips the whole-catalog prefix table,
                // owner matching and sort list() does.
                // Same two numbers.
                val offlineTotals = rememberEntry(state.apps) {
                    OfflinePackages.totals(offlineContext)
                }
                MenuRowEntry(
                    IconDownload,
                    "离线安装包",
                    if (offlineTotals.firstEntry() == 0) {
                        "缓存里还没有下好的安装包"
                    } else {
                        "缓存了 ${offlineTotals.firstEntry()} 个安装包，共 " +
                            com.tuxunopen.android.data.formatSize(
                                offlineTotals.secondEntry()
                            )
                    },
                ) {
                    onPage(SharedMyPageOffline)
                }
                MenuRowEntry(
                    IconNewspaper,
                    "更新日志聚合",
                    "所有可更新 App 的更新说明，一页看完",
                ) {
                    onPage(SharedMyPageChangelog)
                }
                MenuRowEntry(
                    IconHistory,
                    "目录变更中心",
                    if (state.changeHistory.isEmptyEntry()) {
                        "目录新增、更新、下架了什么，一页看清"
                    } else {
                        "最近一次：" +
                            state.changeHistory.firstEntry().summary() +
                            "，共记了 ${state.changeHistory.sizeEntry()} 次"
                    },
                ) {
                    onPage(SharedMyPageChanges)
                }
                MenuRowEntry(
                    IconTune,
                    "首页区块",
                    "首页显示哪些区块、按什么顺序，自己排",
                ) {
                    onPage(SharedMyPageHomeLayout)
                }
                MenuRowEntry(
                    IconNewReleases,
                    "新收录日志",
                    if (state.newlyAddedLog.isEmptyEntry()) {
                        "目录新增 App 时会记在这里"
                    } else {
                        "记着最近 ${state.newlyAddedLog.sizeEntry()} 条新收录"
                    },
                ) {
                    onPage(SharedMyPageNewly)
                }
            }
            GroupCard {
                MenuRowEntry(
                    IconInfo, "帮助中心",
                    "常见问题分组搜索，答案下直达对应页面",
                ) {
                    onPage(SharedMyPageHelp)
                }
                MenuRowEntry(
                    IconDescription, "全功能清单",
                    "商店所有功能一页看完，点条目直达",
                ) {
                    onPage(SharedMyPageFeatures)
                }
                MenuRowEntry(
                    IconBarChart, "目录覆盖报告",
                    "已收录 ${state.apps.sizeEntry()} 个 App，" +
                        "规模、资料覆盖与缺口一页看清",
                ) {
                    onPage(SharedMyPageCoverage)
                }
            }
            GroupCard {
                val cleanContext = appContextEntry()
                val storageUsage = rememberEntry(state.apps) {
                    StorageManager
                        .usage(cleanContext)
                }
                MenuRowEntry(
                    IconStorage,
                    "存储占用管理",
                    "商店共占 " +
                        com.tuxunopen.android.data.formatSize(
                            storageUsage.totalBytes,
                        ) +
                        "，缓存、离线包、记录分项看和清",
                ) {
                    onPage(SharedMyPageStorage)
                }
                MenuRowEntry(IconGavel, "许可证说明", "开源许可证都是啥意思") {
                    onPage(SharedMyPageLicenses)
                }
                MenuRowEntry(IconShare, "分享我的清单", "收藏和已装的 App 一键分享") {
                    // Slim (v6.11.0): two catalog scans (the
                    // second with an installed lookup each);
                    // one pass now, lists unchanged.
                    // Perf (v10.16.0): favorites resolve
                    // through the central id index and
                    // installed apps come from the
                    // central pairs, both sorted back
                    // into catalog order; the shared
                    // text is byte-for-byte the same.
                    val shareById = state.appsByIdEntry()
                    val shareIndex = state.appsIndexEntry()
                    val favs = mutableListOfEntry<CatalogApp>()
                    for (id in state.favorites) {
                        val app = shareById[id]
                        if (app != null) favs += app
                    }
                    favs.sortWithEntry(
                        catalogIndexComparator(shareIndex)
                    )
                    val installed = mutableListOfEntry<CatalogApp>()
                    for (pair in state.installedPairsEntry()) {
                        installed += pair.firstEntry()
                    }
                    installed.sortWithEntry(
                        catalogIndexComparator(shareIndex)
                    )
                    val text = buildString(
                        (favs.sizeEntry() + installed.sizeEntry()) * 48 + 96,
                    ) {
                        appendLineEntry("我在 TuxunOpen 的开源 App 清单")
                        if (favs.isNotEmptyEntry()) {
                            appendLineEntry("收藏：")
                            favs.forEachEntry {
                                appendLineEntry("· ${it.name} ${it.intro}")
                            }
                        }
                        if (installed.isNotEmptyEntry()) {
                            appendLineEntry("已装：")
                            installed.forEachEntry {
                                appendLineEntry("· ${it.name} ${it.versionName}")
                            }
                        }
                        appendLineEntry(
                            "商店不托管安装包，全部直连作者官方渠道。"
                        )
                    }
                    cleanContext.safeStartActivityEntry(
                        createChooserEntry(
                            intentEntry(
                                SharedIntentActionSend,
                            ).applyEntry {
                                type = "text/plain"
                                putExtra(
                                    SharedIntentExtraText, text
                                )
                            },
                            "分享我的清单",
                        )
                    )
                }
                MenuRowEntry(IconBarChart, "商店统计", "收录了多少、都从哪来") {
                    onPage(SharedMyPageStats)
                }
                MenuRowEntry(
                    IconVerifiedUser,
                    "目录健康度",
                    "图标、截图、权限齐不齐，缺口在哪",
                ) {
                    onPage(SharedMyPageHealth)
                }
                MenuRowEntry(
                    IconHealthAndSafety,
                    "应用健康体检",
                    "已装 App 过期、停更、权限、体积一页查清",
                ) {
                    onPage(SharedMyPageAppHealth)
                }
                MenuRowEntry(
                    IconAutoAwesome,
                    "为你推荐",
                    "按收藏、评分、已装在本机算，不联网",
                ) {
                    onPage(SharedMyPageRecommend)
                }
                MenuRowEntry(
                    IconDataUsage,
                    "流量统计",
                    "下载用了多少流量，历史可导出",
                ) {
                    onPage(SharedMyPageTraffic)
                }
                MenuRowEntry(
                    IconCalendarMonth,
                    "存储与流量月报",
                    "按月看下载流量和商店占用，可导出",
                ) {
                    onPage(SharedMyPageMonthly)
                }
                MenuRowEntry(
                    IconWidgets,
                    "桌面小部件",
                    "更新数放桌面和下拉栏，预览、刷新、添加",
                ) {
                    onPage(SharedMyPageWidget)
                }
                MenuRowEntry(
                    IconNotificationsActive,
                    "订阅管理",
                    if (state.catalogSubscriptions.isEmptyEntry() &&
                        state.subscriptions.isEmptyEntry()
                    ) {
                        "订阅分类或作者，有新 App 收录就提醒"
                    } else {
                        "已订阅 " +
                            state.catalogSubscriptions.sizeEntry() +
                            " 个分类/作者、" +
                            state.subscriptions.sizeEntry() +
                            " 个单应用更新"
                    },
                ) {
                    onPage(SharedMyPageSubscriptions)
                }
                MenuRowEntry(
                    IconSpeed,
                    "性能与内存",
                    "启动和目录耗时、内存缓存、预加载档位",
                ) {
                    onPage(SharedMyPagePerformance)
                }
                MenuRowEntry(
                    IconInsights,
                    "分类深度",
                    "每个分类的趋势、活跃榜、质量榜",
                ) {
                    onCategoryDepth()
                }
                MenuRowEntry(
                    IconPieChart,
                    "目录分布",
                    "许可证、来源、分类、体积、质量、活跃度分布图",
                ) {
                    onPage(SharedMyPageCatalogViz)
                }
                MenuRowEntry(
                    IconSystemUpdate,
                    "更新策略",
                    AutoUpdatePolicy
                        .summary(state.settings),
                ) {
                    onPage(SharedMyPageUpdatePolicy)
                }
            }
                }
            }
            SpacerH24Entry()
        }
    }
}

@Composable
internal fun GroupCard(content: @Composable () -> Unit) {
    AppCardEntry(
        modifier = SharedFillMaxWidth,
        shape = appExtraLargeShapeEntry(),
        containerColor = appSurfaceContainerLowColorEntry(),
    ) {
        AppColumnPaddingVertical6 { content() }
    }
}

@Composable
internal fun MenuRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    AppCenterRowEntry(
        modifier = SharedFillMaxWidth
            .semanticsEntry(mergeDescendants = true) {
                contentDescription = title + "。$subtitle"
            }
            .clickableEntry(role = SharedRoleButton) { onClick() }
            .thenEntry(SharedPaddingH18V14),
    ) {
        AppCenterBoxEntry(
            modifier = sharedThenClipEntry(SharedSize44, appLargeShapeEntry())
                .thenEntry(sharedBackgroundModifierEntry(
                    appSecondaryContainerColorEntry())),
        ) {
            AppIconEntry(
                icon,
                tint = appOnSecondaryContainerColorEntry()
            )
        }
        SpacerW16Entry()
        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
            AppTitleTextEntry(
                title,
                maxLines = 1,
                overflow = SharedOverflowEllipsis
            )
            AppBodyTextEntry(
                subtitle,
                color = appOnSurfaceVariantColorEntry(),
                maxLines = 2,
                overflow = SharedOverflowEllipsis
            )
        }
        AppIconEntry(
            IconMirroredKeyboardArrowRight,
            tint = appOnSurfaceVariantColorEntry()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SubTopBar(title: String, onBack: () -> Unit) {
    AppTopAppBarEntry(
        title = { AppBoldTextEntry(title) },
        navigationIcon = {
            AppIconButtonEntry( onClick = onBack) {
                AppDescribedIconEntry(IconMirroredArrowBack, contentDescription = "返回")
            }
        },
        windowInsets = appTopAppBarWindowInsetsEntry()
    )
}

/**
 * Offline packages: APKs already downloaded into the store cache.
 * List / size / install / delete / clean-all, all on real files.
 */
@Composable
private fun OfflineScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    // empty-go-home (v10.448.0):
    // empty-state button to the home
    // tab; before onBack so the
    // trailing lambda still binds it.
    onGoHome: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = appContextEntry()
    var tick by rememberZeroIntStateEntry()
    var confirmClean by rememberFalseStateEntry()
    // offline-delete-one-confirm
    // (v10.460.0): the single package
    // whose row delete is being
    // confirmed; null shows no dialog.
    var deleteOneTarget by
        rememberNullState<OfflinePackage>()
    // offline-partial-clean (v10.281.0): clear
    // only the not-finished packages, keep the
    // complete ones for offline install.
    var confirmCleanPartial by rememberFalseStateEntry()
    // offline-clean-installed (v10.297.0): clear
    // only complete packages whose app is already
    // installed, keep not-installed offline ones.
    var confirmCleanInstalled by rememberFalseStateEntry()
    // offline-clean-orphan (v10.337.0): clear
    // only complete packages whose app is no
    // longer in the catalog, keep catalog
    // packages and partials untouched.
    var confirmCleanOrphan by rememberFalseStateEntry()
    // offline-install-missing (v10.354.0):
    // install complete, in-catalog, not yet
    // installed packages one by one through
    // the system installer; returning with
    // the app still not installed stops the
    // queue instead of pushing the next one.
    var confirmInstallMissing by rememberFalseStateEntry()
    var installQueue by rememberEntry {
        mutableStateEntry<List<OfflinePackage>>(
            emptyListEntry()
        )
    }
    var installDoneCount by rememberZeroIntStateEntry()
    var note by rememberNullState<String>()
    // offline-verify-package (v10.391.0):
    // manual re-check of a cached package
    // against the catalog, same
    // Downloader.verify as downloads.
    var verifyingPath by rememberNullState<String>()
    var verifyResults by rememberEntry {
        mutableStateEntry<Map<String, String>>(
            hashMapEntry()
        )
    }
    val verifyScope = appCoroutineScopeEntry()
    @Suppress("UNUSED_EXPRESSION")
    tick
    // Slim (v5.1.0): the cache-dir scan used to re-run on
    // every recomposition (each download-progress tick);
    // cache it and only rescan after delete/clean, a
    // catalog change, or a newly finished download.
    // Default to fifteen packages with an expand toggle;
    // clean-all still clears every package, not just shown.
    // offline-sort (v10.308.0)
    var offlineSortMode by rememberSaveableZeroIntState()
    var offlineSortMenuOpen by rememberFalseStateEntry()
    var offlineExpanded by rememberSaveableFalseStateEntry(offlineSortMode)
    var offlineQuery by rememberSaveableEmptyStringStateEntry()
    // Slim (v6.7.0): the ready count and the active-id set
    // below were two uncached passes over the downloads on
    // every progress tick; one loop gathers both.
    var readyCount = 0
    val activeIdSet = hashSetEntry<String>(state.downloads.sizeEntry() * 2)
    for ((id, download) in state.downloads) {
        when (download) {
            is DownloadState.ReadyToInstall -> readyCount++
            is DownloadState.Downloading,
            SharedDownloadQueued,
            SharedDownloadVerifying,
            -> activeIdSet.addEntry(id)
            else -> Unit
        }
    }
    val packages = rememberEntry(tick, state.apps, readyCount) {
        OfflinePackages.list(context, state.apps)
    }
    val packagesFiltered = rememberEntry(packages, offlineQuery) {
        val q = offlineQuery.trimEntry()
        if (q.isEmptyEntry()) {
            packages
        } else {
            val out = arrayListEntry<OfflinePackage>(packages.sizeEntry())
            for (pkg in packages) {
                if ((pkg.app?.name ?: "").containsEntry(q, ignoreCase = true) ||
                    (pkg.app?.author ?: "").containsEntry(q, ignoreCase = true) ||
                    (pkg.app?.packageName ?: "").containsEntry(q, ignoreCase = true) ||
                    pkg.file.name.containsEntry(q, ignoreCase = true)
                ) {
                    out.addEntry(pkg)
                }
            }
            out
        }
    }
    // offline-sort (v10.308.0): order the filtered
    // list only; summary/clean counts stay on the
    // whole packages list. Stable sorts keep the
    // newest-first relative order on ties.
    val packagesSorted = rememberEntry(
        packagesFiltered, offlineSortMode,
    ) {
        when (offlineSortMode) {
            1 -> {
                val out = arrayListEntry<OfflinePackage>(
                    packagesFiltered.sizeEntry()
                )
                out.addAllEntry(packagesFiltered)
                out.sortByDescendingEntry {
                    it.sizeBytes
                }
                out
            }
            2 -> {
                val out = arrayListEntry<OfflinePackage>(
                    packagesFiltered.sizeEntry()
                )
                out.addAllEntry(packagesFiltered)
                out.sortByEntry {
                    (it.app?.name ?: it.file.name)
                        .lowercaseEntry()
                }
                out
            }
            else -> packagesFiltered
        }
    }
    val shownPackages = if (offlineExpanded) {
        packagesSorted
    } else {
        packagesSorted.takeCachedEntry(15)
    }
    val activeIds: Set<String> = activeIdSet
    var partialCount = 0
    var partialBytes = 0L
    for (pkg in packages) {
        if (pkg.partial && pkg.app?.id !in activeIds) {
            partialCount++
            partialBytes += pkg.sizeBytes
        }
    }
    // offline-clean-installed (v10.297.0)
    var installedPkgCount = 0
    var installedPkgBytes = 0L
    for (pkg in packages) {
        val pkgApp = pkg.app
        if (!pkg.partial && pkgApp != null &&
            pkgApp.id !in activeIds &&
            state.installedEntry(pkgApp) != null
        ) {
            installedPkgCount++
            installedPkgBytes += pkg.sizeBytes
        }
    }
    // offline-clean-orphan (v10.337.0)
    var orphanPkgCount = 0
    var orphanPkgBytes = 0L
    for (pkg in packages) {
        if (!pkg.partial && pkg.app == null) {
            orphanPkgCount++
            orphanPkgBytes += pkg.sizeBytes
        }
    }
    // offline-install-missing (v10.354.0):
    // one partition of the whole packages
    // list, same order as the list itself;
    // search/sort never change this batch.
    // Installable = complete + in catalog +
    // not installed + not downloading.
    // Already-installed, partial, orphan
    // and active packages are counted
    // separately and never queued; orphan
    // packages keep their per-row install.
    val installablePkgs =
        arrayListEntry<OfflinePackage>()
    var installSkipInstalled = 0
    var installSkipPartial = 0
    var installSkipOrphan = 0
    var installSkipActive = 0
    // offline-header-breakdown (v10.423.0):
    // per-kind bytes over the same mutually
    // exclusive partition, for the header
    // sentence; counts and batch unchanged.
    var installableBytes = 0L
    var installSkipInstalledBytes = 0L
    var installSkipPartialBytes = 0L
    var installSkipOrphanBytes = 0L
    var installSkipActiveBytes = 0L
    for (pkg in packages) {
        val pkgApp = pkg.app
        when {
            pkg.partial -> {
                installSkipPartial++
                installSkipPartialBytes += pkg.sizeBytes
            }
            pkgApp == null -> {
                installSkipOrphan++
                installSkipOrphanBytes += pkg.sizeBytes
            }
            pkgApp.id in activeIds -> {
                installSkipActive++
                installSkipActiveBytes += pkg.sizeBytes
            }
            state.installedEntry(pkgApp) != null -> {
                installSkipInstalled++
                installSkipInstalledBytes += pkg.sizeBytes
            }
            else -> {
                installablePkgs.addEntry(pkg)
                installableBytes += pkg.sizeBytes
            }
        }
    }
    var installLauncher:
        ActivityResultLauncher<Intent>? = null
    installLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        val current = installQueue.firstDirectOrNull()
        state.refreshInstalledEntry()
        tick++
        val currentApp = current?.app
        if (current == null || currentApp == null) {
            installQueue = emptyListEntry()
        } else if (
            state.installedEntry(currentApp) == null
        ) {
            // Cancelled or failed in the system
            // installer: stop here, the rest
            // stay untouched in the list.
            note = offlineInstallFeedbackText(
                installDoneCount,
                installQueue.sizeEntry(),
            )
            installQueue = emptyListEntry()
            hapticsDoubleClickEntry()
        } else {
            installDoneCount += 1
            val rest = installQueue.dropEntry(1)
            installQueue = rest
            val next = rest.firstDirectOrNull()
            if (next == null) {
                note = offlineInstallFeedbackText(
                    installDoneCount, 0,
                )
                hapticsDoubleClickEntry()
            } else {
                try {
                    installLauncher?.launch(
                        com.tuxunopen.android.data
                            .Downloader.installIntent(
                                context, next.file,
                            )
                    )
                } catch (e: Exception) {
                    note = offlineInstallFeedbackText(
                        installDoneCount,
                        rest.sizeEntry(),
                    )
                    installQueue = emptyListEntry()
                }
            }
        }
    }
    AppColumnFillMaxSize {
        SubTopBarEntry("离线安装包", onBack)
        if (packages.isEmptyEntry()) {
            EmptyStateEntry(
                icon = IconDownload,
                title = "缓存里还没有安装包",
                subtitle = (if (note != null) {
                    (note ?: "") + " "
                } else {
                    ""
                }) + "在商店里下载过的 App 安装包会留在这里，" +
                    "没网时也能直接装。去首页逛逛吧。",
                // empty-go-home (v10.448.0)
                actionLabel = emptyGoHomeButtonText(),
                onAction = {
                    hapticsTickEntry()
                    onGoHome()
                }
            )
        } else {
            AppPageList {
                itemEntry(key = "offline-summary", contentType = "offline-summary") {
                    val packagesBytes = rememberEntry(packages) {
                        // Perf (v6.65.0): sumOf lambda
                        // pass; add directly.
                        var total = 0L
                        for (pkg in packages) {
                            total += pkg.sizeBytes
                        }
                        total
                    }
                    GroupCard {
                        AppColumnPadding18 {
                            AppTitleBoldTextEntry(
                                "共 ${packages.sizeEntry()} 个安装包，占 " +
                                    com.tuxunopen.android.data
                                        .formatSize(
                                            // Slim (v6.11.0):
                                            // remembered below
                                            // via packagesBytes.
                                            packagesBytes,
                                        )
                            )
                            SpacerH6Entry()
                            AppBodyTextEntry(
                                offlineHeaderBreakdownText(
                                    installablePkgs.sizeEntry(),
                                    installableBytes,
                                    installSkipInstalled,
                                    installSkipInstalledBytes,
                                    installSkipPartial,
                                    installSkipPartialBytes,
                                    installSkipOrphan,
                                    installSkipOrphanBytes,
                                    installSkipActive,
                                    installSkipActiveBytes,
                                ),
                                color = appOnSurfaceVariantColorEntry()
                            )
                            if (note != null) {
                                SpacerH6Entry()
                                AppBodySemiBoldTextEntry(
                                    note ?: "",
                                    color = appPrimaryColorEntry()
                                )
                            }
                            SpacerH10Entry()
                            AppFlowRowSpaced8 {
                                AppOutlinedButtonEntry(
                                    onClick = { confirmClean = true },
                                ) {
                                    AppIconEntry(
                                        IconDelete
                                    )
                                    SpacerW8Entry()
                                    AppPlainTextEntry("全部清理")
                                }
                                if (partialCount > 0) {
                                    AppOutlinedButtonEntry(
                                        onClick = {
                                            confirmCleanPartial = true
                                        },
                                    ) {
                                        AppIconEntry(
                                            IconDelete
                                        )
                                        SpacerW8Entry()
                                        AppPlainTextEntry(
                                            "清理没下完的（" +
                                                partialCount + "）"
                                        )
                                    }
                                }
                                // offline-clean-installed
                                // (v10.297.0)
                                if (installedPkgCount > 0) {
                                    AppOutlinedButtonEntry(
                                        onClick = {
                                            confirmCleanInstalled =
                                                true
                                        },
                                    ) {
                                        AppIconEntry(
                                            IconDelete
                                        )
                                        SpacerW8Entry()
                                        AppPlainTextEntry(
                                            "清理已装好的（" +
                                                installedPkgCount +
                                                "）"
                                        )
                                    }
                                }
                                // offline-clean-orphan
                                // (v10.337.0)
                                if (orphanPkgCount > 0) {
                                    AppOutlinedButtonEntry(
                                        onClick = {
                                            confirmCleanOrphan =
                                                true
                                        },
                                    ) {
                                        AppIconEntry(
                                            IconDelete
                                        )
                                        SpacerW8Entry()
                                        AppPlainTextEntry(
                                            offlineOrphanButtonText(
                                                orphanPkgCount
                                            )
                                        )
                                    }
                                }
                                // offline-install-missing
                                // (v10.354.0)
                                if (installablePkgs
                                        .isNotEmptyEntry() &&
                                    installQueue
                                        .isEmptyEntry()
                                ) {
                                    AppButtonEntry(
                                        onClick = {
                                            confirmInstallMissing =
                                                true
                                        },
                                    ) {
                                        AppPlainTextEntry(
                                            offlineInstallButtonText(
                                                installablePkgs
                                                    .sizeEntry()
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                itemEntry(key = "offline-search", contentType = "offline-search") {
                    AppOutlinedTextFieldEntry(
                        value = offlineQuery,
                        onValueChange = {
                            offlineQuery = it.takeEntry(100)
                        },
                        modifier = SharedFillMaxWidth,
                        placeholder = {
                            AppPlainTextEntry("在安装包里搜名称、作者或包名")
                        },
                        leadingIcon = { AppIconEntry(IconSearch) },
                        trailingIcon = if (offlineQuery.isNotEmptyEntry()) {
                            {
                                AppIconButtonEntry(
                                    onClick = { offlineQuery = "" }
                                ) {
                                    AppDescribedIconEntry(
                                        IconClose,
                                        contentDescription = "清空搜索"
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = appExtraLargeShapeEntry()
                    )
                }
                itemEntry(key = "offline-sort", contentType = "offline-sort") {
                    AppCenterRowEntry(
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppBoxEntry(modifier = sharedWeightEntry(1f)) {
                            AppTextEntry(
                                "名单 · " + packagesFiltered.sizeEntry() + " 个",
                                style = appLabelLargeStyleEntry(),
                                color = appOnSurfaceVariantColorEntry(),
                                modifier = SharedPaddingH16V2
                            )
                        }
                        AppBoxEntry(modifier = SharedPaddingH16V2) {
                            TextButton(
                                onClick = { offlineSortMenuOpen = true },
                                shapes = appButtonShapesEntry(),
                                contentPadding = SharedButtonContentPadding,
                                colors = appTextButtonColorsEntry(),
                            ) {
                                AppPlainTextEntry(
                                    "排序：" + when (offlineSortMode) {
                                        1 -> "占空间最大"
                                        2 -> "名称"
                                        else -> "最近下载"
                                    }
                                )
                            }
                            DropdownMenu(
                                expanded = offlineSortMenuOpen,
                                onDismissRequest = { offlineSortMenuOpen = false },
                            ) {
                                DropdownMenuItem(
                                    text = { AppPlainTextEntry("最近下载") },
                                    leadingIcon = if (offlineSortMode == 0) {
                                        {
                                            AppIconEntry(
                                                IconCheckCircle,
                                                modifier = SharedSize16
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        offlineSortMode = 0
                                        offlineSortMenuOpen = false
                                        hapticsTickEntry()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { AppPlainTextEntry("占空间最大") },
                                    leadingIcon = if (offlineSortMode == 1) {
                                        {
                                            AppIconEntry(
                                                IconCheckCircle,
                                                modifier = SharedSize16
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        offlineSortMode = 1
                                        offlineSortMenuOpen = false
                                        hapticsTickEntry()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { AppPlainTextEntry("名称") },
                                    leadingIcon = if (offlineSortMode == 2) {
                                        {
                                            AppIconEntry(
                                                IconCheckCircle,
                                                modifier = SharedSize16
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        offlineSortMode = 2
                                        offlineSortMenuOpen = false
                                        hapticsTickEntry()
                                    },
                                )
                            }
                        }
                    }
                }
                if (offlineQuery.trimEntry().isNotEmptyEntry()) {
                    itemEntry(key = "offline-found", contentType = "offline-found") {
                        AppBodyTextEntry(
                            "找到 " + packagesFiltered.sizeEntry() + " 个",
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
                if (packagesFiltered.isEmptyEntry()) {
                    itemEntry(key = "offline-search-empty", contentType = "offline-search-empty") {
                        EmptyStateEntry(
                            icon = IconSearchOff,
                            title = "没搜到安装包",
                            subtitle = "换个词试试，或者清空搜索看全部安装包。",
                            actionLabel = "清空搜索",
                            onAction = { offlineQuery = "" }
                        )
                    }
                }
                if (packagesFiltered.sizeEntry() > 15) {
                    itemEntry(key = "offline-expand-top", contentType = "offline-expand-top") {
                        AppTextButtonEntry(
                            onClick = {
                                offlineExpanded = !offlineExpanded
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (offlineExpanded) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 ${packagesFiltered.sizeEntry()} 个"
                                }
                            )
                        }
                    }
                }
                itemsEntry(shownPackages, key = { it.file.absolutePathEntry() }, contentType = { "app" }) { pkg ->
                    val isActive = pkg.app?.id in activeIds
                    AppCardEntry(
                        modifier = sharedFillAnimateItem(),
                        shape = appLargeShapeEntry(),
                        containerColor = appSurfaceContainerLowColorEntry(),
                    ) {
                        AppColumnPadding16 {
                            AppCenterRowEntry(
                            ) {
                                if (pkg.app != null) {
                                    AppIconEntry(pkg.app, size = 48)
                                } else {
                                    AppIconEntry(
                                        IconApps,
                                        tint = appPrimaryColorEntry(),
                                        modifier = SharedSize48
                                    )
                                }
                                SpacerW14Entry()
                                AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                    AppTitleSemiBoldTextEntry(
                                        text = pkg.app?.name
                                            ?: pkg.file.name,
                                        maxLines = 1,
                                        overflow = SharedOverflowEllipsis
                                    )
                                    AppBodyTextEntry(
                                        text = listOfEntry(
                                            pkg.versionLabel
                                                .ifBlankDirect { "版本未知" },
                                            com.tuxunopen.android.data
                                                .formatSize(
                                                    pkg.sizeBytes,
                                                ),
                                            com.tuxunopen.android.data
                                                .formatDateTime(
                                                    pkg.modifiedMillis,
                                                ),
                                        ).joinEntry(" · ") +
                                            if (pkg.partial) {
                                                " · 没下完"
                                            } else {
                                                ""
                                            } +
                                            if (isActive) {
                                                " · 正在下载"
                                            } else {
                                                ""
                                            },
                                        color = appOnSurfaceVariantColorEntry(),
                                        maxLines = 2,
                                        overflow = SharedOverflowEllipsis
                                    )
                                }
                            }
                            SpacerH10Entry()
                            // FlowRow (v2.8.0 squeeze audit):
                            // three buttons wrap instead of
                            // squeezing each other on narrow
                            // screens / large fonts.
                            AppFlowRowSpaced8 {
                                if (!pkg.partial) {
                                    AppButtonEntry(
                                        onClick = {
                                            if (!com.tuxunopen.android
                                                    .data.Downloader
                                                    .canInstall(context)
                                            ) {
                                                note = "还没允许 " +
                                                    "TuxunOpen 安装应用，" +
                                                    "去系统设置里允许后" +
                                                    "再回来装。"
                                                try {
                                                    context.safeStartActivityEntry(
                                                        intentEntry(
                                                            android.provider
                                                                .Settings
                                                                .ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                                            uriParseEntry(
                                                                "package:" +
                                                                    context
                                                                        .packageName,
                                                            ),
                                                        ).addFlagsEntry(
                                                            Intent
                                                                .FLAG_ACTIVITY_NEW_TASK,
                                                        )
                                                    )
                                                } catch (_: Exception) {
                                                    // v3.1.0 external
                                                    // audit: never
                                                    // stay silent
                                                    // when the
                                                    // settings jump
                                                    // failed.
                                                    note = "还没允许 " +
                                                        "TuxunOpen 安装" +
                                                        "应用，系统设置" +
                                                        "也没打开。请到" +
                                                        "系统设置里允许" +
                                                        " TuxunOpen " +
                                                        "安装应用，再回" +
                                                        "来装。"
                                                }
                                            } else {
                                                try {
                                                    context.safeStartActivityEntry(
                                                        com.tuxunopen
                                                            .android.data
                                                            .Downloader
                                                            .installIntent(
                                                                context,
                                                                pkg.file,
                                                            )
                                                    )
                                                } catch (e: Exception) {
                                                    note = "调起安装失败：" +
                                                        (e.messageEntry() ?: "")
                                                }
                                            }
                                        },
                                    ) { AppPlainTextEntry("安装这个包") }
                                }
                                if (pkg.app != null) {
                                    AppOutlinedButtonEntry(
                                        onClick = { onApp(pkg.app) },
                                    ) { AppPlainTextEntry("看详情") }
                                }
                                // offline-share-package
                                // (v10.312.0)
                                if (!pkg.partial) {
                                    AppOutlinedButtonEntry(
                                        onClick = {
                                            try {
                                                val uri =
                                                    FileProvider
                                                        .getUriForFile(
                                                            context,
                                                            context
                                                                .packageName +
                                                                ".fileprovider",
                                                            pkg.file,
                                                        )
                                                val intent =
                                                    sendIntentEntry()
                                                        .applyEntry {
                                                            type =
                                                                "application/vnd.android.package-archive"
                                                            putExtra(
                                                                Intent
                                                                    .EXTRA_STREAM,
                                                                uri,
                                                            )
                                                            addFlags(
                                                                SharedIntentFlagGrantRead
                                                            )
                                                        }
                                                context
                                                    .safeStartActivityEntry(
                                                        createChooserEntry(
                                                            intent,
                                                            "分享 " +
                                                                (pkg.app
                                                                    ?.name
                                                                    ?: pkg
                                                                        .file
                                                                        .name) +
                                                                " 安装包",
                                                        )
                                                    )
                                            } catch (_: Exception) {
                                                note =
                                                    "分享这个包失败，" +
                                                        "文件可能刚被清掉，" +
                                                        "重新下载后再试。"
                                            }
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppIconEntry(
                                            IconShare
                                        )
                                        SpacerW6Entry()
                                        AppPlainTextEntry("分享这个包")
                                    }
                                }
                                // offline-verify-package
                                // (v10.391.0): only a
                                // complete, in-catalog,
                                // not-downloading package
                                // has a catalog reference
                                // to verify against.
                                if (!pkg.partial &&
                                    pkg.app != null &&
                                    !isActive
                                ) {
                                    val verifyApp = pkg.app
                                    val verifyPath =
                                        pkg.file
                                            .absolutePathEntry()
                                    val verifyBusy =
                                        verifyingPath ==
                                            verifyPath
                                    AppOutlinedButtonEntry(
                                        onClick = {
                                            verifyingPath =
                                                verifyPath
                                            verifyScope
                                                .launchIoEntry {
                                                    val result =
                                                        try {
                                                            val problem =
                                                                com.tuxunopen.android.data.Downloader.verify(
                                                                    context,
                                                                    verifyApp,
                                                                    pkg.file,
                                                                )
                                                            if (problem == null) {
                                                                offlineVerifyOkText(
                                                                    !verifyApp.digest.isNullOrBlankEntry()
                                                                )
                                                            } else {
                                                                offlineVerifyProblemText(
                                                                    problem
                                                                )
                                                            }
                                                        } catch (_: Exception) {
                                                            offlineVerifyErrorText()
                                                        }
                                                    val next =
                                                        hashMapEntry(
                                                            verifyResults
                                                        )
                                                    next[verifyPath] =
                                                        result
                                                    verifyResults =
                                                        next
                                                    verifyingPath =
                                                        null
                                                }
                                            hapticsTickEntry()
                                        },
                                        enabled = verifyingPath == null,
                                        borderEnabled = verifyingPath == null,
                                    ) {
                                        if (verifyBusy) {
                                            AppLoading20Entry()
                                            SpacerW6Entry()
                                            AppPlainTextEntry(
                                                offlineVerifyBusyText()
                                            )
                                        } else {
                                            AppIconEntry(
                                                IconVerifiedUser
                                            )
                                            SpacerW6Entry()
                                            AppPlainTextEntry(
                                                offlineVerifyButtonText()
                                            )
                                        }
                                    }
                                }
                                AppOutlinedButtonEntry(
                                    onClick = {
                                        // offline-delete-
                                        // one-confirm
                                        // (v10.460.0):
                                        // ask first, like
                                        // every batch
                                        // clean on this
                                        // page.
                                        deleteOneTarget =
                                            pkg
                                        hapticsTickEntry()
                                    },
                                    enabled = !isActive, borderEnabled = !isActive,
                                ) {
                                    AppIconEntry(
                                        IconDelete
                                    )
                                    SpacerW6Entry()
                                    AppPlainTextEntry("删除")
                                }
                            }
                            // offline-verify-package
                            // (v10.391.0) result line
                            val verifyResult =
                                verifyResults[
                                    pkg.file
                                        .absolutePathEntry()
                                ]
                            if (verifyResult != null) {
                                SpacerH10Entry()
                                AppBodyTextEntry(
                                    verifyResult,
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                        }
                    }
                }
                if (packagesFiltered.sizeEntry() > 15) {
                    itemEntry(key = "offline-toggle", contentType = "offline-toggle") {
                        AppTextButtonEntry(
                            onClick = {
                                offlineExpanded = !offlineExpanded
                                hapticsTickEntry()
                            },
                        ) {
                            AppIconEntry(
                                if (offlineExpanded) {
                                    IconExpandLess
                                } else {
                                    IconExpandMore
                                },
                                modifier = SharedSize18
                            )
                            SpacerW6Entry()
                            AppPlainTextEntry(
                                if (offlineExpanded) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 ${packagesFiltered.sizeEntry()} 个"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
    // offline-delete-one-confirm
    // (v10.460.0): one package, named
    // with its version and size; the
    // feedback reports what the delete
    // really did and survives into the
    // empty state via the note line.
    val deleteTarget = deleteOneTarget
    if (deleteTarget != null) {
        val deleteName = deleteTarget.app?.name
            ?: deleteTarget.file.name
        AppAlertDialogEntry(
            onDismissRequest = {
                deleteOneTarget = null
            },
            title = {
                AppPlainTextEntry(
                    offlineDeleteOneTitleText()
                )
            },
            text = {
                AppPlainTextEntry(
                    offlineDeleteOneDialogText(
                        deleteName,
                        deleteTarget.versionLabel,
                        deleteTarget.sizeBytes,
                        deleteTarget.partial,
                        deleteTarget.app != null,
                    )
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        val result = when {
                            !deleteTarget.file
                                .exists() -> 0
                            deleteTarget.file
                                .deleteEntry() -> 1
                            else -> -1
                        }
                        note =
                            offlineDeleteOneFeedbackText(
                                deleteName,
                                result,
                                deleteTarget.sizeBytes,
                            )
                        deleteOneTarget = null
                        tick++
                        hapticsTickEntry()
                    },
                ) { AppPlainTextEntry("删除") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        deleteOneTarget = null
                    },
                ) { AppPlainTextEntry("先留着") }
            }
        )
    }
    if (confirmClean) {
        AppAlertDialogEntry(
            onDismissRequest = { confirmClean = false },
            title = { AppPlainTextEntry("全部清理？") },
            text = {
                AppPlainTextEntry(
                    "会删掉缓存里的 ${packages.sizeEntry()} 个安装包" +
                        "（正在下载的不会动）。已经装好的 App 不受影响，" +
                        "以后想装要重新下载。"
                )
            },
            confirmButton = {
                AppTextButtonEntry( onClick = {
                    var freed = 0L
                    var kept = 0
                    for (pkg in packages) {
                        if (pkg.app?.id in activeIds) {
                            kept++
                        } else {
                            freed += pkg.sizeBytes
                            pkg.file.deleteEntry()
                        }
                    }
                    note = "已清理 " +
                        com.tuxunopen.android.data.formatSize(freed) +
                        if (kept > 0) {
                            "，正在下载的 $kept 个没动"
                        } else {
                            ""
                        }
                    confirmClean = false
                    tick++
                    hapticsDoubleClickEntry()
                }) { AppPlainTextEntry("清理") }
            },
            dismissButton = {
                AppTextButtonEntry( onClick = { confirmClean = false }) {
                    AppPlainTextEntry("先不")
                }
            }
        )
    }
    if (confirmCleanPartial) {
        AppAlertDialogEntry(
            onDismissRequest = { confirmCleanPartial = false },
            title = { AppPlainTextEntry("清理没下完的？") },
            text = {
                AppPlainTextEntry(
                    "会删掉 " + partialCount +
                        " 个没下完的安装包，占 " +
                        com.tuxunopen.android.data
                            .formatSize(partialBytes) +
                        "。下完整的包一个不动，" +
                        "已经装好的 App 不受影响，" +
                        "正在下载的也不会动。"
                )
            },
            confirmButton = {
                AppTextButtonEntry( onClick = {
                    var freed = 0L
                    var removed = 0
                    for (pkg in packages) {
                        if (pkg.partial &&
                            pkg.app?.id !in activeIds
                        ) {
                            freed += pkg.sizeBytes
                            pkg.file.deleteEntry()
                            removed++
                        }
                    }
                    note = "已清理没下完的 " + removed +
                        " 个，腾出 " +
                        com.tuxunopen.android.data
                            .formatSize(freed)
                    confirmCleanPartial = false
                    tick++
                    hapticsDoubleClickEntry()
                }) { AppPlainTextEntry("清理") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = { confirmCleanPartial = false }
                ) {
                    AppPlainTextEntry("先不")
                }
            }
        )
    }
    // offline-clean-installed (v10.297.0)
    if (confirmCleanInstalled) {
        AppAlertDialogEntry(
            onDismissRequest = {
                confirmCleanInstalled = false
            },
            title = {
                AppPlainTextEntry("清理已装好的？")
            },
            text = {
                AppPlainTextEntry(
                    "会删掉 " + installedPkgCount +
                        " 个已经装好的 App 的安装包，占 " +
                        com.tuxunopen.android.data
                            .formatSize(installedPkgBytes) +
                        "。还没装的离线包和没下完的包" +
                        "一个不动，已经装好的 App 不受" +
                        "影响，正在下载的也不会动；" +
                        "以后想重装要重新下载。"
                )
            },
            confirmButton = {
                AppTextButtonEntry( onClick = {
                    var freed = 0L
                    var removed = 0
                    for (pkg in packages) {
                        val pkgApp = pkg.app
                        if (!pkg.partial &&
                            pkgApp != null &&
                            pkgApp.id !in activeIds &&
                            state.installedEntry(pkgApp) !=
                                null
                        ) {
                            freed += pkg.sizeBytes
                            pkg.file.deleteEntry()
                            removed++
                        }
                    }
                    note = "已清理已装好的 " + removed +
                        " 个，腾出 " +
                        com.tuxunopen.android.data
                            .formatSize(freed)
                    confirmCleanInstalled = false
                    tick++
                    hapticsDoubleClickEntry()
                }) { AppPlainTextEntry("清理") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmCleanInstalled = false
                    }
                ) {
                    AppPlainTextEntry("先不")
                }
            }
        )
    }
    // offline-clean-orphan (v10.337.0)
    if (confirmCleanOrphan) {
        AppAlertDialogEntry(
            onDismissRequest = {
                confirmCleanOrphan = false
            },
            title = {
                AppPlainTextEntry("清理目录里找不到的？")
            },
            text = {
                AppPlainTextEntry(
                    offlineOrphanDialogText(
                        orphanPkgCount,
                        orphanPkgBytes,
                    )
                )
            },
            confirmButton = {
                AppTextButtonEntry( onClick = {
                    var freed = 0L
                    var removed = 0
                    var failed = 0
                    for (pkg in packages) {
                        if (!pkg.partial &&
                            pkg.app == null
                        ) {
                            if (pkg.file
                                    .deleteEntry()
                            ) {
                                freed += pkg.sizeBytes
                                removed++
                            } else {
                                failed++
                            }
                        }
                    }
                    note = offlineOrphanFeedbackText(
                        removed, freed, failed,
                    )
                    confirmCleanOrphan = false
                    tick++
                    hapticsDoubleClickEntry()
                }) { AppPlainTextEntry("清理") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmCleanOrphan = false
                    }
                ) {
                    AppPlainTextEntry("先不")
                }
            }
        )
    }
    // offline-install-missing (v10.354.0)
    if (confirmInstallMissing) {
        AppAlertDialogEntry(
            onDismissRequest = {
                confirmInstallMissing = false
            },
            title = {
                AppPlainTextEntry("逐个安装还没装的？")
            },
            text = {
                AppPlainTextEntry(
                    offlineInstallConfirmText(
                        installablePkgs.sizeEntry(),
                        installSkipInstalled,
                        installSkipPartial,
                        installSkipOrphan,
                        installSkipActive,
                    )
                )
            },
            confirmButton = {
                AppTextButtonEntry( onClick = {
                    confirmInstallMissing = false
                    if (!com.tuxunopen.android.data
                            .Downloader
                            .canInstall(context)
                    ) {
                        note = "还没允许 " +
                            "TuxunOpen 安装应用，" +
                            "去系统设置里允许后" +
                            "再回来装。"
                        try {
                            context.safeStartActivityEntry(
                                intentEntry(
                                    android.provider
                                        .Settings
                                        .ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    uriParseEntry(
                                        "package:" +
                                            context
                                                .packageName,
                                    ),
                                ).addFlagsEntry(
                                    Intent
                                        .FLAG_ACTIVITY_NEW_TASK,
                                )
                            )
                        } catch (_: Exception) {
                            note = "还没允许 " +
                                "TuxunOpen 安装" +
                                "应用，系统设置" +
                                "也没打开。请到" +
                                "系统设置里允许" +
                                " TuxunOpen " +
                                "安装应用，再回" +
                                "来装。"
                        }
                    } else {
                        val first =
                            installablePkgs
                                .firstDirectOrNull()
                        if (first != null) {
                            installQueue =
                                installablePkgs
                            installDoneCount = 0
                            try {
                                installLauncher?.launch(
                                    com.tuxunopen
                                        .android.data
                                        .Downloader
                                        .installIntent(
                                            context,
                                            first.file,
                                        )
                                )
                            } catch (e: Exception) {
                                note =
                                    offlineInstallFeedbackText(
                                        0,
                                        installablePkgs
                                            .sizeEntry(),
                                    )
                                installQueue =
                                    emptyListEntry()
                            }
                        }
                    }
                }) { AppPlainTextEntry("开始安装") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmInstallMissing = false
                    }
                ) {
                    AppPlainTextEntry("先不")
                }
            }
        )
    }
}

/** Newly-added catalog log, from local snapshot comparison. */
@Composable
private fun NewlyScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    // Slim (v5.1.0): the log only grows as the crawler
    // finds new apps; default to the newest fifteen with
    // an expand toggle, app lookup via an id index.
    var newlyExpanded by rememberSaveableFalseStateEntry()
    // newly-search (v10.277.0): filter the same
    // newest-first log by app name / author;
    // entries no longer in the catalog match by
    // the name recorded in the log.
    var newlyQuery by rememberSaveableEmptyStringStateEntry()
    var newlyDownloadableOnly by
        rememberSaveableFalseStateEntry()
    // newly-download-page-missing (v10.327.0)
    var confirmNewlyDownload by
        rememberSaveableFalseStateEntry()
    // newly-favorite-page-missing (v10.357.0)
    var confirmNewlyFavorite by
        rememberSaveableFalseStateEntry()
    var newlyFavoriteFeedback by
        rememberNullState<String>()
    // newly-remove-one (v10.456.0)
    var newlyRemoveFeedback by
        rememberNullState<String>()
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appById = state.appsByIdEntry()
    val filteredNewly = rememberEntry(
        state.newlyAddedLog, newlyQuery, appById,
    ) {
        val q = newlyQuery.trimEntry()
        if (q.isEmptyEntry()) {
            state.newlyAddedLog
        } else {
            val out = arrayListEntry<NewlyAddedEntry>(
                state.newlyAddedLog.sizeEntry()
            )
            for (entry in state.newlyAddedLog) {
                val app = appById[entry.appId]
                if (entry.appName.containsEntry(q, ignoreCase = true) ||
                    (app != null &&
                        (app.name.containsEntry(q, ignoreCase = true) ||
                            app.author.containsEntry(q, ignoreCase = true)))
                ) {
                    out.addEntry(entry)
                }
            }
            out
        }
    }
    val downloadableNewly = rememberEntry(
        state.newlyAddedLog, appById,
        state.installedTick,
    ) {
        val out = arrayListEntry<NewlyAddedEntry>(
            state.newlyAddedLog.sizeEntry()
        )
        for (entry in state.newlyAddedLog) {
            val app = appById[entry.appId]
            if (app != null && !app.isExternal &&
                state.installedEntry(app) == null
            ) {
                out.addEntry(entry)
            }
        }
        out
    }
    val visibleNewly = if (!newlyDownloadableOnly) {
        filteredNewly
    } else if (newlyQuery.trimEntry().isEmptyEntry()) {
        downloadableNewly
    } else {
        val q = newlyQuery.trimEntry()
        val out = arrayListEntry<NewlyAddedEntry>(
            downloadableNewly.sizeEntry()
        )
        for (entry in downloadableNewly) {
            val app = appById[entry.appId]
            if (entry.appName.containsEntry(
                    q, ignoreCase = true
                ) ||
                (app != null &&
                    (app.name.containsEntry(
                        q, ignoreCase = true
                    ) ||
                        app.author.containsEntry(
                            q, ignoreCase = true
                        )))
            ) {
                out.addEntry(entry)
            }
        }
        out
    }
    val shownNewly = if (newlyExpanded ||
        newlyDownloadableOnly
    ) {
        visibleNewly
    } else {
        visibleNewly.takeCachedEntry(15)
    }
    // newly-download-page-missing (v10.327.0):
    // whole shown page batch download, same
    // missing test as search/category/
    // favorites (in-store, not installed, not
    // already queued/downloading/verifying/
    // ready); the log may record one app
    // twice, dedupe by id so it queues and
    // counts once. Active is the mutually
    // exclusive remainder of this page.
    val newlyPageLists = rememberEntry(
        shownNewly, appById, state.installedTick,
        state.downloads,
    ) {
        val missing = arrayListEntry<CatalogApp>(
            shownNewly.sizeEntry()
        )
        val seen = linkedHashSetEntry<String>(
            shownNewly.sizeEntry() * 2
        )
        var active = 0
        var bytes = 0L
        for (entry in shownNewly) {
            val app = appById[entry.appId] ?: continue
            if (!seen.addEntry(app.id)) continue
            if (app.isExternal ||
                state.installedEntry(app) != null
            ) {
                continue
            }
            val dl = state.downloads[app.id]
            if (dl == null ||
                dl == SharedDownloadIdle ||
                dl is DownloadState.Failed
            ) {
                missing.addEntry(app)
                bytes += app.apkSize
            } else {
                active++
            }
        }
        tripleEntry(missing, active, bytes)
    }
    val newlyPageMissing = newlyPageLists.firstEntry()
    val newlyPageActive = newlyPageLists.secondEntry()
    val newlyPageMissingBytes = newlyPageLists.third
    // newly-favorite-page-missing (v10.357.0):
    // same shown page, deduped by app id;
    // external apps are favorited only,
    // never downloaded from here.
    val newlyFavMissingIds =
        hashSetEntry<String>(
            shownNewly.sizeEntry() * 2 + 2
        )
    var newlyFavAlready = 0
    var newlyFavGone = 0
    val newlyFavSeen =
        linkedHashSetEntry<String>(
            shownNewly.sizeEntry() * 2 + 2
        )
    for (entry in shownNewly) {
        if (!newlyFavSeen.addEntry(entry.appId)) {
            continue
        }
        val favApp = appById[entry.appId]
        if (favApp == null) {
            newlyFavGone++
        } else if (favApp.id in state.favorites) {
            newlyFavAlready++
        } else {
            newlyFavMissingIds.addEntry(favApp.id)
        }
    }
    if (confirmNewlyDownload) {
        val newlyContext = appContextEntry()
        AppAlertDialogEntry(
            onDismissRequest = {
                confirmNewlyDownload = false
            },
            title = {
                AppPlainTextEntry(
                    "下载这一页还没装的？"
                )
            },
            text = {
                AppPlainTextEntry(
                    newlyDownloadConfirmText(
                        newlyPageMissing.sizeEntry(),
                        formatSizeEntry(
                            newlyPageMissingBytes
                        ),
                        newlyPageActive,
                    )
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        val targets = newlyPageMissing
                        for (app in targets) {
                            state.downloadEntry(app)
                        }
                        toastMakeTextEntry(
                            newlyContext,
                            newlyDownloadQueuedText(
                                targets.sizeEntry(),
                                newlyPageActive,
                            ),
                            SharedToastLengthShort,
                        ).showEntry()
                        confirmNewlyDownload = false
                        hapticsTickEntry()
                    },
                ) {
                    AppPlainTextEntry(
                        newlyDownloadConfirmButtonText(
                            newlyPageMissing.sizeEntry()
                        )
                    )
                }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmNewlyDownload = false
                    },
                ) { AppPlainTextEntry("先不") }
            }
        )
    }
    if (confirmNewlyFavorite) {
        AppAlertDialogEntry(
            onDismissRequest = {
                confirmNewlyFavorite = false
            },
            title = {
                AppPlainTextEntry(
                    "收藏这一页新收录？"
                )
            },
            text = {
                AppPlainTextEntry(
                    newlyFavoriteConfirmText(
                        newlyFavMissingIds.sizeEntry(),
                        newlyFavAlready,
                        newlyFavGone,
                    )
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        confirmNewlyFavorite = false
                        val added =
                            state.importFavoritesEntry(
                                newlyFavMissingIds
                            )
                        newlyFavoriteFeedback =
                            newlyFavoriteFeedbackText(
                                added
                            )
                        hapticsTickEntry()
                    },
                ) {
                    AppPlainTextEntry("收藏")
                }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmNewlyFavorite = false
                    },
                ) { AppPlainTextEntry("先不") }
            }
        )
    }
    AppColumnFillMaxSize {
        SubTopBarEntry("新收录日志", onBack)
        if (state.newlyAddedLog.isEmptyEntry()) {
            // newly-remove-one (v10.456.0):
            // removing the last row lands
            // here; keep its feedback on
            // screen above the empty state.
            if (newlyRemoveFeedback != null) {
                AppBodySemiBoldTextEntry(
                    newlyRemoveFeedback ?: "",
                    color = appPrimaryColorEntry(),
                    modifier = SharedPaddingH18V12
                )
            }
            EmptyStateEntry(
                icon = IconNewReleases,
                title = "还没有新收录记录",
                subtitle = "目录下次新增 App 时会记在这里。" +
                    "第一次打开只记下现有目录，不把老 App 算成新收录。"
            )
        } else {
            AppPageList {
                // newly-log-cap-300 (v10.503.0):
                // header counts every remembered
                // row (search / downloadable-only
                // never shrink it) and states the
                // 300 cap; gone rows are counted
                // from the same log against the
                // catalog index, and an unloaded
                // catalog reports no gone count.
                itemEntry(key = "newly-header", contentType = "newly-header") {
                    var newlyGone = 0
                    if (state.apps.isNotEmptyEntry()) {
                        for (entry in state.newlyAddedLog) {
                            if (appById[entry.appId] == null) {
                                newlyGone++
                            }
                        }
                    }
                    AppBodyTextEntry(
                        newlyLogHeaderText(
                            state.newlyAddedLog.sizeEntry(),
                            newlyGone,
                            state.apps.isNotEmptyEntry(),
                        ),
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
                itemEntry(key = "newly-downloadable-only", contentType = "newly-search") {
                    AppOutlinedTextFieldEntry(
                        value = newlyQuery,
                        onValueChange = {
                            newlyQuery = it.takeEntry(100)
                        },
                        modifier = SharedFillMaxWidth,
                        placeholder = {
                            AppPlainTextEntry("在新收录里搜名称或作者")
                        },
                        leadingIcon = { AppIconEntry(IconSearch) },
                        trailingIcon = if (newlyQuery.isNotEmptyEntry()) {
                            {
                                AppIconButtonEntry(
                                    onClick = {
                                        newlyQuery = ""
                                        hapticsTickEntry()
                                    }
                                ) {
                                    AppDescribedIconEntry(
                                        IconClose,
                                        contentDescription = "清空搜索"
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = appExtraLargeShapeEntry()
                    )
                }
                if (downloadableNewly.isNotEmptyEntry() ||
                    newlyDownloadableOnly
                ) {
                    itemEntry(key = "newly-downloadable-toggle", contentType = "newly-downloadable-toggle") {
                        if (newlyDownloadableOnly) {
                            AppButtonEntry(
                                onClick = {
                                    newlyDownloadableOnly = false
                                    hapticsTickEntry()
                                },
                                modifier = SharedFillMaxWidth,
                            ) {
                                AppIconEntry(IconDownload)
                                SpacerW8Entry()
                                AppPlainTextEntry("看全部新收录")
                            }
                        } else {
                            AppOutlinedButtonEntry(
                                onClick = {
                                    newlyDownloadableOnly = true
                                    hapticsTickEntry()
                                },
                                modifier = SharedFillMaxWidth,
                            ) {
                                AppIconEntry(IconDownload)
                                SpacerW8Entry()
                                AppPlainTextEntry(
                                    "只看还能下载的（" +
                                        downloadableNewly
                                            .sizeEntry() + "）"
                                )
                            }
                        }
                    }
                }
                // newly-download-page-missing
                // (v10.327.0): summary + whole-page
                // batch button under the
                // downloadable-only toggle; the
                // numbers follow shownNewly, so
                // search/expand/filter all count
                // the page actually on screen.
                if (newlyPageMissing.isNotEmptyEntry() ||
                    newlyPageActive > 0
                ) {
                    itemEntry(key = "newly-download-page-missing", contentType = "newly-download-page-missing") {
                        AppColumnEntry(
                            modifier = SharedFillMaxWidth
                        ) {
                            AppBodyTextEntry(
                                newlyDownloadSummaryText(
                                    newlyPageMissing
                                        .sizeEntry() +
                                        newlyPageActive,
                                    newlyPageActive,
                                ),
                                color = appOnSurfaceVariantColorEntry()
                            )
                            SpacerH8Entry()
                            AppButtonEntry(
                                onClick = {
                                    confirmNewlyDownload = true
                                    hapticsTickEntry()
                                },
                                enabled =
                                    newlyPageMissing
                                        .isNotEmptyEntry(),
                                modifier = SharedFillMaxWidth,
                            ) {
                                AppIconEntry(IconDownload)
                                SpacerW8Entry()
                                AppPlainTextEntry(
                                    newlyDownloadButtonText(
                                        newlyPageMissing
                                            .sizeEntry()
                                    )
                                )
                            }
                        }
                    }
                }
                // newly-favorite-page-missing
                // (v10.357.0)
                if (newlyFavMissingIds.isNotEmptyEntry()) {
                    itemEntry(key = "newly-favorite-page-missing", contentType = "newly-favorite") {
                        AppButtonEntry(
                            onClick = {
                                confirmNewlyFavorite = true
                                hapticsTickEntry()
                            },
                            modifier = SharedFillMaxWidth,
                        ) {
                            AppIconEntry(IconFavorite)
                            SpacerW8Entry()
                            AppPlainTextEntry(
                                newlyFavoriteButtonText(
                                    newlyFavMissingIds
                                        .sizeEntry()
                                )
                            )
                        }
                    }
                }
                if (newlyFavoriteFeedback != null) {
                    itemEntry(key = "newly-favorite-feedback", contentType = "newly-favorite") {
                        AppBodySemiBoldTextEntry(
                            newlyFavoriteFeedback ?: "",
                            color = appPrimaryColorEntry(),
                        )
                    }
                }
                // newly-remove-one (v10.456.0)
                if (newlyRemoveFeedback != null) {
                    itemEntry(key = "newly-remove-feedback", contentType = "newly-remove") {
                        AppBodySemiBoldTextEntry(
                            newlyRemoveFeedback ?: "",
                            color = appPrimaryColorEntry(),
                        )
                    }
                }
                if (newlyQuery.trimEntry().isNotEmptyEntry()) {
                    itemEntry(key = "newly-found", contentType = "newly-found") {
                        AppBodyTextEntry(
                            "找到 " + visibleNewly.sizeEntry() + " 条",
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
                if (visibleNewly.isEmptyEntry()) {
                    itemEntry(key = "newly-search-empty", contentType = "newly-search-empty") {
                        EmptyStateEntry(
                            icon = IconSearchOff,
                            title = if (newlyDownloadableOnly &&
                                newlyQuery.trimEntry()
                                    .isEmptyEntry()
                            ) {
                                "新收录的都装好了"
                            } else if (newlyDownloadableOnly) {
                                "还能下载的里没搜到"
                            } else {
                                "没搜到新收录"
                            },
                            subtitle = if (newlyDownloadableOnly) {
                                "点下面看全部新收录，已装的和外链的都在里面。"
                            } else {
                                "换个词试试，或者清空搜索看全部新收录。"
                            },
                            actionLabel = if (newlyDownloadableOnly) {
                                "看全部新收录"
                            } else {
                                "清空搜索"
                            },
                            onAction = {
                                newlyDownloadableOnly = false
                                newlyQuery = ""
                            }
                        )
                    }
                }
                // v6.27.0: same app logged twice at the same
                // millisecond (restore/re-add) would collide;
                // index joins the key.
                itemsIndexedEntry(
                    shownNewly,
                    key = { index, entry ->
                        entry.timeMillis.toStringEntry() + "-" +
                            entry.appId + "-$index"
                    },
                    contentType = { _, _ -> "app" },
                ) { _, entry ->
                    val app = appById[entry.appId]
                    if (app != null) {
                        AppColumnEntry(modifier = sharedAnimateItem()) {
                            AppRowEntry(
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                installed = state.installedEntry(app),
                                download = state.downloads[app.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = {
                                    state.cancelDownloadEntry(app)
                                }
                            )
                            AppSmallTextEntry(
                                text = "新收录于 " + formatDateTimeEntry(
                                    entry.timeMillis,
                                ),
                                color = appPrimaryColorEntry(),
                                modifier = SharedPaddingStart8Top4
                            )
                            // newly-remove-one
                            // (v10.456.0): only
                            // this log row goes;
                            // download, favorite
                            // and installed state
                            // all stay.
                            AppTextButtonEntry(
                                onClick = {
                                    val remaining =
                                        state.removeNewlyAddedEntry(
                                            entry
                                        )
                                    newlyRemoveFeedback =
                                        newlyRemoveFeedbackText(
                                            app.name,
                                            remaining,
                                        )
                                },
                            ) {
                                AppPlainTextEntry(
                                    newlyRemoveButtonText()
                                )
                            }
                        }
                    } else {
                        GroupCard {
                            AppColumnPadding18 {
                                AppTitleSemiBoldTextEntry(
                                    entry.appName,
                                    maxLines = 1,
                                    overflow = SharedOverflowEllipsis
                                )
                                AppBodyTextEntry(
                                    "新收录于 " + formatDateTimeEntry(
                                        entry.timeMillis,
                                    ) + "，现在目录里已经没有它了。",
                                    color = appOnSurfaceVariantColorEntry()
                                )
                                // newly-remove-one
                                // (v10.456.0)
                                AppTextButtonEntry(
                                    onClick = {
                                        val remaining =
                                            state.removeNewlyAddedEntry(
                                                entry
                                            )
                                        newlyRemoveFeedback =
                                            newlyRemoveFeedbackText(
                                                entry.appName,
                                                remaining,
                                            )
                                    },
                                ) {
                                    AppPlainTextEntry(
                                        newlyRemoveButtonText()
                                    )
                                }
                            }
                        }
                    }
                }
                if (!newlyDownloadableOnly &&
                    visibleNewly.sizeEntry() > 15
                ) {
                    itemEntry(key = "newly-toggle", contentType = "newly-toggle") {
                        AppTextButtonEntry(
                            onClick = {
                                newlyExpanded = !newlyExpanded
                                hapticsTickEntry()
                            },
                        ) {
                            AppIconEntry(
                                if (newlyExpanded) {
                                    IconExpandLess
                                } else {
                                    IconExpandMore
                                },
                                modifier = SharedSize18
                            )
                            SpacerW6Entry()
                            AppPlainTextEntry(
                                if (newlyExpanded) {
                                    "收起，只看最近十五条"
                                } else {
                                    "展开全部 " +
                                        visibleNewly.sizeEntry() +
                                        " 条"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Queue order: active first, then ready, then failed. */
internal inline fun queueRank(download: DownloadState): Int = when (download) {
    is DownloadState.Downloading -> 0
    DownloadState.Verifying -> 1
    DownloadState.Queued -> 2
    is DownloadState.ReadyToInstall -> 3
    is DownloadState.Failed -> 4
    DownloadState.Idle -> 5
}

private inline fun queueStatusText(download: DownloadState): String =
    when (download) {
        is DownloadState.Downloading -> buildString {
            appendEntry("下载中 ${download.percent}" + "%")
            if (download.totalBytes > 0) {
                appendEntry(
                    " · " + com.tuxunopen.android.data
                        .formatSize(download.doneBytes) + " / " +
                        com.tuxunopen.android.data
                            .formatSize(download.totalBytes)
                )
            }
            if (download.bytesPerSecond > 0) {
                appendEntry(
                    " · " + com.tuxunopen.android.data
                        .formatSize(download.bytesPerSecond) + "/s"
                )
            }
            val note = download.note ?: if (download.attempt > 1) {
                "网络中断，正在重试（第 ${download.attempt} 次）…"
            } else {
                null
            }
            if (note != null) appendEntry("\n$note")
        }
        DownloadState.Queued -> "排队中，等前面的下完"
        DownloadState.Verifying -> "校验中，核对包名和校验值"
        is DownloadState.ReadyToInstall -> "下好了，点安装就能装"
        is DownloadState.Failed -> download.reason
        DownloadState.Idle -> ""
    }

/**
 * Download queue (v0.9.0): every non-idle download in one place —
 * queued / downloading / verifying / ready / failed — with
 * cancel, retry, install and clear-finished actions wired to the
 * same StoreState calls the lists use.
 */
@Composable
private fun DownloadQueueScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    // empty-go-home (v10.448.0):
    // empty-state button to the home
    // tab; before onBack so the
    // trailing lambda still binds it.
    onGoHome: () -> Unit = {},
    onBack: () -> Unit,
) {
    // Slim (v6.12.0): filter+sort reran on every
    // recomposition (progress ticks are frequent);
    // remembered on the catalog and download table.
    val entries = rememberEntry(state.apps, state.downloads) {
        // Perf (v10.25.0): re-entry cache keyed by
        // catalog + downloads table identity; any
        // progress tick swaps the table and it
        // rebuilds once. Same rows, same order.
        queueEntriesCached(state) ?: runEntry {
        // Perf (v10.15.0): progress ticks recompose
        // this screen constantly, and each tick used
        // to scan the whole ~3000-app catalog looking
        // for the few non-idle downloads. Walk the
        // downloads table instead, resolve each hit
        // through the central id index, and sort by
        // queue rank then catalog position -- exactly
        // the old catalog-order-then-stable-rank
        // result. Catalog ids are deduped at parse.
        val byId = state.appsByIdEntry()
        val index = state.appsIndexEntry()
        val rows = ArrayList<
            Pair<CatalogApp, DownloadState>,
        >()
        for ((id, download) in state.downloads) {
            if (download is DownloadState.Idle) continue
            val app = byId[id] ?: continue
            rows.addEntry(app to download)
        }
        rows.sortWithEntry(
            queueEntryComparator(index)
        )
        queueEntriesStore(state, rows)
        rows
        }
    }
    // Slim (v5.4.0): queue defaults to first 15; pause-all
    // and clear-finished still cover the whole queue.
    var showAllQueue by rememberSaveableFalseStateEntry()
    // queue-cancel-all-confirm (v10.303.0)
    var confirmCancelAll by rememberFalseStateEntry()
    // queue-clear-finished-confirm (v10.325.0)
    var confirmClearFinished by rememberFalseStateEntry()
    // queue-prioritize-next (v10.368.0):
    // last prioritize result, screen-local
    // so leaving the queue clears it.
    var queueFeedback by rememberNullState<String>()
    // queue-install-ready (v10.458.0):
    // install ready rows one by one
    // through the system installer,
    // same road as the offline page;
    // returning with the app still
    // not at the catalog version
    // stops the batch. The snapshot
    // holds (app, package file).
    val queueContext = appContextEntry()
    var confirmInstallReady by
        rememberFalseStateEntry()
    var installReadyQueue by rememberEntry {
        mutableStateEntry<
            List<Pair<CatalogApp, java.io.File>>
        >(emptyListEntry())
    }
    var installReadyDone by
        rememberZeroIntStateEntry()
    // State restore (v7.1.0): queue scroll survives
    // rotation/process death like the other tabs.
    val queueListState = rememberSaveableLazyListStateEntry("queue-scroll")
    // Slim (v6.0.0): one pass over the queue instead of two
    // filters plus six separate counts; progress ticks
    // recompose this screen constantly.
    val active = mutableListOfEntry<Pair<CatalogApp, DownloadState>>()
    val finished = mutableListOfEntry<Pair<CatalogApp, DownloadState>>()
    var pausable = 0
    var downloadingCount = 0
    var queuedCount = 0
    var verifyingCount = 0
    var readyCount = 0
    var failedCount = 0
    for (entry in entries) {
        when (entry.secondEntry()) {
            is DownloadState.Downloading -> {
                active.addEntry(entry); pausable++; downloadingCount++
            }
            is DownloadState.Verifying -> {
                active.addEntry(entry); verifyingCount++
            }
            DownloadState.Queued -> {
                active.addEntry(entry); pausable++; queuedCount++
            }
            is DownloadState.ReadyToInstall -> {
                finished.addEntry(entry); readyCount++
            }
            is DownloadState.Failed -> {
                finished.addEntry(entry); failedCount++
            }
            else -> Unit
        }
    }
    // True pause-all (v1.1.0): gate in the data layer, entries
    // stay in the queue with progress kept.
    val pausedAll = state.pausedAll
    // queue-pause-one (v10.461.0):
    // rows paused on their own.
    val pausedIds = state.pausedDownloadIds
    // queue-install-ready (v10.458.0):
    // one partition of the ready rows
    // in queue order. Batchable =
    // not installed yet, or installed
    // below the catalog version code
    // (an update). Already at the
    // catalog version is counted
    // apart and never queued: a
    // cancel cannot be told from a
    // same-version reinstall.
    val installReadyApps =
        mutableListOfEntry<
            Pair<CatalogApp, java.io.File>
        >()
    var installReadySkipCurrent = 0
    for (entry in entries) {
        val readyState = entry.secondEntry()
        if (readyState is
            DownloadState.ReadyToInstall
        ) {
            val readyApp = entry.firstEntry()
            val readyInstalled =
                state.installedEntry(readyApp)
            val readyTarget = readyApp.versionCode
            val batchable = when {
                readyInstalled == null -> true
                readyTarget == null -> false
                else -> readyInstalled.versionCode <
                    readyTarget
            }
            if (batchable) {
                installReadyApps.addEntry(
                    readyApp to readyState.file
                )
            } else {
                installReadySkipCurrent++
            }
        }
    }
    var installReadyLauncher:
        ActivityResultLauncher<Intent>? = null
    installReadyLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts
                .StartActivityForResult(),
        ) {
            val current =
                installReadyQueue.firstDirectOrNull()
            state.refreshInstalledEntry()
            if (current == null) {
                installReadyQueue = emptyListEntry()
            } else {
                val currentApp = current.firstEntry()
                val nowInstalled =
                    state.installedEntry(currentApp)
                val target = currentApp.versionCode
                val installedNow = when {
                    nowInstalled == null -> false
                    target == null -> true
                    else -> nowInstalled.versionCode >=
                        target
                }
                if (!installedNow) {
                    // Cancelled or failed in
                    // the system installer:
                    // stop here, the rest
                    // stay in the queue.
                    queueFeedback =
                        queueInstallReadyFeedbackText(
                            installReadyDone,
                            installReadyQueue
                                .sizeEntry(),
                        )
                    installReadyQueue =
                        emptyListEntry()
                    hapticsDoubleClickEntry()
                } else {
                    installReadyDone += 1
                    state.dismissDownloadEntry(
                        currentApp
                    )
                    val rest =
                        installReadyQueue.dropEntry(1)
                    installReadyQueue = rest
                    val next =
                        rest.firstDirectOrNull()
                    if (next == null) {
                        queueFeedback =
                            queueInstallReadyFeedbackText(
                                installReadyDone, 0,
                            )
                        hapticsDoubleClickEntry()
                    } else {
                        try {
                            installReadyLauncher
                                ?.launch(
                                    com.tuxunopen
                                        .android.data
                                        .Downloader
                                        .installIntent(
                                            queueContext,
                                            next.secondEntry(),
                                        )
                                )
                        } catch (e: Exception) {
                            queueFeedback =
                                queueInstallReadyFeedbackText(
                                    installReadyDone,
                                    rest.sizeEntry(),
                                )
                            installReadyQueue =
                                emptyListEntry()
                        }
                    }
                }
            }
        }
    AppColumnFillMaxSize {
        SubTopBarEntry("下载队列", onBack)
        if (entries.isEmptyEntry()) {
            // queue-remove-feedback
            // (v10.480.0): removing the
            // last row lands here; the
            // result line shows above
            // the empty state instead
            // of vanishing with the
            // summary card.
            if (queueFeedback != null) {
                AppBodySemiBoldTextEntry(
                    queueFeedback ?: "",
                    color = appPrimaryColorEntry(),
                    modifier = SharedPaddingH16V12
                )
            }
            EmptyStateEntry(
                icon = IconQueue,
                title = "队列是空的",
                subtitle = "开始下载后，排队、进度和待安装的 App " +
                    "都会统一列在这里。",
                // empty-go-home (v10.448.0)
                actionLabel = emptyGoHomeButtonText(),
                onAction = {
                    hapticsTickEntry()
                    onGoHome()
                }
            )
        } else {
            AppPageList16(state = queueListState) {
                itemEntry(key = "queue-summary", contentType = "queue-summary") {
                    GroupCard {
                        AppColumnPadding18 {
                            AppHeadlineBoldTextEntry(
                                "共 ${entries.sizeEntry()} 个" +
                                    if (active.isNotEmptyEntry()) {
                                        "，正在处理 ${active.sizeEntry()} 个"
                                    } else {
                                        ""
                                    }
                            )
                            AppBodyTextEntry(
                                "下载中 $downloadingCount" +
                                    " · 排队 $queuedCount" +
                                    " · 校验中 $verifyingCount" +
                                    " · 待安装 $readyCount" +
                                    " · 没下成 $failedCount",
                                color = appOnSurfaceVariantColorEntry()
                            )
                            // queue-eta (v10.341.0):
                            // whole-queue progress from
                            // the data-layer snapshot,
                            // fed the same entries the
                            // counts above came from.
                            if (active.isNotEmptyEntry()) {
                                val queueStates =
                                    linkedHashMapEntry<String, DownloadState>(
                                        entries.sizeEntry() * 2
                                    )
                                val queuedSizes =
                                    linkedHashMapEntry<String, Long>(
                                        entries.sizeEntry() * 2
                                    )
                                for (entry in entries) {
                                    queueStates[entry.firstEntry().id] =
                                        entry.secondEntry()
                                    if (entry.secondEntry() ==
                                        DownloadState.Queued
                                    ) {
                                        queuedSizes[entry.firstEntry().id] =
                                            entry.firstEntry().apkSize
                                    }
                                }
                                val queueSnapshot =
                                    downloadQueueSnapshotEntry(
                                        queueStates,
                                        queuedSizes,
                                        pausedAll,
                                    )
                                SpacerH8Entry()
                                if (queueSnapshot.totalBytes > 0L) {
                                    AppLinearProgressEntry(
                                        progress = {
                                            queueSnapshot.percent / 100f
                                        },
                                        modifier = SharedFillMaxWidthHeight8
                                            .thenEntry(sharedClipModifierEntry(
                                                appExtraSmallShapeEntry()))
                                    )
                                    SpacerH6Entry()
                                }
                                AppBodyTextEntry(
                                    queueProgressText(
                                        queueSnapshot.doneBytes,
                                        queueSnapshot.totalBytes,
                                        queueSnapshot.percent,
                                        queueSnapshot.remainingBytes,
                                        queueSnapshot.etaSeconds,
                                        pausedAll,
                                        downloadingCount,
                                    ),
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                            if (pausedAll && pausable > 0) {
                                AppBodySemiBoldTextEntry(
                                    "已全部暂停 $pausable 个，" +
                                        "进度都保留着，" +
                                        "点「继续全部」接着下，" +
                                        "不用从头来。",
                                    color = appPrimaryColorEntry()
                                )
                            }
                            if (queueFeedback != null) {
                                SpacerH6Entry()
                                AppBodySemiBoldTextEntry(
                                    queueFeedback ?: "",
                                    color = appPrimaryColorEntry()
                                )
                            }
                            if (active.isNotEmptyEntry() ||
                                finished.isNotEmptyEntry()
                            ) {
                                SpacerH10Entry()
                                AppFlowRowFillSpaced8 {
                                    if (pausable > 0 && !pausedAll) {
                                        AppButtonFullEntry(
                                            onClick = {
                                                state.pauseAllDownloadsEntry()
                                            },
                                        ) {
                                            AppIconEntry(
                                                IconPause
                                            )
                                            SpacerW6Entry()
                                            AppPlainTextEntry("全部暂停")
                                        }
                                    }
                                    if (pausedAll && pausable > 0) {
                                        AppButtonFullEntry(
                                            onClick = {
                                                state
                                                    .resumePausedDownloads()
                                            },
                                        ) {
                                            AppIconEntry(
                                                IconPlayArrow
                                            )
                                            SpacerW6Entry()
                                            AppPlainTextEntry(
                                                "继续全部（" +
                                                    pausable +
                                                    "）"
                                            )
                                        }
                                    }
                                    if (pausable > 0) {
                                        // queue-cancel-all-confirm
                                        // (v10.303.0)
                                        AppOutlinedButtonFullEntry(
                                            onClick = {
                                                confirmCancelAll =
                                                    true
                                                hapticsTickEntry()
                                            },
                                        ) {
                                            AppIconEntry(
                                                IconClose
                                            )
                                            SpacerW6Entry()
                                            AppPlainTextEntry(
                                                "全部取消（" +
                                                    pausable +
                                                    "）"
                                            )
                                        }
                                    }
                                    // queue-retry-all (v10.279.0):
                                    // one tap re-queues every
                                    // failed entry through the
                                    // same downloadEntry path
                                    // as the per-item retry;
                                    // active/ready rows are
                                    // untouched.
                                    if (failedCount > 0) {
                                        AppButtonFullEntry(
                                            onClick = {
                                                entries.forEachEntry {
                                                    if (it.secondEntry() is DownloadState.Failed) {
                                                        state.downloadEntry(
                                                            it.firstEntry()
                                                        )
                                                    }
                                                }
                                                hapticsTickEntry()
                                            },
                                        ) {
                                            AppIconEntry(
                                                IconRefresh
                                            )
                                            SpacerW6Entry()
                                            AppPlainTextEntry(
                                                "重试全部没下成的（" +
                                                    failedCount +
                                                    "）"
                                            )
                                        }
                                    }
                                    if (installReadyApps
                                            .isNotEmptyEntry() &&
                                        installReadyQueue
                                            .isEmptyEntry()
                                    ) {
                                        // queue-install-ready
                                        // (v10.458.0)
                                        AppButtonFullEntry(
                                            onClick = {
                                                confirmInstallReady =
                                                    true
                                                hapticsTickEntry()
                                            },
                                        ) {
                                            AppIconEntry(
                                                IconDownload
                                            )
                                            SpacerW6Entry()
                                            AppPlainTextEntry(
                                                queueInstallReadyButtonText(
                                                    installReadyApps
                                                        .sizeEntry()
                                                )
                                            )
                                        }
                                    }
                                    if (finished.isNotEmptyEntry()) {
                                        // queue-clear-finished-confirm
                                        // (v10.325.0): count
                                        // first, confirm
                                        // before dismissing
                                        // ready + failed.
                                        AppOutlinedButtonFullEntry(
                                            onClick = {
                                                confirmClearFinished =
                                                    true
                                                hapticsTickEntry()
                                            },
                                        ) {
                                            AppIconEntry(
                                                IconDeleteSweep
                                            )
                                            SpacerW6Entry()
                                            AppPlainTextEntry(
                                                clearFinishedButtonText(
                                                    finished
                                                        .sizeEntry()
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                val shownEntries = if (showAllQueue) {
                    entries
                } else {
                    entries.takeCachedEntry(15)
                }
                itemsEntry(shownEntries, key = { it.firstEntry().listKey }, contentType = { "app" }) { (app, download) ->
                    // queue-prioritize-next
                    // (v10.368.0): real waiting
                    // position from the gate
                    // snapshot; -1 when the row
                    // is not waiting (or just
                    // left the waiters), and then
                    // no position or button shows.
                    val queuePos =
                        if (download ==
                            SharedDownloadQueued
                        ) {
                            state.downloadQueueOrder
                                .indexOfEntry(app.id)
                        } else {
                            -1
                        }
                    AppCardEntry(
                        onClick = { onApp(app) },
                        modifier = sharedAnimateItem().thenEntry(SharedFillMaxWidth),
                        shape = appExtraLargeShapeEntry(),
                        containerColor = appSurfaceContainerColorEntry(),
                    ) {
                        AppColumnPadding16 {
                            AppCenterRowEntry(
                            ) {
                                AppIconEntry(app, size = 56)
                                SpacerW12Entry()
                                AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                    AppTitleBoldTextEntry(
                                        app.name,
                                        maxLines = 1,
                                        overflow =
                                            SharedOverflowEllipsis
                                    )
                                    AppBodyTextEntry(
                                        app.versionName + " · " +
                                            com.tuxunopen.android.data
                                                .formatSize(app.apkSize),
                                        color = appOnSurfaceVariantColorEntry()
                                    )
                                }
                                if (download is
                                    DownloadState.Downloading ||
                                    download == SharedDownloadQueued ||
                                    download == SharedDownloadVerifying
                                ) {
                                    AppLoading24()
                                }
                            }
                            SpacerH10Entry()
                            AppBodyTextEntry(
                                if (queuePos >= 0) {
                                    queuePositionText(
                                        queuePos + 1,
                                        state.downloadQueueOrder
                                            .sizeEntry(),
                                        pausedAll,
                                    )
                                } else if (download is
                                    DownloadState.Downloading &&
                                    app.id in pausedIds
                                ) {
                                    "已暂停这个 · " +
                                        queueStatusTextEntry(download)
                                } else if (pausedAll &&
                                    (download is
                                        DownloadState.Downloading ||
                                        download ==
                                        SharedDownloadQueued)
                                ) {
                                    "已暂停 · " +
                                        queueStatusTextEntry(download)
                                } else {
                                    queueStatusTextEntry(download)
                                },
                                color = if (download is
                                    DownloadState.Failed
                                ) {
                                    appErrorColorEntry()
                                } else {
                                    appOnSurfaceVariantColorEntry()
                                }
                            )
                            when (download) {
                                is DownloadState.Downloading -> {
                                    SpacerH8Entry()
                                    AppLinearProgressEntry(
                                        progress = {
                                            download.percent / 100f
                                        },
                                        modifier = SharedFillMaxWidthHeight8
                                            .thenEntry(sharedClipModifierEntry(
                                                appExtraSmallShapeEntry()))
                                    )
                                }
                                SharedDownloadQueued,
                                DownloadState.Verifying -> {
                                    SpacerH8Entry()
                                    AppLinearProgressEntry(
                                        modifier = SharedFillMaxWidthHeight8
                                            .thenEntry(sharedClipModifierEntry(
                                                appExtraSmallShapeEntry()))
                                    )
                                }
                                else -> Unit
                            }
                            SpacerH12Entry()
                            AppFlowRowFillSpaced8 {
                                when (download) {
                                    is DownloadState.Downloading -> {
                                        // queue-pause-one
                                        // (v10.461.0): pause
                                        // just this one;
                                        // the rest keep
                                        // going, progress
                                        // stays.
                                        AppOutlinedButtonFullEntry(
                                            onClick = {
                                                val wasPaused =
                                                    app.id in pausedIds
                                                val ok = if (wasPaused) {
                                                    state.resumeOneDownload(app)
                                                } else {
                                                    state.pauseOneDownload(app)
                                                }
                                                queueFeedback =
                                                    queuePauseOneFeedbackText(
                                                        app.name,
                                                        !wasPaused,
                                                        pausedAll,
                                                        ok,
                                                    )
                                                hapticsTickEntry()
                                            },
                                        ) {
                                            AppPlainTextEntry(
                                                queuePauseOneButtonText(
                                                    app.id in pausedIds
                                                )
                                            )
                                        }
                                        AppOutlinedButtonFullEntry(
                                            onClick = {
                                                // queue-remove-feedback
                                                // (v10.480.0)
                                                queueFeedback =
                                                    queueSingleRemoveFeedbackText(
                                                        app.name, 1,
                                                        entries.sizeEntry() - 1,
                                                    )
                                                state.cancelDownloadEntry(app)
                                            },
                                        ) {
                                            AppPlainTextEntry("取消下载")
                                        }
                                    }
                                    DownloadState.Queued -> {
                                        if (queuePos > 0) {
                                            AppButtonFullEntry(
                                                onClick = {
                                                    state.prioritizeQueuedDownloadEntry(app) { result ->
                                                        queueFeedback =
                                                            queuePrioritizeFeedbackText(
                                                                app.name,
                                                                result,
                                                                pausedAll,
                                                            )
                                                    }
                                                    hapticsTickEntry()
                                                },
                                            ) {
                                                AppPlainTextEntry("下一个先下它")
                                            }
                                        }
                                        AppOutlinedButtonFullEntry(
                                            onClick = {
                                                // queue-remove-feedback
                                                // (v10.480.0)
                                                queueFeedback =
                                                    queueSingleRemoveFeedbackText(
                                                        app.name, 2,
                                                        entries.sizeEntry() - 1,
                                                    )
                                                state.cancelDownloadEntry(app)
                                            },
                                        ) {
                                            AppPlainTextEntry("取消下载")
                                        }
                                    }
                                    DownloadState.Verifying -> {
                                        AppOutlinedButtonAllEntry(
                                            colors = appOutlinedButtonColorsEntry(),
                                            onClick = {},
                                            enabled = false,
                                            shapes = ButtonDefaults
                                                .shapes(), border = appOutlinedButtonBorderEntry(false),
                                                contentPadding = SharedButtonContentPadding,
                                        ) {
                                            AppPlainTextEntry("校验中，不能取消")
                                        }
                                    }
                                    is DownloadState.ReadyToInstall -> {
                                        AppButtonFullEntry(
                                            onClick = {
                                                state.installEntry(app)
                                            },
                                        ) {
                                            AppPlainTextEntry("安装")
                                        }
                                        AppOutlinedButtonFullEntry(
                                            onClick = {
                                                // queue-remove-feedback
                                                // (v10.480.0)
                                                queueFeedback =
                                                    queueSingleRemoveFeedbackText(
                                                        app.name, 3,
                                                        entries.sizeEntry() - 1,
                                                    )
                                                state.dismissDownloadEntry(app)
                                            },
                                        ) {
                                            AppPlainTextEntry("先放着")
                                        }
                                    }
                                    is DownloadState.Failed -> {
                                        AppButtonFullEntry(
                                            onClick = {
                                                state.downloadEntry(app)
                                            },
                                        ) {
                                            AppIconEntry(
                                                IconRefresh
                                            )
                                            SpacerW6Entry()
                                            AppPlainTextEntry("重试")
                                        }
                                        AppOutlinedButtonFullEntry(
                                            onClick = {
                                                // queue-remove-feedback
                                                // (v10.480.0)
                                                queueFeedback =
                                                    queueSingleRemoveFeedbackText(
                                                        app.name, 4,
                                                        entries.sizeEntry() - 1,
                                                    )
                                                state.dismissDownloadEntry(app)
                                            },
                                        ) {
                                            AppPlainTextEntry("清除")
                                        }
                                    }
                                    DownloadState.Idle -> Unit
                                }
                            }
                        }
                    }
                }
                if (entries.sizeEntry() > 15) {
                    itemEntry(key = "queue-expand", contentType = "queue-expand") {
                        AppTextButtonEntry(
                            onClick = {
                                showAllQueue = !showAllQueue
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (showAllQueue) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        entries.sizeEntry() + " 个"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
    // queue-clear-finished-confirm (v10.325.0):
    // ready-to-install and failed rows are split
    // in the confirm text; dismissing only
    // clears queue state, package files stay.
    if (confirmClearFinished) {
        AppAlertDialogEntry(
            onDismissRequest = {
                confirmClearFinished = false
            },
            title = { AppPlainTextEntry("清除已结束？") },
            text = {
                AppPlainTextEntry(
                    clearFinishedConfirmText(
                        finished.sizeEntry(),
                        readyCount,
                        failedCount,
                    )
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        val targets =
                            mutableListOfEntry<CatalogApp>()
                        for (entry in finished) {
                            targets.addEntry(
                                entry.firstEntry()
                            )
                        }
                        for (app in targets) {
                            state.dismissDownloadEntry(app)
                        }
                        // queue-remove-feedback
                        // (v10.480.0)
                        queueFeedback =
                            queueBatchRemoveFeedbackText(
                                2, targets.sizeEntry(),
                                readyCount, failedCount,
                                entries.sizeEntry() -
                                    targets.sizeEntry(),
                            )
                        confirmClearFinished = false
                        hapticsTickEntry()
                    },
                ) {
                    AppPlainTextEntry(
                        clearFinishedConfirmButtonText(
                            finished.sizeEntry()
                        )
                    )
                }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmClearFinished = false
                    },
                ) { AppPlainTextEntry("先不") }
            }
        )
    }
    // queue-cancel-all-confirm (v10.303.0): only
    // downloading/queued rows are cancelled, from a
    // snapshot taken before any cancel runs;
    // verifying/ready/failed rows stay untouched.
    if (confirmCancelAll) {
        AppAlertDialogEntry(
            onDismissRequest = {
                confirmCancelAll = false
            },
            title = { AppPlainTextEntry("全部取消下载？") },
            text = {
                AppPlainTextEntry(
                    "取消 $pausable 个下载中和排队的，" +
                        "校验中的、待安装的和没下成的不动。" +
                        "取消后进度不保留，想下要重新开始。"
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        val targets =
                            mutableListOfEntry<CatalogApp>()
                        for (entry in entries) {
                            val download =
                                entry.secondEntry()
                            if (download is
                                    DownloadState.Downloading ||
                                download ==
                                    SharedDownloadQueued
                            ) {
                                targets.addEntry(
                                    entry.firstEntry()
                                )
                            }
                        }
                        for (app in targets) {
                            state.cancelDownloadEntry(app)
                        }
                        // queue-remove-feedback
                        // (v10.480.0)
                        queueFeedback =
                            queueBatchRemoveFeedbackText(
                                1, targets.sizeEntry(),
                                0, 0,
                                entries.sizeEntry() -
                                    targets.sizeEntry(),
                            )
                        confirmCancelAll = false
                        hapticsTickEntry()
                    },
                ) { AppPlainTextEntry("全部取消") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmCancelAll = false
                    },
                ) { AppPlainTextEntry("先不") }
            }
        )
    }
    // queue-install-ready (v10.458.0):
    // confirm before the batch; the
    // snapshot is taken here, in queue
    // order, and dismissing installs
    // nothing.
    if (confirmInstallReady) {
        AppAlertDialogEntry(
            onDismissRequest = {
                confirmInstallReady = false
            },
            title = {
                AppPlainTextEntry("逐个安装待安装的？")
            },
            text = {
                AppPlainTextEntry(
                    queueInstallReadyConfirmText(
                        installReadyApps.sizeEntry(),
                        installReadySkipCurrent,
                    )
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        confirmInstallReady = false
                        if (!com.tuxunopen.android
                                .data.Downloader
                                .canInstall(queueContext)
                        ) {
                            var opened = false
                            try {
                                queueContext
                                    .safeStartActivityEntry(
                                        intentEntry(
                                            android.provider
                                                .Settings
                                                .ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                            uriParseEntry(
                                                "package:" +
                                                    queueContext
                                                        .packageName,
                                            ),
                                        ).addFlagsEntry(
                                            Intent
                                                .FLAG_ACTIVITY_NEW_TASK,
                                        )
                                    )
                                opened = true
                            } catch (_: Exception) {
                                opened = false
                            }
                            queueFeedback =
                                queueInstallReadyNoPermissionText(
                                    opened
                                )
                        } else {
                            val first = installReadyApps
                                .firstDirectOrNull()
                            if (first != null) {
                                installReadyQueue =
                                    installReadyApps
                                installReadyDone = 0
                                try {
                                    installReadyLauncher
                                        ?.launch(
                                            com.tuxunopen
                                                .android.data
                                                .Downloader
                                                .installIntent(
                                                    queueContext,
                                                    first
                                                        .secondEntry(),
                                                )
                                        )
                                } catch (e: Exception) {
                                    queueFeedback =
                                        queueInstallReadyFeedbackText(
                                            0,
                                            installReadyApps
                                                .sizeEntry(),
                                        )
                                    installReadyQueue =
                                        emptyListEntry()
                                }
                            }
                        }
                        hapticsTickEntry()
                    },
                ) {
                    AppPlainTextEntry(
                        queueInstallReadyButtonText(
                            installReadyApps.sizeEntry()
                        )
                    )
                }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmInstallReady = false
                    },
                ) { AppPlainTextEntry("先不") }
            }
        )
    }
}

@Composable
private fun RecordsScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    // empty-go-home (v10.448.0):
    // empty-state button to the home tab.
    onGoHome: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = appContextEntry()
    var recordsTick by rememberZeroIntStateEntry()
    val records = rememberEntry(recordsTick) { DownloadRecords.listDownloadRecordsEntry(context) }
    // Slim (v4.7.0): up to 50 record cards fully expanded made
    // recent downloads hard to reach; show the newest 15 first.
    var recordsExpanded by rememberSaveableFalseStateEntry()
    var recordsQuery by rememberSaveableEmptyStringStateEntry()
    // records-distribution (v10.365.0):
    // 0 = all, 1 = ok, 2 = failed.
    // Stacks with search.
    var recordsResult by rememberSaveableZeroIntState()
    // records-clear-failed (v10.299.0)
    var confirmClearFailed by rememberFalseStateEntry()
    // records-clear-succeeded (v10.424.0)
    var confirmClearSucceeded by rememberFalseStateEntry()
    // records-clear-all-confirm (v10.386.0)
    var confirmClearAll by rememberFalseStateEntry()
    // records-redownload-all (v10.301.0)
    var recordsFeedback by rememberNullState<String>()
    val okCount = rememberEntry(records) {
        // Perf (v10.33.0): re-entry cache keyed by
        // the records identity; same number.
        recordsOkCached(records) ?: runEntry {
        // Perf (v6.65.0): count{} lambda pass; count
        // directly. Same number.
        var count = 0
        for (record in records) {
            if (record.ok) count++
        }
        recordsOkStore(records, count)
        count
        }
    }
    // Slim (v6.13.0): id index remembered; each record row
    // used to scan the whole catalog to find its app.
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appById = state.appsByIdEntry()
    // records-clear-failed (v10.299.0): same
    // numbers the summary line already shows.
    val failedCount = records.sizeEntry() - okCount
    // records-redownload-all (v10.301.0): failed
    // records that can really re-download now,
    // deduped by appId; the button number and
    // the download loop use this same list.
    // External entries, apps gone from the
    // catalog and anything already queued,
    // downloading, verifying or ready to
    // install never count and never re-queue.
    val retryableFailed =
        arrayListEntry<CatalogApp>(records.sizeEntry())
    val retryableSeen =
        hashSetEntry<String>(records.sizeEntry() * 2)
    for (record in records) {
        if (record.ok) continue
        val app = appById[record.appId] ?: continue
        if (app.isExternal) continue
        val dl = state.downloads[app.id]
        if (dl is DownloadState.Queued ||
            dl is DownloadState.Downloading ||
            dl is DownloadState.Verifying ||
            dl is DownloadState.ReadyToInstall
        ) continue
        if (!retryableSeen.addEntry(app.id)) continue
        retryableFailed.addEntry(app)
    }
    val recordsFiltered = rememberEntry(
        records, recordsQuery, recordsResult
    ) {
        val q = recordsQuery.trimEntry()
        if (q.isEmptyEntry() && recordsResult == 0) {
            records
        } else {
            val out = arrayListEntry<DownloadRecord>(records.sizeEntry())
            for (record in records) {
                // records-distribution
                // (v10.365.0): bucket test
                // shares the card encoding.
                val resultOk = recordsResult == 0 ||
                    (recordsResult == 1 && record.ok) ||
                    (recordsResult == 2 && !record.ok)
                if (!resultOk) continue
                if (q.isEmptyEntry() ||
                    record.appName.containsEntry(q, ignoreCase = true) ||
                    record.version.containsEntry(q, ignoreCase = true)
                ) {
                    out.addEntry(record)
                }
            }
            out
        }
    }
    // records-distribution (v10.365.0):
    // fullest bucket as the bar scale;
    // counts are okCount/failedCount.
    val recordsDistributionMax =
        if (okCount > failedCount) okCount else failedCount
    // records-day-groups (v10.453.0):
    // one pass over the same filtered
    // list the rows come from counts
    // each day bucket; the five counts
    // are mutually exclusive and sum
    // to the filtered total. The now
    // rides with the counts so row
    // buckets and header counts always
    // agree. Order is untouched.
    val recordsDayPair = rememberEntry(
        recordsFiltered,
    ) {
        val now = nowMillisEntry()
        val counts = intArrayEntry(5)
        for (record in recordsFiltered) {
            counts[recordsDayBucket(
                record.timeMillis, now,
            )]++
        }
        now to counts
    }
    val shownRecords = if (recordsExpanded) {
        recordsFiltered
    } else {
        recordsFiltered.takeCachedEntry(15)
    }
    val recordsFilterActive =
        recordsQuery.trimEntry()
            .isNotEmptyEntry() ||
            recordsResult != 0
    AppColumnFillMaxSize {
        SubTopBarEntry("下载记录", onBack)
        val recordsContext = appContextEntry()
        AppFlowRowFillH16V2Spaced8 {
            // records-redownload-all (v10.301.0)
            if (retryableFailed.isNotEmptyEntry()) {
                TextButton(onClick = {
                    recordsFeedback =
                        if (state.offlineMode) {
                            "离线模式开着，没有开始下载。" +
                                "去「我的 → 设置」" +
                                "关掉离线模式再下。"
                        } else {
                            for (app in retryableFailed) {
                                state.downloadEntry(app)
                            }
                            "已排队重新下载 " +
                                retryableFailed.sizeEntry() +
                                " 个，去下载队列看进度。"
                        }
                    hapticsTickEntry()
                }, shapes = appButtonShapesEntry(), contentPadding = SharedButtonContentPadding, colors = appTextButtonColorsEntry()) {
                    AppPlainTextEntry(
                        "全部重新下载（" +
                            retryableFailed.sizeEntry() +
                            "）"
                    )
                }
            }
            // records-clear-failed (v10.299.0)
            if (failedCount > 0) {
                TextButton(onClick = {
                    confirmClearFailed = true
                    hapticsTickEntry()
                }, shapes = appButtonShapesEntry(), contentPadding = SharedButtonContentPadding, colors = appTextButtonColorsEntry()) {
                    AppPlainTextEntry(
                        "只清没下成的（" + failedCount + "）"
                    )
                }
            }
            // records-clear-succeeded (v10.424.0):
            // mirror of the clear-failed button
            // above; shown only when a success
            // record exists to clear.
            if (okCount > 0) {
                TextButton(onClick = {
                    confirmClearSucceeded = true
                    hapticsTickEntry()
                }, shapes = appButtonShapesEntry(), contentPadding = SharedButtonContentPadding, colors = appTextButtonColorsEntry()) {
                    AppPlainTextEntry(
                        "只清下成的（" + okCount + "）"
                    )
                }
            }
            // records-clear-all-confirm (v10.386.0)
            if (records.isNotEmptyEntry()) {
                TextButton(onClick = {
                    confirmClearAll = true
                    hapticsTickEntry()
                }, shapes = appButtonShapesEntry(), contentPadding = SharedButtonContentPadding, colors = appTextButtonColorsEntry()) {
                    AppPlainTextEntry(recordsClearAllButtonText(records.sizeEntry()))
                }
            }
        }
        if (records.isNotEmptyEntry()) {
            AppBodyTextEntry(
                recordsHeaderText(
                    records.sizeEntry(), okCount,
                ),
                color = appOnSurfaceVariantColorEntry(),
                modifier = SharedPaddingH16V2
            )
        }
        // records-redownload-all (v10.301.0)
        if (recordsFeedback != null) {
            AppBodySemiBoldTextEntry(
                recordsFeedback ?: "",
                color = appPrimaryColorEntry(),
                modifier = SharedPaddingH16V2
            )
        }
        AnimatedContentEntry(
            targetState = records.isEmptyEntry(),
            label = "records",
        transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null },
        ) { empty ->
        if (empty) {
            EmptyStateEntry(
                icon = IconDownload,
                title = "还没下载过",
                subtitle = "在商店里下的 App 会记在这里。",
                // empty-go-home (v10.448.0)
                actionLabel = emptyGoHomeButtonText(),
                onAction = {
                    hapticsTickEntry()
                    onGoHome()
                }
            )
        } else {
            AppPageList16 {
                itemEntry(key = "records-search", contentType = "records-search") {
                    AppOutlinedTextFieldEntry(
                        value = recordsQuery,
                        onValueChange = {
                            recordsQuery = it.takeEntry(100)
                        },
                        modifier = SharedFillMaxWidth,
                        placeholder = {
                            AppPlainTextEntry("在记录里搜名称或版本")
                        },
                        leadingIcon = { AppIconEntry(IconSearch) },
                        trailingIcon = if (recordsQuery.isNotEmptyEntry()) {
                            {
                                AppIconButtonEntry(
                                    onClick = { recordsQuery = "" }
                                ) {
                                    AppDescribedIconEntry(
                                        IconClose,
                                        contentDescription = "清空搜索"
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = appExtraLargeShapeEntry()
                    )
                }
                itemEntry(key = "records-distribution", contentType = "records-distribution") {
                    // records-distribution
                    // (v10.365.0): two tappable
                    // bucket rows with official
                    // M3 progress bars, fullest
                    // bucket as full scale; zero
                    // rows stay visible but do
                    // not respond.
                    AppCardEntry(
                        modifier = SharedFillMaxWidth,
                        shape = appExtraLargeShapeEntry(),
                        containerColor = appSurfaceContainerLowColorEntry(),
                    ) {
                        AppColumnPadding18 {
                            AppTitleBoldTextEntry(
                                recordsDistributionTitleText()
                            )
                            SpacerH4Entry()
                            AppBodyTextEntry(
                                recordsDistributionHintText(
                                    recordsResult
                                ),
                                color = appOnSurfaceVariantColorEntry()
                            )
                            for (bucket in listOf(1, 2)) {
                                val bucketCount =
                                    if (bucket == 1) {
                                        okCount
                                    } else {
                                        failedCount
                                    }
                                val bucketSelected =
                                    recordsResult == bucket
                                SpacerH10Entry()
                                AppColumnEntry(
                                    modifier = SharedFillMaxWidth
                                        .clickableEntry(
                                            enabled = bucketCount > 0,
                                            role = SharedRoleButton,
                                        ) {
                                            recordsResult =
                                                if (bucketSelected) {
                                                    0
                                                } else {
                                                    bucket
                                                }
                                            hapticsTickEntry()
                                        }
                                        .semanticsEntry {
                                            selected =
                                                bucketSelected
                                            contentDescription =
                                                recordsDistributionRowLabelText(bucket) +
                                                    "，" +
                                                    recordsDistributionRowValueText(bucketCount) +
                                                    if (bucketSelected) {
                                                        "，正在看这一类，点按恢复全部"
                                                    } else if (bucketCount > 0) {
                                                        "，点按只看这一类"
                                                    } else {
                                                        "，这一类暂时没有"
                                                    }
                                        },
                                ) {
                                    AppCenterRowEntry() {
                                        AppBodyTextEntry(
                                            recordsDistributionRowLabelText(bucket),
                                            color = if (bucketSelected) {
                                                appPrimaryColorEntry()
                                            } else {
                                                appOnSurfaceColorEntry()
                                            },
                                            modifier = sharedWeightEntry(1f)
                                        )
                                        AppBodySemiBoldTextEntry(
                                            recordsDistributionRowValueText(bucketCount),
                                            color = appPrimaryColorEntry()
                                        )
                                    }
                                    SpacerH4Entry()
                                    AppLinearProgressEntry(
                                        progress = {
                                            if (recordsDistributionMax > 0) {
                                                (bucketCount.toFloat() /
                                                    recordsDistributionMax.toFloat())
                                                    .coerceInEntry(0f, 1f)
                                            } else {
                                                0f
                                            }
                                        },
                                        modifier = sharedThenClipEntry(SharedFillMaxWidthHeight8, appExtraSmallShapeEntry())
                                    )
                                }
                            }
                        }
                    }
                }
                if (recordsQuery.trimEntry().isNotEmptyEntry() ||
                    recordsResult != 0
                ) {
                    itemEntry(key = "records-found", contentType = "records-found") {
                        AppBodyTextEntry(
                            recordsDistributionFoundText(
                                recordsFiltered.sizeEntry(),
                                recordsResult,
                                recordsQuery.trimEntry()
                                    .isNotEmptyEntry(),
                            ),
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
                if (recordsFiltered.isEmptyEntry()) {
                    itemEntry(key = "records-search-empty", contentType = "records-search-empty") {
                        EmptyStateEntry(
                            icon = IconSearchOff,
                            title = recordsDistributionEmptyTitleText(
                                recordsResult
                            ),
                            subtitle = recordsDistributionEmptySubtitleText(
                                recordsResult
                            ),
                            actionLabel = recordsDistributionEmptyActionText(
                                recordsResult
                            ),
                            onAction = {
                                recordsQuery = ""
                                recordsResult = 0
                            }
                        )
                    }
                }
                if (recordsFiltered.sizeEntry() > 15) {
                    itemEntry(key = "records-expand-top", contentType = "records-expand-top") {
                        AppTextButtonEntry(
                            onClick = {
                                recordsExpanded = !recordsExpanded
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (recordsExpanded) {
                                    "收起，只看最近 15 条"
                                } else {
                                    "展开全部 ${recordsFiltered.sizeEntry()} 条记录"
                                }
                            )
                        }
                    }
                }
                itemsIndexedEntry(
                    shownRecords,
                    key = { index, record -> record.appId + record.timeMillis + index },
                    contentType = { _, _ -> "record" },
                ) { index, record ->
                    val recordApp = appById[record.appId]
                    // records-day-groups
                    // (v10.453.0): header
                    // above the first shown
                    // row of each day group;
                    // the count is the whole
                    // filtered group, so a
                    // collapsed list never
                    // hides the rest.
                    val recordBucket =
                        recordsDayBucket(
                            record.timeMillis,
                            recordsDayPair.firstEntry(),
                        )
                    val showDayHeader =
                        index == 0 ||
                            recordsDayBucket(
                                shownRecords[index - 1]
                                    .timeMillis,
                                recordsDayPair
                                    .firstEntry(),
                            ) != recordBucket
                    Column {
                    if (showDayHeader) {
                        SectionTitleEntry(
                            recordsDayHeaderText(
                                recordBucket,
                                recordsDayPair
                                    .secondEntry()[
                                    recordBucket],
                                recordsFilterActive,
                            )
                        )
                    }
                    AppCardEntry(
                        onClick = { recordApp?.letEntry(onApp) },
                        modifier = sharedAnimateItem().thenEntry(SharedFillMaxWidth),
                        shape = appLargeShapeEntry(),
                        containerColor = appSurfaceContainerLowColorEntry(),
                    ) {
                        AppColumnPadding16 {
                            AppCenterRowEntry() {
                                AppTitleSemiBoldTextEntry(
                                    "${record.appName} ${record.version}",
                                    modifier = sharedWeightEntry(1f)
                                )
                                AppIconButtonEntry( onClick = {
                                    // records-delete-feedback
                                    // (v10.479.0): this was
                                    // the one records-page
                                    // action with no
                                    // feedback, and an
                                    // already-gone row
                                    // failed silently.
                                    // Counts read the
                                    // same records /
                                    // recordsFiltered
                                    // lists the page
                                    // shows, minus the
                                    // one row removed.
                                    var twins = 0
                                    for (other in records) {
                                        if (other == record) {
                                            twins++
                                        }
                                    }
                                    if (DownloadRecords.deleteDownloadRecordsEntry(context, record)) {
                                        recordsFeedback =
                                            recordsDeleteFeedbackText(
                                                record.appName,
                                                record.version,
                                                records.sizeEntry() - 1,
                                                recordsFiltered.sizeEntry() - 1,
                                                recordsFilterActive,
                                                twins - 1,
                                            )
                                    } else {
                                        recordsFeedback =
                                            recordsDeleteGoneText(
                                                record.appName,
                                                record.version,
                                            )
                                    }
                                    recordsTick++
                                    hapticsTickEntry()
                                }) {
                                    AppDescribedIconEntry(
                                        IconDelete,
                                        contentDescription = "删除 ${record.appName}" + " 的下载记录",
                                        tint = appOnSurfaceVariantColorEntry()
                                    )
                                }
                            }
                            AppBodyTextEntry(
                                formatDateTimeEntry(record.timeMillis) +
                                    if (record.ok) " · 已校验" else " · 没下成",
                                color = appOnSurfaceVariantColorEntry()
                            )
                            AppBodyTextEntry(
                                record.note,
                                color = if (record.ok) {
                                    appOnSurfaceVariantColorEntry()
                                } else {
                                    appErrorColorEntry()
                                }
                            )
                            // records-redownload (v10.285.0)
                            // records-row-status (v10.317.0):
                            // current-state row: status
                            // text and/or one action
                            // button, tap feedback on
                            // the page-top recordsFeedback
                            // line. Text built in V20Data.
                            val recordInfo =
                                if (recordApp != null) {
                                    state.installedEntry(
                                        recordApp
                                    )
                                } else {
                                    null
                                }
                            val recordDl =
                                if (recordApp != null) {
                                    state.downloads[
                                        recordApp.id
                                    ]
                                } else {
                                    null
                                }
                            val recordKind = when (recordDl) {
                                is DownloadState
                                    .Downloading -> 1
                                DownloadState.Queued -> 2
                                DownloadState.Verifying -> 3
                                is DownloadState
                                    .ReadyToInstall -> 4
                                else -> 0
                            }
                            val recordStatus =
                                recordRowStatusText(
                                    record.ok,
                                    recordInfo != null,
                                    recordInfo?.versionName,
                                    recordApp?.isExternal
                                        ?: false,
                                    recordApp != null,
                                    recordKind,
                                    recordApp?.versionName
                                        ?: "",
                                )
                            val recordButton =
                                recordRowButtonText(
                                    record.ok,
                                    recordInfo != null,
                                    recordApp?.isExternal
                                        ?: false,
                                    recordApp != null,
                                    recordKind,
                                    recordApp?.versionName
                                        ?: "",
                                )
                            if (recordStatus
                                    .isNotEmptyEntry()
                            ) {
                                SpacerH8Entry()
                                AppBodyTextEntry(
                                    recordStatus,
                                    color = if (
                                        recordInfo != null
                                    ) {
                                        appPrimaryColorEntry()
                                    } else {
                                        appOnSurfaceVariantColorEntry()
                                    }
                                )
                            }
                            if (recordButton
                                    .isNotEmptyEntry() &&
                                recordApp != null
                            ) {
                                SpacerH8Entry()
                                AppOutlinedButtonEntry(
                                    onClick = {
                                        if (recordInfo != null) {
                                            state.openEntry(
                                                recordApp
                                            )
                                        } else if (
                                            state.offlineMode
                                        ) {
                                            recordsFeedback =
                                                recordOfflineText()
                                        } else {
                                            state.downloadEntry(
                                                recordApp
                                            )
                                            recordsFeedback =
                                                recordQueuedText(
                                                    recordApp.name,
                                                    record.ok,
                                                )
                                        }
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppIconEntry(
                                        if (recordInfo != null) {
                                            IconPlayArrow
                                        } else {
                                            IconRefresh
                                        }
                                    )
                                    SpacerW8Entry()
                                    AppPlainTextEntry(
                                        recordButton
                                    )
                                }
                            }
                        }
                    }
                    }
                }
                if (recordsFiltered.sizeEntry() > 15) {
                    itemEntry(key = "records-expand", contentType = "records-expand") {
                        AppTextButtonEntry(
                            onClick = {
                                recordsExpanded = !recordsExpanded
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (recordsExpanded) {
                                    "收起，只看最近 15 条"
                                } else {
                                    "展开全部 ${recordsFiltered.sizeEntry()} 条记录"
                                }
                            )
                            AppIconEntry(
                                if (recordsExpanded) {
                                    IconExpandLess
                                } else {
                                    IconExpandMore
                                }
                            )
                        }
                    }
                }
            }
        }
        }
    }
    // records-clear-failed (v10.299.0)
    if (confirmClearFailed) {
        AppAlertDialogEntry(
            onDismissRequest = {
                confirmClearFailed = false
            },
            title = {
                AppPlainTextEntry("只清没下成的？")
            },
            text = {
                AppPlainTextEntry(
                    "会清掉 " + failedCount +
                        " 条没下成的记录，成功的 " +
                        okCount + " 条不动。" +
                        "清掉的记录不能恢复，" +
                        "App 本身和离线安装包都不受影响。"
                )
            },
            confirmButton = {
                AppTextButtonEntry( onClick = {
                    // records-clear-succeeded
                    // (v10.424.0): report the count
                    // the data layer really removed.
                    val removedFailed =
                        DownloadRecords.clearFailed(context)
                    recordsFeedback =
                        recordsClearFailedFeedbackText(
                            removedFailed, okCount,
                        )
                    confirmClearFailed = false
                    recordsTick++
                    hapticsTickEntry()
                }) { AppPlainTextEntry("清掉") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmClearFailed = false
                    }
                ) {
                    AppPlainTextEntry("先不")
                }
            }
        )
    }
    // records-clear-succeeded (v10.424.0)
    if (confirmClearSucceeded) {
        AppAlertDialogEntry(
            onDismissRequest = {
                confirmClearSucceeded = false
            },
            title = {
                AppPlainTextEntry("只清下成的？")
            },
            text = {
                AppPlainTextEntry(
                    "会清掉 " + okCount +
                        " 条下成的记录，没下成的 " +
                        failedCount + " 条不动。" +
                        "清掉的记录不能恢复，" +
                        "App 本身和离线安装包都不受影响。"
                )
            },
            confirmButton = {
                AppTextButtonEntry( onClick = {
                    val removedOk =
                        DownloadRecords.clearSucceeded(context)
                    recordsFeedback =
                        recordsClearSucceededFeedbackText(
                            removedOk, failedCount,
                        )
                    confirmClearSucceeded = false
                    recordsTick++
                    hapticsTickEntry()
                }) { AppPlainTextEntry("清掉") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmClearSucceeded = false
                    }
                ) {
                    AppPlainTextEntry("先不")
                }
            }
        )
    }
    // records-clear-all-confirm (v10.386.0)
    if (confirmClearAll) {
        AppAlertDialogEntry(
            onDismissRequest = { confirmClearAll = false },
            title = { AppPlainTextEntry(recordsClearAllTitleText()) },
            text = { AppPlainTextEntry(recordsClearAllConfirmText(records.sizeEntry(), okCount, failedCount)) },
            confirmButton = {
                AppTextButtonEntry( onClick = {
                    recordsFeedback = recordsClearAllFeedbackText(records.sizeEntry(), okCount, failedCount)
                    DownloadRecords.clear(context)
                    confirmClearAll = false
                    recordsTick++
                    hapticsTickEntry()
                }) { AppPlainTextEntry(recordsClearAllConfirmButtonText()) }
            },
            dismissButton = {
                AppTextButtonEntry(onClick = { confirmClearAll = false }) { AppPlainTextEntry("先不") }
            }
        )
    }
}

/**
 * Installed list with size ranking (v0.9.0): biggest first, each
 * row shows rank, base-APK size and share of the total, plus an
 * uninstall entry that hands off to the system uninstaller.
 * Sizes are the installed base APK only — app data is not counted,
 * and the header says so.
 */
@Composable
private fun InstalledScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val context = appContextEntry()
    var uninstallTarget by rememberNullState<CatalogApp>()
    // Batch uninstall multi-select (v1.0.0). Android only ever
    // uninstalls one app per system confirmation, so the batch
    // is a queue: each system screen returning launches the next.
    var selecting by rememberFalseStateEntry()
    var selectedIds by rememberEmptyStringSetStateEntry()
    var showBatchConfirm by rememberFalseStateEntry()
    // installed-favorite-all (v10.373.0)
    var confirmInstalledFavorite by
        rememberFalseStateEntry()
    // non-catalog-installed (v10.378.0)
    var showAllNonCatalog by
        rememberFalseStateEntry()
    var nonCatalogFeedback by
        rememberNullState<String>()
    // non-catalog-uninstall (v10.443.0)
    var nonCatalogUninstallTarget by
        rememberNullState<NonCatalogInstalledApp>()
    val nonCatalogClipboard =
        LocalClipboardManager.current
    var installedFavoriteFeedback by
        rememberNullState<String>()
    // Slim (v5.7.0): the size-ranked installed list was
    // shown in full; default to first 15. Select-all and
    // batch uninstall still cover everything.
    // installed-sort (v10.294.0): user-picked list
    // order; 0 = size (today's order, untouched),
    // 1 = name, 2 = updates first. Same apps, same
    // count. One dropdown like favorites-sort.
    var installedSortMode by rememberSaveableZeroIntState()
    var installedSortMenuOpen by rememberFalseStateEntry()
    var showAllInstalled by rememberSaveableFalseStateEntry(installedSortMode)
    var installedQuery by rememberSaveableEmptyStringStateEntry()
    // installed-updates-only (v10.280.0): summary
    // already says how many have a new version;
    // this switch lists just those, same verdict
    // as the count (hasUpdate + not ignored).
    var updatesOnly by rememberSaveableFalseStateEntry()
    var uninstallQueue by rememberEntry {
        mutableStateEntry<List<CatalogApp>>(emptyListEntry())
    }
    var uninstallLauncher:
        ActivityResultLauncher<Intent>? = null
    uninstallLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        val rest = uninstallQueue.dropEntry(1)
        uninstallQueue = rest
        state.refreshInstalledEntry()
        val next = rest.firstDirectOrNull()
        if (next != null) {
            val intent = uninstallIntentOrNullEntry(next.packageName)
            if (intent == null) {
                uninstallQueue = emptyListEntry()
            } else {
                try {
                    uninstallLauncher?.launch(intent)
                } catch (_: Exception) {
                    uninstallQueue = emptyListEntry()
                }
            }
        }
    }
    // Slim (v5.1.0): filter/sort/total/update-count used
    // to re-query every app's install info several times
    // per recomposition; compute once and cache on the
    // catalog, installed tick and ignored set. The list
    // itself stays full (batch uninstall needs it).
    val (installed, total, updateCount) = rememberEntry(
        state.apps, state.installedTick, state.ignoredUpdates,
    ) {
        // Perf (v10.25.0): re-entry cache keyed by
        // the central installed-pairs identity plus
        // the ignored set; install/uninstall swaps
        // the pairs and it rebuilds once. Same
        // list, total and update count.
        installedTripleCached(state) ?: runEntry {
        // Perf (v6.52.0): mapNotNull + sorted copy,
        // then map + sumOf + count was five passes;
        // collect once, sort in place (stable), then
        // one pass for list, total and update count.
        // Same order and numbers.
        // Perf (v10.16.0): derive from the central
        // installed pairs instead of asking the system
        // about all ~3000 catalog apps on every page
        // entry. Size descending with catalog position
        // breaking ties reproduces the old stable sort
        // over catalog order exactly.
        val rows = arrayListEntry(state.installedPairsEntry())
        val catalogIndex = state.appsIndexEntry()
        rows.sortWithEntry(
            installedSizeComparator(catalogIndex)
        )
        val installedApps = arrayListEntry<CatalogApp>(rows.sizeEntry())
        var totalBytes = 0L
        var updates = 0
        for ((app, info) in rows) {
            installedApps.addEntry(app)
            totalBytes += info.apkBytes
            if (hasUpdateEntry(app, info) &&
                app.id !in state.ignoredUpdates
            ) {
                updates++
            }
        }
        val builtTriple =
            tripleEntry(installedApps, totalBytes, updates)
        installedTripleStore(state, builtTriple)
        builtTriple
        }
    }
    val installedFiltered = rememberEntry(
        installed, installedQuery, updatesOnly,
        state.ignoredUpdates, state.installedTick,
    ) {
        val q = installedQuery.trimEntry()
        if (q.isEmptyEntry() && !updatesOnly) {
            installed
        } else {
            val out = arrayListEntry<CatalogApp>(installed.sizeEntry())
            for (app in installed) {
                if (updatesOnly) {
                    val info = state.installedEntry(app)
                    if (info == null ||
                        !hasUpdateEntry(app, info) ||
                        app.id in state.ignoredUpdates
                    ) {
                        continue
                    }
                }
                if (q.isEmptyEntry() ||
                    app.name.containsEntry(q, ignoreCase = true) ||
                    app.author.containsEntry(q, ignoreCase = true) ||
                    app.packageName.containsEntry(q, ignoreCase = true)
                ) {
                    out.addEntry(app)
                }
            }
            out
        }
    }
    // installed-sort (v10.294.0): order the filtered
    // list only; updates-first uses the same verdict
    // as the summary count (hasUpdate + not ignored)
    // and stays stable within both groups.
    val installedSortedShown = rememberEntry(
        installedFiltered, installedSortMode,
        state.ignoredUpdates, state.installedTick,
    ) {
        when (installedSortMode) {
            1 -> {
                val out = arrayListEntry<CatalogApp>(
                    installedFiltered.sizeEntry()
                )
                out.addAllEntry(installedFiltered)
                out.sortByEntry {
                    it.name.lowercaseEntry()
                }
                out
            }
            2 -> {
                val out = arrayListEntry<CatalogApp>(
                    installedFiltered.sizeEntry()
                )
                for (app in installedFiltered) {
                    val info = state.installedEntry(app)
                    if (info != null &&
                        hasUpdateEntry(app, info) &&
                        app.id !in state.ignoredUpdates
                    ) {
                        out.addEntry(app)
                    }
                }
                for (app in installedFiltered) {
                    val info = state.installedEntry(app)
                    if (info == null ||
                        !hasUpdateEntry(app, info) ||
                        app.id in state.ignoredUpdates
                    ) {
                        out.addEntry(app)
                    }
                }
                out
            }
            else -> installedFiltered
        }
    }
    // non-catalog-installed (v10.378.0):
    // phone-installed apps the catalog
    // does not carry; recomputed with the
    // catalog and the installed tick.
    val nonCatalogInstalled = rememberEntry(
        state.apps, state.installedTick,
    ) {
        state.nonCatalogInstalledApps()
    }
    // installed-update-split (v10.416.0):
    // updates the user ignored, counted
    // over the same installed list with
    // the same hasUpdate verdict as the
    // header waiting count, so waiting +
    // ignored + latest = installed total.
    val ignoredUpdateCount = rememberEntry(
        installed, state.ignoredUpdates,
        state.installedTick,
    ) {
        var ignored = 0
        for (app in installed) {
            val info = state.installedEntry(app)
            if (info != null &&
                hasUpdateEntry(app, info) &&
                app.id in state.ignoredUpdates
            ) {
                ignored++
            }
        }
        ignored
    }
    AppColumnFillMaxSize {
        SubTopBarEntry("已装清单", onBack)
        if (installed.isEmptyEntry() &&
            nonCatalogInstalled.isEmptyEntry()
        ) {
            EmptyStateEntry(
                icon = IconApps,
                title = "还没装目录里的 App",
                subtitle = "装了之后会列在这里，更新页也会盯着新版。"
            )
        } else {
            AppPageList16 {
                if (installed.isNotEmptyEntry()) {
                itemEntry(key = "installed-summary", contentType = "installed-summary") {
                    GroupCard {
                        AppColumnPadding18 {
                            AppTitleBoldTextEntry(
                                "共 ${installed.sizeEntry()} 个，安装包共占 " +
                                    com.tuxunopen.android.data
                                        .formatSize(total)
                            )
                            AppBodyTextEntry(
                                installedUpdateSplitText(
                                    installed.sizeEntry(),
                                    updateCount,
                                    ignoredUpdateCount,
                                ),
                                color = appOnSurfaceVariantColorEntry()
                            )
                            SpacerH10Entry()
                            AppFlowRowFillSpaced8 {
                                if (updateCount > 0) {
                                    if (updatesOnly) {
                                        AppButtonFullEntry(
                                            onClick = {
                                                updatesOnly = false
                                                hapticsTickEntry()
                                            },
                                        ) {
                                            AppIconEntry(
                                                IconSystemUpdate
                                            )
                                            SpacerW6Entry()
                                            AppPlainTextEntry("看全部已装")
                                        }
                                    } else {
                                        AppOutlinedButtonFullEntry(
                                            onClick = {
                                                updatesOnly = true
                                                hapticsTickEntry()
                                            },
                                        ) {
                                            AppIconEntry(
                                                IconSystemUpdate
                                            )
                                            SpacerW6Entry()
                                            AppPlainTextEntry(
                                                "只看有新版（" +
                                                    updateCount + "）"
                                            )
                                        }
                                    }
                                }
                                if (!selecting) {
                                    AppOutlinedButtonFullEntry(
                                        onClick = {
                                            selecting = true
                                            selectedIds = emptySetEntry()
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppIconEntry(
                                            IconDelete
                                        )
                                        SpacerW6Entry()
                                        AppPlainTextEntry("批量卸载")
                                    }
                                } else {
                                    AppButtonFullEntry(
                                        onClick = {
                                            if (selectedIds
                                                    .isNotEmptyEntry()
                                            ) {
                                                showBatchConfirm = true
                                            }
                                        },
                                        enabled =
                                            selectedIds.isNotEmptyEntry(),
                                    ) {
                                        AppPlainTextEntry(
                                            "卸载所选（" +
                                                selectedIds.sizeEntry() + "）"
                                        )
                                    }
                                    AppOutlinedButtonFullEntry(
                                        onClick = {
                                            selectedIds =
                                                if (selectedIds.sizeEntry() ==
                                                    installed.sizeEntry()
                                                ) {
                                                    emptySetEntry()
                                                } else {
                                                    // Perf
                                                    // (v6.66.0):
                                                    // map + toSet
                                                    // copied twice;
                                                    // fill directly.
                                                    runEntry {
                                                        val out =
                                                            linkedHashSetEntry<String>(installed.sizeEntry() * 2)
                                                        for (app in installed) {
                                                            out.addEntry(
                                                                app.id
                                                            )
                                                        }
                                                        out
                                                    }
                                                }
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppPlainTextEntry(
                                            if (selectedIds.sizeEntry() ==
                                                installed.sizeEntry()
                                            ) {
                                                "取消全选"
                                            } else {
                                                "全选"
                                            }
                                        )
                                    }
                                    AppOutlinedButtonFullEntry(
                                        onClick = {
                                            selecting = false
                                            selectedIds = emptySetEntry()
                                            hapticsTickEntry()
                                        },
                                    ) { AppPlainTextEntry("退出多选") }
                                }
                            }
                            if (selecting) {
                                SpacerH6Entry()
                                AppSmallTextEntry(
                                    "点卡片勾选要卸载的 App。" +
                                        "系统会逐个弹确认，" +
                                        "不是一次全删。",
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                        }
                    }
                }
                }
                // installed-favorite-all
                // (v10.373.0): installed but
                // not yet favorited, one
                // confirmed tap into
                // favorites; already
                // favorited untouched.
                if (!selecting) {
                    val installedFavMissingIds =
                        linkedHashSetEntry<String>(
                            installed.sizeEntry() * 2 + 2
                        )
                    var installedFavAlready = 0
                    for (app in installed) {
                        if (app.id in
                            state.favorites
                        ) {
                            installedFavAlready++
                        } else {
                            installedFavMissingIds
                                .addEntry(app.id)
                        }
                    }
                    val installedFavFeedback =
                        installedFavoriteFeedback
                    if (installedFavMissingIds
                            .isNotEmptyEntry() ||
                        installedFavFeedback != null
                    ) {
                        itemEntry(key = "installed-favorite-all", contentType = "installed-favorite-all") {
                            AppColumnEntry(
                                modifier = SharedFillMaxWidth
                            ) {
                                if (installedFavMissingIds
                                        .isNotEmptyEntry()
                                ) {
                                    AppOutlinedButtonFullEntry(
                                        onClick = {
                                            confirmInstalledFavorite =
                                                true
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppIconEntry(
                                            IconFavorite,
                                            modifier =
                                                SharedSize18
                                        )
                                        SpacerW6Entry()
                                        AppPlainTextEntry(
                                            installedFavoriteButtonText(
                                                installedFavMissingIds
                                                    .sizeEntry()
                                            )
                                        )
                                    }
                                }
                                if (installedFavFeedback != null) {
                                    SpacerH6Entry()
                                    AppBodyTextEntry(
                                        installedFavFeedback,
                                        color = appPrimaryColorEntry()
                                    )
                                }
                            }
                            if (confirmInstalledFavorite) {
                                AppAlertDialogEntry(
                                    onDismissRequest = {
                                        confirmInstalledFavorite =
                                            false
                                    },
                                    title = {
                                        AppPlainTextEntry(
                                            installedFavoriteConfirmTitleText()
                                        )
                                    },
                                    text = {
                                        AppPlainTextEntry(
                                            installedFavoriteConfirmText(
                                                installedFavMissingIds
                                                    .sizeEntry(),
                                                installedFavAlready,
                                            )
                                        )
                                    },
                                    confirmButton = {
                                        AppButtonEntry(
                                            onClick = {
                                                confirmInstalledFavorite =
                                                    false
                                                val added =
                                                    state.importFavoritesEntry(
                                                        installedFavMissingIds
                                                    )
                                                installedFavoriteFeedback =
                                                    installedFavoriteFeedbackText(
                                                        added,
                                                        installedFavAlready,
                                                    )
                                                hapticsTickEntry()
                                            },
                                        ) {
                                            AppPlainTextEntry(
                                                installedFavoriteConfirmButtonText(
                                                    installedFavMissingIds
                                                        .sizeEntry()
                                                )
                                            )
                                        }
                                    },
                                    dismissButton = {
                                        AppTextButtonEntry(
                                            onClick = {
                                                confirmInstalledFavorite =
                                                    false
                                            },
                                        ) {
                                            AppPlainTextEntry(
                                                "先不"
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                // installed-big-three (v10.367.0):
                // biggest three of the whole
                // installed list (its head, size
                // descending), combined share of
                // the same total, one tap pre-ticks
                // them into batch uninstall.
                // Search/sort/updates-only do not
                // change this card.
                if (installed.sizeEntry() >= 2) {
                    itemEntry(key = "installed-big-three", contentType = "installed-big-three") {
                        val bigApps = installed.takeCachedEntry(3)
                        var bigBytes = 0L
                        for (bigApp in bigApps) {
                            bigBytes += state.installedEntry(bigApp)?.apkBytes ?: 0L
                        }
                        GroupCard {
                            AppColumnPadding18 {
                                AppTitleBoldTextEntry(
                                    installedBigTitleText()
                                )
                                SpacerH4Entry()
                                AppBodyTextEntry(
                                    installedBigSummaryText(
                                        bigApps.sizeEntry(),
                                        bigBytes,
                                        total,
                                    ),
                                    color = appOnSurfaceVariantColorEntry()
                                )
                                AppBodyTextEntry(
                                    installedBigHintText(selecting),
                                    color = appOnSurfaceVariantColorEntry()
                                )
                                for (bigApp in bigApps) {
                                    val bigInfo = state.installedEntry(bigApp)
                                    SpacerH10Entry()
                                    AppCenterRowEntry(
                                        modifier = SharedFillMaxWidth
                                            .clickableEntry(
                                                role = SharedRoleButton
                                            ) {
                                                if (selecting) {
                                                    selectedIds =
                                                        if (bigApp.id in selectedIds) {
                                                            selectedIds - bigApp.id
                                                        } else {
                                                            selectedIds + bigApp.id
                                                        }
                                                } else {
                                                    onApp(bigApp)
                                                }
                                                hapticsTickEntry()
                                            }
                                            .thenEntry(SharedPaddingVertical6),
                                    ) {
                                        if (selecting) {
                                            AppCheckboxEntry(
                                                checked = bigApp.id in selectedIds,
                                                onCheckedChange = { checked ->
                                                    selectedIds = if (checked) {
                                                        selectedIds + bigApp.id
                                                    } else {
                                                        selectedIds - bigApp.id
                                                    }
                                                    hapticsTickEntry()
                                                }
                                            )
                                        }
                                        AppIconEntry(bigApp, size = 44)
                                        SpacerW12Entry()
                                        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                            AppTitleSemiBoldTextEntry(bigApp.name)
                                            AppBodyTextEntry(
                                                installedBigRowText(
                                                    bigInfo?.apkBytes ?: 0L,
                                                    total,
                                                ),
                                                color = appOnSurfaceVariantColorEntry()
                                            )
                                        }
                                    }
                                }
                                if (!selecting) {
                                    SpacerH12Entry()
                                    AppOutlinedButtonFullEntry(
                                        onClick = {
                                            val picked = linkedHashSetEntry<String>(bigApps.sizeEntry() * 2)
                                            for (bigApp in bigApps) {
                                                picked.addEntry(bigApp.id)
                                            }
                                            selectedIds = picked
                                            selecting = true
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppIconEntry(IconDelete)
                                        SpacerW6Entry()
                                        AppPlainTextEntry(
                                            installedBigPickButtonText(
                                                bigApps.sizeEntry()
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                // non-catalog-installed
                // (v10.378.0): installed on the
                // phone but not in the catalog;
                // tap opens it, row button copies
                // the package name. Hidden while
                // multi-selecting for uninstall.
                if (!selecting &&
                    nonCatalogInstalled.isNotEmptyEntry()
                ) {
                    itemEntry(key = "non-catalog-installed", contentType = "non-catalog-installed") {
                        val shownNonCatalog =
                            if (showAllNonCatalog) {
                                nonCatalogInstalled
                            } else {
                                nonCatalogInstalled
                                    .takeCachedEntry(15)
                            }
                        GroupCard {
                            AppColumnPadding18 {
                                AppTitleBoldTextEntry(
                                    nonCatalogInstalledTitleText(
                                        nonCatalogInstalled
                                            .sizeEntry()
                                    )
                                )
                                SpacerH4Entry()
                                AppBodyTextEntry(
                                    nonCatalogInstalledHintText(),
                                    color = appOnSurfaceVariantColorEntry()
                                )
                                // non-catalog-installed-size
                                // (v10.482.0): whole-card
                                // total, known + unknown
                                // sums back to the title
                                // count.
                                var nonCatalogTotalBytes = 0L
                                var nonCatalogKnown = 0
                                for (other in nonCatalogInstalled) {
                                    if (other.apkBytes > 0) {
                                        nonCatalogTotalBytes +=
                                            other.apkBytes
                                        nonCatalogKnown++
                                    }
                                }
                                SpacerH6Entry()
                                AppBodySemiBoldTextEntry(
                                    nonCatalogInstalledTotalText(
                                        nonCatalogTotalBytes,
                                        nonCatalogKnown,
                                        nonCatalogInstalled
                                            .sizeEntry() -
                                            nonCatalogKnown,
                                    ),
                                    color = appPrimaryColorEntry()
                                )
                                for (other in shownNonCatalog) {
                                    SpacerH10Entry()
                                    AppCenterRowEntry(
                                        modifier = SharedFillMaxWidth
                                            .clickableEntry(
                                                role = SharedRoleButton
                                            ) {
                                                nonCatalogFeedback =
                                                    if (state.openPackage(
                                                            other.packageName
                                                        )
                                                    ) {
                                                        null
                                                    } else {
                                                        nonCatalogInstalledOpenFailedText(
                                                            other.label
                                                        )
                                                    }
                                                hapticsTickEntry()
                                            }
                                            .thenEntry(SharedPaddingVertical6),
                                    ) {
                                        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                            AppTitleSemiBoldTextEntry(other.label)
                                            AppBodyTextEntry(
                                                nonCatalogInstalledRowText(
                                                    other.packageName,
                                                    other.versionName,
                                                    other.apkBytes,
                                                ),
                                                color = appOnSurfaceVariantColorEntry()
                                            )
                                        }
                                        AppIconButtonEntry(
                                            onClick = {
                                                nonCatalogFeedback =
                                                    if (tryCopyTextEntry(
                                                            nonCatalogClipboard,
                                                            other.packageName
                                                        )
                                                    ) {
                                                        nonCatalogInstalledCopiedText(
                                                            other.label
                                                        )
                                                    } else {
                                                        nonCatalogInstalledCopyFailedText()
                                                    }
                                                hapticsTickEntry()
                                            }
                                        ) {
                                            AppDescribedIconEntry(
                                                IconContentCopy,
                                                contentDescription = "复制包名"
                                            )
                                        }
                                        // non-catalog-app-settings
                                        // (v10.429.0): same road
                                        // as catalog installed
                                        // rows; validated package
                                        // name, failure says so.
                                        AppIconButtonEntry(
                                            onClick = {
                                                hapticsTickEntry()
                                                openAppSettings(
                                                    context,
                                                    other.packageName
                                                )
                                            }
                                        ) {
                                            AppDescribedIconEntry(
                                                IconSettings,
                                                contentDescription = "应用设置"
                                            )
                                        }
                                        // non-catalog-uninstall
                                        // (v10.443.0): same
                                        // confirm-then-system
                                        // road as catalog
                                        // installed rows; the
                                        // button only opens the
                                        // confirm dialog, the
                                        // system asks again.
                                        AppIconButtonEntry(
                                            onClick = {
                                                nonCatalogUninstallTarget =
                                                    other
                                                hapticsTickEntry()
                                            }
                                        ) {
                                            AppDescribedIconEntry(
                                                IconDelete,
                                                contentDescription =
                                                    "卸载 " + other.label,
                                                tint = appOnSurfaceVariantColorEntry()
                                            )
                                        }
                                    }
                                }
                                if (!showAllNonCatalog &&
                                    nonCatalogInstalled
                                        .sizeEntry() > 15
                                ) {
                                    SpacerH6Entry()
                                    AppBodyTextEntry(
                                        nonCatalogInstalledMoreText(
                                            shownNonCatalog
                                                .sizeEntry(),
                                            nonCatalogInstalled
                                                .sizeEntry(),
                                        ),
                                        color = appOnSurfaceVariantColorEntry()
                                    )
                                }
                                if (nonCatalogInstalled
                                        .sizeEntry() > 15
                                ) {
                                    SpacerH10Entry()
                                    AppOutlinedButtonFullEntry(
                                        onClick = {
                                            showAllNonCatalog =
                                                !showAllNonCatalog
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppPlainTextEntry(
                                            if (showAllNonCatalog) {
                                                nonCatalogInstalledCollapseText()
                                            } else {
                                                nonCatalogInstalledExpandText(
                                                    nonCatalogInstalled
                                                        .sizeEntry()
                                                )
                                            }
                                        )
                                    }
                                }
                                val currentNonCatalogFeedback =
                                    nonCatalogFeedback
                                if (currentNonCatalogFeedback != null) {
                                    SpacerH6Entry()
                                    AppBodyTextEntry(
                                        currentNonCatalogFeedback,
                                        color = appPrimaryColorEntry()
                                    )
                                }
                            }
                        }
                    }
                }
                if (installed.isNotEmptyEntry()) {
                itemEntry(key = "installed-search", contentType = "installed-search") {
                    AppOutlinedTextFieldEntry(
                        value = installedQuery,
                        onValueChange = {
                            installedQuery = it.takeEntry(100)
                        },
                        modifier = SharedFillMaxWidth,
                        placeholder = {
                            AppPlainTextEntry("在已装里搜名称、作者或包名")
                        },
                        leadingIcon = { AppIconEntry(IconSearch) },
                        trailingIcon = if (installedQuery.isNotEmptyEntry()) {
                            {
                                AppIconButtonEntry(
                                    onClick = { installedQuery = "" }
                                ) {
                                    AppDescribedIconEntry(
                                        IconClose,
                                        contentDescription = "清空搜索"
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = appExtraLargeShapeEntry()
                    )
                }
                itemEntry(key = "installed-sort", contentType = "installed-sort") {
                    AppCenterRowEntry(
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppBoxEntry(modifier = sharedWeightEntry(1f)) {
                            AppTextEntry(
                                "名单 · " + installedFiltered.sizeEntry() + " 个",
                                style = appLabelLargeStyleEntry(),
                                color = appOnSurfaceVariantColorEntry(),
                                modifier = SharedPaddingH16V2
                            )
                        }
                        AppBoxEntry(modifier = SharedPaddingH16V2) {
                            TextButton(
                                onClick = { installedSortMenuOpen = true },
                                shapes = appButtonShapesEntry(),
                                contentPadding = SharedButtonContentPadding,
                                colors = appTextButtonColorsEntry(),
                            ) {
                                AppPlainTextEntry(
                                    "排序：" + when (installedSortMode) {
                                        1 -> "名称"
                                        2 -> "有新版优先"
                                        else -> "占空间"
                                    }
                                )
                            }
                            DropdownMenu(
                                expanded = installedSortMenuOpen,
                                onDismissRequest = { installedSortMenuOpen = false },
                            ) {
                                DropdownMenuItem(
                                    text = { AppPlainTextEntry("占空间") },
                                    leadingIcon = if (installedSortMode == 0) {
                                        {
                                            AppIconEntry(
                                                IconCheckCircle,
                                                modifier = SharedSize16
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        installedSortMode = 0
                                        installedSortMenuOpen = false
                                        hapticsTickEntry()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { AppPlainTextEntry("名称") },
                                    leadingIcon = if (installedSortMode == 1) {
                                        {
                                            AppIconEntry(
                                                IconCheckCircle,
                                                modifier = SharedSize16
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        installedSortMode = 1
                                        installedSortMenuOpen = false
                                        hapticsTickEntry()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { AppPlainTextEntry("有新版优先") },
                                    leadingIcon = if (installedSortMode == 2) {
                                        {
                                            AppIconEntry(
                                                IconCheckCircle,
                                                modifier = SharedSize16
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        installedSortMode = 2
                                        installedSortMenuOpen = false
                                        hapticsTickEntry()
                                    },
                                )
                            }
                        }
                    }
                }
                }
                if (installedQuery.trimEntry().isNotEmptyEntry() ||
                    updatesOnly
                ) {
                    itemEntry(key = "installed-found", contentType = "installed-updates-only") {
                        AppBodyTextEntry(
                            "找到 " + installedFiltered.sizeEntry() + " 个",
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
                if (installed.isNotEmptyEntry() &&
                    installedFiltered.isEmptyEntry()
                ) {
                    itemEntry(key = "installed-search-empty", contentType = "installed-search-empty") {
                        EmptyStateEntry(
                            icon = IconSearchOff,
                            title = if (updatesOnly &&
                                installedQuery.trimEntry()
                                    .isEmptyEntry()
                            ) {
                                "有新版的都装好了"
                            } else {
                                "没搜到已装的"
                            },
                            subtitle = if (updatesOnly) {
                                "点下面看全部已装，或者清空搜索再找。"
                            } else {
                                "换个词试试，或者清空搜索看全部已装。"
                            },
                            actionLabel = if (updatesOnly) {
                                "看全部已装"
                            } else {
                                "清空搜索"
                            },
                            onAction = {
                                installedQuery = ""
                                updatesOnly = false
                            }
                        )
                    }
                }
                val shownInstalled = if (showAllInstalled) {
                    installedSortedShown
                } else {
                    installedSortedShown.takeCachedEntry(15)
                }
                itemsIndexedEntry(
                    shownInstalled,
                    key = { _, app -> app.listKey },
                    contentType = { _, _ -> "installed" },
                ) { index, app ->
                    val info = state.installedEntry(app)
                    val bytes = info?.apkBytes ?: 0L
                    val share = if (total > 0) {
                        bytes.toFloatEntry() / total
                    } else {
                        0f
                    }
                    val animatedShare by animateFloatEntry(
                        targetValue = share,
                        animationSpec = SharedFloatSpring,
                        label = rememberEntry(app.id) {
                            "installed-share-${app.id}"
                        }
                    )
                    AppCardEntry(
                        onClick = {
                            if (selecting) {
                                selectedIds =
                                    if (app.id in selectedIds) {
                                        selectedIds - app.id
                                    } else {
                                        selectedIds + app.id
                                    }
                                hapticsTickEntry()
                            } else {
                                onApp(app)
                            }
                        },
                        modifier = sharedAnimateItem().thenEntry(SharedFillMaxWidth),
                        shape = appLargeShapeEntry(),
                        containerColor = if (selecting && app.id in selectedIds ) { appSecondaryContainerColorEntry() } else { appSurfaceContainerLowColorEntry() },
                    ) {
                        AppColumnPadding16 {
                            AppCenterRowEntry(
                            ) {
                                if (selecting) {
                                    AppCheckboxEntry(
                                        checked =
                                            app.id in selectedIds,
                                        onCheckedChange = { checked ->
                                            selectedIds = if (checked) {
                                                selectedIds + app.id
                                            } else {
                                                selectedIds - app.id
                                            }
                                            hapticsTickEntry()
                                        }
                                    )
                                }
                                AppTitleBoldTextEntry(
                                    (index + 1).toStringEntry(),
                                    color = appPrimaryColorEntry(),
                                    modifier = SharedWidth28
                                )
                                AppIconEntry(app, size = 48)
                                SpacerW12Entry()
                                AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                    AppTitleSemiBoldTextEntry(
                                        app.name
                                    )
                                    AppBodyTextEntry(
                                        "已装 " +
                                            (info?.versionName ?: "未知版本") +
                                            " · 目录 ${app.versionName}",
                                        color = appOnSurfaceVariantColorEntry()
                                    )
                                }
                                AppColumnAllEntry(
                                    horizontalAlignment =
                                        Alignment.End,
                                ) {
                                    AppTitleSmallBoldTextEntry(com.tuxunopen.android.data
                                            .formatSize(bytes))
                                    AppSmallTextEntry(
                                        "占 " +
                                            (share * 100).toIntEntry() + "%",
                                        color = appOnSurfaceVariantColorEntry()
                                    )
                                }
                            }
                            SpacerH10Entry()
                            AppLinearProgressEntry(
                                progress = { animatedShare },
                                modifier = sharedThenClipEntry(SharedFillMaxWidthHeight8, appExtraSmallShapeEntry())
                            )
                            if (!selecting) {
                            SpacerH12Entry()
                            AppColumnSpaced8 {
                                InstallButtonEntry(
                                    app,
                                    installed = info,
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = {
                                        state.cancelDownloadEntry(app)
                                    },
                                    modifier = SharedFillMaxWidth
                                )
                                AppOutlinedButtonEntry(
                                    modifier = SharedFillMaxWidth,
                                    onClick = {
                                        uninstallTarget = app
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppIconEntry(
                                        IconDelete
                                    )
                                    SpacerW6Entry()
                                    AppPlainTextEntry("卸载")
                                }
                                // installed-app-settings
                                // (v10.311.0)
                                AppOutlinedButtonEntry(
                                    modifier = SharedFillMaxWidth,
                                    onClick = {
                                        hapticsTickEntry()
                                        openAppSettings(
                                            context,
                                            app.packageName
                                        )
                                    },
                                ) {
                                    AppIconEntry(
                                        IconSettings
                                    )
                                    SpacerW6Entry()
                                    AppPlainTextEntry("应用设置")
                                }
                            }
                            }
                        }
                    }
                }
                if (installedFiltered.sizeEntry() > 15) {
                    itemEntry(key = "installed-expand", contentType = "installed-expand") {
                        AppTextButtonEntry(
                            onClick = {
                                showAllInstalled = !showAllInstalled
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (showAllInstalled) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        installedFiltered.sizeEntry() + " 个"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
    if (showBatchConfirm) {
        // Slim (v6.11.0): remembered on its real inputs.
        val targets = rememberEntry(installed, selectedIds) {
            // Perf (v10.33.0): dialog re-entry cache;
            // same targets, same order.
            batchTargetsCached(installed, selectedIds)
                ?: runEntry {
            // Perf (v6.63.0): filter copied; collect direct.
            val out = arrayListEntry<CatalogApp>(selectedIds.sizeEntry())
            for (app in installed) {
                if (app.id in selectedIds) out.addEntry(app)
            }
            batchTargetsStore(installed, selectedIds, out)
            out
                }
        }
        AppAlertDialogEntry(
            onDismissRequest = { showBatchConfirm = false },
            title = { AppPlainTextEntry("卸载所选 ${targets.sizeEntry()} 个？") },
            text = {
                AppColumnEntry(
                    modifier = Modifier.verticalScrollWithScrollbarEntry(),
                ) {
                    AppPlainTextEntry(
                                            // Perf (v6.66.0):
                                            // joinToString lambda
                                            // pass; build directly.
                                            buildString {
                                                var first = true
                                                for (app in targets) {
                                                    if (!first) {
                                                        appendEntry('、')
                                                    }
                                                    first = false
                                                    appendEntry(app.name)
                                                }
                                            } +
                        "。\n系统会逐个弹卸载确认，" +
                        "每个都要你点一次；中途取消某个，" +
                        "后面的还会继续问。数据会一起删掉，" +
                            "想装回来随时能在商店里重新下载。"
                    )
                }
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        showBatchConfirm = false
                        selecting = false
                        selectedIds = emptySetEntry()
                        uninstallQueue = targets
                        val first = targets.firstDirectOrNull()
                        if (first != null) {
                            val intent = uninstallIntentOrNullEntry(
                                first.packageName
                            )
                            if (intent == null) {
                                uninstallQueue = emptyListEntry()
                            } else {
                                try {
                                    uninstallLauncher?.launch(intent)
                                } catch (_: Exception) {
                                    uninstallQueue = emptyListEntry()
                                }
                            }
                        }
                    },
                ) { AppPlainTextEntry("开始卸载") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = { showBatchConfirm = false },
                ) { AppPlainTextEntry("取消") }
            }
        )
    }
    uninstallTarget?.letEntry { app ->
        AppAlertDialogEntry(
            onDismissRequest = { uninstallTarget = null },
            title = { AppPlainTextEntry("卸载 ${app.name}" + "？") },
            text = {
                AppPlainTextEntry(
                    "会打开系统卸载界面，确认后这个 App " +
                        "和它的数据都会被删掉。" +
                        "想装回来随时能在商店里重新下载。"
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        uninstallTarget = null
                        val intent = uninstallIntentOrNullEntry(
                            app.packageName
                        )
                        if (intent == null) {
                            toastMakeTextEntry(
                                context,
                                "这个 App 记录的包名不对，" +
                                    "调不起卸载，可以去系统" +
                                    "设置里手动卸。",
                                SharedToastLengthShort,
                            ).showEntry()
                        } else {
                            context.safeStartActivityEntry(
                                intent,
                                "调不起系统卸载界面，" +
                                    "可以去系统设置里手动卸。"
                            )
                        }
                    },
                ) { AppPlainTextEntry("去卸载") }
            },
            dismissButton = {
                AppTextButtonEntry( onClick = { uninstallTarget = null }) {
                    AppPlainTextEntry("取消")
                }
            }
        )
    }
    // non-catalog-uninstall (v10.443.0):
    // confirm first, then the same
    // validated system uninstall road as
    // catalog rows. Returning from the
    // system screen refreshes the list
    // through the installed tick, so a
    // removed row disappears on its own;
    // cancelling there keeps the row and
    // nothing claims success.
    nonCatalogUninstallTarget?.letEntry { other ->
        AppAlertDialogEntry(
            onDismissRequest = {
                nonCatalogUninstallTarget = null
            },
            title = {
                AppPlainTextEntry(
                    nonCatalogUninstallTitleText(
                        other.label
                    )
                )
            },
            text = {
                AppPlainTextEntry(
                    nonCatalogUninstallConfirmText(
                        other.label
                    )
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        nonCatalogUninstallTarget = null
                        val intent =
                            uninstallIntentOrNullEntry(
                                other.packageName
                            )
                        if (intent == null) {
                            nonCatalogFeedback =
                                nonCatalogUninstallFailedText(
                                    other.label
                                )
                        } else {
                            context.safeStartActivityEntry(
                                intent,
                                nonCatalogUninstallFailedText(
                                    other.label
                                )
                            )
                        }
                        hapticsTickEntry()
                    },
                ) { AppPlainTextEntry("去卸载") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        nonCatalogUninstallTarget = null
                    }
                ) {
                    AppPlainTextEntry("先留着")
                }
            }
        )
    }
}

@Composable
internal fun SwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    // Whole row toggles (v1.8.0 audit): tapping the label used
    // to do nothing, only the switch itself worked.
    AppCenterRowEntry(
        modifier = SharedFillMaxWidth
            .toggleableEntry(
                value = checked,
                role = SharedRoleSwitch,
            ) { onCheckedChange(it) }
            .thenEntry(SharedPaddingH18V12),
    ) {
        AppCenterBoxEntry(
            modifier = sharedThenClipEntry(SharedSize44, appLargeShapeEntry())
                .thenEntry(sharedBackgroundModifierEntry(
                    appSecondaryContainerColorEntry())),
        ) {
            AppIconEntry(
                icon,
                tint = appOnSecondaryContainerColorEntry()
            )
        }
        SpacerW16Entry()
        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
            AppTitleTextEntry(
                title,
                maxLines = 1,
                overflow = SharedOverflowEllipsis
            )
            AppBodyTextEntry(
                subtitle,
                color = appOnSurfaceVariantColorEntry()
            )
        }
        AppSwitchEntry(
            checked,
            onCheckedChange = null,
            modifier = Modifier.semanticsEntry {
                contentDescription = title
            }
        )
    }
}

@Composable
private fun SettingsScreen(
    state: StoreState,
    onBack: () -> Unit,
    onOpenStorage: () -> Unit = {},
    onOpenInbox: () -> Unit = {},
    onOpenUpdatePolicy: () -> Unit = {},
) {
    val s = state.settings
    AppColumnFillMaxSize {
        SubTopBarEntry("设置", onBack)
        AppColumnSpaced10Entry(modifier = SharedFillMaxSize
                .verticalScrollWithScrollbarEntry()
                .thenEntry(SharedPaddingH16V12)) {
            SectionTitleEntry("下载与目录")
            GroupCard {
                SwitchRowEntry(
                    IconRefresh, "目录自动刷新",
                    "打开商店时自动拉最新目录",
                    s.autoRefresh,
                ) { state.updateSettingsEntry(s.copy(autoRefresh = it)) }
                CatalogSourceCard(state)
                SwitchRowEntry(
                    IconWifi, "仅 Wi-Fi 下载",
                    "没连 Wi-Fi 时不下载，省流量",
                    s.wifiOnly,
                ) { state.updateSettingsEntry(s.copy(wifiOnly = it)) }
                DownloadPlanCard(state)
                MenuRowEntry(
                    IconSystemUpdate,
                    "更新策略",
                    AutoUpdatePolicy.summary(state.settings),
                ) {
                    onOpenUpdatePolicy()
                }
                DownloadRetryCard(state)
                PreloadSettingsCard(state)
                SwitchRowEntry(
                    IconSystemUpdate, "下载完成自动安装",
                    "下完校验通过就直接打开系统安装界面，不用再点待安装",
                    state.autoInstall,
                ) { state.updateAutoInstallEntry(it) }
                AppColumnPaddingH18V10 {
                    AppCenterRowEntry() {
                        AppIconEntry(
                            IconDownload,
                            tint = appPrimaryColorEntry()
                        )
                        SpacerW16Entry()
                        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                            AppTitleTextEntry(
                                "同时下载几个"
                            )
                            AppBodyTextEntry(
                                "一次最多同时下几个 App，其余排队。" +
                                    "网速慢或流量贵时选 1。",
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                    SpacerH8Entry()
                    AppRowSpaced8 {
                        for (n in 1..3) {
                            AppFilterChipEntry(
                                selected = s.downloadConcurrency == n,
                                onClick = {
                                    state.updateSettingsEntry(
                                        s.copy(downloadConcurrency = n)
                                    )
                                },
                                label = { AppPlainTextEntry("$n 个") }, border = appFilterChipBorderEntry(true, s.downloadConcurrency == n)
                            )
                        }
                    }
                }
                SwitchRowEntry(
                    IconCloudOff, "离线模式",
                    "开着时目录不刷新、新下载会被拦下、" +
                        "没缓存的图标不拉；正在下的不会被掐断，" +
                        "已下载的安装包照样能装",
                    state.offlineMode,
                ) { state.updateOfflineModeEntry(it) }
                // keep-awake-while-downloading
                // (v10.469.0): screen stays
                // on while a download runs.
                SwitchRowEntry(
                    IconScreenRotation,
                    keepAwakeTitleText(),
                    keepAwakeSubtitleText(
                        state.keepAwakeWhileDownloading
                    ),
                    state.keepAwakeWhileDownloading,
                ) {
                    state.updateKeepAwakeWhileDownloading(it)
                }
                AppColumnPaddingH18V10 {
                    AppCenterRowEntry() {
                        AppIconEntry(
                            IconSpeed,
                            tint = appPrimaryColorEntry()
                        )
                        SpacerW16Entry()
                        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                            AppTitleTextEntry(
                                "下载限速"
                            )
                            AppBodyTextEntry(
                                "现在选的是「" +
                                    com.tuxunopen.android.data
                                        .formatSpeedLimit(
                                            state.speedLimitKbps,
                                        ) +
                                    "」。所有下载加起来不超过" +
                                    "这个速度，立即生效，" +
                                    "正在下的也会被压住。",
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                    SpacerH8Entry()
                    AppFlowRowFillSpaced8 {
                        for (kbps in com.tuxunopen.android.data
                            .downloadSpeedLimitPresetsKbps) {
                            AppFilterChipEntry(
                                selected =
                                    state.speedLimitKbps == kbps,
                                onClick = {
                                    state.updateSpeedLimitKbpsEntry(kbps)
                                },
                                label = {
                                    AppPlainTextEntry(
                                        com.tuxunopen.android.data
                                            .formatSpeedLimit(kbps)
                                    )
                                }, border = appFilterChipBorderEntry(true, state.speedLimitKbps == kbps)
                            )
                        }
                    }
                }
            }
            SectionTitleEntry("通知")
            GroupCard {
                SwitchRowEntry(
                    IconNotifications, "下载完成提醒",
                    "下载时在通知栏显示进度和暂停/取消，下完发一条通知点它安装",
                    s.notifyDone,
                ) { state.updateSettingsEntry(s.copy(notifyDone = it)) }
                SwitchRowEntry(
                    IconSystemUpdate, "更新提醒",
                    "目录刷新发现已装 App 有新版时发一条通知",
                    state.updateNotify,
                ) { state.updateUpdateNotifyEntry(it) }
                SwitchRowEntry(
                    IconNewReleases, "目录变更提醒",
                    "目录新增、更新、下架 App 时记进通知中心",
                    s.notifyCatalogChanges,
                ) {
                    state.updateSettingsEntry(
                        s.copy(notifyCatalogChanges = it)
                    )
                }
                MenuRowEntry(
                    IconNotifications,
                    "通知中心",
                    when {
                        state.inbox.isEmptyEntry() ->
                            "更新、下载、目录变更统一收件箱"
                        state.inboxUnread > 0 ->
                            "有 ${state.inboxUnread} 条未读"
                        else -> "共 ${state.inbox.sizeEntry()} 条"
                    },
                ) { onOpenInbox() }
                AppCenterRowEntry(
                    modifier = SharedFillMaxWidthPaddingH18V12,
                ) {
                    AppIconEntry(
                        IconNotificationsActive,
                        tint = appPrimaryColorEntry()
                    )
                    SpacerW16Entry()
                    AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                        AppTitleTextEntry(
                            "单应用更新订阅"
                        )
                        // Slim (v6.11.0): filter+map reran on
                        // every recomposition; remembered on
                        // the catalog and subscriptions now.
                        // Perf (v6.63.0): filter+map built
                        // every name; only count + first 5
                        // show. Count and cap in one pass.
                        val subscribed = rememberEntry(
                            state.apps, state.subscriptions,
                        ) {
                            // Perf (v10.16.0): the
                            // subscribed ids resolve
                            // through the central id
                            // index, sorted back into
                            // catalog order; same
                            // count and first five.
                            val byId = state.appsByIdEntry()
                            val index = state.appsIndexEntry()
                            val hits =
                                arrayListEntry<CatalogApp>(state.subscriptions.sizeEntry())
                            for (id in state.subscriptions) {
                                val app = byId[id]
                                if (app != null) {
                                    hits.addEntry(app)
                                }
                            }
                            hits.sortWithEntry(
                                catalogIndexComparator(index)
                            )
                            val names = arrayListEntry<String>(5)
                            for (app in hits) {
                                if (names.sizeEntry() >= 5) break
                                names.addEntry(app.name)
                            }
                            hits.sizeEntry() to names
                        }
                        AppBodyTextEntry(
                            if (state.subscriptions.isEmptyEntry()) {
                                "还没订阅。在任意 App 详情页打开" +
                                    "「更新提醒订阅」，装着的它" +
                                    "有新版就发通知。"
                            } else {
                                "已订阅 ${state.subscriptions.sizeEntry()} 个" +
                                    if (subscribed.firstEntry() > 0) {
                                        "：" + subscribed.secondEntry()
                                            .joinEntry("、") +
                                            if (subscribed.firstEntry() > 5) {
                                                "等"
                                            } else {
                                                ""
                                            }
                                    } else {
                                        ""
                                    } +
                                    "。装着的有新版就发通知，" +
                                    "上面的总开关关着也提醒；" +
                                    "忽略了更新的不提醒。"
                            },
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
                // System permission honesty: switches above do
                // nothing if Android notifications are off.
                val notifContext = appContextEntry()
                val notifGranted =
                    SharedSdkInt <
                        SharedVersionCodeTiramisu ||
                        notifContext.checkSelfPermission(
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                AppCenterRowEntry(
                    modifier = SharedFillMaxWidthPaddingH18V12,
                ) {
                    AppIconEntry(
                        IconNotifications,
                        tint = appPrimaryColorEntry()
                    )
                    SpacerW16Entry()
                    AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                        AppTitleTextEntry(
                            "系统通知权限"
                        )
                        AppBodyTextEntry(
                            if (notifGranted) {
                                "已开启，上面的提醒能发出来"
                            } else {
                                "没开启，提醒发不出来。" +
                                    "点右边去系统设置打开。"
                            },
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                    if (!notifGranted) {
                        AppTextButtonEntry(
                            onClick = {
                                hapticsTickEntry()
                                try {
                                    notifContext.safeStartActivityEntry(
                                        intentEntry(
                                            Settings
                                                .ACTION_APP_NOTIFICATION_SETTINGS,
                                        ).putExtra(
                                            Settings.EXTRA_APP_PACKAGE,
                                            notifContext.packageName,
                                        )
                                    )
                                } catch (_: Exception) {
                                    // Never silent (v3.0.0
                                    // external-jump audit).
                                    try {
                                        Toast
                                            .makeText(
                                                notifContext,
                                                "没打开通知设置，" +
                                                    "请到系统设置里" +
                                                    "给 TuxunOpen " +
                                                    "开通知",
                                                Toast
                                                    .LENGTH_SHORT,
                                            ).showEntry()
                                    } catch (_: Exception) {
                                    }
                                }
                            },
                        ) { AppPlainTextEntry("去开启") }
                    }
                }
                // notification-channels
                // (v10.532.0): the four system
                // channels (download progress /
                // download done / updates /
                // subscriptions) shown with their
                // real system state. The row
                // above only proves the app-level
                // permission; a channel switched
                // off from the shade used to stay
                // invisible here while the page
                // claimed reminders could send.
                // Tapping opens that channel's
                // system settings page; a channel
                // that was never created is first
                // created with the exact id, name
                // and importance its notifier
                // uses, an existing one is never
                // recreated so user tuning stays.
                // Returning from system settings
                // re-reads the states on resume.
                var channelTick by
                    rememberZeroIntStateEntry()
                val channelLifecycleOwner =
                    LocalLifecycleOwner.current
                DisposableEffect(channelLifecycleOwner) {
                    val observer =
                        LifecycleEventObserver { _, event ->
                            if (event ==
                                Lifecycle.Event.ON_RESUME
                            ) {
                                channelTick++
                            }
                        }
                    channelLifecycleOwner.lifecycle
                        .addObserver(observer)
                    onDispose {
                        channelLifecycleOwner.lifecycle
                            .removeObserver(observer)
                    }
                }
                val channelManager =
                    rememberEntry(channelTick) {
                        notifContext.getSystemService(
                            NotificationManager::class.java
                        )
                    }
                fun channelSubtitle(id: String): String {
                    if (!notifGranted) {
                        return "系统通知权限没开，" +
                            "这一类也发不出来"
                    }
                    val channel = channelManager
                        ?.getNotificationChannel(id)
                    return when {
                        channel == null ->
                            "还没发过这类通知，" +
                                "点开先建好再去系统里调"
                        channel.importance ==
                            NotificationManager
                                .IMPORTANCE_NONE ->
                            "系统里已关闭，这一类" +
                                "发不出来，点开去打开"
                        else ->
                            "系统里已开启，点开能调" +
                                "响铃和震动"
                    }
                }
                fun openChannelSettings(
                    id: String,
                    name: String,
                    importance: Int,
                ) {
                    hapticsTickEntry()
                    try {
                        if (channelManager
                                ?.getNotificationChannel(id) ==
                            null
                        ) {
                            channelManager
                                ?.createNotificationChannel(
                                    NotificationChannel(
                                        id, name, importance,
                                    )
                                )
                        }
                        notifContext.safeStartActivityEntry(
                            intentEntry(
                                Settings
                                    .ACTION_CHANNEL_NOTIFICATION_SETTINGS,
                            ).putExtra(
                                Settings.EXTRA_APP_PACKAGE,
                                notifContext.packageName,
                            ).putExtra(
                                Settings.EXTRA_CHANNEL_ID,
                                id,
                            )
                        )
                    } catch (_: Exception) {
                        try {
                            notifContext
                                .safeStartActivityEntry(
                                    intentEntry(
                                        Settings
                                            .ACTION_APP_NOTIFICATION_SETTINGS,
                                    ).putExtra(
                                        Settings
                                            .EXTRA_APP_PACKAGE,
                                        notifContext.packageName,
                                    )
                                )
                        } catch (_: Exception) {
                            try {
                                Toast.makeText(
                                    notifContext,
                                    "没打开通知分类设置，" +
                                        "请到系统设置里" +
                                        "找 TuxunOpen 的通知",
                                    Toast.LENGTH_SHORT,
                                ).showEntry()
                            } catch (_: Exception) {
                            }
                        }
                    }
                }
                MenuRowEntry(
                    IconDownload, "下载进度通知",
                    channelSubtitle("download-progress"),
                ) {
                    openChannelSettings(
                        "download-progress", "下载进度",
                        NotificationManager.IMPORTANCE_LOW,
                    )
                }
                MenuRowEntry(
                    IconNotificationsActive, "下载完成通知",
                    channelSubtitle("downloads"),
                ) {
                    openChannelSettings(
                        "downloads", "下载完成",
                        NotificationManager
                            .IMPORTANCE_DEFAULT,
                    )
                }
                MenuRowEntry(
                    IconSystemUpdate, "更新提醒通知",
                    channelSubtitle("updates"),
                ) {
                    openChannelSettings(
                        "updates", "更新提醒",
                        NotificationManager
                            .IMPORTANCE_DEFAULT,
                    )
                }
                MenuRowEntry(
                    IconNewReleases, "订阅提醒通知",
                    channelSubtitle("subscriptions"),
                ) {
                    openChannelSettings(
                        "subscriptions", "订阅提醒",
                        NotificationManager
                            .IMPORTANCE_DEFAULT,
                    )
                }
            }
            // system-section (v10.533.0):
            // battery-optimization state for
            // background downloads plus the
            // store's own system app-info
            // page. Downloads run in the
            // background (progress notice
            // v10.531.0), but whether the
            // system battery optimization may
            // pause the store was invisible
            // here; installed apps could jump
            // to their app-info page since
            // v10.309.0, the store itself
            // could not. State is read live
            // and re-read on resume; no
            // exemption permission is
            // requested, the user decides on
            // the system page.
            SectionTitleEntry("系统")
            GroupCard {
                val systemContext = appContextEntry()
                var systemTick by
                    rememberZeroIntStateEntry()
                val systemLifecycleOwner =
                    LocalLifecycleOwner.current
                DisposableEffect(systemLifecycleOwner) {
                    val observer =
                        LifecycleEventObserver { _, event ->
                            if (event ==
                                Lifecycle.Event.ON_RESUME
                            ) {
                                systemTick++
                            }
                        }
                    systemLifecycleOwner.lifecycle
                        .addObserver(observer)
                    onDispose {
                        systemLifecycleOwner.lifecycle
                            .removeObserver(observer)
                    }
                }
                // 1 = exempt, 0 = restricted,
                // -1 = could not read.
                val batteryState =
                    rememberEntry(systemTick) {
                        try {
                            val power = systemContext
                                .getSystemService(
                                    PowerManager::class.java
                                )
                            if (power == null) {
                                -1
                            } else if (power
                                    .isIgnoringBatteryOptimizations(
                                        systemContext
                                            .packageName
                                    )
                            ) {
                                1
                            } else {
                                0
                            }
                        } catch (_: Exception) {
                            -1
                        }
                    }
                fun batterySubtitle(): String =
                    when (batteryState) {
                        1 -> "系统已把商店放行，" +
                            "后台下载不会被" +
                            "电池优化暂停"
                        0 -> "系统电池优化管着商店，" +
                            "切到后台下载可能被" +
                            "暂停，点开去放行"
                        else -> "读不到系统电池优化" +
                            "状态，点开去系统里看"
                    }
                MenuRowEntry(
                    IconBatteryChargingFull, "电池优化",
                    batterySubtitle(),
                ) {
                    hapticsTickEntry()
                    try {
                        systemContext.startActivity(
                            intentEntry(
                                Settings
                                    .ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS
                            )
                        )
                    } catch (_: Exception) {
                        openAppSettings(
                            systemContext,
                            systemContext.packageName,
                        )
                    }
                }
                MenuRowEntry(
                    IconInfo, "TuxunOpen 应用信息",
                    "清缓存、改权限、强行停止、" +
                        "看占用都在系统这一页",
                ) {
                    hapticsTickEntry()
                    openAppSettings(
                        systemContext,
                        systemContext.packageName,
                    )
                }
            }
            // record-history (v10.467.0):
            // pause recording search
            // words and recently viewed
            // apps; old records stay.
            SectionTitleEntry("隐私")
            GroupCard {
                SwitchRowEntry(
                    IconHistory,
                    recordHistoryTitleText(),
                    recordHistorySubtitleText(
                        state.recordHistory
                    ),
                    state.recordHistory,
                ) { state.updateRecordHistory(it) }
            }
            SectionTitleEntry("外观与反馈")
            GroupCard {
                SwitchRowEntry(
                    IconPalette, "动态颜色",
                    "跟着壁纸变色（Android 12 以上）",
                    s.dynamicColor,
                ) { state.updateSettingsEntry(s.copy(dynamicColor = it)) }
                SwitchRowEntry(
                    IconDarkMode, "AMOLED 纯黑深色",
                    "深色模式下背景变纯黑，OLED 屏更省电；浅色时不生效",
                    state.amoledDark,
                ) { state.updateAmoledDarkEntry(it) }
                SwitchRowEntry(
                    IconVibration, "震动反馈",
                    "点按和切换时轻轻震一下",
                    s.haptics,
                ) { state.updateSettingsEntry(s.copy(haptics = it)) }
                // update-badge (v10.472.0):
                // hide the bottom-bar
                // update-count badge.
                SwitchRowEntry(
                    IconSystemUpdate,
                    updateBadgeTitleText(),
                    updateBadgeSubtitleText(
                        state.showUpdateBadge
                    ),
                    state.showUpdateBadge,
                ) {
                    state.updateShowUpdateBadge(it)
                }
                // row-stars (v10.473.0):
                // hide the star count on
                // standard list rows.
                SwitchRowEntry(
                    IconStar,
                    rowStarsTitleText(),
                    rowStarsSubtitleText(
                        state.showRowStars
                    ),
                    state.showRowStars,
                ) {
                    state.updateShowRowStars(it)
                }
                AccessibilityFontCard(state)
                AppColumnPaddingH18V10 {
                    AppCenterRowEntry() {
                        AppIconEntry(IconDarkMode)
                        SpacerW12Entry()
                        Column {
                            AppLargeTextEntry("深色模式")
                            AppBodyTextEntry(
                                "跟随系统、一直浅色或一直深色",
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                    SpacerH8Entry()
                    AppRowSpaced8 {
                        for ((mode, label) in THEME_MODES) {
                            AppFilterChipEntry(
                                selected = state.settings.themeMode == mode,
                                onClick = {
                                    state.updateSettingsEntry(
                                        state.settings.copy(themeMode = mode)
                                    )
                                },
                                label = { AppPlainTextEntry(label) }, border = appFilterChipBorderEntry(true, state.settings.themeMode == mode)
                            )
                        }
                    }
                }
            }
            // start-tab (v10.468.0): pick
            // the page a plain launch
            // lands on; no jump now.
            GroupCard {
                AppColumnPaddingH18V10 {
                    AppCenterRowEntry() {
                        AppIconEntry(IconHome)
                        SpacerW12Entry()
                        Column {
                            AppLargeTextEntry(
                                startTabTitleText()
                            )
                            AppBodyTextEntry(
                                startTabSubtitleText(
                                    state.startTab
                                ),
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                    SpacerH8Entry()
                    AppRowSpaced8 {
                        for ((key, label) in START_TABS) {
                            AppFilterChipEntry(
                                selected = state.startTab == key,
                                onClick = {
                                    state.updateStartTab(key)
                                },
                                label = { AppPlainTextEntry(label) }, border = appFilterChipBorderEntry(true, state.startTab == key)
                            )
                        }
                    }
                }
            }
            var moreSettings by rememberSaveableFalseStateEntry()
            GroupCard {
                MenuRowEntry(
                    if (moreSettings) IconExpandLess
                    else IconExpandMore,
                    "更多设置",
                    if (moreSettings) "收起存储与数据管理"
                    else "存储、清理缓存、备份与恢复默认都在这里",
                ) {
                    moreSettings = !moreSettings
                    hapticsTickEntry()
                }
            }
            AppFadeVisibilityEntry(moreSettings) {
                AppColumnSpaced10 {
                    SectionTitleEntry("存储")
                    GroupCard {
                        StoragePolicyRows(state)
                        MenuRowEntry(
                            IconStorage,
                            "存储占用管理",
                            "缓存、离线包、记录各占多少，分项清理",
                        ) { onOpenStorage() }
                    }
                    SectionTitleEntry("数据管理")
                    DataManagementCard(state)
                    SettingsBackupCard(state)
                }
            }
            SpacerH24Entry()
        }
    }
}

/**
 * Settings data-management group (v0.9.0): cache, records,
 * history, ignored updates, favorites and reset in one place.
 * Destructive clears ask first; every row acts on real stores.
 */
@Composable
private fun DataManagementCard(state: StoreState) {
    val context = appContextEntry()
    var tick by rememberZeroIntStateEntry()
    var feedback by rememberEmptyStringStateEntry()
    var confirm by rememberNullState<String>()
    // refresh-note-subpages
    // (v10.481.0): only show the
    // refresh result after the
    // catalog row's own tap.
    var tappedRefresh by rememberFalseStateEntry()
    @Suppress("UNUSED_EXPRESSION")
    tick
    val cacheBytes = rememberEntry(tick) {
        StorageCleaner.cacheBytes(context)
    }
    val recordCount = rememberEntry(tick) {
        // Perf (v10.10.0): count() answers without
        // building every record; same number.
        DownloadRecords.countDownloadRecordsEntry(context)
    }
    val searchCount = rememberEntry(tick) {
        SearchHistoryStore.load(context).sizeEntry()
    }
    GroupCard {
        // download-cache-clean-confirm
        // (v10.332.0): ask first with the
        // total and what goes / stays;
        // empty cache says so instead.
        MenuRowEntry(
            IconCleaningServices,
            "清理下载缓存",
            "已下载安装包和图标缓存共 " +
                com.tuxunopen.android.data.formatSize(cacheBytes) +
                "，点了先确认再清",
        ) {
            if (cacheBytes > 0) {
                confirm = "cache"
            } else {
                feedback = "现在没有可清理的" +
                    "下载缓存，下好的安装包和" +
                    "图标缓存都是空的。"
                tick++
            }
            hapticsTickEntry()
        }
        MenuRowEntry(
            IconRefresh,
            "清理图标缓存",
            "只删缓存的 App 图标和截图，下次打开重新加载",
        ) {
            val freed = StorageCleaner
                .cleanIcons(context)
            feedback = "图标缓存已清理 " +
                com.tuxunopen.android.data.formatSize(freed) + "。"
            tick++
            hapticsTickEntry()
        }
        MenuRowEntry(
            IconHistory,
            "清空下载记录",
            if (recordCount == 0) {
                "现在没有下载记录"
            } else {
                "删掉 $recordCount 条下载记录，不影响已装的 App"
            },
        ) {
            if (recordCount > 0) confirm = "records"
        }
        MenuRowEntry(
            IconSearchOff,
            "清空搜索与浏览记录",
            "搜索记录 $searchCount 条、最近看过 " +
                "${state.recentlyViewed.sizeEntry()} 个，一起删掉",
        ) {
            if (searchCount > 0 || state.recentlyViewed.isNotEmptyEntry()) {
                confirm = "history"
            }
        }
        MenuRowEntry(
            IconSystemUpdate,
            "恢复忽略的更新",
            if (state.ignoredUpdates.isEmptyEntry()) {
                "没有被忽略的更新"
            } else {
                "让 ${state.ignoredUpdates.sizeEntry()} 个被忽略的更新" +
                    "重新出现在更新页"
            },
        ) {
            if (state.ignoredUpdates.isNotEmptyEntry()) {
                state.setIgnoredEntry(emptySetEntry())
                feedback = "被忽略的更新已恢复，去更新页看看。"
                tick++
                hapticsTickEntry()
            }
        }
        MenuRowEntry(
            IconFavorite,
            "清空收藏、标签与分组",
            if (state.favorites.isEmptyEntry()) {
                "现在没有收藏"
            } else {
                "删掉 ${state.favorites.sizeEntry()} 个收藏、标签和分组"
            },
        ) {
            if (state.favorites.isNotEmptyEntry()) confirm = "favorites"
        }
        MenuRowEntry(
            IconInfo,
            "目录信息",
            "共 ${state.apps.sizeEntry()} 个 App，目录生成于 " +
                com.tuxunopen.android.data.formatDate(
                    state.catalogState?.catalog?.generatedAt,
                ) + "，点一下刷新",
        ) {
            // refresh-note-subpages
            // (v10.481.0)
            tappedRefresh = true
            state.dismissRefreshNoteEntry()
            state.refreshEntry()
            hapticsTickEntry()
        }
        MenuRowEntry(
            IconRefresh,
            "恢复默认设置",
            resetSettingsRowSubtitleText(),
        ) { confirm = "reset" }
        AppFadeVisibilityEntry(feedback.isNotEmptyEntry()) {
            AppBodySemiBoldTextEntry(
                feedback,
                color = appPrimaryColorEntry(),
                modifier = SharedPaddingH18V10
            )
        }
        // refresh-note-subpages
        // (v10.481.0): the catalog row
        // refresh result shows here,
        // offline included.
        val refreshNote = state.refreshNote
        if (tappedRefresh &&
            !refreshNote.isNullOrBlankEntry()
        ) {
            AppBodySemiBoldTextEntry(
                refreshNote ?: "",
                color = appPrimaryColorEntry(),
                modifier = SharedPaddingH18V10
            )
        }
    }
    val confirmKind = confirm
    if (confirmKind != null) {
        val (title, body, actionLabel) = when (confirmKind) {
            "records" -> tripleEntry(
                "清空下载记录？",
                "记录删掉就找不回来了，已装的 App 不受影响。",
                "清空"
            )
            "history" -> tripleEntry(
                "清空搜索与浏览记录？",
                "搜索记录和最近看过都会删掉。",
                "清空"
            )
            "favorites" -> tripleEntry(
                "清空收藏、标签与分组？",
                "收藏、标签和分组都会删掉，删之前可以先在" +
                    "「我的收藏」里导出备份。",
                "清空"
            )
            // download-cache-clean-confirm
            // (v10.332.0)
            "cache" -> tripleEntry(
                "清理下载缓存？",
                downloadCacheCleanConfirmText(cacheBytes),
                "清理"
            )
            else -> tripleEntry(
                "恢复默认设置？",
                resetSettingsConfirmText(),
                "恢复默认"
            )
        }
        AppAlertDialogEntry(
            onDismissRequest = { confirm = null },
            title = { AppPlainTextEntry(title) },
            text = { AppPlainTextEntry(body) },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        when (confirmKind) {
                            "records" -> {
                                DownloadRecords.clearDownloadRecordsEntry(context)
                                feedback = "下载记录已清空。"
                            }
                            "history" -> {
                                com.tuxunopen.android.data
                                    .SearchHistoryStore.clear(context)
                                state.clearRecentlyViewedEntry()
                                feedback = "搜索与浏览记录已清空。"
                            }
                            "favorites" -> {
                                state.clearFavoritesEntry()
                                feedback = "收藏、标签与分组已清空。"
                            }
                            // download-cache-clean-
                            // confirm (v10.332.0):
                            // same clean + feedback
                            // as the old direct tap.
                            "cache" -> {
                                val freed = StorageCleaner
                                    .clean(context)
                                feedback = "已清理 " +
                                    com.tuxunopen.android.data.formatSize(freed) +
                                    "。下好的安装包也删了，需要时重新下载。"
                            }
                            else -> {
                                state.updateSettingsEntry(
                                    com.tuxunopen.android.data
                                        .StoreSettings()
                                )
                                state.updateFontScaleLevelEntry(0)
                                state.updateAutoInstallEntry(false)
                                state.updateAmoledDarkEntry(false)
                                state.updateUpdateNotifyEntry(true)
                                // reset-settings-complete
                                // (v10.494.0): the newer
                                // settings, download plan
                                // and traffic budget reset
                                // through the same setters
                                // the settings rows use, to
                                // the defaults those stores
                                // read back.
                                state.updateRecordHistory(true)
                                state.updateStartTab("home")
                                state.updateKeepAwakeWhileDownloading(false)
                                state.updateShowUpdateBadge(true)
                                state.updateShowRowStars(true)
                                state.updateDownloadPlan(DownloadPlan())
                                V12Prefs.saveTrafficBudgetMb(
                                    context, 0
                                )
                                feedback = resetSettingsDoneText()
                            }
                        }
                        confirm = null
                        tick++
                        hapticsDoubleClickEntry()
                    },
                ) { AppPlainTextEntry(actionLabel) }
            },
            dismissButton = {
                AppTextButtonEntry( onClick = { confirm = null }) {
                    AppPlainTextEntry(
                        if (confirmKind == "cache") {
                            "先留着"
                        } else {
                            "取消"
                        }
                    )
                }
            }
        )
    }
}

@Composable
private fun AboutScreen(
    state: StoreState,
    onPage: (MyPage) -> Unit = {},
    onBack: () -> Unit,
) {
    val context = appContextEntry()
    val s = state.settings
    var showCrash by rememberFalseStateEntry()
    var historyQuery by rememberSaveableEmptyStringStateEntry()
    var crashTick by rememberZeroIntStateEntry()
    // log-clear-confirm (v10.388.0)
    var confirmClearLog by rememberFalseStateEntry()
    var logTick by rememberZeroIntStateEntry()
    var logFeedback by rememberSaveableEmptyStringStateEntry()
    // feedback-info-copy (v10.435.0)
    var feedbackInfoFeedback by
        rememberSaveableEmptyStringStateEntry()
    val feedbackClipboard =
        LocalClipboardManager.current
    AppColumnFillMaxSize {
        SubTopBarEntry("关于", onBack)
        AppColumnSpaced10Entry(modifier = SharedFillMaxSize
                .verticalScrollWithScrollbarEntry()
                .thenEntry(SharedPaddingH16V12)) {
            // Clean tonal surface (v3.4.0): no purple
            // gradient, normal text colors.
            AppCardEntry(
                modifier = SharedFillMaxWidth,
                shape = appExtraLargeShapeEntry(),
                containerColor = appPrimaryContainerColorEntry(),
            ) {
              AppBoxEntry(
                modifier = sharedThenClipEntry(SharedFillMaxWidth, appExtraLargeShapeEntry()),
              ) {
                AppCenterRowEntry(
                    modifier = SharedPadding20,
                ) {
                    Image(
                        painter = painterResource(R.drawable.app_icon),
                        contentDescription = "TuxunOpen 图标",
                        modifier = sharedThenClipEntry(SharedSize80, appExtraLargeShapeEntry())
                    )
                    SpacerW16Entry()
                    Column {
                        AppHeadlineSmallBoldTextEntry("TuxunOpen", color = appOnSurfaceColorEntry())
                        AppBodyTextEntry(
                            "图寻开源商店 · 版本 $SharedAppVersionName",
                            color = appOnSurfaceVariantColorEntry()
                        )
                        AppBodyTextEntry(
                            "GitHub 与 F-Droid 开源 App 精选。本店不托管安装包，" +
                                "全部直接从作者官方渠道下载。",
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
              }
            }
            AppTitleSemiBoldTextEntry(
                "关于",
                modifier = SharedPaddingStart4Top8
            )
            GroupCard {
                MenuRowEntry(IconCode, "查看原始码", "商店和爬虫的全部源码") {
                    openUrlEntry(context, "https://github.com/liyuzhou79-star/TuxunOpen")
                }
                MenuRowEntry(IconDescription, "开源许可证", "GPL-3.0") {
                    openUrlEntry(
                        context,
                        "https://github.com/liyuzhou79-star/TuxunOpen/blob/main/LICENSE"
                    )
                }
                var updateText by rememberEntry {
                    mutableStateEntry("看商店自己的新版")
                }
                val scope = appCoroutineScopeEntry()
                MenuRowEntry(
                    IconSystemUpdate, "取得更新",
                    if (state.offlineMode) {
                        aboutUpdateOfflineText()
                    } else {
                        updateText
                    }
                ) {
                    // github-offline-guard
                    // (v10.478.0): offline
                    // tap neither fetches
                    // nor opens the
                    // releases page.
                    if (state.offlineMode) {
                        updateText =
                            aboutUpdateOfflineText()
                        return@MenuRowEntry
                    }
                    updateText = "正在检查…"
                    scope.launchIoEntry {
                        val result = try {
                            val conn = (urlEntry(
                                "https://api.github.com/repos/" +
                                    "liyuzhou79-star/TuxunOpen/releases/latest",
                            ).openConnectionEntry()
                                as HttpURLConnection).applyEntry {
                                connectTimeout = 10_000
                                readTimeout = 15_000
                                // Hardening (v10.9.0): this
                                // request carries the GitHub
                                // sign-in token; never let a
                                // 302 carry it to another
                                // host. Same rule the login
                                // requests already had.
                                instanceFollowRedirects = false
                                setRequestProperty(
                                    "User-Agent", USER_AGENT
                                )
                                // v6.85.0: signed-in requests
                                // carry the token (api.github.com
                                // only) for a higher rate limit.
                                GitHubAuth.applyAuthHeaderGitHubAuthEntry(
                                    context, this
                                )
                            }
                            // Hardening (v6.82.0): bounded read
                            // (a hostile/huge response must not
                            // OOM the about page) and disconnect
                            // even when the read throws. The
                            // release JSON is a few KB; 512KB
                            // is generous headroom.
                            val httpCode = conn.responseCodeEntry()
                            val body = try {
                                conn.inputStreamEntry().use { input ->
                                    val out =
                                        ByteArrayOutputStream(
                                            32 * 1024
                                        )
                                    val buf =
                                        com.tuxunopen.android
                                            .data.ioBuffer()
                                    while (true) {
                                        val n = input.read(
                                            buf, 0, 16 * 1024
                                        )
                                        if (n < 0) break
                                        // Early stop
                                        // (v10.38.0): same
                                        // cap, judged
                                        // before the write.
                                        if (out.sizeEntry() + n >
                                            512 * 1024
                                        ) {
                                            throw IOException(
                                                "response too large"
                                            )
                                        }
                                        out.writeEntry(buf, 0, n)
                                    }
                                    out.toString(
                                        SharedUtf8.name()
                                    )
                                }
                            } finally {
                                conn.disconnectEntry()
                            }
                            // Honesty (v10.4.0): a 404 or
                            // rate-limit body has no tag
                            // and used to read as already
                            // latest; a newer-than-store
                            // test build read as an
                            // update. Check the HTTP code
                            // and compare versions with
                            // the updates page's own
                            // comparator; tag is capped.
                            if (httpCode !in 200..299) {
                                throw IOException(
                                    "http $httpCode"
                                )
                            }
                            val tag = jsonObjectEntry(body)
                                .optStringEntry("tag_name")
                                .removePrefixEntry('v')
                                .trimEntry().takeEntry(32)
                            if (tag.isNotBlankEntry() &&
                                compareVersionsEntry(
                                    tag,
                                    SharedAppVersionName,
                                ) > 0
                            ) {
                                "有新版 v$tag，点开去下载"
                            } else if (
                                tag.isNotBlankEntry()
                            ) {
                                "已经是最新版 v$SharedAppVersionName"
                            } else {
                                "检查失败，点开手动看"
                            }
                        } catch (_: Exception) {
                            "检查失败，点开手动看"
                        }
                        withMainEntry { updateText = result }
                    }
                    openUrlEntry(
                        context,
                        "https://github.com/liyuzhou79-star/TuxunOpen/releases"
                    )
                }
            }
            AppTitleSemiBoldTextEntry(
                "版本历程",
                modifier = SharedPaddingStart4Top8
            )
            GroupCard {
                AppColumnPadding18 {
                    val history = ABOUT_HISTORY
                    // Slim (v4.4.0): 41 history entries fully
                    // expanded buried the 侦错 section far below;
                    // show the latest 5, expand on demand.
                    var historyExpanded by rememberFalseStateEntry()
                    // history-search (v10.293.0): search
                    // the version history by version or
                    // notes words; plain loop, same
                    // order, blank query unchanged.
                    val filteredHistory = rememberEntry(historyQuery) {
                        val q = historyQuery.trimEntry()
                        if (q.isEmptyEntry()) {
                            history
                        } else {
                            val out = arrayListEntry<Pair<String, String>>(
                                history.sizeEntry()
                            )
                            for (entry in history) {
                                if (entry.firstEntry()
                                        .containsEntry(q, ignoreCase = true) ||
                                    entry.secondEntry()
                                        .containsEntry(q, ignoreCase = true)
                                ) {
                                    out.addEntry(entry)
                                }
                            }
                            out
                        }
                    }
                    val historySearching =
                        historyQuery.trimEntry().isNotEmptyEntry()
                    val shownHistory: List<Pair<String, String>> =
                        if (historySearching) {
                            filteredHistory
                        } else if (historyExpanded) {
                            history
                        } else {
                            history.takeCachedEntry(5)
                        }
                    AppOutlinedTextFieldEntry(
                        value = historyQuery,
                        onValueChange = {
                            historyQuery = it.takeEntry(100)
                        },
                        modifier = SharedFillMaxWidth,
                        placeholder = {
                            AppPlainTextEntry("在版本历程里搜版本号或改动")
                        },
                        leadingIcon = { AppIconEntry(IconSearch) },
                        trailingIcon = if (historyQuery.isNotEmptyEntry()) {
                            {
                                AppIconButtonEntry(
                                    onClick = {
                                        historyQuery = ""
                                        hapticsTickEntry()
                                    }
                                ) {
                                    AppDescribedIconEntry(
                                        IconClose,
                                        contentDescription = "清空搜索"
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = appExtraLargeShapeEntry()
                    )
                    if (historySearching) {
                        SpacerH6Entry()
                        AppBodyTextEntry(
                            "找到 " + filteredHistory.sizeEntry() + " 条",
                            color = appOnSurfaceVariantColorEntry()
                        )
                        if (filteredHistory.isEmptyEntry()) {
                            EmptyStateEntry(
                                icon = IconSearchOff,
                                title = "版本历程里没搜到",
                                subtitle = "换个词试试，或者清空搜索看全部历程。",
                                actionLabel = "清空搜索",
                                onAction = { historyQuery = "" }
                            )
                        }
                    }
                    for ((version, notes) in shownHistory) {
                        // Stacked (v2.5.0): fixed 64dp version
                        // column squeezed notes at large fonts.
                        AppColumnEntry(
                            modifier = Modifier
                                .thenEntry(SharedPaddingVertical6),
                        ) {
                            AppTitleSmallBoldTextEntry(version, color = appPrimaryColorEntry())
                            AppSelectableTextEntry {
                                AppBodyTextEntry(
                                    notes,
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                        }
                    }
                    if (!historySearching && history.sizeEntry() > 5) {
                        AppTextButtonEntry(
                            onClick = {
                                historyExpanded = !historyExpanded
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (historyExpanded) {
                                    "收起历程"
                                } else {
                                    "展开全部历程（共 " +
                                        "${history.sizeEntry()} 条）"
                                }
                            )
                            AppIconEntry(
                                if (historyExpanded) {
                                    IconExpandLess
                                } else {
                                    IconExpandMore
                                }
                            )
                        }
                    }
                    SpacerH6Entry()
                    AppSmallTextEntry(
                        "完整更新说明在发布页。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
            }
            GroupCard {
                MenuRowEntry(
                    IconRefresh, "再看一次新手引导",
                    "四页介绍，随时可跳过",
                ) { state.reopenOnboardingEntry() }
                MenuRowEntry(
                    IconInfo, "帮助中心",
                    "常见问题分组搜索，答案下直达对应页面",
                ) { onPage(SharedMyPageHelp) }
                MenuRowEntry(
                    IconDescription, "全功能清单",
                    "商店所有功能一页看完，点条目直达",
                ) { onPage(SharedMyPageFeatures) }
                MenuRowEntry(
                    IconBarChart, "目录覆盖报告",
                    "收录规模、资料覆盖与缺口一页看清",
                ) { onPage(SharedMyPageCoverage) }
            }
            AppTitleSemiBoldTextEntry(
                "侦错",
                modifier = SharedPaddingStart4Top8
            )
            GroupCard {
                SwitchRowEntry(
                    IconBugReport, "保存日志",
                    "记下刷新和下载的情况，出问题时能查",
                    s.saveLog,
                ) { state.updateSettingsEntry(s.copy(saveLog = it)) }
                MenuRowEntry(IconDescription, "导出日志", "把日志文件发出去") {
                    // FileProvider can throw on odd paths
                    // (v2.8.0 audit): never exit the store.
                    try {
                        val file = state.exportLogFileEntry()
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        )
                        val intent = sendIntentEntry().applyEntry {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(
                                SharedIntentFlagGrantRead
                            )
                        }
                        context.safeStartActivityEntry(
                            createChooserEntry(intent, "导出日志")
                        )
                    } catch (_: Exception) {
                        try {
                            toastMakeTextEntry(
                                context,
                                "导出日志失败，稍后再试",
                                SharedToastLengthShort,
                            ).showEntry()
                        } catch (_: Exception) {
                        }
                    }
                }
                // feedback-info-copy
                // (v10.435.0): version,
                // catalog size, Android and
                // model in one copied
                // paragraph for bug reports;
                // nothing leaves the phone
                // until the user pastes it.
                MenuRowEntry(
                    IconContentCopy, "复制反馈信息",
                    "商店版本、目录个数、安卓版本和机型" +
                        "一段话复制好，不含账号和名单",
                ) {
                    feedbackInfoFeedback =
                        feedbackInfoFeedbackText(
                            tryCopyTextEntry(
                                feedbackClipboard,
                                feedbackInfoText(
                                    SharedAppVersionName,
                                    state.apps.sizeEntry(),
                                    state.catalogState
                                        ?.catalog
                                        ?.generatedAt,
                                )
                            )
                        )
                    hapticsTickEntry()
                }
                if (feedbackInfoFeedback
                        .isNotEmptyEntry()
                ) {
                    AppBodySemiBoldTextEntry(
                        feedbackInfoFeedback,
                        color = appPrimaryColorEntry(),
                        modifier = SharedPaddingH18V10
                    )
                }
                // log-clear-confirm (v10.388.0):
                // size first, confirm, feedback;
                // crash record is a separate file.
                @Suppress("UNUSED_EXPRESSION")
                logTick
                val logBytes = rememberEntry(logTick) {
                    AppLog.logBytesAppLogEntry(context)
                }
                MenuRowEntry(
                    IconRefresh, "清空日志",
                    logClearSubtitleText(logBytes),
                ) {
                    if (logBytes > 0L) {
                        confirmClearLog = true
                    } else {
                        logFeedback = logClearEmptyText()
                    }
                    hapticsTickEntry()
                }
                if (logFeedback.isNotEmptyEntry()) {
                    AppBodySemiBoldTextEntry(
                        logFeedback,
                        color = appPrimaryColorEntry(),
                        modifier = SharedPaddingH18V10
                    )
                }
                if (confirmClearLog) {
                    AlertDialog(
                        onDismissRequest = {
                            confirmClearLog = false
                        },
                        title = {
                            AppPlainTextEntry("清空日志？")
                        },
                        text = {
                            AppPlainTextEntry(
                                logClearConfirmText(logBytes)
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    AppLog.clearAppLogEntry(
                                        context
                                    )
                                    logFeedback =
                                        logClearDoneText(logBytes)
                                    logTick += 1
                                    confirmClearLog = false
                                    hapticsTickEntry()
                                },
                                colors =
                                    appTextButtonColorsEntry(),
                                shapes = appButtonShapesEntry(),
                            ) { AppPlainTextEntry("清空") }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    confirmClearLog = false
                                },
                                colors =
                                    appTextButtonColorsEntry(),
                                shapes = appButtonShapesEntry(),
                            ) { AppPlainTextEntry("先不") }
                        }
                    )
                }
                // Crash record viewer (v2.8.1): the uncaught-
                // exception capture is only useful if the user
                // can see/copy it without a computer.
                @Suppress("UNUSED_EXPRESSION")
                crashTick
                val crashText = rememberEntry(crashTick) {
                    AppLog.lastCrashAppLogEntry(context)
                }
                MenuRowEntry(
                    IconBugReport, "上次崩溃记录",
                    if (crashText == null) {
                        "没有记录，说明上次是正常退出的"
                    } else {
                        "点开看原因，可复制发出来定位"
                    },
                ) {
                    if (crashText != null) showCrash = true
                }
                if (showCrash && crashText != null) {
                    AlertDialog(
                        onDismissRequest = { showCrash = false },
                        title = { AppPlainTextEntry("上次崩溃记录") },
                        text = {
                            AppColumnEntry(
                                modifier = Modifier
                                    .verticalScrollWithScrollbarEntry(),
                            ) {
                                AppSmallTextEntry(
                                    crashText.takeEntry(4000)
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    // Guard (v10.30.0):
                                    // this copy bypassed
                                    // the shared clipboard
                                    // ceiling; a long
                                    // crash record could
                                    // crash the dialog at
                                    // the binder limit.
                                    // Same cap and plain
                                    // words as safeCopy.
                                    val cm = context
                                        .getSystemServiceEntry(
                                            Context
                                                .CLIPBOARD_SERVICE,
                                        ) as? android.content
                                            .ClipboardManager
                                    val copied = try {
                                        if (crashText.lengthEntry() >
                                            400_000
                                        ) {
                                            false
                                        } else {
                                            cm?.setPrimaryClip(
                                                android.content
                                                    .ClipData
                                                    .newPlainText(
                                                        "崩溃记录",
                                                        crashText,
                                                    )
                                            )
                                            cm != null
                                        }
                                    } catch (_: Exception) {
                                        false
                                    }
                                    if (!copied) {
                                        try {
                                            Toast
                                                .makeText(
                                                    context,
                                                    "内容太长，复制发不出去，改用导出日志",
                                                    android.widget
                                                        .Toast
                                                        .LENGTH_LONG,
                                                ).showEntry()
                                        } catch (_: Exception) {
                                        }
                                    }
                                    showCrash = false
                                },
                                colors = appTextButtonColorsEntry(),
                                shapes = appButtonShapesEntry(),
                            ) { AppPlainTextEntry("复制") }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    AppLog.clearLastCrashAppLogEntry(context)
                                    crashTick += 1
                                    showCrash = false
                                },
                                colors = appTextButtonColorsEntry(),
                                shapes = appButtonShapesEntry(),
                            ) { AppPlainTextEntry("清除") }
                        }
                    )
                }
            }
            SpacerH24Entry()
        }
    }
}

private inline fun openUrl(context: Context, url: String) {
    // One guarded door for every web link (v2.8.0 audit).
    context.safeOpenUrlEntry(url)
}

// Perf (v10.14.0): the favorites list was rebuilt
// on every page entry (scan the whole catalog for
// favorites). One file-local cache keyed by the
// catalog list's and the favorites set's identity
// serves re-entry; a catalog refresh or a
// favorites change swaps either identity and it
// rebuilds once. Same list, catalog order.
// UI-thread callers only (composition).
private var favRawApps: List<CatalogApp>? = null
private var favRawFavorites: Set<String>? = null
private var favRawCache: List<CatalogApp>? = null

private inline fun favoritesRawCached(
    apps: List<CatalogApp>,
    favorites: Set<String>,
): List<CatalogApp> {
    val cached = favRawCache
    if (cached != null && favRawApps === apps &&
        favRawFavorites === favorites
    ) {
        return cached
    }
    val out = arrayListEntry<CatalogApp>(favorites.sizeEntry())
    for (app in apps) {
        if (app.id in favorites) out.addEntry(app)
    }
    favRawApps = apps
    favRawFavorites = favorites
    favRawCache = out
    return out
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FavoritesScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    // Tag filter (v0.8.0): null = all, "" = untagged, else tag name.
    var tagFilter by rememberSaveableNullState<String>()
    // Group filter (v1.3.0): null = all, "" = ungrouped, else group id.
    var groupFilter by rememberSaveableNullState<String>()
    var showCreateGroup by rememberFalseStateEntry()
    var groupNameText by rememberSaveableEmptyStringStateEntry()
    var groupError by rememberNullState<String>()
    var renameGroupTarget by rememberEntry {
        mutableStateEntry<FavoriteGroup?>(null)
    }
    var deleteGroupTarget by rememberEntry {
        mutableStateEntry<FavoriteGroup?>(null)
    }
    // favorites-group-merge (v10.462.0):
    // source picked from the toolbar,
    // target picked in the dialog; the
    // confirm shows only when both are
    // set, and cancelling either step
    // clears both.
    var mergeSourceGroup by rememberEntry {
        mutableStateEntry<FavoriteGroup?>(null)
    }
    var mergeTargetGroup by rememberEntry {
        mutableStateEntry<FavoriteGroup?>(null)
    }
    var moveGroupApp by rememberNullState<CatalogApp>()
    // favorites-unfavorite-row (v10.314.0)
    var unfavoriteTarget by rememberNullState<CatalogApp>()
    var tagEditApp by rememberNullState<CatalogApp>()
    var tagEditText by rememberSaveableEmptyStringStateEntry()
    // favorite-tag-rename (v10.338.0):
    // manage dialog lists every tag with
    // its count; rename rewrites all
    // favorites carrying the old tag.
    var showTagManage by rememberFalseStateEntry()
    var renameTagTarget by rememberNullState<String>()
    var renameTagText by rememberSaveableEmptyStringStateEntry()
    var renameTagError by rememberNullState<String>()
    // favorite-tag-delete (v10.379.0)
    var deleteTagTarget by rememberNullState<String>()
    // favorites-ungrouped-move-all (v10.381.0)
    var showUngroupedMove by rememberFalseStateEntry()
    var showImport by rememberFalseStateEntry()
    var importText by rememberEmptyStringStateEntry()
    var importError by rememberNullState<String>()
    var favFeedback by rememberNullState<String>()
    // favorites-stale-cleanup (v10.376.0)
    var confirmStaleFavorite by
        rememberFalseStateEntry()
    val favContext = appContextEntry()
    val favClipboard = LocalClipboardManager.current
    // Slim (v5.2.0): filter/sort/tag summary used to re-run
    // over the whole list on every recomposition; cache them
    // and only recompute when favorites/tags/groups change.
    val favoritesRaw = rememberEntry(state.apps, state.favorites) {
        favoritesRawCached(state.apps, state.favorites)
    }
    val favoritesSorted = favoritesRaw
    // favorites-stale-cleanup (v10.376.0):
    // favorites the current catalog cannot
    // find; card count, confirm count and
    // the cleanup share this one id set,
    // kept + stale = favorites total. An
    // empty catalog (not loaded yet) never
    // reports stale.
    val staleFavoriteIds =
        arrayListEntry<String>()
    if (state.apps.isNotEmptyEntry()) {
        val inCatalogIds =
            hashSetEntry<String>(
                favoritesRaw.sizeEntry() * 2 + 2
            )
        for (app in favoritesRaw) {
            inCatalogIds.addEntry(app.id)
        }
        for (id in state.favorites) {
            if (id !in inCatalogIds) {
                staleFavoriteIds.addEntry(id)
            }
        }
        staleFavoriteIds.sortEntry()
    }
    // Slim (v5.9.0): tag counts cached once (each chip used
    // to recount every favorite on every recomposition) and
    // the chip wall defaults to the first 12 tags; the
    // selected tag always stays visible even in the tail.
    // Slim (v6.6.0): the tag table and the tag counts were
    // still two flatMap passes, and the untagged chip
    // recounted uncached; one pass now builds the sorted
    // tag table, the counts and the untagged number.
    val tagIndex = rememberEntry(favoritesRaw, state.favoriteTags) {
        // Perf (v10.33.0): re-entry cache keyed by
        // favorites + tags identity; same table,
        // same counts, same untagged number.
        tagIndexCached(state, favoritesRaw) ?: runEntry {
        val counts = hashMapEntry<String, Int>(favoritesRaw.sizeEntry() * 2)
        var untagged = 0
        for (app in favoritesRaw) {
            val tags = state.tagsOfEntry(app)
            if (tags.isEmptyEntry()) untagged++
            for (tag in tags) {
                counts[tag] = (counts[tag] ?: 0) + 1
            }
        }
        // Perf (v6.61.0): keys.sorted() copied the tag
        // table; collect and sort in place. Same tags.
        val tags = arrayListEntry(counts.keysEntry())
        tags.sortEntry()
        val built = tripleEntry(tags, counts, untagged)
        tagIndexStore(state, favoritesRaw, built)
        built
        }
    }
    val allTags = tagIndex.firstEntry()
    val tagCounts = tagIndex.secondEntry()
    val untaggedCount = tagIndex.third
    // Slim (v6.6.0): the ungrouped chip recounted every
    // favorite and each group chip counted its own members
    // on every recomposition; one remembered pass (first
    // group wins, as groupOf did) counts both.
    val groupIndex = rememberEntry(
        favoritesRaw, state.favoriteGroups, state.favorites,
    ) {
        // Perf (v10.33.0): re-entry cache; same
        // ungrouped number and per-group counts.
        groupIndexCached(state, favoritesRaw) ?: runEntry {
        val groupOfApp =
            hashMapEntry<String, String>(state.favorites.sizeEntry() * 2)
        for (group in state.favoriteGroups) {
            for (id in group.appIds) {
                if (id !in groupOfApp) groupOfApp[id] = group.id
            }
        }
        var ungrouped = 0
        for (app in favoritesRaw) {
            if (groupOfApp[app.id] == null) ungrouped++
        }
        // Per-group member numbers keep the exact old
        // meaning (group appIds that are still favourited,
        // counted per group), just cached instead of
        // recounted on every recomposition.
        val counts =
            hashMapEntry<String, Int>(state.favoriteGroups.sizeEntry() * 2)
        for (group in state.favoriteGroups) {
            var members = 0
            for (id in group.appIds) {
                if (id in state.favorites) members++
            }
            counts[group.id] = members
        }
        val built = ungrouped to counts
        groupIndexStore(state, favoritesRaw, built)
        built
        }
    }
    val ungroupedCount = groupIndex.firstEntry()
    val groupCounts = groupIndex.secondEntry()
    // favorites-ungrouped-move-all (v10.381.0):
    // the exact ungrouped ids behind the chip
    // count (in-catalog favorites in no group);
    // row count, dialog count and the move
    // itself all share this one list.
    val ungroupedIds = arrayListEntry<String>()
    if (ungroupedCount > 0) {
        val groupedIds = hashSetEntry<String>()
        for (group in state.favoriteGroups) {
            for (id in group.appIds) {
                groupedIds.addEntry(id)
            }
        }
        for (app in favoritesRaw) {
            if (app.id !in groupedIds) {
                ungroupedIds.addEntry(app.id)
            }
        }
    }
    var tagsExpanded by rememberSaveableFalseStateEntry()
    var favoritesQuery by rememberSaveableEmptyStringStateEntry()
    // favorites-sort (v10.275.0): user-picked list
    // order; 0 = default (original order,
    // untouched), 1 = stars, 2 = newest,
    // 3 = name. Same apps, same count. One
    // dropdown like category-sort (v10.273.0).
    var favSortMode by rememberSaveableZeroIntState()
    var favSortMenuOpen by rememberFalseStateEntry()
    // favorites-only-missing (v10.306.0)
    var favOnlyMissing by rememberSaveableFalseStateEntry()
    // favorites-download-confirm (v10.323.0)
    var confirmFavDownload by rememberFalseStateEntry()
    // favorites-random-pick (v10.433.0):
    // last randomly picked favorite id,
    // page-local so leaving the page
    // forgets it; the next pick avoids
    // repeating it, same as the other
    // random entries.
    var lastFavRandomId by rememberSaveableEntry {
        mutableStateEntry<String?>(null)
    }
    // favorites-update-all (v10.347.0)
    var confirmFavUpdate by rememberFalseStateEntry()
    val shownTags = if (tagsExpanded || allTags.sizeEntry() <= 12) {
        allTags
    } else {
        val head = allTags.takeCachedEntry(12)
        val selected = tagFilter
        if (selected != null && selected.isNotEmptyEntry() &&
            selected !in head
        ) {
            head + selected
        } else {
            head
        }
    }
    val favorites = rememberEntry(
        favoritesSorted, tagFilter, groupFilter,
        state.favoriteTags, state.favoriteGroups,
    ) {
        // Perf (v6.62.0): tag filter + group filter was
        // two passes with an intermediate list; judge
        // both in one pass (group only for tag survivors,
        // as before). Same favorites, same order.
        if (tagFilter == null && groupFilter == null) {
            favoritesSorted
        } else {
            val out = arrayListEntry<CatalogApp>(favoritesSorted.sizeEntry())
            for (app in favoritesSorted) {
                val tagOk = when (val filter = tagFilter) {
                    null -> true
                    "" -> state.tagsOfEntry(app).isEmptyEntry()
                    else -> filter in state.tagsOfEntry(app)
                }
                if (!tagOk) continue
                val groupOk = when (val filter = groupFilter) {
                    null -> true
                    "" -> state.groupOfEntry(app) == null
                    else -> state.groupOfEntry(app)?.id == filter
                }
                if (groupOk) out.addEntry(app)
            }
            out
        }
    }
    // Slim (v5.2.0): every favorite used to render as a big
    // card plus its tag/group button row; show the first 20
    // until expanded. Batch actions still cover all of them.
    var favoritesExpanded by rememberFalseStateEntry(tagFilter, groupFilter, favSortMode, favOnlyMissing)
    val favoritesFiltered = rememberEntry(
        favorites, favoritesQuery, favOnlyMissing,
        state.installedTick,
    ) {
        val q = favoritesQuery.trimEntry()
        if (q.isEmptyEntry() && !favOnlyMissing) {
            favorites
        } else {
            val out = arrayListEntry<CatalogApp>(favorites.sizeEntry())
            for (app in favorites) {
                if (favOnlyMissing &&
                    (state.installedEntry(app) != null ||
                        app.isExternal)
                ) {
                    continue
                }
                if (q.isEmptyEntry() ||
                    app.name.containsEntry(q, ignoreCase = true) ||
                    app.author.containsEntry(q, ignoreCase = true) ||
                    app.packageName.containsEntry(q, ignoreCase = true)
                ) {
                    out.addEntry(app)
                }
            }
            out
        }
    }
    val favoritesSortedShown = rememberEntry(
        favoritesFiltered, favSortMode,
        state.pinnedFavoriteIds,
    ) {
        when (favSortMode) {
            1 -> {
                val out = arrayListEntry<CatalogApp>(
                    favoritesFiltered.sizeEntry()
                )
                out.addAllEntry(favoritesFiltered)
                out.sortByDescendingEntry {
                    it.stars ?: -1L
                }
                out
            }
            2 -> {
                val out = arrayListEntry<CatalogApp>(
                    favoritesFiltered.sizeEntry()
                )
                out.addAllEntry(favoritesFiltered)
                out.sortByDescendingEntry {
                    it.publishedAt ?: ""
                }
                out
            }
            3 -> {
                val out = arrayListEntry<CatalogApp>(
                    favoritesFiltered.sizeEntry()
                )
                out.addAllEntry(favoritesFiltered)
                out.sortByEntry {
                    it.name.lowercaseEntry()
                }
                out
            }
            // list-sort-smallest
            // (v10.519.0): known sizes
            // smallest first; no size
            // recorded (external /
            // unrecorded) sorts last,
            // never as fake zero.
            4 -> {
                val out = arrayListEntry<CatalogApp>(
                    favoritesFiltered.sizeEntry()
                )
                out.addAllEntry(favoritesFiltered)
                out.sortByEntry {
                    appSizeSortKey(it.apkSize)
                }
                out
            }
            else -> {
                // favorites-pin-row
                // (v10.464.0): default order
                // only; pinned favorites
                // first in pin order, the
                // rest keep their order.
                // Other sorts above never
                // let pins jump the queue.
                if (state.pinnedFavoriteIds
                        .isEmptyEntry()
                ) {
                    favoritesFiltered
                } else {
                    val byId =
                        hashMapEntry<String, CatalogApp>(
                            favoritesFiltered
                                .sizeEntry() * 2 + 2
                        )
                    for (app in favoritesFiltered) {
                        byId[app.id] = app
                    }
                    val out =
                        arrayListEntry<CatalogApp>(
                            favoritesFiltered.sizeEntry()
                        )
                    for (id in
                        state.pinnedFavoriteIds) {
                        val app = byId[id]
                        if (app != null) {
                            out.addEntry(app)
                        }
                    }
                    for (app in favoritesFiltered) {
                        if (app.id !in
                            state.pinnedFavoriteIds
                        ) {
                            out.addEntry(app)
                        }
                    }
                    out
                }
            }
        }
    }
    val shownFavorites = if (favoritesExpanded) {
        favoritesSortedShown
    } else {
        favoritesSortedShown.takeCachedEntry(20)
    }
    val selectedGroup = state.favoriteGroups
        .firstEntry { it.id == groupFilter }
    AppColumnFillMaxSize {
        SubTopBarEntry("我的收藏", onBack)
        AppFlowRowFillH16V4Spaced8 {
            AppButtonEntry(
                onClick = {
                    val text = "我的 TuxunOpen 收藏（${state.favorites.sizeEntry()} 个）。" +
                        "在 TuxunOpen「我的收藏」里点「导入收藏」，粘贴下面这段就能恢复：\n" +
                        favoritesExportTextEntry(state, favContext)
                    favContext.safeStartActivityEntry(
                        createChooserEntry(
                            sendIntentEntry().applyEntry {
                                type = "text/plain"
                                putExtra(SharedIntentExtraText, text)
                            },
                            "导出我的收藏",
                        )
                    )
                },
                enabled = state.favorites.isNotEmptyEntry(),
            ) {
                AppIconEntry(IconShare)
                SpacerW8Entry()
                AppPlainTextEntry("导出收藏")
            }
            AppOutlinedButtonEntry(
                onClick = {
                    favFeedback = if (tryCopyTextEntry(
                            favClipboard,
                            favoritesExportTextEntry(state, favContext)
                        )
                    ) {
                        "导出文本已复制，粘贴到别处保存或发给自己。"
                    } else {
                        "复制失败，文本太长或剪贴板忙，改用分享。"
                    }
                    hapticsTickEntry()
                },
                enabled = state.favorites.isNotEmptyEntry(), borderEnabled = state.favorites.isNotEmptyEntry(),
            ) { AppPlainTextEntry("复制导出文本") }
            AppOutlinedButtonEntry(
                onClick = {
                    importError = null
                    showImport = true
                },
            ) {
                AppIconEntry(IconDownload)
                SpacerW8Entry()
                AppPlainTextEntry("导入收藏")
            }
        }
        AppFadeVisibilityEntry(favFeedback != null) {
            AppBodySemiBoldTextEntry(
                text = favFeedback ?: "",
                color = appPrimaryColorEntry(),
                modifier = SharedPaddingH16V2
            )
        }
        // favorites-stale-cleanup (v10.376.0)
        if (staleFavoriteIds.isNotEmptyEntry()) {
            AppBoxEntry(modifier = SharedPaddingH16V2) {
                GroupCard {
                    AppColumnPadding16 {
                        AppTitleBoldTextEntry(
                            staleFavoriteTitleText(
                                staleFavoriteIds
                                    .sizeEntry()
                            )
                        )
                        SpacerH6Entry()
                        AppBodyTextEntry(
                            staleFavoriteHintText(),
                            color =
                                appOnSurfaceVariantColorEntry()
                        )
                        SpacerH6Entry()
                        AppBodyTextEntry(
                            staleFavoriteListText(
                                staleFavoriteIds
                            ),
                            color =
                                appOnSurfaceVariantColorEntry()
                        )
                        SpacerH10Entry()
                        AppOutlinedButtonFullEntry(
                            onClick = {
                                confirmStaleFavorite =
                                    true
                                hapticsTickEntry()
                            },
                        ) {
                            AppIconEntry(
                                IconDeleteSweep,
                                modifier = SharedSize18
                            )
                            SpacerW6Entry()
                            AppPlainTextEntry(
                                staleFavoriteButtonText(
                                    staleFavoriteIds
                                        .sizeEntry()
                                )
                            )
                        }
                    }
                }
            }
            if (confirmStaleFavorite) {
                AppAlertDialogEntry(
                    onDismissRequest = {
                        confirmStaleFavorite = false
                    },
                    title = {
                        AppPlainTextEntry(
                            staleFavoriteConfirmTitleText()
                        )
                    },
                    text = {
                        AppPlainTextEntry(
                            staleFavoriteConfirmText(
                                staleFavoriteIds
                                    .sizeEntry(),
                                favoritesRaw.sizeEntry(),
                            )
                        )
                    },
                    confirmButton = {
                        AppButtonEntry(
                            onClick = {
                                confirmStaleFavorite =
                                    false
                                val removed =
                                    state.removeFavoriteIds(
                                        staleFavoriteIds
                                    )
                                favFeedback =
                                    staleFavoriteFeedbackText(
                                        removed
                                    )
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                staleFavoriteConfirmButtonText(
                                    staleFavoriteIds
                                        .sizeEntry()
                                )
                            )
                        }
                    },
                    dismissButton = {
                        AppTextButtonEntry(
                            onClick = {
                                confirmStaleFavorite =
                                    false
                            },
                        ) {
                            AppPlainTextEntry("先不")
                        }
                    }
                )
            }
        }
        if (showImport) {
            AppAlertDialogEntry(
                onDismissRequest = { showImport = false },
                title = { AppPlainTextEntry("导入收藏") },
                text = {
                    AppColumnEntry(
                        modifier = Modifier.verticalScrollWithScrollbarEntry(),
                    ) {
                        AppBodyTextEntry(
                            "把之前导出的那段文本粘贴进来。导入是合并，" +
                                "不会删掉你现在的收藏；目录里没有的会跳过并告诉你。" +
                                "一次最多导入 10000 个收藏。"
                        )
                        SpacerH10Entry()
                        AppOutlinedTextFieldEntry(
                            value = importText,
                            onValueChange = {
                                // Paste cap (v10.508.0):
                                // 4M chars so an export
                                // carrying up to 10000
                                // favorites fits whole.
                                importText = it.takeEntry(4_000_000)
                                importError = null
                            },
                            placeholder = { AppPlainTextEntry("粘贴导出的收藏文本") },
                            // Paste cap (v9.8.0) below.
                            minLines = 4,
                            maxLines = 8,
                            shape = appLargeShapeEntry(),
                            modifier = SharedFillMaxWidth
                        )
                        AppTextButtonEntry( onClick = {
                            val clip = favClipboard.getText()?.text
                            if (clip.isNullOrBlankEntry()) {
                                importError = "剪贴板里没有文字，先复制导出的文本再来。"
                            } else if (clip.lengthEntry() > 4_000_000) {
                                importError = "剪贴板里的内容太长了，不像导出的收藏文本，先确认复制对了。"
                            } else {
                                importText = clip
                                importError = null
                            }
                        }) { AppPlainTextEntry("从剪贴板粘贴") }
                        AppFadeVisibilityEntry(importError != null) {
                            AppBodyTextEntry(
                                text = importError ?: "",
                                color = appErrorColorEntry()
                            )
                        }
                    }
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            val result = parseFavoritesImport(
                                importText,
                                state.appsByIdEntry(),
                                state.appsByPackageEntry()
                            )
                            if (result.entries == 0) {
                                importError =
                                    "没读到可导入的内容。确认粘贴的是导出的那段文本。"
                            } else {
                                try {
                                    val trimmed = importText.trimEntry()
                                    val groupCount = try {
                                        com.tuxunopen.android.data
                                            .FavoritesStore
                                            .parseImportGroups(importText)
                                            .sizeEntry()
                                    } catch (_: Exception) {
                                        0
                                    }
                                    val added = if (
                                        trimmed.startsWithEntry('{') ||
                                        trimmed.startsWithEntry('[')
                                    ) {
                                        // Data-layer import also
                                        // merges the groups.
                                        val n = com.tuxunopen.android
                                            .data.FavoritesStore
                                            .importJson(
                                                favContext,
                                                importText,
                                                // Perf
                                                // (v10.16.0):
                                                // the central
                                                // id index's
                                                // keys are
                                                // exactly the
                                                // valid ids;
                                                // import only
                                                // membership-
                                                // tests them.
                                                state.appsByIdEntry().keysEntry()
                                            )
                                        state.refreshFavoriteGroupsEntry()
                                        n
                                    } else {
                                        state.importFavoritesEntry(result.ids)
                                    }
                                    val already =
                                        (result.ids.sizeEntry() - added)
                                            .coerceAtLeastEntry(0)
                                    favFeedback =
                                        "导入完成：新增 $added 个收藏" +
                                        (if (already > 0) {
                                            "，$already 个之前就收藏了"
                                        } else {
                                            ""
                                        }) +
                                        (if (groupCount > 0) {
                                            "，合并了 $groupCount 个分组"
                                        } else {
                                            ""
                                        }) +
                                        (if (result.unknown > 0) {
                                            "，${result.unknown} 个目录里没有，已跳过"
                                        } else {
                                            ""
                                        }) + "。"
                                    importText = ""
                                    importError = null
                                    showImport = false
                                } catch (e: IllegalArgumentException) {
                                    importError = e.messageEntry()
                                        ?: "导入内容读不懂。"
                                }
                            }
                        },
                    ) { AppPlainTextEntry("导入") }
                },
                dismissButton = {
                    AppTextButtonEntry( onClick = { showImport = false }) {
                        AppPlainTextEntry("取消")
                    }
                }
            )
        }
        // Slim (v6.6.0): this filter with an installed()
        // lookup per favorite re-ran uncached on every
        // recomposition; remember it on its real inputs.
        // fav-tag-scope (v10.430.0): the
        // download/update rows below act on
        // the group+tag filtered favorites;
        // say that scope out loud instead of
        // sounding like all favorites.
        val favScopeLabel = favScopeLabelText(
            if (selectedGroup != null) {
                1
            } else if (groupFilter == "") {
                2
            } else {
                0
            },
            selectedGroup?.name,
            tagFilter,
        )
        val notInstalled = rememberEntry(
            favorites, state.installedTick,
        ) {
            // Perf (v6.62.0): filter copied the list;
            // collect directly. Same list.
            val out = arrayListEntry<CatalogApp>(favorites.sizeEntry())
            for (app in favorites) {
                if (state.installedEntry(app) == null &&
                    !app.isExternal
                ) {
                    out.addEntry(app)
                }
            }
            out
        }
        // favorites-download-confirm (v10.323.0):
        // downloadable = missing with no download
        // record, Idle, or Failed (same test as
        // search/category page batch); the rest of
        // notInstalled is already queued,
        // downloading, verifying, or ready, so
        // downloadable + active = missing total.
        val favDownloadable = rememberEntry(
            notInstalled, state.downloads,
        ) {
            val out = arrayListEntry<CatalogApp>(
                notInstalled.sizeEntry()
            )
            for (app in notInstalled) {
                val dl = state.downloads[app.id]
                if (dl == null ||
                    dl == SharedDownloadIdle ||
                    dl is DownloadState.Failed
                ) {
                    out.addEntry(app)
                }
            }
            out
        }
        val favDownloadActiveCount =
            notInstalled.sizeEntry() -
                favDownloadable.sizeEntry()
        val favDownloadableBytes =
            rememberEntry(favDownloadable) {
                var total = 0L
                for (app in favDownloadable) {
                    total += app.apkSize
                }
                total
            }
        if (confirmFavDownload) {
            AppAlertDialogEntry(
                onDismissRequest = {
                    confirmFavDownload = false
                },
                title = {
                    AppPlainTextEntry(
                        "下载收藏里还没装的？"
                    )
                },
                text = {
                    AppPlainTextEntry(
                        favDownloadConfirmText(
                            favScopeLabel,
                            favDownloadable.sizeEntry(),
                            com.tuxunopen.android.data
                                .formatSize(
                                    favDownloadableBytes
                                ),
                            favDownloadActiveCount,
                        )
                    )
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            val targets = favDownloadable
                            for (app in targets) {
                                state.downloadEntry(app)
                            }
                            favFeedback =
                                favDownloadQueuedText(
                                    favScopeLabel,
                                    targets.sizeEntry(),
                                    favDownloadActiveCount,
                                )
                            confirmFavDownload = false
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            favDownloadConfirmButtonText(
                                favDownloadable.sizeEntry()
                            )
                        )
                    }
                },
                dismissButton = {
                    AppTextButtonEntry(
                        onClick = {
                            confirmFavDownload = false
                        },
                    ) { AppPlainTextEntry("先不") }
                }
            )
        }
        if (notInstalled.isNotEmptyEntry()) {
            AppCenterRowEntry(
                modifier = SharedFillMaxWidthPaddingH16V4,
            ) {
                AppBodyTextEntry(
                    favDownloadSummaryText(
                        favScopeLabel,
                        notInstalled.sizeEntry(),
                        favDownloadActiveCount,
                    ),
                    modifier = sharedWeightEntry(1f)
                )
                AppButtonEntry(
                    onClick = {
                        confirmFavDownload = true
                        hapticsTickEntry()
                    },
                    enabled =
                        favDownloadable.isNotEmptyEntry(),
                ) {
                    AppPlainTextEntry(
                        favDownloadButtonText(
                            favScopeLabel,
                            favDownloadable.sizeEntry(),
                        )
                    )
                }
            }
        }
        // favorites-update-all (v10.347.0):
        // installed favorites with an update,
        // same scope as the download-missing
        // row above (group/tag filtered
        // favorites) and the same pending test
        // as the updates tab. Four mutually
        // exclusive buckets from one pass:
        // target (in-store, not ignored, idle/
        // none/failed), active (already
        // queued/downloading/verifying/ready),
        // ignored, external. Their sum is the
        // summary total; button, confirm and
        // the queue loop use the same target.
        val favUpdateBuckets = rememberEntry(
            favorites, state.installedTick,
            state.downloads, state.ignoredUpdates,
        ) {
            val target =
                arrayListEntry<CatalogApp>(
                    favorites.sizeEntry()
                )
            var active = 0
            var ignored = 0
            var external = 0
            var bytes = 0L
            for (app in favorites) {
                val info =
                    state.installedEntry(app)
                        ?: continue
                if (!hasUpdateEntry(app, info)) {
                    continue
                }
                if (app.isExternal) {
                    external++
                    continue
                }
                if (app.id in
                    state.ignoredUpdates
                ) {
                    ignored++
                    continue
                }
                val dl = state.downloads[app.id]
                if (dl == null ||
                    dl == SharedDownloadIdle ||
                    dl is DownloadState.Failed
                ) {
                    target.addEntry(app)
                    bytes += app.apkSize
                } else {
                    active++
                }
            }
            val counts = arrayListEntry<Int>(4)
            counts.addEntry(active)
            counts.addEntry(ignored)
            counts.addEntry(external)
            tripleEntry(target, counts, bytes)
        }
        val favUpdateTarget =
            favUpdateBuckets.firstEntry()
        val favUpdateActive =
            favUpdateBuckets.secondEntry()[0]
        val favUpdateIgnored =
            favUpdateBuckets.secondEntry()[1]
        val favUpdateExternal =
            favUpdateBuckets.secondEntry()[2]
        val favUpdateTotal =
            favUpdateTarget.sizeEntry() +
                favUpdateActive +
                favUpdateIgnored +
                favUpdateExternal
        if (confirmFavUpdate) {
            AppAlertDialogEntry(
                onDismissRequest = {
                    confirmFavUpdate = false
                },
                title = {
                    AppPlainTextEntry(
                        "更新收藏里的新版？"
                    )
                },
                text = {
                    AppPlainTextEntry(
                        favUpdateConfirmText(
                            favScopeLabel,
                            favUpdateTarget
                                .sizeEntry(),
                            com.tuxunopen.android.data
                                .formatSize(
                                    favUpdateBuckets
                                        .third
                                ),
                            favUpdateActive,
                            favUpdateIgnored,
                            favUpdateExternal,
                        )
                    )
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            val targets =
                                favUpdateTarget
                            for (app in targets) {
                                state.downloadEntry(app)
                            }
                            favFeedback =
                                favUpdateQueuedText(
                                    favScopeLabel,
                                    targets.sizeEntry(),
                                    favUpdateActive,
                                )
                            confirmFavUpdate = false
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            favUpdateConfirmButtonText(
                                favUpdateTarget
                                    .sizeEntry()
                            )
                        )
                    }
                },
                dismissButton = {
                    AppTextButtonEntry(
                        onClick = {
                            confirmFavUpdate = false
                        },
                    ) { AppPlainTextEntry("先不") }
                }
            )
        }
        if (favUpdateTotal > 0) {
            AppCenterRowEntry(
                modifier = SharedFillMaxWidthPaddingH16V4,
            ) {
                AppBodyTextEntry(
                    favUpdateSummaryText(
                        favScopeLabel,
                        favUpdateTotal,
                        favUpdateActive,
                        favUpdateIgnored,
                        favUpdateExternal,
                    ),
                    modifier = sharedWeightEntry(1f)
                )
                AppButtonEntry(
                    onClick = {
                        confirmFavUpdate = true
                        hapticsTickEntry()
                    },
                    enabled =
                        favUpdateTarget
                            .isNotEmptyEntry(),
                ) {
                    AppPlainTextEntry(
                        favUpdateButtonText(
                            favScopeLabel,
                            favUpdateTarget
                                .sizeEntry(),
                            favUpdateActive,
                        )
                    )
                }
            }
        }
        // favorites-random-pick (v10.433.0):
        // draw one app from the same
        // filtered list shown below
        // (group + tag + search + only
        // missing all counted in), open
        // its detail like tapping its
        // row. Hidden when the list has
        // fewer than two apps: nothing
        // to pick from, no fake button.
        if (favoritesFiltered.sizeEntry() > 1) {
            AppCenterRowEntry(
                modifier = SharedFillMaxWidthPaddingH16V4,
            ) {
                AppBodyTextEntry(
                    favRandomSummaryText(
                        favoritesFiltered.sizeEntry(),
                    ),
                    modifier = sharedWeightEntry(1f)
                )
                AppButtonEntry(
                    onClick = {
                        val picked =
                            favoritesFiltered
                                .randomAvoidingEntry(
                                    lastFavRandomId,
                                ) { it.id }
                        if (picked != null) {
                            lastFavRandomId = picked.id
                            hapticsTickEntry()
                            onApp(picked)
                        }
                    },
                ) {
                    AppIconEntry(IconShuffle)
                    SpacerW6Entry()
                    AppPlainTextEntry("随机挑一个")
                }
            }
        }
        // Favorite groups (v1.3.0): filter / create / manage.
        // FlowRow (v2.5.0): long group names wrap, never squeeze.
        AppFlowRowFillH16V2Spaced8 {
            AppTextEntry("分组", style = appLabelLargeStyleEntry())
            AppFilterChipEntry(
                selected = groupFilter == null,
                onClick = { groupFilter = null; hapticsTickEntry() },
                label = { AppPlainTextEntry("全部 ${favoritesRaw.sizeEntry()}") }, border = appFilterChipBorderEntry(true, groupFilter == null)
            )
            AppFilterChipEntry(
                selected = groupFilter == "",
                onClick = { groupFilter = ""; hapticsTickEntry() },
                label = {
                    AppPlainTextEntry("未分组 $ungroupedCount")
                }, border = appFilterChipBorderEntry(true, groupFilter == "")
            )
            for (group in state.favoriteGroups) {
                AppFilterChipEntry(
                    selected = groupFilter == group.id,
                    onClick = {
                        groupFilter = if (groupFilter == group.id) {
                            null
                        } else {
                            group.id
                        }
                        hapticsTickEntry()
                    },
                    label = {
                        AppPlainTextEntry(
                            group.name + " " +
                                (groupCounts[group.id] ?: 0)
                        )
                    },
                    leadingIcon = {
                        AppIconEntry(
                            IconFolder,
                            modifier = SharedSize16
                        )
                    }, border = appFilterChipBorderEntry(true, groupFilter == group.id)
                )
            }
            AppFilterChipEntry(
                selected = false,
                onClick = {
                    groupNameText = ""
                    groupError = null
                    showCreateGroup = true
                },
                label = { AppPlainTextEntry("新建分组") },
                leadingIcon = {
                    AppIconEntry(
                        IconCreateNewFolder,
                        modifier = SharedSize16
                    )
                }, border = appFilterChipBorderEntry(true, false)
            )
        }
        // favorites-ungrouped-move-all (v10.381.0):
        // filtered to ungrouped, one row offers
        // moving them all into a single group.
        if (groupFilter == "" && ungroupedCount > 0) {
            AppCenterRowEntry(
                modifier = SharedFillMaxWidthPaddingH16V4,
            ) {
                AppBodyTextEntry(
                    ungroupedMoveSummaryText(
                        ungroupedCount
                    ),
                    modifier = sharedWeightEntry(1f)
                )
                AppButtonEntry(
                    onClick = {
                        showUngroupedMove = true
                        hapticsTickEntry()
                    },
                ) {
                    AppPlainTextEntry(
                        ungroupedMoveButtonText()
                    )
                }
            }
        }
        if (showUngroupedMove) {
            AppAlertDialogEntry(
                onDismissRequest = {
                    showUngroupedMove = false
                },
                title = {
                    AppPlainTextEntry(
                        ungroupedMoveTitleText(
                            ungroupedCount
                        )
                    )
                },
                text = {
                    AppColumnEntry(
                        modifier = Modifier.verticalScrollWithScrollbarEntry(),
                    ) {
                        AppBodyTextEntry(
                            ungroupedMoveHintText()
                        )
                        SpacerH8Entry()
                        for (group in state.favoriteGroups) {
                            AppCenterRowEntry(
                                modifier = SharedFillMaxWidth
                                    .clickableEntry(role = SharedRoleRadioButton) {
                                        val moved =
                                            state.moveUngroupedFavoritesEntry(
                                                ungroupedIds,
                                                group.id
                                            )
                                        favFeedback =
                                            ungroupedMoveFeedbackText(
                                                moved,
                                                ungroupedIds.sizeEntry(),
                                                group.name
                                            )
                                        showUngroupedMove = false
                                    }
                                    .thenEntry(SharedPaddingVertical6),
                            ) {
                                AppIconEntry(
                                    IconFolder,
                                    tint = appPrimaryColorEntry(),
                                    modifier = SharedSize18
                                )
                                SpacerW8Entry()
                                AppPlainTextEntry(
                                    ungroupedMoveGroupRowText(
                                        group.name,
                                        groupCounts[group.id] ?: 0
                                    )
                                )
                            }
                        }
                        if (state.favoriteGroups.isEmptyEntry()) {
                            AppBodyTextEntry(
                                ungroupedMoveNoGroupText(),
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                },
                confirmButton = {
                    AppTextButtonEntry( onClick = {
                        showUngroupedMove = false
                        groupNameText = ""
                        groupError = null
                        showCreateGroup = true
                    }) { AppPlainTextEntry("新建分组") }
                },
                dismissButton = {
                    AppTextButtonEntry( onClick = {
                        showUngroupedMove = false
                    }) {
                        AppPlainTextEntry("取消")
                    }
                }
            )
        }
        if (selectedGroup != null) {
            AppFlowRowFillH16V2Spaced8 {
                AppBodyTextEntry(
                    "「${selectedGroup.name}」组共 " +
                        "${groupCounts[selectedGroup.id] ?: 0} 个"
                )
                // favorite-group-move
                // (v10.450.0): order was
                // creation order forever;
                // one step each way, ends
                // greyed out, selection
                // follows the group id.
                if (state.favoriteGroups.sizeEntry() > 1) {
                    val groupIndex =
                        state.favoriteGroups
                            .indexOfEntry(selectedGroup)
                    AppTextButtonEntry(
                        onClick = {
                            if (state.moveFavoriteGroup(
                                    selectedGroup.id, -1
                                )
                            ) {
                                favFeedback =
                                    favoriteGroupMoveFeedbackText(
                                        selectedGroup.name,
                                        true,
                                        groupIndex,
                                        state.favoriteGroups
                                            .sizeEntry(),
                                    )
                            }
                        },
                        enabled = groupIndex > 0,
                    ) {
                        AppPlainTextEntry(
                            favoriteGroupMoveButtonText(true)
                        )
                    }
                    AppTextButtonEntry(
                        onClick = {
                            if (state.moveFavoriteGroup(
                                    selectedGroup.id, 1
                                )
                            ) {
                                favFeedback =
                                    favoriteGroupMoveFeedbackText(
                                        selectedGroup.name,
                                        false,
                                        groupIndex + 2,
                                        state.favoriteGroups
                                            .sizeEntry(),
                                    )
                            }
                        },
                        enabled = groupIndex >= 0 &&
                            groupIndex <
                            state.favoriteGroups
                                .sizeEntry() - 1,
                    ) {
                        AppPlainTextEntry(
                            favoriteGroupMoveButtonText(false)
                        )
                    }
                }
                // favorites-group-merge
                // (v10.462.0): merge this
                // whole group into another
                // one instead of moving
                // every app by hand.
                if (state.favoriteGroups.sizeEntry() > 1) {
                    AppTextButtonEntry( onClick = {
                        mergeSourceGroup = selectedGroup
                        mergeTargetGroup = null
                        hapticsTickEntry()
                    }) {
                        AppPlainTextEntry(
                            favoriteGroupMergeButtonText()
                        )
                    }
                }
                AppTextButtonEntry( onClick = {
                    groupNameText = selectedGroup.name
                    groupError = null
                    renameGroupTarget = selectedGroup
                }) { AppPlainTextEntry("重命名") }
                AppTextButtonEntry( onClick = {
                    deleteGroupTarget = selectedGroup
                }) { AppPlainTextEntry("删除分组") }
            }
        }
        if (showCreateGroup || renameGroupTarget != null) {
            val renaming = renameGroupTarget
            AppAlertDialogEntry(
                onDismissRequest = {
                    showCreateGroup = false
                    renameGroupTarget = null
                },
                title = {
                    AppPlainTextEntry(
                        if (renaming != null) {
                            "重命名分组"
                        } else {
                            "新建收藏分组"
                        }
                    )
                },
                text = {
                    AppColumnEntry(
                        modifier = Modifier.verticalScrollWithScrollbarEntry(),
                    ) {
                        AppBodyTextEntry(
                            if (renaming != null) {
                                "改个名字，组里的 App 不动。"
                            } else {
                                "比如：常用、待试、影音。建好后在每个" +
                                    "收藏下面点「移动分组」把 App 放进来，" +
                                    "一个 App 只能在一个组里。"
                            }
                        )
                        if (renaming == null) {
                            SpacerH8Entry()
                            AppBodyTextEntry(
                                favoriteGroupCapText(
                                    state.favoriteGroups
                                        .sizeEntry()
                                ),
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                        SpacerH10Entry()
                        AppOutlinedTextFieldEntry(
                            value = groupNameText,
                            onValueChange = {
                                // Cap (v10.6.0): the
                                // 30-char rule still
                                // errors below; this
                                // only stops a mega-
                                // paste freezing layout.
                                groupNameText = it.takeEntry(100)
                                groupError = null
                            },
                            placeholder = { AppPlainTextEntry("分组名字") },
                            singleLine = true,
                            shape = appLargeShapeEntry(),
                            modifier = SharedFillMaxWidth
                        )
                        AppFadeVisibilityEntry(groupError != null) {
                            AppBodyTextEntry(
                                groupError ?: "",
                                color = appErrorColorEntry(),
                                modifier = SharedPaddingTop8
                            )
                        }
                    }
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            try {
                                if (renaming != null) {
                                    state.renameFavoriteGroupEntry(
                                        renaming.id, groupNameText
                                    )
                                    favFeedback =
                                        "分组已改名为「${groupNameText.trimEntry()}」。"
                                } else {
                                    val created =
                                        state.createFavoriteGroupEntry(
                                            groupNameText
                                        )
                                    groupFilter = created.id
                                    favFeedback =
                                        "已建分组「${created.name}」，" +
                                            "在收藏下面点「移动分组」" +
                                            "把 App 放进来。"
                                }
                                showCreateGroup = false
                                renameGroupTarget = null
                            } catch (e: IllegalArgumentException) {
                                groupError = e.messageEntry()
                            }
                        },
                    ) { AppPlainTextEntry(if (renaming != null) "保存" else "建组") }
                },
                dismissButton = {
                    AppTextButtonEntry( onClick = {
                        showCreateGroup = false
                        renameGroupTarget = null
                    }) { AppPlainTextEntry("取消") }
                }
            )
        }
        deleteGroupTarget?.letEntry { target ->
            AppAlertDialogEntry(
                onDismissRequest = { deleteGroupTarget = null },
                title = { AppPlainTextEntry("删除分组「${target.name}」？") },
                text = {
                    AppPlainTextEntry(
                        "只删分组本身，组里 " +
                            "${groupCounts[target.id] ?: 0} 个 App " +
                            "还是你的收藏，只是变成未分组。"
                    )
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            state.deleteFavoriteGroupEntry(target.id)
                            if (groupFilter == target.id) {
                                groupFilter = null
                            }
                            favFeedback =
                                "分组「${target.name}」已删除，" +
                                    "里面的 App 还在收藏里。"
                            deleteGroupTarget = null
                        },
                    ) { AppPlainTextEntry("删除分组") }
                },
                dismissButton = {
                    AppTextButtonEntry( onClick = { deleteGroupTarget = null }) {
                        AppPlainTextEntry("取消")
                    }
                }
            )
        }
        // favorites-group-merge (v10.462.0):
        // pick the target group first, then
        // confirm with the real counts from
        // the same groupCounts the toolbar
        // and chips use.
        val mergeSource = mergeSourceGroup
        val mergeTarget = mergeTargetGroup
        if (mergeSource != null && mergeTarget == null) {
            AppAlertDialogEntry(
                onDismissRequest = {
                    mergeSourceGroup = null
                },
                title = {
                    AppPlainTextEntry(
                        favoriteGroupMergePickTitleText(
                            mergeSource.name,
                            groupCounts[mergeSource.id] ?: 0,
                        )
                    )
                },
                text = {
                    AppColumnEntry(
                        modifier = Modifier.verticalScrollWithScrollbarEntry(),
                    ) {
                        AppBodyTextEntry(
                            favoriteGroupMergePickHintText()
                        )
                        SpacerH8Entry()
                        for (group in state.favoriteGroups) {
                            if (group.id == mergeSource.id) {
                                continue
                            }
                            AppCenterRowEntry(
                                modifier = SharedFillMaxWidth
                                    .clickableEntry(role = SharedRoleRadioButton) {
                                        mergeTargetGroup = group
                                        hapticsTickEntry()
                                    }
                                    .thenEntry(SharedPaddingVertical6),
                            ) {
                                AppIconEntry(
                                    IconFolder,
                                    tint = appPrimaryColorEntry(),
                                    modifier = SharedSize18
                                )
                                SpacerW8Entry()
                                AppPlainTextEntry(
                                    ungroupedMoveGroupRowText(
                                        group.name,
                                        groupCounts[group.id] ?: 0
                                    )
                                )
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    AppTextButtonEntry( onClick = {
                        mergeSourceGroup = null
                    }) {
                        AppPlainTextEntry("取消")
                    }
                }
            )
        }
        if (mergeSource != null && mergeTarget != null) {
            // Fresh membership for the
            // counts, not the toolbar-time
            // snapshot; a group deleted in
            // the meantime falls back to the
            // snapshot and the merge itself
            // reports it gone.
            var mergeSourceFresh: FavoriteGroup =
                mergeSource
            var mergeTargetFresh: FavoriteGroup =
                mergeTarget
            for (group in state.favoriteGroups) {
                if (group.id == mergeSource.id) {
                    mergeSourceFresh = group
                }
                if (group.id == mergeTarget.id) {
                    mergeTargetFresh = group
                }
            }
            val mergeSourceCount =
                groupCounts[mergeSource.id] ?: 0
            val mergeTargetCount =
                groupCounts[mergeTarget.id] ?: 0
            var mergeFavAdded = 0
            for (id in mergeSourceFresh.appIds) {
                if (id in state.favorites &&
                    id !in mergeTargetFresh.appIds
                ) {
                    mergeFavAdded++
                }
            }
            val mergeAfterCount =
                mergeTargetCount + mergeFavAdded
            AppAlertDialogEntry(
                onDismissRequest = {
                    mergeSourceGroup = null
                    mergeTargetGroup = null
                },
                title = {
                    AppPlainTextEntry(
                        favoriteGroupMergeConfirmTitleText(
                            mergeSource.name,
                            mergeTarget.name,
                        )
                    )
                },
                text = {
                    AppPlainTextEntry(
                        favoriteGroupMergeConfirmText(
                            mergeSource.name,
                            mergeTarget.name,
                            mergeSourceCount,
                            mergeTargetCount,
                            mergeAfterCount,
                        )
                    )
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            val code =
                                state.mergeFavoriteGroup(
                                    mergeSource.id,
                                    mergeTarget.id,
                                )
                            favFeedback =
                                favoriteGroupMergeFeedbackText(
                                    mergeSource.name,
                                    mergeTarget.name,
                                    mergeAfterCount,
                                    code,
                                )
                            if (code >= 0) {
                                groupFilter = mergeTarget.id
                            }
                            mergeSourceGroup = null
                            mergeTargetGroup = null
                        },
                    ) {
                        AppPlainTextEntry(
                            favoriteGroupMergeConfirmButtonText()
                        )
                    }
                },
                dismissButton = {
                    AppTextButtonEntry( onClick = {
                        mergeSourceGroup = null
                        mergeTargetGroup = null
                    }) { AppPlainTextEntry("先不") }
                }
            )
        }
        // favorites-unfavorite-row (v10.314.0)
        unfavoriteTarget?.letEntry { target ->
            AppAlertDialogEntry(
                onDismissRequest = { unfavoriteTarget = null },
                title = {
                    AppPlainTextEntry(
                        "取消收藏「${target.name}」？"
                    )
                },
                text = {
                    AppPlainTextEntry(
                        "只把「${target.name}」移出收藏，" +
                            "它的标签和分组都留着，" +
                            "以后重新收藏还在。" +
                            "已经装好的 App 本身不受影响。"
                    )
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            if (target.id in state.favorites) {
                                state.toggleFavoriteEntry(target)
                            }
                            favFeedback =
                                "已取消收藏「${target.name}」。"
                            unfavoriteTarget = null
                        },
                    ) { AppPlainTextEntry("取消收藏") }
                },
                dismissButton = {
                    AppTextButtonEntry(
                        onClick = { unfavoriteTarget = null }
                    ) {
                        AppPlainTextEntry("先留着")
                    }
                }
            )
        }
        moveGroupApp?.letEntry { moveApp ->
            val currentGroup = state.groupOfEntry(moveApp)
            AppAlertDialogEntry(
                onDismissRequest = { moveGroupApp = null },
                title = { AppPlainTextEntry("把「${moveApp.name}」放到哪个组？") },
                text = {
                    AppColumnEntry(
                        modifier = Modifier.verticalScrollWithScrollbarEntry(),
                    ) {
                        AppBodyTextEntry(
                            "现在在" +
                                if (currentGroup != null) {
                                    "「${currentGroup.name}」组"
                                } else {
                                    "未分组"
                                } +
                                "。一个 App 只能在一个组里，" +
                                "移动不会取消收藏。"
                        )
                        SpacerH8Entry()
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth
                                .clickableEntry(role = SharedRoleRadioButton) {
                                    state.moveFavoriteToGroupEntry(
                                        moveApp, null
                                    )
                                    favFeedback =
                                        "「${moveApp.name}」已移到未分组。"
                                    moveGroupApp = null
                                }
                                .thenEntry(SharedPaddingVertical6),
                        ) {
                            AppRadioButton(
                                selected = currentGroup == null,
                                onClick = {
                                    state.moveFavoriteToGroupEntry(
                                        moveApp, null
                                    )
                                    moveGroupApp = null
                                }
                            )
                            SpacerW8Entry()
                            AppPlainTextEntry("未分组")
                        }
                        for (group in state.favoriteGroups) {
                            AppCenterRowEntry(
                                modifier = SharedFillMaxWidth
                                    .clickableEntry(role = SharedRoleRadioButton) {
                                        val landed =
                                            state.moveFavoriteToGroupEntry(
                                                moveApp, group.id
                                            )
                                        favFeedback =
                                            if (landed) {
                                                "「${moveApp.name}」已移到" +
                                                    "「${group.name}」组。"
                                            } else {
                                                groupMoveFullText(
                                                    moveApp.name,
                                                    group.name,
                                                    currentGroup?.name,
                                                    true,
                                                )
                                            }
                                        moveGroupApp = null
                                    }
                                    .thenEntry(SharedPaddingVertical6),
                            ) {
                                AppRadioButton(
                                    selected =
                                        currentGroup?.id == group.id,
                                    onClick = {
                                        val landed =
                                            state.moveFavoriteToGroupEntry(
                                                moveApp, group.id
                                            )
                                        favFeedback =
                                            if (landed) {
                                                "「${moveApp.name}」已移到" +
                                                    "「${group.name}」组。"
                                            } else {
                                                groupMoveFullText(
                                                    moveApp.name,
                                                    group.name,
                                                    currentGroup?.name,
                                                    true,
                                                )
                                            }
                                        moveGroupApp = null
                                    }
                                )
                                SpacerW8Entry()
                                AppIconEntry(
                                    IconFolder,
                                    tint = appPrimaryColorEntry(),
                                    modifier = SharedSize18
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    group.name + "（" +
                                        (groupCounts[group.id] ?: 0) +
                                        " 个）"
                                )
                            }
                        }
                        if (state.favoriteGroups.isEmptyEntry()) {
                            AppBodyTextEntry(
                                "还没有分组。先点上面的「新建分组」建一个。",
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                },
                confirmButton = {
                    AppTextButtonEntry( onClick = {
                        moveGroupApp = null
                        groupNameText = ""
                        groupError = null
                        showCreateGroup = true
                    }) { AppPlainTextEntry("新建分组") }
                },
                dismissButton = {
                    AppTextButtonEntry( onClick = { moveGroupApp = null }) {
                        AppPlainTextEntry("取消")
                    }
                }
            )
        }
        if (favoritesRaw.isNotEmptyEntry()) {
            AppFlowRowFillH16V2Spaced8 {
                AppTextEntry("标签", style = appLabelLargeStyleEntry())
                AppFilterChipEntry(
                    selected = tagFilter == null,
                    onClick = { tagFilter = null; hapticsTickEntry() },
                    label = { AppPlainTextEntry("全部 ${favoritesRaw.sizeEntry()}") }, border = appFilterChipBorderEntry(true, tagFilter == null)
                )
                AppFilterChipEntry(
                    selected = tagFilter == "",
                    onClick = { tagFilter = ""; hapticsTickEntry() },
                    label = {
                        AppPlainTextEntry("未打标签 $untaggedCount")
                    }, border = appFilterChipBorderEntry(true, tagFilter == "")
                )
                for (tag in shownTags) {
                    AppFilterChipEntry(
                        selected = tagFilter == tag,
                        onClick = {
                            tagFilter =
                                if (tagFilter == tag) null else tag
                            hapticsTickEntry()
                        },
                        label = {
                            AppPlainTextEntry(
                                "$tag " + (tagCounts[tag] ?: 0)
                            )
                        }, border = appFilterChipBorderEntry(true, tagFilter == tag)
                    )
                }
                if (allTags.sizeEntry() > 12) {
                    AppFilterChipEntry(
                        selected = false,
                        onClick = {
                            tagsExpanded = !tagsExpanded
                            hapticsTickEntry()
                        },
                        label = {
                            AppPlainTextEntry(
                                if (tagsExpanded) {
                                    "收起标签"
                                } else {
                                    "展开全部 " +
                                        allTags.sizeEntry() + " 个标签"
                                }
                            )
                        }, border = appFilterChipBorderEntry(true, false)
                    )
                }
                // favorite-tag-rename (v10.338.0)
                if (allTags.isNotEmptyEntry()) {
                    AppFilterChipEntry(
                        selected = false,
                        onClick = {
                            showTagManage = true
                            hapticsTickEntry()
                        },
                        label = {
                            AppPlainTextEntry("管理标签")
                        }, border = appFilterChipBorderEntry(true, false)
                    )
                }
            }
        }
        tagEditApp?.letEntry { editApp ->
            AppAlertDialogEntry(
                onDismissRequest = { tagEditApp = null },
                title = { AppPlainTextEntry("给「${editApp.name}」打标签") },
                text = {
                    AppColumnEntry(
                        modifier = Modifier.verticalScrollWithScrollbarEntry(),
                    ) {
                        AppBodyTextEntry(
                            "用逗号或空格分开，最多 12 个、每个最多 20 个字。" +
                                "比如：常用、待试、影音。清空就是去掉全部标签。"
                        )
                        SpacerH10Entry()
                        AppOutlinedTextFieldEntry(
                            value = tagEditText,
                            // Cap (v10.6.0): at most
                            // 12 tags of 20 chars are
                            // kept; 400 covers typing
                            // room without a mega-paste
                            // re-splitting per frame.
                            onValueChange = {
                                tagEditText = it.takeEntry(400)
                            },
                            placeholder = { AppPlainTextEntry("常用，待试") },
                            singleLine = true,
                            shape = appLargeShapeEntry(),
                            modifier = SharedFillMaxWidth
                        )
                        SpacerH8Entry()
                        AppFlowRowSpaced8 {
                            // Perf (v6.34.0): split once per
                            // text change, not per preset
                            // chip per recomposition.
                            val tagParts = rememberEntry(tagEditText) {
                                tagEditText.splitTagEntry()
                            }
                            for (preset in TAG_PRESETS) {
                                AppFilterChipEntry(
                                    selected = preset in tagParts,
                                    onClick = {
                                        // Perf (v6.66.0):
                                        // filter + minus/plus
                                        // + join copied
                                        // several lists;
                                        // build the tag text
                                        // in one pass. Same
                                        // text.
                                        var hasPreset = false
                                        for (part in tagParts) {
                                            if (part == preset) {
                                                hasPreset = true
                                                break
                                            }
                                        }
                                        tagEditText =
                                            buildString {
                                                var first = true
                                                for (part in
                                                    tagParts) {
                                                    if (part
                                                            .isBlankEntry()
                                                    ) {
                                                        continue
                                                    }
                                                    if (hasPreset &&
                                                        part == preset
                                                    ) {
                                                        continue
                                                    }
                                                    if (!first) {
                                                        appendEntry('，')
                                                    }
                                                    first = false
                                                    appendEntry(part)
                                                }
                                                if (!hasPreset) {
                                                    if (!first) {
                                                        appendEntry('，')
                                                    }
                                                    appendEntry(preset)
                                                }
                                            }
                                        hapticsTickEntry()
                                    },
                                    label = { AppPlainTextEntry(preset) }, border = appFilterChipBorderEntry(true, preset in tagParts)
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            state.setFavoriteTagsEntry(
                                editApp,
                                tagEditText.splitTagEntry()
                            )
                            tagEditApp = null
                        },
                    ) { AppPlainTextEntry("保存") }
                },
                dismissButton = {
                    AppTextButtonEntry( onClick = { tagEditApp = null }) {
                        AppPlainTextEntry("取消")
                    }
                }
            )
        }
        // favorite-tag-rename (v10.338.0)
        if (showTagManage) {
            AppAlertDialogEntry(
                onDismissRequest = { showTagManage = false },
                title = { AppPlainTextEntry("管理标签") },
                text = {
                    AppColumnEntry(
                        modifier = Modifier.verticalScrollWithScrollbarEntry(),
                    ) {
                        AppBodyTextEntry(
                            tagDeleteManageHintText()
                        )
                        SpacerH10Entry()
                        for (tag in allTags) {
                            AppCenterRowEntry(
                                modifier = SharedFillMaxWidth
                                    .thenEntry(SharedPaddingVertical6),
                            ) {
                                AppPlainTextEntry(
                                    tagRenameRowText(
                                        tag,
                                        tagCounts[tag] ?: 0,
                                    )
                                )
                                SpacerW8Entry()
                                AppTextButtonEntry(
                                    onClick = {
                                        renameTagTarget = tag
                                        renameTagText = tag
                                        renameTagError = null
                                    }
                                ) {
                                    AppPlainTextEntry("改名")
                                }
                                // favorite-tag-delete
                                // (v10.379.0)
                                AppTextButtonEntry(
                                    onClick = {
                                        deleteTagTarget = tag
                                        hapticsTickEntry()
                                    }
                                ) {
                                    AppPlainTextEntry("删除")
                                }
                            }
                        }
                        if (allTags.isEmptyEntry()) {
                            AppBodyTextEntry(
                                "还没有标签。在收藏下面点「打标签」" +
                                    "就能给 App 打上标签。",
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                },
                confirmButton = {
                    AppTextButtonEntry( onClick = {
                        showTagManage = false
                    }) { AppPlainTextEntry("完成") }
                },
                dismissButton = {
                    AppTextButtonEntry( onClick = {
                        showTagManage = false
                    }) { AppPlainTextEntry("取消") }
                }
            )
        }
        // favorite-tag-rename (v10.338.0)
        renameTagTarget?.letEntry { oldTag ->
            AppAlertDialogEntry(
                onDismissRequest = { renameTagTarget = null },
                title = { AppPlainTextEntry("给标签改名") },
                text = {
                    AppColumnEntry(
                        modifier = Modifier.verticalScrollWithScrollbarEntry(),
                    ) {
                        AppBodyTextEntry(
                            tagRenameDialogText(
                                oldTag,
                                tagCounts[oldTag] ?: 0,
                            )
                        )
                        SpacerH10Entry()
                        AppOutlinedTextFieldEntry(
                            value = renameTagText,
                            onValueChange = {
                                renameTagText = it.takeEntry(50)
                                renameTagError = null
                            },
                            placeholder = {
                                AppPlainTextEntry(
                                    "新标签名，最多 20 个字"
                                )
                            },
                            singleLine = true,
                            shape = appLargeShapeEntry(),
                            modifier = SharedFillMaxWidth
                        )
                        AppFadeVisibilityEntry(
                            renameTagError != null
                        ) {
                            AppBodyTextEntry(
                                renameTagError ?: "",
                                color = appErrorColorEntry(),
                                modifier = SharedPaddingTop8
                            )
                        }
                    }
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            val target = renameTagText
                                .trimEntry().takeEntry(20)
                            if (target.isEmptyEntry()) {
                                renameTagError =
                                    "标签名不能为空，" +
                                        "改个名字再保存。"
                            } else if (target == oldTag) {
                                favFeedback =
                                    tagRenameFeedbackText(
                                        oldTag, target,
                                        tagCounts[oldTag] ?: 0,
                                        false,
                                    )
                                renameTagTarget = null
                                showTagManage = false
                            } else {
                                var merged = false
                                for (tag in allTags) {
                                    if (tag == target) {
                                        merged = true
                                        break
                                    }
                                }
                                val changed = state
                                    .renameFavoriteTagEntry(
                                        oldTag, target
                                    )
                                if (changed > 0 &&
                                    tagFilter == oldTag
                                ) {
                                    tagFilter = target
                                }
                                favFeedback =
                                    tagRenameFeedbackText(
                                        oldTag, target,
                                        changed, merged,
                                    )
                                renameTagTarget = null
                                showTagManage = false
                            }
                        },
                    ) { AppPlainTextEntry("保存新名字") }
                },
                dismissButton = {
                    AppTextButtonEntry( onClick = {
                        renameTagTarget = null
                    }) { AppPlainTextEntry("取消") }
                }
            )
        }
        // favorite-tag-delete (v10.379.0)
        deleteTagTarget?.letEntry { tag ->
            AppAlertDialogEntry(
                onDismissRequest = {
                    deleteTagTarget = null
                },
                title = {
                    AppPlainTextEntry(
                        tagDeleteConfirmTitleText()
                    )
                },
                text = {
                    AppPlainTextEntry(
                        tagDeleteConfirmText(
                            tag,
                            tagCounts[tag] ?: 0,
                        )
                    )
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            val removed = state
                                .deleteFavoriteTagEntry(tag)
                            val filterCleared =
                                removed > 0 &&
                                    tagFilter == tag
                            if (filterCleared) {
                                tagFilter = null
                            }
                            favFeedback =
                                tagDeleteFeedbackText(
                                    tag,
                                    removed,
                                    filterCleared,
                                )
                            deleteTagTarget = null
                            showTagManage = false
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            tagDeleteConfirmButtonText()
                        )
                    }
                },
                dismissButton = {
                    AppTextButtonEntry(
                        onClick = {
                            deleteTagTarget = null
                        },
                    ) {
                        AppPlainTextEntry("先不")
                    }
                }
            )
        }
        AnimatedContentEntry(
            targetState = favorites.isEmptyEntry(),
            label = "favorites",
        transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null },
        ) { empty ->
        if (empty) {
            EmptyStateEntry(
                icon = IconFavorite,
                title = when {
                    favoritesRaw.isEmptyEntry() -> "还没收藏"
                    selectedGroup != null ->
                        "「${selectedGroup.name}」组还是空的"
                    groupFilter == "" -> "没有未分组的收藏"
                    else -> "这个筛选下还没有 App"
                },
                subtitle = when {
                    favoritesRaw.isEmptyEntry() ->
                        "在 App 详情页点爱心，就能把喜欢的 App 收在这里。"
                    selectedGroup != null ->
                        "在任意收藏下面点「移动分组」，" +
                            "就能把 App 放进这个组；" +
                            "也可以点上面「全部」看所有收藏。"
                    else ->
                        "点上面的「全部」看所有收藏，或换个分组/标签。"
                }
            )
        } else {
            AppPageList16 {
                itemEntry(key = "favorites-search", contentType = "favorites-search") {
                    AppOutlinedTextFieldEntry(
                        value = favoritesQuery,
                        onValueChange = {
                            favoritesQuery = it.takeEntry(100)
                        },
                        modifier = SharedFillMaxWidth,
                        placeholder = {
                            AppPlainTextEntry("在收藏里搜名称、作者或包名")
                        },
                        leadingIcon = { AppIconEntry(IconSearch) },
                        trailingIcon = if (favoritesQuery.isNotEmptyEntry()) {
                            {
                                AppIconButtonEntry(
                                    onClick = { favoritesQuery = "" }
                                ) {
                                    AppDescribedIconEntry(
                                        IconClose,
                                        contentDescription = "清空搜索"
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = appExtraLargeShapeEntry()
                    )
                }
                itemEntry(key = "favorites-sort", contentType = "favorites-sort") {
                    AppCenterRowEntry(
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppBoxEntry(modifier = sharedWeightEntry(1f)) {
                            AppTextEntry(
                                "名单 · " + favoritesFiltered.sizeEntry() + " 个",
                                style = appLabelLargeStyleEntry(),
                                color = appOnSurfaceVariantColorEntry(),
                                modifier = SharedPaddingH16V2
                            )
                        }
                        AppBoxEntry(modifier = SharedPaddingH16V2) {
                            TextButton(
                                onClick = { favSortMenuOpen = true },
                                shapes = appButtonShapesEntry(),
                                contentPadding = SharedButtonContentPadding,
                                colors = appTextButtonColorsEntry(),
                            ) {
                                AppPlainTextEntry(
                                    "排序：" + when (favSortMode) {
                                        1 -> "星标最高"
                                        2 -> "最近更新"
                                        3 -> "名称"
                                        4 -> "包最小"
                                        else -> "默认顺序"
                                    }
                                )
                            }
                            DropdownMenu(
                                expanded = favSortMenuOpen,
                                onDismissRequest = { favSortMenuOpen = false },
                            ) {
                                DropdownMenuItem(
                                    text = { AppPlainTextEntry("默认顺序") },
                                    leadingIcon = if (favSortMode == 0) {
                                        {
                                            AppIconEntry(
                                                IconCheckCircle,
                                                modifier = SharedSize16
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        favSortMode = 0
                                        favSortMenuOpen = false
                                        hapticsTickEntry()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { AppPlainTextEntry("星标最高") },
                                    leadingIcon = if (favSortMode == 1) {
                                        {
                                            AppIconEntry(
                                                IconCheckCircle,
                                                modifier = SharedSize16
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        favSortMode = 1
                                        favSortMenuOpen = false
                                        hapticsTickEntry()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { AppPlainTextEntry("最近更新") },
                                    leadingIcon = if (favSortMode == 2) {
                                        {
                                            AppIconEntry(
                                                IconCheckCircle,
                                                modifier = SharedSize16
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        favSortMode = 2
                                        favSortMenuOpen = false
                                        hapticsTickEntry()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { AppPlainTextEntry("名称") },
                                    leadingIcon = if (favSortMode == 3) {
                                        {
                                            AppIconEntry(
                                                IconCheckCircle,
                                                modifier = SharedSize16
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        favSortMode = 3
                                        favSortMenuOpen = false
                                        hapticsTickEntry()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { AppPlainTextEntry("包最小") },
                                    leadingIcon = if (favSortMode == 4) {
                                        {
                                            AppIconEntry(
                                                IconCheckCircle,
                                                modifier = SharedSize16
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        favSortMode = 4
                                        favSortMenuOpen = false
                                        hapticsTickEntry()
                                    },
                                )
                            }
                        }
                    }
                }
                if (notInstalled.isNotEmptyEntry() ||
                    favOnlyMissing
                ) {
                    itemEntry(key = "favorites-only-missing", contentType = "favorites-only-missing") {
                        AppFilterChipEntry(
                            selected = favOnlyMissing,
                            onClick = {
                                favOnlyMissing = !favOnlyMissing
                                hapticsTickEntry()
                            },
                            label = {
                                AppPlainTextEntry(
                                    if (favOnlyMissing) {
                                        "看全部收藏"
                                    } else {
                                        "只看还没装的（" +
                                            notInstalled.sizeEntry() +
                                            "）"
                                    }
                                )
                            },
                            border = appFilterChipBorderEntry(
                                true, favOnlyMissing
                            )
                        )
                    }
                }
                if (favoritesQuery.trimEntry().isNotEmptyEntry()) {
                    itemEntry(key = "favorites-found", contentType = "favorites-found") {
                        AppBodyTextEntry(
                            "找到 " + favoritesFiltered.sizeEntry() + " 个",
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
                if (favoritesFiltered.isEmptyEntry()) {
                    itemEntry(key = "favorites-search-empty", contentType = "favorites-search-empty") {
                        EmptyStateEntry(
                            icon = IconSearchOff,
                            title = when {
                                favOnlyMissing &&
                                    favoritesQuery.trimEntry()
                                        .isEmptyEntry() ->
                                    "还没装的都装好了"
                                favOnlyMissing ->
                                    "没搜到还没装的收藏"
                                else -> "没搜到收藏的"
                            },
                            subtitle = when {
                                favOnlyMissing &&
                                    favoritesQuery.trimEntry()
                                        .isEmptyEntry() ->
                                    "收藏里店内能下载的都已经装上了，" +
                                        "点下面看全部收藏。"
                                favOnlyMissing ->
                                    "换个词试试，或者清空搜索和筛选" +
                                        "看全部收藏。"
                                else ->
                                    "换个词试试，或者清空搜索看全部收藏。"
                            },
                            actionLabel = when {
                                favOnlyMissing &&
                                    favoritesQuery.trimEntry()
                                        .isEmptyEntry() ->
                                    "看全部收藏"
                                favOnlyMissing -> "清空搜索和筛选"
                                else -> "清空搜索"
                            },
                            onAction = {
                                favoritesQuery = ""
                                favOnlyMissing = false
                            }
                        )
                    }
                }
                if (favoritesFiltered.sizeEntry() > 20) {
                    itemEntry(key = "favorites-expand-top", contentType = "favorites-expand-top") {
                        AppTextButtonEntry(
                            onClick = {
                                favoritesExpanded = !favoritesExpanded
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (favoritesExpanded) {
                                    "收起，只看前二十个"
                                } else {
                                    "展开全部 ${favoritesFiltered.sizeEntry()} 个"
                                }
                            )
                        }
                    }
                }
                itemsEntry(shownFavorites, key = { it.listKey }, contentType = { "app" }) { app ->
                    AppColumnEntry(modifier = sharedAnimateItem()) {
                        AppRowEntry(
                            app = app,
                            favorite = app.id in state.favorites,
                            compareSelected = app.id in state.compareIds,
                            onToggleCompare = { state.toggleCompareEntry(app) },
                            installed = state.installedEntry(app),
                            download = state.downloads[app.id]
                                ?: SharedDownloadIdle,
                            onClick = { onApp(app) },
                            onDownload = { state.downloadEntry(app) },
                            onInstall = { state.installEntry(app) },
                            onOpen = { state.openEntry(app) },
                            onCancel = { state.cancelDownloadEntry(app) }
                        )
                        AppFlowRowEntry(
                            modifier = SharedFillMaxWidthPaddingStart8Top4,
                            horizontalArrangement =
                                SpacedBy6,
                            verticalArrangement = SpacedBy8,
                        ) {
                            for (tag in state.tagsOfEntry(app)) {
                                AppFilterChipEntry(
                                    selected = tagFilter == tag,
                                    onClick = {
                                        tagFilter =
                                            if (tagFilter == tag) {
                                                null
                                            } else {
                                                tag
                                            }
                                    },
                                    label = { AppPlainTextEntry(tag) }, border = appFilterChipBorderEntry(true, tagFilter == tag)
                                )
                            }
                            AppTextButtonEntry( onClick = {
                                tagEditText =
                                    state.tagsOfEntry(app).joinEntry("，")
                                tagEditApp = app
                            }) {
                                AppPlainTextEntry(
                                    if (state.tagsOfEntry(app).isEmptyEntry()) {
                                        "打标签"
                                    } else {
                                        "改标签"
                                    }
                                )
                            }
                            val appGroup = state.groupOfEntry(app)
                            if (appGroup != null) {
                                AppFilterChipEntry(
                                    selected = groupFilter == appGroup.id,
                                    onClick = {
                                        groupFilter =
                                            if (groupFilter ==
                                                appGroup.id
                                            ) {
                                                null
                                            } else {
                                                appGroup.id
                                            }
                                        hapticsTickEntry()
                                    },
                                    label = { AppPlainTextEntry(appGroup.name) },
                                    leadingIcon = {
                                        AppIconEntry(
                                            IconFolder,
                                            modifier = Modifier
                                                .thenEntry(SharedSize16)
                                        )
                                    }, border = appFilterChipBorderEntry(true, groupFilter == appGroup.id)
                                )
                            }
                            AppTextButtonEntry( onClick = {
                                moveGroupApp = app
                            }) { AppPlainTextEntry("移动分组") }
                            // favorites-pin-row
                            // (v10.464.0): pin this
                            // favorite first in the
                            // default order; other
                            // sorts keep their rule
                            // and the feedback says
                            // so instead of faking
                            // a move.
                            AppTextButtonEntry( onClick = {
                                val nowPinned =
                                    state.togglePinnedFavorite(app)
                                var pinCount = 0
                                for (fav in favoritesRaw) {
                                    if (fav.id in
                                        state.pinnedFavoriteIds
                                    ) {
                                        pinCount++
                                    }
                                }
                                favFeedback =
                                    favoritePinFeedbackText(
                                        app.name,
                                        nowPinned,
                                        pinCount,
                                        favSortMode == 0,
                                    )
                            }) {
                                AppPlainTextEntry(
                                    favoritePinButtonText(
                                        app.id in
                                            state.pinnedFavoriteIds
                                    )
                                )
                            }
                            // favorites-unfavorite-row
                            // (v10.314.0)
                            AppTextButtonEntry( onClick = {
                                unfavoriteTarget = app
                                hapticsTickEntry()
                            }) { AppPlainTextEntry("取消收藏") }
                        }
                    }
                }
                if (favoritesFiltered.sizeEntry() > 20) {
                    itemEntry(key = "favorites-toggle", contentType = "favorites-toggle") {
                        AppTextButtonEntry(
                            onClick = {
                                favoritesExpanded = !favoritesExpanded
                                hapticsTickEntry()
                            },
                        ) {
                            AppIconEntry(
                                if (favoritesExpanded) {
                                    IconExpandLess
                                } else {
                                    IconExpandMore
                                },
                                modifier = SharedSize18
                            )
                            SpacerW6Entry()
                            AppPlainTextEntry(
                                if (favoritesExpanded) {
                                    "收起，只看前二十个"
                                } else {
                                    "展开全部 ${favoritesFiltered.sizeEntry()} 个"
                                }
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

/** Export format: human-shareable JSON carrying id + name + package. */
/**
 * Export text: data-layer favorites JSON (carries the groups,
 * v1.3.0) with each app's tags injected, so one paste restores
 * favorites + groups and the tags stay readable in the text.
 */
private inline fun favoritesExportText(
    state: StoreState,
    context: Context,
): String {
    val root = jsonObjectEntry(
        FavoritesStore
            .exportJson(context, state.apps)
    )
    val favorites = root.optJSONArrayEntry("favorites")
    if (favorites != null) {
        // Fail-safe (v10.43.0): scan cap at the
        // favorites ceiling; normal exports are
        // far under it, unchanged.
        val favScan = favorites.lengthEntry()
            .coerceInEntry(0, 20_000)
        for (i in 0 until favScan) {
            val entry = favorites.optJSONObjectEntry(i) ?: continue
            val tags = state.favoriteTags[entry.optStringEntry("id")]
            if (!tags.isNullOrEmptyEntry()) {
                entry.putEntry("tags", jsonArrayEntry(tags))
            }
        }
    }
    return root.toString(2)
}

@Immutable
private data class FavoritesImportResult(
    val ids: Set<String>,
    val unknown: Int,
    val entries: Int
)

/**
 * Parse pasted favorites: our exported JSON ("id" fields), or a plain
 * list of app ids / package names separated by lines, commas or spaces.
 * Only ids that exist in the current catalog are returned.
 */
private fun parseFavoritesImport(
    raw: String,
    byId: Map<String, CatalogApp>,
    byPackage: Map<String, CatalogApp>,
): FavoritesImportResult {
    // Perf (v10.19.0): every import tap rebuilt an
    // id table and a package table over the whole
    // ~3000-app catalog before reading the pasted
    // entries. Both tables are the central caches
    // now (duplicate id/package still last-wins,
    // exactly like the old build); entries collect
    // once and dedupe inline. Found, unknown and
    // total counts are unchanged.
    val jsonIds = arrayListEntry<String>()
    for (captured in raw.importIdsEntry(maxParts = 10_000)) {
        val id = captured.trimEntry()
        if (id.isNotEmptyEntry()) jsonIds.addEntry(id)
    }
    val entries: List<String> = if (jsonIds.isNotEmptyEntry()) {
        jsonIds
    } else {
        val out = arrayListEntry<String>()
        for (part in raw.splitImportEntry(maxParts = 10_000)) {
            val entry = part.trimEntry()
                .trimCharsEntry('-', '·', '•', '"', '\'')
            if (entry.isNotEmptyEntry()) out.addEntry(entry)
        }
        out
    }
    val seen = hashSetEntry<String>(entries.sizeEntry() * 2)
    val found = linkedHashSetEntry<String>(entries.sizeEntry() * 2)
    var unknown = 0
    var distinctCount = 0
    for (entry in entries) {
        if (!seen.addEntry(entry)) continue
        distinctCount++
        val app = byId[entry] ?: byPackage[entry]
        if (app != null) found.addEntry(app.id) else unknown++
    }
    return FavoritesImportResult(found, unknown, distinctCount)
}

// Perf (v10.15.0): the stats page's nine catalog
// pieces (header counts, makeup, source/category
// spreads, license family + ranking, author ranking,
// quality summary) and the catalog-health counts were
// remembered only inside their pages, so leaving and
// coming back recomputed all of them over the whole
// ~3000-app catalog -- the author ranking alone
// groups and sorts near-3000 authors. One file-local
// slot cache keyed by the catalog list's identity
// serves re-entry; it also expires with the day so
// the stale count keeps its meaning, and a catalog
// refresh swaps the list and rebuilds once. Same
// numbers, rankings and order. UI-thread callers
// only (composition).
private var statsPieceApps: List<CatalogApp>? = null
private var statsPieceDay = -1L
private val statsPieces = hashMapEntry<String, Any?>()

private fun <T> statsPiece(
    apps: List<CatalogApp>,
    slot: String,
    build: () -> T,
): T {
    val day = todayEpochDayEntry()
    if (statsPieceApps !== apps || statsPieceDay != day) {
        statsPieceApps = apps
        statsPieceDay = day
        statsPieces.clearEntry()
    }
    if (statsPieces.containsKey(slot)) {
        @Suppress("UNCHECKED_CAST")
        return statsPieces[slot] as T
    }
    val built = build()
    statsPieces[slot] = built
    return built
}

// Slim (v6.1.0): every stats header/distribution number in
// one holder, computed in a single catalog pass below.
@Immutable
private data class CatalogStatsCounts(
    val curated: Int,
    val auto: Int,
    val otherOrigin: Int,
    val inStore: Int,
    val external: Int,
    val totalStars: Long,
    val screenshot: Int,
    val icon: Int,
    val avgSize: Long,
    val qualityBuckets: List<Pair<String, Int>>,
    val unscored: Int,
    val stale: Int,
    val sizeBuckets: List<Pair<String, Int>>,
    val unknownSize: Int,
    val sizedStats: Pair<Long, Long>?,
    // stats-basis (v10.499.0): how many
    // apps the size/star aggregates
    // actually cover, same pass.
    val sizedCount: Int,
    val starsKnownCount: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatsScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val apps = state.apps
    // Slim (v4.7.0): license/author rankings default to top 5.
    var licensesExpanded by rememberSaveableFalseStateEntry()
    var authorsExpanded by rememberSaveableFalseStateEntry()
    // stats-summary (v10.395.0): copy result
    // line under the header card buttons.
    var statsSummaryFeedback by rememberNullState<String>()
    val statsClipboard = LocalClipboardManager.current
    val statsContext = appContextEntry()
    // Slim (v6.1.0): header/distribution numbers used to be
    // about fifteen separate remembers, each scanning the
    // whole catalog; one pass now computes them all.
    val statsCounts = rememberEntry(apps) {
        statsPieceEntry(apps, "counts") {
        val mb = 1024L * 1024L
        var curated = 0
        var auto = 0
        var otherOrigin = 0
        var inStore = 0
        var external = 0
        var stars = 0L
        var starsKnown = 0
        var screenshot = 0
        var icon = 0
        var unscored = 0
        var stale = 0
        var unknownSize = 0
        val quality = intArrayEntry(4)
        val sizes = intArrayEntry(5)
        val sizedSizes = mutableListOfEntry<Long>()
        var sizedSum = 0L
        // Perf (v10.5.0): one shared now for the
        // stale count instead of a clock read per
        // app; same count.
        val statsNow = nowMillisEntry()
        for (app in apps) {
            // stats-two-dimensions
            // (v10.486.0): origin and
            // download policy counted
            // separately, each sums to
            // the total.
            if (app.origin == "curated") {
                curated++
            } else if (app.origin == "auto") {
                auto++
            } else {
                otherOrigin++
            }
            if (app.isExternal) {
                external++
            } else {
                inStore++
            }
            val appStars = app.stars
            if (appStars != null) {
                starsKnown++
                stars += appStars
            }
            if (app.screenshots.isNotEmptyEntry()) screenshot++
            if (!app.iconUrl.isNullOrBlankEntry()) icon++
            when {
                app.quality >= 80 -> quality[0]++
                app.quality in 60..79 -> quality[1]++
                app.quality in 40..59 -> quality[2]++
                app.quality in 0..39 -> quality[3]++
                else -> unscored++
            }
            if (isStaleEntry(app, statsNow)) stale++
            when {
                app.apkSize <= 0 -> unknownSize++
                app.apkSize < 5 * mb -> sizes[0]++
                app.apkSize < 20 * mb -> sizes[1]++
                app.apkSize < 50 * mb -> sizes[2]++
                app.apkSize < 100 * mb -> sizes[3]++
                else -> sizes[4]++
            }
            if (app.apkSize > 0) {
                sizedSizes.addEntry(app.apkSize)
                sizedSum += app.apkSize
            }
        }
        sizedSizes.sortEntry()
        CatalogStatsCounts(
            curated,
            auto,
            otherOrigin,
            inStore,
            external,
            totalStars = stars,
            screenshot = screenshot,
            icon = icon,
            avgSize = if (sizedSizes.isEmptyEntry()) {
                0L
            } else {
                sizedSum / sizedSizes.sizeEntry()
            },
            qualityBuckets = listOfEntry(
                "优秀（80–100）" to quality[0],
                "良好（60–79）" to quality[1],
                "一般（40–59）" to quality[2],
                "待提升（0–39）" to quality[3],
            ),
            unscored = unscored,
            stale = stale,
            sizeBuckets = listOfEntry(
                "小巧（5 MB 以内）" to sizes[0],
                "轻量（5–20 MB）" to sizes[1],
                "中等（20–50 MB）" to sizes[2],
                "偏大（50–100 MB）" to sizes[3],
                "大块头（100 MB 以上）" to sizes[4],
            ),
            unknownSize = unknownSize,
            sizedStats = if (sizedSizes.isEmptyEntry()) {
                null
            } else {
                sizedSizes[sizedSizes.sizeEntry() / 2] to sizedSum
            },
            sizedCount = sizedSizes.sizeEntry(),
            starsKnownCount = starsKnown
        )
        }
    }
    val curatedCount = statsCounts.curated
    val autoCount = statsCounts.auto
    val otherOriginCount = statsCounts.otherOrigin
    val inStoreCount = statsCounts.inStore
    val externalCount = statsCounts.external
    val totalStars = statsCounts.totalStars
    val screenshotCount = statsCounts.screenshot
    val iconCount = statsCounts.icon
    val avgSize = statsCounts.avgSize
    val qualityBuckets = statsCounts.qualityBuckets
    val unscoredCount = statsCounts.unscored
    val staleCount = statsCounts.stale
    val sizeBuckets = statsCounts.sizeBuckets
    val unknownSizeCount = statsCounts.unknownSize
    val sizedStats = statsCounts.sizedStats
    val sizedCount = statsCounts.sizedCount
    val starsKnownCount = statsCounts.starsKnownCount
    AppColumnFillMaxSize {
        SubTopBarEntry("商店统计", onBack)
        AppColumnSpaced10Entry(modifier = SharedFillMaxSize
                .verticalScrollWithScrollbarEntry()
                .thenEntry(SharedPaddingH16V12)) {
            GroupCard {
                AppColumnPadding18 {
                    AppHeadlineSmallBoldTextEntry("共收录 ${apps.sizeEntry()} 个 App")
                    SpacerH6Entry()
                    AppBodyTextEntry(
                        statsOriginBreakdownText(
                            curatedCount,
                            autoCount,
                            otherOriginCount,
                        ),
                        color = appOnSurfaceVariantColorEntry()
                    )
                    AppBodyTextEntry(
                        statsDownloadBreakdownText(
                            inStoreCount,
                            externalCount,
                        ),
                        color = appOnSurfaceVariantColorEntry()
                    )
                    if (totalStars > 0) {
                        AppBodyTextEntry(
                            statsStarsBasisText(
                                totalStars,
                                starsKnownCount,
                                apps.sizeEntry(),
                            ),
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                    AppBodyTextEntry(
                        "有官方截图的 $screenshotCount 个，" +
                            "有官方图标的 $iconCount 个",
                        color = appOnSurfaceVariantColorEntry()
                    )
                    if (avgSize > 0) {
                        AppBodyTextEntry(
                            statsAvgSizeBasisText(
                                avgSize,
                                sizedCount,
                                unknownSizeCount,
                            ),
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                    // stats-summary (v10.395.0):
                    // copy/share the header numbers
                    // as one plain-text summary; the
                    // same variables the card shows.
                    if (apps.isNotEmptyEntry()) {
                        SpacerH10Entry()
                        AppFlowRowFillSpaced8 {
                            AppOutlinedButtonEntry(
                                onClick = {
                                    statsSummaryFeedback =
                                        statsSummaryFeedbackText(
                                            tryCopyTextEntry(
                                                statsClipboard,
                                                statsSummaryText(
                                                    apps.sizeEntry(),
                                                    curatedCount,
                                                    autoCount,
                                                    otherOriginCount,
                                                    inStoreCount,
                                                    externalCount,
                                                    totalStars,
                                                    screenshotCount,
                                                    iconCount,
                                                    avgSize,
                                                    starsKnownCount,
                                                    sizedCount,
                                                    unknownSizeCount,
                                                )
                                            )
                                        )
                                    hapticsTickEntry()
                                },
                            ) {
                                AppIconEntry(IconContentCopy)
                                SpacerW8Entry()
                                AppPlainTextEntry("复制统计摘要")
                            }
                            AppOutlinedButtonEntry(
                                onClick = {
                                    statsContext.safeStartActivityEntry(
                                        createChooserEntry(
                                            sendIntentEntry().applyEntry {
                                                type = "text/plain"
                                                putExtra(
                                                    SharedIntentExtraText,
                                                    statsSummaryText(
                                                        apps.sizeEntry(),
                                                        curatedCount,
                                                        autoCount,
                                                        otherOriginCount,
                                                        inStoreCount,
                                                        externalCount,
                                                        totalStars,
                                                        screenshotCount,
                                                        iconCount,
                                                        avgSize,
                                                        starsKnownCount,
                                                        sizedCount,
                                                        unknownSizeCount,
                                                    )
                                                )
                                            },
                                            "分享统计摘要",
                                        )
                                    )
                                    hapticsTickEntry()
                                },
                            ) {
                                AppIconEntry(IconShare)
                                SpacerW8Entry()
                                AppPlainTextEntry("分享统计摘要")
                            }
                        }
                        AppFadeVisibilityEntry(
                            statsSummaryFeedback != null
                        ) {
                            AppBodySemiBoldTextEntry(
                                statsSummaryFeedback ?: "",
                                color = appPrimaryColorEntry(),
                                modifier = Modifier
                                    .thenEntry(SharedPaddingTop10)
                            )
                        }
                    }
                }
            }
            // Download-record analysis (v1.2.0): real local
            // records only (the store keeps the newest 50),
            // sizes estimated from the current catalog and
            // labelled as an estimate.
            SectionTitleEntry("下载记录分析")
            GroupCard {
                AppColumnPadding18 {
                    val recordsContext = appContextEntry()
                    val records = rememberEntry(apps) {
                        DownloadRecords.listDownloadRecordsEntry(recordsContext)
                    }
                    if (records.isEmptyEntry()) {
                        AppBodyTextEntry(
                            "还没下载记录。在商店里下过 App 之后，" +
                                "这里会分析成功率、常下哪些、" +
                                "最近哪天下的多。",
                            color = appOnSurfaceVariantColorEntry()
                        )
                    } else {
                        // Slim (v6.3.0): header counts were
                        // four remembers each rescanning the
                        // records; one remembered pass now
                        // computes them all.
                        val now = nowMillisEntry()
                        val recordCounts = rememberEntry(records) {
                            var ok = 0
                            var recent7 = 0
                            var recent30 = 0
                            val seenApps = hashSetEntry<String>(records.sizeEntry() * 2)
                            for (record in records) {
                                if (record.ok) ok++
                                seenApps.addEntry(record.appId)
                                val age = now - record.timeMillis
                                if (age < 7L * 86_400_000L) {
                                    recent7++
                                }
                                if (age < 30L * 86_400_000L) {
                                    recent30++
                                }
                            }
                            DownloadRecordCounts(
                                ok,
                                distinctApps = seenApps.sizeEntry(),
                                last7 = recent7,
                                last30 = recent30
                            )
                        }
                        val okCount = recordCounts.ok
                        val failCount = records.sizeEntry() - okCount
                        val distinctApps =
                            recordCounts.distinctApps
                        val last7 = recordCounts.last7
                        val last30 = recordCounts.last30
                        AppBodySemiBoldTextEntry(
                            "最近 ${records.sizeEntry()} 条下载记录里，" +
                                "成功 $okCount 次、失败 $failCount 次，" +
                                "涉及 $distinctApps 个 App。"
                        )
                        SpacerH6Entry()
                        StatRowEntry("下载成功", okCount, records.sizeEntry())
                        StatRowEntry("下载失败", failCount, records.sizeEntry())
                        AppBodyTextEntry(
                            "最近 7 天下了 $last7 次，" +
                                "最近 30 天下了 $last30 次。" +
                                "记录只保留最近 200 条，更早的" +
                                "不在分析里。",
                            color = appOnSurfaceVariantColorEntry()
                        )
                        // stats-basis (v10.499.0):
                        // priced and unpriced
                        // successful records counted
                        // in the same pass; the
                        // unpriced used to add 0
                        // silently.
                        val estimated =
                            rememberEntry(records, apps) {
                                estimatedBytesCached(
                                    records, apps,
                                ) ?: runEntry {
                                val byId = state.appsByIdEntry()
                                var bytes = 0L
                                var priced = 0
                                var unpriced = 0
                                for (record in records) {
                                    if (record.ok) {
                                        val size =
                                            byId[record.appId]
                                                ?.apkSize ?: 0L
                                        if (size > 0) {
                                            priced++
                                            bytes += size
                                        } else {
                                            unpriced++
                                        }
                                    }
                                }
                                val built = tripleEntry(
                                    bytes, priced, unpriced
                                )
                                estimatedBytesStore(
                                    records, apps, built
                                )
                                built
                                }
                            }
                        if (estimated.secondEntry() +
                            estimated.third > 0
                        ) {
                            SpacerH6Entry()
                            AppBodyTextEntry(
                                statsEstimatedBytesBasisText(
                                    estimated.firstEntry(),
                                    estimated.secondEntry(),
                                    estimated.third,
                                ),
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                        // Slim (v5.9.0): cached on the
                        // records; download ticks no longer
                        // re-group everything each recompose.
                        val topApps = rememberEntry(records) {
                            // Perf (v10.33.0): re-entry
                            // cache; same rows, same order.
                            topAppsCached(records) ?: runEntry {
                            val built = countDescEntry(
                                records, 5,
                            ) { it.appName }
                            topAppsStore(records, built)
                            built
                            }
                        }
                        if (topApps.isNotEmptyEntry()) {
                            SpacerH10Entry()
                            AppTitleSmallBoldTextEntry("下得最多的")
                            for ((name, count) in topApps) {
                                StatRowEntry(name, count, records.sizeEntry())
                            }
                        }
                        val failNotes = rememberEntry(records) {
                            // Perf (v10.33.0): re-entry
                            // cache; same rows, same order.
                            failNotesCached(records) ?: runEntry {
                            val built = countDescEntry(records, 3) {
                                if (!it.ok && it.note.isNotBlankEntry()) {
                                    it.note
                                } else {
                                    null
                                }
                            }
                            failNotesStore(records, built)
                            built
                            }
                        }
                        if (failNotes.isNotEmptyEntry()) {
                            SpacerH10Entry()
                            AppTitleSmallBoldTextEntry("失败原因（出现最多的）")
                            for ((note, count) in failNotes) {
                                AppBodyTextEntry(
                                    "· $note（$count 次）",
                                    color = appErrorColorEntry()
                                )
                            }
                        }
                        SpacerH12Entry()
                        AppTitleSmallBoldTextEntry("最近 14 天每天下了几次")
                        SpacerH8Entry()
                        // Slim (v6.3.0): fourteen count
                        // passes over the records became one
                        // bucketing pass (same day windows).
                        val perDay = rememberEntry(records) {
                            val dayMs = 86_400_000L
                            val todayStart =
                                now - now % dayMs
                            val windowStart =
                                todayStart - 13 * dayMs
                            val counts = intArrayEntry(14)
                            for (record in records) {
                                val offset = record.timeMillis -
                                    windowStart
                                if (offset in 0 until
                                    14 * dayMs
                                ) {
                                    counts[
                                        (offset / dayMs).toIntEntry()
                                    ]++
                                }
                            }
                            // Perf (v6.66.0): range +
                            // map copied; collect the
                            // 14 day rows directly.
                            runEntry {
                                val out =
                                    arrayListEntry<Pair<Long, Int>>(14)
                                for (back in 13 downTo 0) {
                                    val start =
                                        todayStart - back * dayMs
                                    out.addEntry(
                                        start to counts[13 - back]
                                    )
                                }
                                out
                            }
                        }
                        // Slim (v6.12.0): remembered.
                        val maxPerDay = rememberEntry(perDay) {
                            perDay.maxOfEntry { it.secondEntry() }
                                .coerceAtLeastEntry(1)
                        }
                        AppRowSpaced8Bottom(modifier = SharedFillMaxWidth
                                .horizontalScrollWithScrollbar()) {
                            for ((dayStart, count) in perDay) {
                                val frac =
                                    count.toFloatEntry() / maxPerDay
                                val animated by animateFloatEntry(
                                    targetValue = frac,
                                    animationSpec = SharedFloatSpring,
                                    label = rememberEntry(dayStart) {
                                        "dl-day-$dayStart"
                                    }
                                )
                                AppColumnCentered {
                                    AppTextEntry(
                                        count.toStringEntry(),
                                        style = sharedTextStyleEntry(6, SharedFontWeightSemiBold)
                                    )
                                    SpacerH4Entry()
                                    AppBoxEntry(
                                        modifier = SharedWidth24
                                            .heightEntry(
                                                (8 + 72 * animated).dpEntry()
                                            )
                                            .thenEntry(sharedClipModifierEntry(
                                                appSmallShapeEntry()))
                                            .thenEntry(sharedBackgroundModifierEntry(
                                                if (count > 0) {
                                                    appPrimaryColorEntry()
                                                } else {
                                                    appSurfaceContainerHighColorEntry()
                                                }))
                                    )
                                    SpacerH4Entry()
                                    AppTextEntry(
                                        formatMonthDay(dayStart),
                                        style = appLabelSmallStyle(),
                                        color = appOnSurfaceVariantColorEntry()
                                    )
                                }
                            }
                        }
                    }
                }
            }
            SectionTitleEntry("收录构成")
            GroupCard {
                AppColumnPadding18 {
                    // Slim (v6.3.0): makeup counts and
                    // biggest/smallest/newest were six
                    // uncached full scans per recomposition;
                    // one remembered pass computes them all
                    // (ties keep the first app, as before).
                    val makeup = rememberEntry(apps) {
                        statsPieceEntry(apps, "makeup") {
                        var curated = 0
                        var auto = 0
                        var otherOrigin = 0
                        var inStore = 0
                        var external = 0
                        var biggestApp: CatalogApp? = null
                        var smallestApp: CatalogApp? = null
                        var newestApp: CatalogApp? = null
                        for (app in apps) {
                            // stats-two-dimensions
                            // (v10.486.0): same
                            // two-dimension count
                            // as the header card.
                            if (app.origin == "curated") {
                                curated++
                            } else if (app.origin == "auto") {
                                auto++
                            } else {
                                otherOrigin++
                            }
                            if (app.isExternal) {
                                external++
                            } else {
                                inStore++
                            }
                            if (app.apkSize > 0) {
                                if (biggestApp == null ||
                                    app.apkSize >
                                    biggestApp.apkSize
                                ) {
                                    biggestApp = app
                                }
                                if (smallestApp == null ||
                                    app.apkSize <
                                    smallestApp.apkSize
                                ) {
                                    smallestApp = app
                                }
                            }
                            if (newestApp == null ||
                                (app.publishedAt ?: "") >
                                (newestApp.publishedAt ?: "")
                            ) {
                                newestApp = app
                            }
                        }
                        CatalogMakeupCounts(
                            curated,
                            auto,
                            otherOrigin,
                            inStore,
                            external,
                            biggest = biggestApp,
                            smallest = smallestApp,
                            newest = newestApp
                        )
                        }
                    }
                    StatRowEntry(
                        "人工精选",
                        makeup.curated,
                        apps.sizeEntry()
                    )
                    StatRowEntry(
                        "自动发现",
                        makeup.auto,
                        apps.sizeEntry()
                    )
                    if (makeup.otherOrigin > 0) {
                        StatRowEntry(
                            "其他标注",
                            makeup.otherOrigin,
                            apps.sizeEntry()
                        )
                    }
                    StatRowEntry(
                        "店内直下",
                        makeup.inStore,
                        apps.sizeEntry()
                    )
                    StatRowEntry(
                        "官方外链",
                        makeup.external,
                        apps.sizeEntry()
                    )
                    // stats-makeup-app-rows (v10.358.0):
                    // same makeup pass and order;
                    // each row now opens that
                    // app's detail instead of
                    // being dead text. External
                    // apps only open detail too,
                    // never queued from here.
                    val biggest = makeup.biggest
                    val smallest = makeup.smallest
                    val newest = makeup.newest
                    if (biggest != null) {
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth
                                .semanticsEntry(mergeDescendants = true) {
                                    contentDescription = "最大的 App，" +
                                        biggest.name + "，看详情"
                                }
                                .clickableEntry(role = SharedRoleButton) {
                                    hapticsTickEntry()
                                    onApp(biggest)
                                }
                                .thenEntry(Modifier.paddingEntry(vertical = 12.dpEntry())),
                        ) {
                            AppIconEntry(biggest, size = 40)
                            SpacerW12Entry()
                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                AppTitleSmallSemiBoldTextEntry("最大的 App")
                                AppBodyTextEntry(
                                    biggest.name + "（" +
                                        com.tuxunopen.android.data
                                            .formatSize(biggest.apkSize) + "）",
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                            AppIconEntry(
                                IconMirroredKeyboardArrowRight,
                                tint = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                    if (smallest != null) {
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth
                                .semanticsEntry(mergeDescendants = true) {
                                    contentDescription = "最小的 App，" +
                                        smallest.name + "，看详情"
                                }
                                .clickableEntry(role = SharedRoleButton) {
                                    hapticsTickEntry()
                                    onApp(smallest)
                                }
                                .thenEntry(Modifier.paddingEntry(vertical = 12.dpEntry())),
                        ) {
                            AppIconEntry(smallest, size = 40)
                            SpacerW12Entry()
                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                AppTitleSmallSemiBoldTextEntry("最小的 App")
                                AppBodyTextEntry(
                                    smallest.name + "（" +
                                        com.tuxunopen.android.data
                                            .formatSize(smallest.apkSize) + "）",
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                            AppIconEntry(
                                IconMirroredKeyboardArrowRight,
                                tint = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                    if (newest != null) {
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth
                                .semanticsEntry(mergeDescendants = true) {
                                    contentDescription = "最近更新的 App，" +
                                        newest.name + "，看详情"
                                }
                                .clickableEntry(role = SharedRoleButton) {
                                    hapticsTickEntry()
                                    onApp(newest)
                                }
                                .thenEntry(Modifier.paddingEntry(vertical = 12.dpEntry())),
                        ) {
                            AppIconEntry(newest, size = 40)
                            SpacerW12Entry()
                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                AppTitleSmallSemiBoldTextEntry("最近更新的 App")
                                AppBodyTextEntry(
                                    newest.name + "（" +
                                        com.tuxunopen.android.data
                                            .formatAge(newest.publishedAt) + "）",
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                            AppIconEntry(
                                IconMirroredKeyboardArrowRight,
                                tint = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                }
            }
            SectionTitleEntry("收录趋势")
            GroupCard {
                AppColumnPadding18 {
                    val points = state.snapshotPoints
                    if (points.sizeEntry() < 2) {
                        AppBodyTextEntry(
                            "趋势从现在开始记：每次目录有变化就记一个点，" +
                                "攒够两个点就能看收录涨跌。现在共收录 " +
                                "${apps.sizeEntry()} 个 App。",
                            color = appOnSurfaceVariantColorEntry()
                        )
                    } else {
                        val first = points.firstEntry()
                        val last = points.lastEntry()
                        val delta = last.total - first.total
                        AppBodySemiBoldTextEntry(
                            text = "从 ${first.total} 个到 ${last.total} 个" +
                                when {
                                    delta > 0 -> "，多了 $delta 个"
                                    delta < 0 -> "，少了 ${-delta} 个"
                                    else -> "，总数没变"
                                } +
                                "（本机记录 ${points.sizeEntry()} 个点）"
                        )
                        SpacerH12Entry()
                        // Slim (v6.12.0): remembered.
                        val maxTotal = rememberEntry(points) {
                            points.maxOfEntry { it.total }
                                .coerceAtLeastEntry(1)
                        }
                        AppRowSpaced10Bottom(modifier = SharedFillMaxWidth
                                .horizontalScrollWithScrollbar()) {
                            for (point in points) {
                                val frac = point.total.toFloatEntry() /
                                    maxTotal
                                val animated by animateFloatEntry(
                                    targetValue = frac,
                                    animationSpec = SharedFloatSpring,
                                    label = rememberEntry(
                                        point.timeMillis,
                                    ) {
                                        "trend-${point.timeMillis}"
                                    }
                                )
                                AppColumnCentered {
                                    AppTextEntry(
                                        point.total.toStringEntry(),
                                        style = sharedTextStyleEntry(6, SharedFontWeightSemiBold)
                                    )
                                    SpacerH4Entry()
                                    AppBoxEntry(
                                        modifier = SharedWidth30
                                            .heightEntry(
                                                (24 + 96 * animated).dpEntry()
                                            )
                                            .thenEntry(sharedClipModifierEntry(
                                                appSmallShapeEntry()))
                                            .thenEntry(sharedBackgroundModifierEntry(
                                                appPrimaryColorEntry()))
                                    )
                                    SpacerH4Entry()
                                    AppTextEntry(
                                        formatMonthDay(
                                            point.timeMillis,
                                        ),
                                        style = appLabelSmallStyle(),
                                        color = appOnSurfaceVariantColorEntry()
                                    )
                                }
                            }
                        }
                    }
                }
            }
            SectionTitleEntry("来源分布")
            GroupCard {
                AppColumnPadding18 {
                    val sourceSpread = rememberEntry(apps) {
                        statsPieceEntry(apps, "source") {
                            countDescEntry(apps, SharedIntMaxValue) {
                                it.sourceLabel
                            }
                        }
                    }
                    for ((label, count) in sourceSpread) {
                        StatRowEntry(label, count, apps.sizeEntry())
                    }
                }
            }
            SectionTitleEntry("分类分布")
            GroupCard {
                AppColumnPadding18 {
                    val categorySpread = rememberEntry(apps) {
                        statsPieceEntry(apps, "category") {
                            countDescEntry(apps, SharedIntMaxValue) {
                                it.category
                            }
                        }
                    }
                    for ((label, count) in categorySpread) {
                        StatRowEntry(label, count, apps.sizeEntry())
                    }
                }
            }
            SectionTitleEntry("许可证排行")
            GroupCard {
                AppColumnPadding18 {
                    // Slim (v6.0.0): cached single grouping;
                    // licenseFamily used to run three times
                    // per app on every recomposition.
                    val familyCounts = rememberEntry(apps) {
                        statsPieceEntry(apps, "family") {
                        // Perf (v6.61.0): groupingBy +
                        // eachCount built extra tables;
                        // count in one pass. Same numbers.
                        val counts = hashMapEntry<String, Int>((apps.sizeEntry() * 2).coerceAtMostEntry(128))
                        for (app in apps) {
                            val family =
                                licenseFamilyEntry(app.license)
                            counts[family] =
                                (counts[family] ?: 0) + 1
                        }
                        counts
                        }
                    }
                    val permissive = familyCounts["宽松"] ?: 0
                    val copyleft = familyCounts["传染性"] ?: 0
                    val weakCopyleft =
                        familyCounts["弱传染性"] ?: 0
                    AppBodyTextEntry(
                        "宽松许可证 $permissive 个（随便用、" +
                            "保留声明就行）· 传染性 $copyleft 个" +
                            "（改了再分发也要开源）· " +
                            "弱传染性 $weakCopyleft 个。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                    SpacerH8Entry()
                    // Perf (v6.41.0): one accumulating pass
                    // (count + first three names) instead
                    // of groupBy building every group list.
                    // First-appearance order feeds the same
                    // stable sort, so ranking and
                    // representatives are unchanged.
                    val licenseGroups = rememberEntry(apps) {
                        statsPieceEntry(apps, "licenses") {
                        val order = arrayListEntry<String>(apps.sizeEntry().coerceAtMostEntry(512))
                        val counts = hashMapEntry<String, Int>((apps.sizeEntry() * 2).coerceAtMostEntry(128))
                        val reps =
                            hashMapEntry<String, ArrayList<String>>((apps.sizeEntry() * 2).coerceAtMostEntry(128))
                        for (app in apps) {
                            val key = app.licenseName
                            if (key !in counts) {
                                order.addEntry(key)
                                reps[key] = arrayListEntry(3)
                            }
                            counts[key] = (counts[key] ?: 0) + 1
                            val names = reps.getValueEntry(key)
                            if (names.sizeEntry() < 3) names.addEntry(app.name)
                        }
                        // Perf (v6.61.0): map +
                        // sortedByDescending copied the
                        // ranking; build once, sort in
                        // place (stable). Same ranking.
                        val groups = arrayListEntry<GroupSummary>(
                            order.sizeEntry()
                        )
                        for (key in order) {
                            groups.addEntry(
                                groupSummaryEntry(
                                    label = key,
                                    count = counts.getValueEntry(key),
                                    stars = 0L,
                                    representatives =
                                        reps.getValueEntry(key)
                                            .joinEntry("、"),
                                )
                            )
                        }
                        groups.sortByIntDescendingEntry { it.count }
                        groups
                        }
                    }
                    // Perf (v6.51.0): take(5) copied on
                    // every recomposition; cache it.
                    val shownLicenses = rememberEntry(
                        licenseGroups, licensesExpanded,
                    ) {
                        if (licensesExpanded) licenseGroups
                        else licenseGroups.takeCachedEntry(5)
                    }
                    for (summary in shownLicenses) {
                        StatRowEntry(
                            summary.label, summary.count, apps.sizeEntry()
                        )
                        AppSmallTextEntry(
                            "代表：${summary.representatives}",
                            color = appOnSurfaceVariantColorEntry(),
                            modifier = SharedPaddingBottom6
                        )
                    }
                    // Slim (v6.10.0): tail sum recomputed on
                    // every recomposition; remembered now.
                    val otherLicenses = rememberEntry(
                        licenseGroups, licensesExpanded,
                    ) {
                        if (licensesExpanded) {
                            0
                        } else {
                            // Perf (v6.51.0): drop(5)
                            // copied the tail; sum by
                            // index instead. Same number.
                            var tail = 0
                            for (i in 5 until
                                licenseGroups.sizeEntry()) {
                                tail += licenseGroups[i].count
                            }
                            tail
                        }
                    }
                    if (otherLicenses > 0) {
                        StatRowEntry("其他许可证", otherLicenses, apps.sizeEntry())
                    }
                    if (licenseGroups.sizeEntry() > 5) {
                        AppTextButtonEntry(
                            onClick = {
                                licensesExpanded = !licensesExpanded
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (licensesExpanded) {
                                    "收起，只看前五种"
                                } else {
                                    "展开全部 ${licenseGroups.sizeEntry()} 种许可证"
                                }
                            )
                            AppIconEntry(
                                if (licensesExpanded) {
                                    IconExpandLess
                                } else {
                                    IconExpandMore
                                }
                            )
                        }
                    }
                }
            }
            SectionTitleEntry("作者排行")
            GroupCard {
                AppColumnPadding18 {
                    // Perf (v6.41.0): one accumulating pass
                    // (count + stars + first three names)
                    // instead of filter+groupBy lists plus
                    // a star re-sum per author. Same
                    // first-appearance order into the same
                    // stable ranking sort.
                    val authorGroups = rememberEntry(apps) {
                        statsPieceEntry(apps, "authors") {
                        val order = arrayListEntry<String>(apps.sizeEntry().coerceAtMostEntry(512))
                        val counts = hashMapEntry<String, Int>((apps.sizeEntry() * 2).coerceAtMostEntry(128))
                        val starSums = hashMapEntry<String, Long>((apps.sizeEntry() * 2).coerceAtMostEntry(128))
                        val reps =
                            hashMapEntry<String, ArrayList<String>>((apps.sizeEntry() * 2).coerceAtMostEntry(128))
                        for (app in apps) {
                            if (app.author.isBlankEntry()) continue
                            val key = app.author
                            if (key !in counts) {
                                order.addEntry(key)
                                reps[key] = arrayListEntry(3)
                            }
                            counts[key] = (counts[key] ?: 0) + 1
                            starSums[key] = (starSums[key] ?: 0L) +
                                (app.stars ?: 0L)
                            val names = reps.getValueEntry(key)
                            if (names.sizeEntry() < 3) names.addEntry(app.name)
                        }
                        // Perf (v6.61.0): map + sortedWith
                        // copied the ranking; build once,
                        // sort in place (stable).
                        val groups = arrayListEntry<GroupSummary>(
                            order.sizeEntry()
                        )
                        for (key in order) {
                            groups.addEntry(
                                groupSummaryEntry(
                                    label = key,
                                    count = counts.getValueEntry(key),
                                    stars = starSums[key] ?: 0L,
                                    representatives =
                                        reps.getValueEntry(key)
                                            .joinEntry("、"),
                                )
                            )
                        }
                        groups.sortWithEntry(
                            groupSummaryComparator
                        )
                        groups
                        }
                    }
                    AppBodyTextEntry(
                        "共 ${authorGroups.sizeEntry()} 位作者/团队。" +
                            if (authorGroups.isNotEmptyEntry()) {
                                "收录最多的是 " +
                                    authorGroups.firstEntry().label + "（" +
                                    authorGroups.firstEntry().count +
                                    " 个）。"
                            } else {
                                ""
                            },
                        color = appOnSurfaceVariantColorEntry()
                    )
                    SpacerH8Entry()
                    val shownAuthors = rememberEntry(
                        authorGroups, authorsExpanded,
                    ) {
                        if (authorsExpanded) authorGroups
                        else authorGroups.takeCachedEntry(5)
                    }
                    // Perf (v6.41.0): stars and representative
                    // names ride along in the summary; no
                    // per-row re-sum or take(3) copy.
                    for (summary in shownAuthors) {
                        StatRowEntry(
                            summary.label, summary.count, apps.sizeEntry()
                        )
                        val authorStars = summary.stars
                        AppSmallTextEntry(
                            summary.representatives +
                                if (authorStars > 0) {
                                    " · 共 ★ " + com.tuxunopen.android
                                        .data.formatStars(authorStars)
                                } else {
                                    ""
                                },
                            color = appOnSurfaceVariantColorEntry(),
                            modifier = SharedPaddingBottom6
                        )
                    }
                    val otherAuthors = rememberEntry(
                        authorGroups, authorsExpanded,
                    ) {
                        if (authorsExpanded) {
                            0
                        } else {
                            var tail = 0
                            for (i in 5 until
                                authorGroups.sizeEntry()) {
                                tail += authorGroups[i].count
                            }
                            tail
                        }
                    }
                    if (otherAuthors > 0) {
                        StatRowEntry("其他作者", otherAuthors, apps.sizeEntry())
                    }
                    if (authorGroups.sizeEntry() > 5) {
                        AppTextButtonEntry(
                            onClick = {
                                authorsExpanded = !authorsExpanded
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (authorsExpanded) {
                                    "收起，只看前五位"
                                } else {
                                    "展开全部 ${authorGroups.sizeEntry()} 位作者"
                                }
                            )
                            AppIconEntry(
                                if (authorsExpanded) {
                                    IconExpandLess
                                } else {
                                    IconExpandMore
                                }
                            )
                        }
                    }
                }
            }
            SectionTitleEntry("质量分布")
            GroupCard {
                AppColumnPadding18 {
                    // Slim (v6.10.0): filter plus sum reran on
                    // every recomposition; remembered count and
                    // total now, average unchanged.
                    val (scoredCount, scoredTotal) =
                        rememberEntry(apps) {
                            statsPieceEntry(apps, "scored") {
                            var count = 0
                            var total = 0
                            for (app in apps) {
                                if (app.quality >= 0) {
                                    count++
                                    total += app.quality
                                }
                            }
                            count to total
                            }
                        }
                    if (scoredCount == 0) {
                        AppBodyTextEntry(
                            "目录还没给 App 打质量分，" +
                                "下次目录更新后这里会有分布。",
                            color = appOnSurfaceVariantColorEntry()
                        )
                    } else {
                        AppBodyTextEntry(
                            "平均质量分 " +
                                (scoredTotal / scoredCount) +
                                " 分（已评分 $scoredCount 个）。" +
                                "看的是资料齐不齐：" +
                                "图标、截图、权限、版本历史、" +
                                "校验值和介绍。",
                            color = appOnSurfaceVariantColorEntry()
                        )
                        SpacerH6Entry()
                        for ((label, count) in qualityBuckets) {
                            StatRowEntry(label, count, apps.sizeEntry())
                        }
                        if (unscoredCount > 0) {
                            StatRowEntry(
                                "还没评分", unscoredCount, apps.sizeEntry()
                            )
                        }
                        SpacerH6Entry()
                        AppBodyTextEntry(
                            "其中 $staleCount 个超过一年没发新版，" +
                                "卡片和详情里会标「久未更新」。",
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
            }
            SectionTitleEntry("安装包大小分布")
            GroupCard {
                AppColumnPadding18 {
                    for ((label, count) in sizeBuckets) {
                        StatRowEntry(label, count, apps.sizeEntry())
                    }
                    if (unknownSizeCount > 0) {
                        StatRowEntry(
                            "大小未知", unknownSizeCount, apps.sizeEntry()
                        )
                    }
                    if (sizedStats != null) {
                        SpacerH6Entry()
                        AppBodyTextEntry(
                            statsSizeMedianBasisText(
                                sizedStats.firstEntry(),
                                sizedStats.secondEntry(),
                                sizedCount,
                                unknownSizeCount,
                            ),
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
            }
            SpacerH24Entry()
        }
    }
}

/** Plain family for an SPDX id: 宽松 / 弱传染性 / 传染性 / 其他. */
internal inline fun licenseFamily(spdx: String): String {
    val id = spdx.uppercaseEntry()
    return when {
        id.startsWithEntry("AGPL") || id.startsWithEntry("GPL") -> "传染性"
        id.startsWithEntry("LGPL") || id.startsWithEntry("MPL") ||
            id.startsWithEntry("EPL") || id.startsWithEntry("EUPL") ->
            "弱传染性"
        id.startsWithEntry("MIT") || id.startsWithEntry("APACHE") ||
            id.startsWithEntry("BSD") || id.startsWithEntry("ISC") ||
            id.startsWithEntry("ZLIB") || id.startsWithEntry("UNLICENSE") ||
            id.startsWithEntry("CC0") -> "宽松"
        else -> "其他"
    }
}

@Composable
private fun StatRow(label: String, count: Int, total: Int) {
    val fraction = if (total > 0) count.toFloatEntry() / total else 0f
    val animatedFraction by animateFloatEntry(
        targetValue = fraction,
        animationSpec = SharedFloatSpring,
        label = rememberEntry(label) { "stat-bar-$label" }
    )
    AppColumnEntry(modifier = Modifier.paddingEntry(vertical = 5.dpEntry())) {
        AppCenterRowEntry(
            modifier = SharedFillMaxWidth,
        ) {
            AppBodyTextEntry(
                label,
                modifier = sharedWeightEntry(1f)
            )
            SpacerW10Entry()
            AppBodySemiBoldTextEntry(
                "$count 个 · ${(fraction * 100).toIntEntry()}%"
            )
        }
        SpacerH4Entry()
        LinearProgressIndicator(
            progress = { animatedFraction },
            modifier = sharedThenClipEntry(SharedFillMaxWidthHeight8, appExtraSmallShapeEntry())
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LicensesScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    initialLicense: String? = null,
    onBack: () -> Unit,
) {
    // Slim (v4.6.0): only licenses actually in the catalog show
    // by default (most-used first); the other common ones fold
    // behind a toggle instead of twenty-plus full cards.
    // Counts are cached instead of recounting per card.
    // Perf (v6.61.0): groupingBy + eachCount, keys
    // sortedWith, filter against a list and present +
    // others each built extra lists; count in one pass,
    // sort in place, check a set, join directly. Same
    // licenses, counts and order.
    // Perf (v10.12.0): central license counts; the
    // licenses page recounted the whole catalog on
    // every entry. Same counts.
    val counts = state.licenseCountsEntry()
    // license-split (v10.407.0): per-license
    // in-store vs external split, one pass
    // over the same catalog list the counts
    // come from; inStore + external = total.
    val licenseSplits = rememberEntry(state.apps) {
        val map = hashMapEntry<String, IntArray>(64)
        for (app in state.apps) {
            var pair = map[app.license]
            if (pair == null) {
                pair = intArrayOf(0, 0)
                map[app.license] = pair
            }
            if (app.isExternal) {
                pair[1] = pair[1] + 1
            } else {
                pair[0] = pair[0] + 1
            }
        }
        map
    }
    val present = rememberEntry(counts) {
        val keys = arrayListEntry(counts.keysEntry())
        keys.sortWithEntry(
            licenseCountComparator(counts)
        )
        keys
    }
    val others = rememberEntry(present) {
        val presentSet = hashSetEntry(present)
        val rest = arrayListEntry<String>(KNOWN_SPDX.sizeEntry())
        for (spdx in KNOWN_SPDX) {
            if (spdx !in presentSet) rest.addEntry(spdx)
        }
        rest
    }
    var showOthers by rememberFalseStateEntry()
    // detail-license-chip (v10.518.0):
    // a jump from a detail page lands
    // with that license expanded; a
    // plain entry from My keeps the
    // old empty start.
    var expandedLicense by rememberSaveableEntry {
        mutableStateEntry(
            if (initialLicense.isNullOrBlankEntry()) {
                ""
            } else {
                initialLicense
            }
        )
    }
    // license-apps-more (v10.394.0):
    // extra 30-row steps past the first
    // fifteen; switching license resets.
    var licenseMoreSteps by rememberSaveableZeroIntState()
    val expandedApps = rememberEntry(state.apps, expandedLicense) {
        val out = arrayListEntry<CatalogApp>(64)
        if (expandedLicense.isNotBlankEntry()) {
            for (app in state.apps) {
                if (app.license == expandedLicense) {
                    out.addEntry(app)
                }
            }
            out.sortByDescendingEntry {
                it.stars ?: -1L
            }
        }
        out
    }
    // detail-license-chip (v10.518.0):
    // honor a changed jump target even
    // if this page was composed before
    // (same road as the category jump).
    launchedEffectEntry(initialLicense) {
        if (!initialLicense.isNullOrBlankEntry()) {
            expandedLicense = initialLicense
            licenseMoreSteps = 0
        }
    }
    val shown = rememberEntry(
        present, others, showOthers, initialLicense,
    ) {
        val base = if (showOthers) {
            val all = arrayListEntry<String>(
                present.sizeEntry() + others.sizeEntry()
            )
            all.addAllEntry(present)
            all.addAllEntry(others)
            all
        } else {
            present
        }
        // The jumped license goes first so
        // the expanded card is right under
        // the intro; every other license
        // keeps its count order.
        if (!initialLicense.isNullOrBlankEntry() &&
            initialLicense in base
        ) {
            val jumped = arrayListEntry<String>(
                base.sizeEntry()
            )
            jumped.addEntry(initialLicense)
            for (spdx in base) {
                if (spdx != initialLicense) {
                    jumped.addEntry(spdx)
                }
            }
            jumped
        } else {
            base
        }
    }
    AppColumnFillMaxSize {
        SubTopBarEntry("许可证说明", onBack)
        AppColumnSpaced10Entry(modifier = SharedFillMaxSize
                .verticalScrollWithScrollbarEntry()
                .thenEntry(SharedPaddingH16V12)) {
            AppBodyTextEntry(
                "TuxunOpen 只在店内提供 OSI 认可的开源许可证 App；" +
                    "许可证不允许的只给官方外链。下面每种都用大白话讲清：" +
                    "能干啥、必须干啥、不能干啥。",
                color = appOnSurfaceVariantColorEntry()
            )
            for (spdx in shown) {
                val count = counts[spdx] ?: 0
                GroupCard {
                    AppColumnPadding18 {
                        AppTitleBoldTextEntry(
                            com.tuxunopen.android.data.licenseFullName(spdx)
                        )
                        AppSmallTextEntry(
                            spdx + if (count > 0) " · 目录里 $count 个 App" else "",
                            color = appOnSurfaceVariantColorEntry()
                        )
                        // license-split (v10.407.0)
                        val splitText = if (count > 0) {
                            val pair = licenseSplits[spdx]
                            if (pair == null) {
                                null
                            } else {
                                licenseSplitText(
                                    pair[0], pair[1]
                                )
                            }
                        } else {
                            null
                        }
                        if (splitText != null) {
                            AppSmallTextEntry(
                                splitText,
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                        SpacerH6Entry()
                        AppSelectableTextEntry {
                            AppBodyTextEntry(
                                licenseExplanationEntry(spdx)
                            )
                        }
                        if (count > 0 && spdx.isNotBlankEntry()) {
                            SpacerH10Entry()
                            AppOutlinedButtonEntry(
                                onClick = {
                                    expandedLicense =
                                        if (expandedLicense == spdx) {
                                            ""
                                        } else {
                                            spdx
                                        }
                                    licenseMoreSteps = 0
                                    hapticsTickEntry()
                                },
                            ) {
                                AppIconEntry(IconGavel)
                                SpacerW8Entry()
                                AppPlainTextEntry(
                                    if (expandedLicense == spdx) {
                                        "收起这 $count 个"
                                    } else {
                                        "看这 $count 个 App"
                                    }
                                )
                            }
                        }
                    }
                }
                if (expandedLicense == spdx && count > 0) {
                    // license-apps-expand (v10.292.0):
                    // the count on the card opens the
                    // actual apps, stars high first,
                    // first fifteen; standard rows, so
                    // install/open/external口径 unchanged.
                    // license-apps-more
                    // (v10.394.0): shown is
                    // capped by the same list
                    // total; order untouched.
                    val licenseShownCount =
                        if (15 + licenseMoreSteps * 30 <
                            expandedApps.sizeEntry()
                        ) {
                            15 + licenseMoreSteps * 30
                        } else {
                            expandedApps.sizeEntry()
                        }
                    AppBodyTextEntry(
                        licenseAppsHintText(
                            expandedApps.sizeEntry(),
                            licenseShownCount,
                        ),
                        color = appOnSurfaceVariantColorEntry()
                    )
                    for (app in expandedApps.takeCachedEntry(licenseShownCount)) {
                        AppRowEntry(
                            app = app,
                            favorite = app.id in state.favorites,
                            compareSelected = app.id in state.compareIds,
                            onToggleCompare = { state.toggleCompareEntry(app) },
                            onToggleFavorite = { state.toggleFavoriteEntry(app) },
                            installed = state.installedEntry(app),
                            download = state.downloads[app.id]
                                ?: SharedDownloadIdle,
                            onClick = { onApp(app) },
                            onDownload = { state.downloadEntry(app) },
                            onInstall = { state.installEntry(app) },
                            onOpen = { state.openEntry(app) },
                            onCancel = { state.cancelDownloadEntry(app) }
                        )
                    }
                    if (expandedApps.sizeEntry() > 15) {
                        AppOutlinedButtonEntry(
                            onClick = {
                                licenseMoreSteps =
                                    if (licenseShownCount >=
                                        expandedApps.sizeEntry()
                                    ) {
                                        0
                                    } else {
                                        licenseMoreSteps + 1
                                    }
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                licenseAppsMoreButtonText(
                                    expandedApps.sizeEntry(),
                                    licenseShownCount,
                                )
                            )
                        }
                    }
                }
            }
            if (others.isNotEmptyEntry()) {
                AppTextButtonEntry(
                    onClick = {
                        showOthers = !showOthers
                        hapticsTickEntry()
                    },
                ) {
                    AppPlainTextEntry(
                        if (showOthers) {
                            "收起其他许可证"
                        } else {
                            "展开其他 ${others.sizeEntry()} 种常见许可证"
                        }
                    )
                }
            }
            SpacerH24Entry()
        }
    }
}

@Immutable
private data class DownloadRecordCounts(
    val ok: Int,
    val distinctApps: Int,
    val last7: Int,
    val last30: Int
)

@Immutable
private data class CatalogMakeupCounts(
    val curated: Int,
    val auto: Int,
    val otherOrigin: Int,
    val inStore: Int,
    val external: Int,
    val biggest: CatalogApp?,
    val smallest: CatalogApp?,
    val newest: CatalogApp?
)

@Immutable
private data class CatalogHealthCounts(
    val withIcon: Int,
    val withShots: Int,
    val withPerms: Int,
    val withSize: Int,
    val withDigest: Int,
    val withStars: Int,
    val withHistory: Int,
    val inStoreCount: Int,
    val iconGap: List<CatalogApp>,
    val shotsGap: List<CatalogApp>,
    val permsGap: List<CatalogApp>,
    // health-digest-size-gaps (v10.399.0):
    // in-store apps missing digest / size,
    // same pass as the counts above.
    val digestGap: List<CatalogApp>,
    val sizeGap: List<CatalogApp>
)

/**
 * Catalog health (v0.8.0): how complete the directory data is —
 * icon / screenshot / permission coverage bars up top, then the
 * actual gap lists; tapping a gap row opens that app's detail.
 * "缺权限" means the catalog has no permission list recorded for
 * it (it may truly need none, or the crawler has not captured
 * it yet) — the copy says so instead of pretending certainty.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogHealthScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val apps = state.apps
    val total = apps.sizeEntry()
    // Slim (v6.2.0): coverage counts and gap lists were
    // eleven remembers each rescanning the directory; one
    // remembered pass computes them all (gap order kept).
    val health = rememberEntry(apps) {
        statsPieceEntry(apps, "health") {
        var icon = 0
        var shots = 0
        var perms = 0
        var size = 0
        var digest = 0
        var stars = 0
        var history = 0
        var inStoreTotal = 0
        val iconGapList = mutableListOfEntry<CatalogApp>()
        val shotsGapList = mutableListOfEntry<CatalogApp>()
        val permsGapList = mutableListOfEntry<CatalogApp>()
        val digestGapList = mutableListOfEntry<CatalogApp>()
        val sizeGapList = mutableListOfEntry<CatalogApp>()
        for (app in apps) {
            if (app.iconUrl.isNullOrBlankEntry()) {
                iconGapList += app
            } else {
                icon++
            }
            if (app.screenshots.isEmptyEntry()) {
                shotsGapList += app
            } else {
                shots++
            }
            if (app.permissions.isEmptyEntry()) {
                permsGapList += app
            } else {
                perms++
            }
            if (!app.isExternal) {
                inStoreTotal++
                if (app.apkSize > 0) {
                    size++
                } else {
                    sizeGapList += app
                }
                if (!app.digest.isNullOrBlankEntry()) {
                    digest++
                } else {
                    digestGapList += app
                }
            }
            if (app.stars != null) stars++
            if (app.history.isNotEmptyEntry()) history++
        }
        CatalogHealthCounts(
            icon, shots, perms, size, digest, stars, history,
            inStoreTotal,
            iconGapList, shotsGapList, permsGapList,
            digestGapList, sizeGapList
        )
        }
    }
    val withIcon = health.withIcon
    val withShots = health.withShots
    val withPerms = health.withPerms
    val withSize = health.withSize
    val withDigest = health.withDigest
    val withStars = health.withStars
    val withHistory = health.withHistory
    val iconGap = health.iconGap
    val shotsGap = health.shotsGap
    val permsGap = health.permsGap
    val digestGap = health.digestGap
    val sizeGap = health.sizeGap
    val inStoreCount = health.inStoreCount
    val score = if (total > 0) {
        ((withIcon + withShots + withPerms) * 100) / (total * 3)
    } else {
        0
    }
    AppColumnFillMaxSize {
        SubTopBarEntry("目录健康度", onBack)
        AppColumnSpaced10Entry(modifier = SharedFillMaxSize
                .verticalScrollWithScrollbarEntry()
                .thenEntry(SharedPaddingH16V12)) {
            GroupCard {
                AppColumnPadding18 {
                    AppHeadlineSmallBoldTextEntry("目录完整度 $score 分")
                    SpacerH4Entry()
                    AppBodyTextEntry(
                        "共 $total 个 App。分数是图标、截图、权限" +
                            "三项覆盖率的平均，满分 100。" +
                            "缺口多半是作者官方没提供，" +
                            "或爬虫还没抓到，不影响下载安装。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                    SpacerH10Entry()
                    StatRowEntry("有官方图标", withIcon, total)
                    StatRowEntry("有官方截图", withShots, total)
                    StatRowEntry("有权限清单", withPerms, total)
                    StatRowEntry("店内包有体积信息", withSize, inStoreCount)
                    StatRowEntry("店内包有校验值", withDigest, inStoreCount)
                    StatRowEntry("有星标数", withStars, total)
                    StatRowEntry("有版本历史", withHistory, total)
                }
            }
            HealthGapSectionEntry(
                title = "缺图标",
                gap = iconGap,
                note = "这些 App 在列表里只能显示字母图块。",
                onApp = onApp
            )
            HealthGapSectionEntry(
                title = "缺截图",
                gap = shotsGap,
                note = "详情页看不到长什么样，装之前只能看介绍。",
                onApp = onApp
            )
            HealthGapSectionEntry(
                title = "缺权限清单",
                gap = permsGap,
                note = "目录里没记录它要哪些权限（可能真不要，" +
                    "也可能还没抓到）。装好后详情页会列出真实权限。",
                onApp = onApp
            )
            // health-digest-size-gaps (v10.399.0):
            // the top card already counted these
            // two; now the actual lists sit under
            // the other gap groups, same rows.
            HealthGapSectionEntry(
                title = healthDigestGapTitleText(),
                gap = digestGap,
                note = healthDigestGapNoteText(),
                onApp = onApp
            )
            HealthGapSectionEntry(
                title = healthSizeGapTitleText(),
                gap = sizeGap,
                note = healthSizeGapNoteText(),
                onApp = onApp
            )
            SpacerH24Entry()
        }
    }
}

@Composable
private fun HealthGapSection(
    title: String,
    gap: List<CatalogApp>,
    note: String,
    onApp: (CatalogApp) -> Unit,
) {
    var expanded by rememberFalseStateEntry(title)
    SectionTitleEntry("$title（${gap.sizeEntry()} 个）")
    if (gap.isEmptyEntry()) {
        GroupCard {
            AppCenterRowEntry(
                modifier = SharedFillMaxWidthPaddingH18V14,
            ) {
                AppIconEntry(
                    IconVerifiedUser,
                    tint = appPrimaryColorEntry()
                )
                SpacerW12Entry()
                AppBodyTextEntry(
                    "这一项全齐了，没有缺口。"
                )
            }
        }
        return
    }
    AppBodyTextEntry(
        note,
        color = appOnSurfaceVariantColorEntry(),
        modifier = SharedPaddingHorizontal4
    )
    val shown = if (expanded) gap else gap.takeCachedEntry(8)
    GroupCard {
        Column {
            for (app in shown) {
                AppCenterRowEntry(
                    modifier = SharedFillMaxWidth
                        .semanticsEntry(mergeDescendants = true) {
                            contentDescription = app.name + "，看详情"
                        }
                        .clickableEntry(role = SharedRoleButton) {
                            hapticsTickEntry()
                            onApp(app)
                        }
                        .thenEntry(SharedPaddingH16V10),
                ) {
                    AppIconEntry(app, size = 40)
                    SpacerW12Entry()
                    AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                        AppTitleSmallSemiBoldTextEntry(app.name)
                        AppSmallTextEntry(
                            "${app.author} · ${app.category}",
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                    AppIconEntry(
                        IconMirroredKeyboardArrowRight,
                        tint = appOnSurfaceVariantColorEntry()
                    )
                }
            }
        }
    }
    if (gap.sizeEntry() > 8) {
        AppOutlinedButtonEntry(
            onClick = {
                expanded = !expanded
                hapticsTickEntry()
            },
            modifier = SharedFillMaxWidth,
        ) {
            AppPlainTextEntry(
                if (expanded) {
                    "收起，只看前 8 个"
                } else {
                    "展开全部 ${gap.sizeEntry()} 个"
                }
            )
        }
    }
}

/**
 * Settings backup (v0.8.0): export every known preference plus
 * favorites / tags / ignored updates as one JSON text (share or
 * copy), and import it back by pasting. Import merges favorites
 * and tags, and only overwrites settings fields actually present
 * in the backup, so an old backup cannot reset newer switches.
 */
@Composable
private fun SettingsBackupCard(state: StoreState) {
    val context = appContextEntry()
    val clipboard = LocalClipboardManager.current
    var showImport by rememberFalseStateEntry()
    var importText by rememberEmptyStringStateEntry()
    var importError by rememberNullState<String>()
    var feedback by rememberNullState<String>()
    // backup-import-preview (v10.328.0):
    // read-only counts of the pasted backup,
    // recomputed when the text changes;
    // nothing is imported by looking.
    val backupPreviewCounts = rememberEntry(importText) {
        if (importText.isBlankEntry()) {
            null
        } else {
            settingsBackupPreviewCounts(importText)
        }
    }
    // backup-file (v10.393.0): save the
    // same backup text as a file, or pick
    // a backup file back. Picking only
    // fills the import box so the existing
    // preview shows first; it never
    // imports by itself.
    var pendingBackupSave by
        rememberEmptyStringStateEntry()
    val backupSaveLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("*/*"),
        ) { uri ->
            if (uri == null) {
                feedback = backupFileNoPlaceText()
                return@rememberLauncherForActivityResult
            }
            val ok = try {
                context.contentResolver
                    .openOutputStream(uri)
                    ?.use { out ->
                        java.io.OutputStreamWriter(
                            out, SharedUtf8,
                        ).use { writer ->
                            writer.writeEntry(
                                pendingBackupSave
                            )
                        }
                    } != null
            } catch (_: Exception) {
                false
            }
            feedback = if (ok) {
                backupFileSavedText()
            } else {
                backupFileSaveFailedText()
            }
        }
    val backupPickLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                val sb = StringBuilder()
                when (readBackupFileText(
                    context, uri, sb,
                )) {
                    0 -> {
                        importText =
                            sb.toStringEntry()
                        importError = null
                    }
                    1 -> importError =
                        backupFileEmptyText()
                    2 -> importError =
                        backupFileTooLongText()
                    else -> importError =
                        backupFileReadFailedText()
                }
            }
        }
    GroupCard {
        AppColumnPadding18 {
            AppTitleBoldTextEntry(
                "设置备份"
            )
            SpacerH4Entry()
            AppBodyTextEntry(
                // backup-download-records
                // (v10.514.0): download
                // records join the backup
                // (at most 200, the same list
                // the records page shows);
                // pinned favorites, hidden
                // picks, saved compares and
                // GitHub login stay out.
                "把全部设置（自动更新策略、下载计划、流量上限、" +
                    "打开先到哪页这些也算）、收藏、标签、分组、" +
                    "保存的搜索、忽略的更新和下载记录" +
                    "打包成一段文本。" +
                    "换手机或重装后粘贴回来就能恢复；" +
                    "置顶收藏、藏起的推荐、记下的对比" +
                    "和 GitHub 登录不在这份备份里。",
                color = appOnSurfaceVariantColorEntry()
            )
            SpacerH12Entry()
            AppFlowRowFillSpaced8 {
                AppButtonEntry(
                    onClick = {
                        val text = "TuxunOpen 设置备份。" +
                            "在 TuxunOpen「设置」里点「导入备份」，" +
                            "粘贴下面这段就能恢复：\n" +
                            settingsBackupTextEntry(state, context)
                        context.safeStartActivityEntry(
                            createChooserEntry(
                                sendIntentEntry().applyEntry {
                                    type = "text/plain"
                                    putExtra(SharedIntentExtraText, text)
                                },
                                "导出设置备份",
                            )
                        )
                    },
                ) {
                    AppIconEntry(IconShare)
                    SpacerW8Entry()
                    AppPlainTextEntry("导出备份")
                }
                AppOutlinedButtonEntry(
                    onClick = {
                        feedback = if (tryCopyTextEntry(
                                clipboard,
                                settingsBackupTextEntry(state, context)
                            )
                        ) {
                            "备份文本已复制，粘贴到别处保存。"
                        } else {
                            "复制失败，文本太长或剪贴板忙，改用分享。"
                        }
                        hapticsTickEntry()
                    },
                ) { AppPlainTextEntry("复制备份") }
                AppOutlinedButtonEntry(
                    onClick = {
                        pendingBackupSave =
                            settingsBackupTextEntry(
                                state, context,
                            )
                        backupSaveLauncher.launch(
                            backupFileNameText()
                        )
                        hapticsTickEntry()
                    },
                ) {
                    AppPlainTextEntry(
                        backupFileSaveButtonText()
                    )
                }
                AppOutlinedButtonEntry(
                    onClick = {
                        importError = null
                        showImport = true
                    },
                ) { AppPlainTextEntry("导入备份") }
            }
            AppFadeVisibilityEntry(feedback != null) {
                AppBodySemiBoldTextEntry(
                    text = feedback ?: "",
                    color = appPrimaryColorEntry(),
                    modifier = SharedPaddingTop10
                )
            }
        }
    }
    if (showImport) {
        AppAlertDialogEntry(
            onDismissRequest = { showImport = false },
            title = { AppPlainTextEntry("导入设置备份") },
            text = {
                AppColumnEntry(
                    modifier = Modifier.verticalScrollWithScrollbarEntry(),
                ) {
                    AppBodyTextEntry(
                        "把之前导出的备份文本粘贴进来。设置按备份" +
                            "恢复；收藏和标签是合并，不会删掉现有的；" +
                            "下载记录整份换成备份里的，最多留 200 条，" +
                            "老备份没有这一节就不动现有的。"
                    )
                    SpacerH10Entry()
                    AppOutlinedTextFieldEntry(
                        value = importText,
                        onValueChange = {
                            // Paste cap (v9.8.0): same
                            // one-million-char ceiling.
                            importText = it.takeEntry(1_000_000)
                            importError = null
                        },
                        placeholder = { AppPlainTextEntry("粘贴导出的备份文本") },
                        minLines = 4,
                        maxLines = 8,
                        shape = appLargeShapeEntry(),
                        modifier = SharedFillMaxWidth
                    )
                    // backup-import-preview
                    // (v10.328.0): what this backup
                    // holds, before importing
                    // overwrites settings; empty
                    // text shows nothing.
                    if (importText.isNotBlankEntry()) {
                        val counts = backupPreviewCounts
                        SpacerH8Entry()
                        AppBodyTextEntry(
                            if (counts != null) {
                                backupImportPreviewText(
                                    counts[0],
                                    counts[1],
                                    counts[2],
                                    counts[3],
                                    counts[4],
                                    counts[5],
                                    counts[6],
                                    counts[7],
                                    counts[8],
                                    counts[9],
                                )
                            } else {
                                backupImportPreviewInvalidText()
                            },
                            color = if (counts != null) {
                                appOnSurfaceVariantColorEntry()
                            } else {
                                appErrorColorEntry()
                            }
                        )
                    }
                    AppTextButtonEntry( onClick = {
                        val clip = clipboard.getText()?.text
                        if (clip.isNullOrBlankEntry()) {
                            importError =
                                "剪贴板里没有文字，先复制备份文本再来。"
                        } else if (clip.lengthEntry() > 1_000_000) {
                            importError =
                                "剪贴板里的内容太长了，不像导出的备份文本，先确认复制对了。"
                        } else {
                            importText = clip
                            importError = null
                        }
                    }) { AppPlainTextEntry("从剪贴板粘贴") }
                    AppTextButtonEntry( onClick = {
                        backupPickLauncher.launch(
                            arrayOfDirect("*/*")
                        )
                    }) {
                        AppPlainTextEntry(
                            backupFilePickButtonText()
                        )
                    }
                    AppFadeVisibilityEntry(importError != null) {
                        AppBodyTextEntry(
                            text = importError ?: "",
                            color = appErrorColorEntry()
                        )
                    }
                }
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        val result = applySettingsBackup(state, context, importText)
                        if (result == null) {
                            importError =
                                "没读到可导入的备份。确认粘贴的是" +
                                    "导出的那段文本。"
                        } else {
                            feedback = result
                            importText = ""
                            importError = null
                            showImport = false
                            hapticsDoubleClickEntry()
                        }
                    },
                ) { AppPlainTextEntry("导入") }
            },
            dismissButton = {
                AppTextButtonEntry( onClick = { showImport = false }) {
                    AppPlainTextEntry("取消")
                }
            }
        )
    }
}

// backup-file (v10.393.0): bounded read
// of a picked backup file, same one-
// million-char ceiling as pasting.
// 0 = read into out, 1 = empty,
// 2 = too long, 3 = could not read.
// Nothing is imported here.
private fun readBackupFileText(
    context: Context,
    uri: Uri,
    out: StringBuilder,
): Int {
    return try {
        val input = context.contentResolver
            .openInputStream(uri)
            ?: return 3
        input.use { stream ->
            val reader = stream.bufferedReader(
                SharedUtf8
            )
            val buf = CharArray(8192)
            var total = 0
            while (true) {
                val n = reader.read(buf)
                if (n < 0) break
                total += n
                if (total > 1_000_000) {
                    return 2
                }
                out.appendEntry(
                    String(buf, 0, n)
                )
            }
        }
        if (out.toStringEntry()
                .isBlankEntry()
        ) {
            1
        } else {
            0
        }
    } catch (_: Exception) {
        3
    }
}

private fun settingsBackupText(
    state: StoreState,
    context: Context,
): String {
    val s = state.settings
    val settings = jsonObjectEntry()
        .putEntry("autoRefresh", s.autoRefresh)
        .putEntry("wifiOnly", s.wifiOnly)
        .putEntry("notifyDone", s.notifyDone)
        .putEntry("saveLog", s.saveLog)
        .putEntry("haptics", s.haptics)
        .putEntry("dynamicColor", s.dynamicColor)
        .putEntry("themeMode", s.themeMode)
        .putEntry("downloadConcurrency", s.downloadConcurrency)
        .putEntry("fontScaleLevel", state.fontScaleLevel)
        .putEntry("autoInstall", state.autoInstall)
        .putEntry("amoledDark", state.amoledDark)
        .putEntry("updateNotify", state.updateNotify)
        .putEntry("offlineMode", s.offlineMode)
        .putEntry("downloadSpeedLimitKbps", s.downloadSpeedLimitKbps)
        .putEntry("catalogSource", s.catalogSourceOption.id)
        .putEntry("autoCleanAfterDownload", s.autoCleanAfterDownload)
        .putEntry("offlineRetentionDays", s.offlineRetentionDays)
        .putEntry("downloadRetryCount", s.downloadRetryCount)
        .putEntry(
            "downloadRetryBackoffSeconds",
            s.downloadRetryBackoffSeconds
        )
        .putEntry("imagePreloadPolicy", s.imagePreloadPolicy)
        .putEntry("imagePreloadCount", s.imagePreloadCount)
        .putEntry("preloadScreenshots", s.preloadScreenshots)
        .putEntry("notifyCatalogChanges", s.notifyCatalogChanges)
        // backup-settings-complete
        // (v10.488.0): auto-update
        // policy, download plan and
        // the newer switches join the
        // backup the card already
        // claimed was all settings.
        // Old versions ignore fields
        // they do not know.
        .putEntry("autoUpdateEnabled", s.autoUpdateEnabled)
        .putEntry(
            "autoUpdateWindowStartHour",
            s.autoUpdateWindowStartHour
        )
        .putEntry(
            "autoUpdateWindowEndHour",
            s.autoUpdateWindowEndHour
        )
        .putEntry(
            "autoUpdateChargingOnly",
            s.autoUpdateChargingOnly
        )
        .putEntry(
            "autoUpdateWifiOnly", s.autoUpdateWifiOnly
        )
        .putEntry(
            "downloadPlanEnabled", state.downloadPlan.enabled
        )
        .putEntry(
            "downloadPlanThresholdMb",
            state.downloadPlan.thresholdMb
        )
        .putEntry(
            "downloadPlanWindowEnabled",
            state.downloadPlan.windowEnabled
        )
        .putEntry(
            "downloadPlanStartHour",
            state.downloadPlan.startHour
        )
        .putEntry(
            "downloadPlanEndHour", state.downloadPlan.endHour
        )
        .putEntry("recordHistory", state.recordHistory)
        .putEntry("startTab", state.startTab)
        .putEntry(
            "keepAwakeWhileDownloading",
            state.keepAwakeWhileDownloading
        )
        .putEntry("showUpdateBadge", state.showUpdateBadge)
        .putEntry("showRowStars", state.showRowStars)
        .putEntry(
            "trafficBudgetMb",
            V12Prefs.trafficBudgetMb(context)
        )
    // Perf (v10.74.0): JSONArray(Collection)
    // presizes from the ready sorted list
    // instead of put()-ing into a
    // default-capacity array. Same order,
    // same export text.
    val favorites = jsonArrayEntry(
        arrayListEntry(state.favorites).applyEntry { sort() }
    )
    val tags = jsonObjectEntry()
    for ((id, list) in state.favoriteTags) {
        tags.putEntry(id, jsonArrayEntry(list))
    }
    val ignored = jsonArrayEntry(
        arrayListEntry(state.ignoredUpdates).applyEntry { sort() }
    )
    val subscriptions = jsonArrayEntry(
        arrayListEntry(state.subscriptions).applyEntry { sort() }
    )
    return jsonObjectEntry()
        .putEntry("app", "TuxunOpen")
        .putEntry("type", "settings-backup")
        .putEntry("version", 1)
        .putEntry("settings", settings)
        .putEntry("favorites", favorites)
        .putEntry("favoriteTags", tags)
        .putEntry("ignoredUpdates", ignored)
        .putEntry("subscriptions", subscriptions)
        .putEntry(
            "catalogSubscriptions",
            CatalogSubscriptionStore
                .exportJsonArray(context)
        )
        .putEntry(
            "favoriteGroups",
            FavoriteGroups
                .exportJsonArray(context)
        )
        .putEntry(
            "savedSearches",
            SavedSearches
                .exportJsonArray(context)
        )
        .putEntry(
            "personalNotes",
            PersonalNotesStore
                .exportJsonArray(context)
        )
        .putEntry(
            "homeSections",
            HomeSectionsStore
                .exportJsonArray(context)
        )
        .putEntry(
            "catalogChangeHistory",
            CatalogSnapshotStore
                .exportHistoryJsonArray(context)
        )
        .putEntry(
            "notificationInbox",
            NotificationInboxStore
                .exportJsonArray(context)
        )
        .putEntry(
            "batchSelection",
            jsonArrayEntry(
                arrayListEntry(state.batchSelection)
                    .applyEntry { sort() },
            )
        )
        .putEntry(
            "batchOperation",
            BatchOperationStore
                .exportJsonObject(context) ?: SharedJsonNull
        )
        // backup-download-records
        // (v10.514.0): the remembered
        // download records (at most 200,
        // newest first, same list the
        // records page shows) ride along
        // so a new phone keeps them.
        // Same field shape the data-layer
        // backup already used.
        .putEntry(
            "downloadRecords",
            jsonArrayOfEntry(
                DownloadRecords
                    .listDownloadRecordsEntry(context)
            ) { r ->
                        jsonObjectEntry()
                            .putEntry("appId", r.appId)
                            .putEntry("appName", r.appName)
                            .putEntry("version", r.version)
                            .putEntry(
                                "timeMillis", r.timeMillis
                            )
                            .putEntry("ok", r.ok)
                            .putEntry("note", r.note)
            }
        )
        .toStringEntry()
}

/**
 * backup-import-preview (v10.328.0):
 * read-only section counts of a pasted
 * backup, parsed with the same bounds
 * and type check applySettingsBackup
 * uses. Returns settings, favorites,
 * tagged favorites, groups, saved
 * searches, notes, catalog subscriptions,
 * single-app subscriptions and ignored
 * updates as recorded in the file, or
 * null when the text is not a backup.
 * Looking never imports anything.
 */
private fun settingsBackupPreviewCounts(
    raw: String,
): IntArray? {
    val start = raw.indexOfEntry('{')
    val end = raw.lastIndexOfEntry('}')
    if (start < 0 || end <= start) return null
    val root = try {
        jsonObjectEntry(raw.substringEntry(start, end + 1))
    } catch (_: Exception) {
        return null
    }
    val type = root.optStringEntry("type")
    if (type.isNotEmptyEntry() &&
        type != "settings-backup"
    ) {
        return null
    }
    val settings = root.optJSONObjectEntry("settings")
    val tags = root.optJSONObjectEntry("favoriteTags")
    return intArrayOf(
        settings?.lengthEntry() ?: 0,
        root.optJSONArrayEntry("favorites")
            ?.lengthEntry() ?: 0,
        tags?.lengthEntry() ?: 0,
        root.optJSONArrayEntry("favoriteGroups")
            ?.lengthEntry() ?: 0,
        root.optJSONArrayEntry("savedSearches")
            ?.lengthEntry() ?: 0,
        root.optJSONArrayEntry("personalNotes")
            ?.lengthEntry() ?: 0,
        root.optJSONArrayEntry("catalogSubscriptions")
            ?.lengthEntry() ?: 0,
        root.optJSONArrayEntry("subscriptions")
            ?.lengthEntry() ?: 0,
        root.optJSONArrayEntry("ignoredUpdates")
            ?.lengthEntry() ?: 0,
        root.optJSONArrayEntry("downloadRecords")
            ?.lengthEntry() ?: 0,
    )
}

/** Returns a plain-words summary, or null when nothing parsed. */
private fun applySettingsBackup(
    state: StoreState,
    context: Context,
    raw: String,
): String? {
    val start = raw.indexOfEntry('{')
    val end = raw.lastIndexOfEntry('}')
    if (start < 0 || end <= start) return null
    val root = try {
        jsonObjectEntry(raw.substringEntry(start, end + 1))
    } catch (_: Exception) {
        return null
    }
    val type = root.optStringEntry("type")
    if (type.isNotEmptyEntry() && type != "settings-backup") return null
    var applied = 0
    val settings = root.optJSONObjectEntry("settings")
    if (settings != null) {
        val cur = state.settings
        fun bool(key: String, fallback: Boolean): Boolean =
            if (settings.hasEntry(key)) settings.optBooleanEntry(key, fallback)
            else fallback
        state.updateSettingsEntry(
            cur.copy(
                autoRefresh = bool("autoRefresh", cur.autoRefresh),
                wifiOnly = bool("wifiOnly", cur.wifiOnly),
                notifyDone = bool("notifyDone", cur.notifyDone),
                saveLog = bool("saveLog", cur.saveLog),
                haptics = bool("haptics", cur.haptics),
                dynamicColor = bool("dynamicColor", cur.dynamicColor),
                themeMode = if (settings.hasEntry("themeMode")) {
                    settings.optIntEntry("themeMode", cur.themeMode)
                        .coerceInEntry(0, 2)
                } else {
                    cur.themeMode
                },
                downloadConcurrency =
                    if (settings.hasEntry("downloadConcurrency")) {
                        settings.optIntEntry(
                            "downloadConcurrency",
                            cur.downloadConcurrency,
                        ).coerceInEntry(1, 3)
                    } else {
                        cur.downloadConcurrency
                    },
                offlineMode = bool("offlineMode", cur.offlineMode),
                downloadSpeedLimitKbps =
                    if (settings.hasEntry("downloadSpeedLimitKbps")) {
                        settings.optIntEntry(
                            "downloadSpeedLimitKbps",
                            cur.downloadSpeedLimitKbps,
                        ).coerceAtLeastEntry(0)
                    } else {
                        cur.downloadSpeedLimitKbps
                    },
                catalogSource = if (settings.hasEntry("catalogSource")) {
                    CatalogSource
                        .fromId(settings.optStringEntry("catalogSource"))
                        .id
                } else {
                    cur.catalogSource
                },
                autoCleanAfterDownload = bool(
                    "autoCleanAfterDownload",
                    cur.autoCleanAfterDownload,
                ),
                offlineRetentionDays =
                    if (settings.hasEntry("offlineRetentionDays")) {
                        settings.optIntEntry(
                            "offlineRetentionDays",
                            cur.offlineRetentionDays,
                        ).coerceAtLeastEntry(0)
                    } else {
                        cur.offlineRetentionDays
                    },
                downloadRetryCount =
                    if (settings.hasEntry("downloadRetryCount")) {
                        settings.optIntEntry(
                            "downloadRetryCount",
                            cur.downloadRetryCount,
                        ).coerceInEntry(0, 5)
                    } else {
                        cur.downloadRetryCount
                    },
                downloadRetryBackoffSeconds =
                    if (settings.hasEntry("downloadRetryBackoffSeconds")) {
                        settings.optIntEntry(
                            "downloadRetryBackoffSeconds",
                            cur.downloadRetryBackoffSeconds,
                        ).coerceInEntry(1, 30)
                    } else {
                        cur.downloadRetryBackoffSeconds
                    },
                imagePreloadPolicy =
                    if (settings.hasEntry("imagePreloadPolicy")) {
                        com.tuxunopen.android.data
                            .ImagePreloadPolicy.fromIdImagePreloadPolicyEntry(
                                settings.optStringEntry(
                                    "imagePreloadPolicy",
                                ),
                            ).id
                    } else {
                        cur.imagePreloadPolicy
                    },
                imagePreloadCount =
                    if (settings.hasEntry("imagePreloadCount")) {
                        settings.optIntEntry(
                            "imagePreloadCount",
                            cur.imagePreloadCount,
                        ).coerceInEntry(0, 1000)
                    } else {
                        cur.imagePreloadCount
                    },
                preloadScreenshots = bool(
                    "preloadScreenshots", cur.preloadScreenshots,
                ),
                notifyCatalogChanges = bool(
                    "notifyCatalogChanges",
                    cur.notifyCatalogChanges,
                ),
                // backup-settings-complete
                // (v10.488.0): present-only
                // restore; an old backup
                // without these fields
                // leaves the current policy
                // untouched, hours clamp
                // the same 0..23 the store
                // reads back.
                autoUpdateEnabled = bool(
                    "autoUpdateEnabled",
                    cur.autoUpdateEnabled,
                ),
                autoUpdateWindowStartHour =
                    if (settings.hasEntry(
                            "autoUpdateWindowStartHour"
                        )
                    ) {
                        settings.optIntEntry(
                            "autoUpdateWindowStartHour",
                            cur.autoUpdateWindowStartHour,
                        ).coerceInEntry(0, 23)
                    } else {
                        cur.autoUpdateWindowStartHour
                    },
                autoUpdateWindowEndHour =
                    if (settings.hasEntry(
                            "autoUpdateWindowEndHour"
                        )
                    ) {
                        settings.optIntEntry(
                            "autoUpdateWindowEndHour",
                            cur.autoUpdateWindowEndHour,
                        ).coerceInEntry(0, 23)
                    } else {
                        cur.autoUpdateWindowEndHour
                    },
                autoUpdateChargingOnly = bool(
                    "autoUpdateChargingOnly",
                    cur.autoUpdateChargingOnly,
                ),
                autoUpdateWifiOnly = bool(
                    "autoUpdateWifiOnly",
                    cur.autoUpdateWifiOnly,
                ),
            )
        )
        // backup-settings-complete
        // (v10.488.0): download plan,
        // newer switches and traffic
        // budget restore through the
        // same setters the settings
        // rows use, only when the
        // backup carries them.
        if (settings.hasEntry("downloadPlanEnabled") ||
            settings.hasEntry("downloadPlanThresholdMb") ||
            settings.hasEntry("downloadPlanWindowEnabled") ||
            settings.hasEntry("downloadPlanStartHour") ||
            settings.hasEntry("downloadPlanEndHour")
        ) {
            val plan = state.downloadPlan
            state.updateDownloadPlan(
                plan.copy(
                    enabled = bool(
                        "downloadPlanEnabled", plan.enabled
                    ),
                    thresholdMb = if (settings.hasEntry(
                            "downloadPlanThresholdMb"
                        )
                    ) {
                        settings.optIntEntry(
                            "downloadPlanThresholdMb",
                            plan.thresholdMb,
                        ).coerceInEntry(0, 10_000)
                    } else {
                        plan.thresholdMb
                    },
                    windowEnabled = bool(
                        "downloadPlanWindowEnabled",
                        plan.windowEnabled,
                    ),
                    startHour = if (settings.hasEntry(
                            "downloadPlanStartHour"
                        )
                    ) {
                        settings.optIntEntry(
                            "downloadPlanStartHour",
                            plan.startHour,
                        ).coerceInEntry(0, 23)
                    } else {
                        plan.startHour
                    },
                    endHour = if (settings.hasEntry(
                            "downloadPlanEndHour"
                        )
                    ) {
                        settings.optIntEntry(
                            "downloadPlanEndHour",
                            plan.endHour,
                        ).coerceInEntry(0, 23)
                    } else {
                        plan.endHour
                    },
                )
            )
        }
        if (settings.hasEntry("recordHistory")) {
            state.updateRecordHistory(
                settings.optBooleanEntry(
                    "recordHistory", true
                )
            )
        }
        if (settings.hasEntry("startTab")) {
            state.updateStartTab(
                settings.optStringEntry("startTab")
            )
        }
        if (settings.hasEntry(
                "keepAwakeWhileDownloading"
            )
        ) {
            state.updateKeepAwakeWhileDownloading(
                settings.optBooleanEntry(
                    "keepAwakeWhileDownloading"
                )
            )
        }
        if (settings.hasEntry("showUpdateBadge")) {
            state.updateShowUpdateBadge(
                settings.optBooleanEntry(
                    "showUpdateBadge", true
                )
            )
        }
        if (settings.hasEntry("showRowStars")) {
            state.updateShowRowStars(
                settings.optBooleanEntry(
                    "showRowStars", true
                )
            )
        }
        if (settings.hasEntry("trafficBudgetMb")) {
            V12Prefs.saveTrafficBudgetMb(
                context,
                settings.optIntEntry("trafficBudgetMb"),
            )
        }
        if (settings.hasEntry("fontScaleLevel")) {
            state.updateFontScaleLevelEntry(
                settings.optIntEntry("fontScaleLevel").coerceInEntry(0, 4)
            )
        }
        if (settings.hasEntry("autoInstall")) {
            state.updateAutoInstallEntry(
                settings.optBooleanEntry("autoInstall")
            )
        }
        if (settings.hasEntry("amoledDark")) {
            state.updateAmoledDarkEntry(
                settings.optBooleanEntry("amoledDark")
            )
        }
        if (settings.hasEntry("updateNotify")) {
            state.updateUpdateNotifyEntry(
                settings.optBooleanEntry("updateNotify", true)
            )
        }
        applied++
    }
    // Perf (v10.17.0): favorites, favorite groups
    // and personal notes share the central id
    // index's key set instead of building a fresh
    // catalog-sized set per backup import; every
    // reader only checks membership. Same ids,
    // hits and import counts unchanged.
    val knownIds: Set<String> by lazy {
        state.appsByIdEntry().keysEntry()
    }
    var addedFavorites = 0
    val favorites = root.optJSONArrayEntry("favorites")
    if (favorites != null) {
        val known = knownIds
        // Perf (v6.58.0): map + filter + toSet was
        // three passes; fill the set directly. Same ids.
        val ids = linkedHashSetEntry<String>()
        // Fail-safe (v10.40.0): scan cap aligned
        // with the favorites ceiling; the data
        // layer importer already capped its ids.
        val favScan = favorites.lengthEntry()
            .coerceInEntry(0, 20_000)
        for (i in 0 until favScan) {
            val id = favorites.optStringEntry(i)
            if (id in known) ids.addEntry(id)
        }
        if (ids.isNotEmptyEntry()) {
            addedFavorites = state.importFavoritesEntry(ids)
            applied++
        }
    }
    val tags = root.optJSONObjectEntry("favoriteTags")
    if (tags != null) {
        val incoming = linkedHashMapEntry<String, List<String>>()
        val keys = tags.keysEntry()
        // Fail-safe (v10.40.0): same caps the tag
        // store's own loader applies (10000 keys,
        // 100 scanned per app, blank/over-long
        // ids skipped); normal tags unchanged.
        var scannedKeys = 0
        while (keys.hasNextEntry() && scannedKeys < 10_000) {
            scannedKeys++
            val id = keys.nextEntry()
            if (id.isBlankEntry() || id.lengthEntry() > 200) {
                continue
            }
            val arr = tags.optJSONArrayEntry(id) ?: continue
            // Perf (v6.59.0): direct list fill, same tags.
            val tagScan = arr.lengthEntry()
                .coerceInEntry(0, 100)
            val tagList = arrayListEntry<String>(tagScan)
            for (i in 0 until tagScan) {
                tagList.addEntry(arr.optStringEntry(i))
            }
            incoming[id] = tagList
        }
        if (incoming.isNotEmptyEntry()) {
            state.mergeFavoriteTags(incoming)
            applied++
        }
    }
    val ignored = root.optJSONArrayEntry("ignoredUpdates")
    if (ignored != null) {
        // Perf (v6.58.0): direct set fill, same ids.
        val ids = linkedHashSetEntry<String>()
        // Fail-safe (v10.40.0): scan cap, as above.
        val ignoredScan = ignored.lengthEntry()
            .coerceInEntry(0, 10_000)
        for (i in 0 until ignoredScan) {
            val id = ignored.optStringEntry(i)
            if (id.isNotBlankEntry()) ids.addEntry(id)
        }
        if (ids.isNotEmptyEntry()) {
            state.setIgnoredEntry(state.ignoredUpdates + ids)
            applied++
        }
    }
    val subscriptions = root.optJSONArrayEntry("subscriptions")
    if (subscriptions != null) {
        // Perf (v6.58.0): direct list fill, same ids.
        val ids = arrayListEntry<String>()
        // Fail-safe (v10.40.0): scan cap, as above.
        val subScan = subscriptions.lengthEntry()
            .coerceInEntry(0, 10_000)
        for (i in 0 until subScan) {
            val id = subscriptions.optStringEntry(i)
            if (id.isNotBlankEntry()) ids.addEntry(id)
        }
        if (ids.isNotEmptyEntry() &&
            state.mergeSubscriptionsEntry(ids) > 0
        ) {
            applied++
        }
    }
    val groups = FavoriteGroups
        .parseJsonArray(root.optJSONArrayEntry("favoriteGroups"))
    var addedGroups = 0
    if (groups.isNotEmptyEntry()) {
        val result = FavoriteGroups
            .mergeImported(
                context, groups, knownIds
            )
        addedGroups = result.groupsAdded + result.groupsMerged
        state.refreshFavoriteGroupsEntry()
        applied++
    }
    val catalogSubs = com.tuxunopen.android.data
        .CatalogSubscriptionStore
        .parseJsonArray(root.optJSONArrayEntry("catalogSubscriptions"))
    var addedCatalogSubs = 0
    if (catalogSubs.isNotEmptyEntry()) {
        addedCatalogSubs = com.tuxunopen.android.data
            .CatalogSubscriptionStore
            .mergeImported(context, catalogSubs)
        state.refreshCatalogSubscriptionsEntry()
        applied++
    }
    val searches = SavedSearches
        .parseJsonArray(root.optJSONArrayEntry("savedSearches"))
    var addedSearches = 0
    if (searches.isNotEmptyEntry()) {
        addedSearches = SavedSearches
            .mergeImported(context, searches)
        state.refreshSavedSearchesEntry()
        applied++
    }
    val personalNotes = PersonalNotesStore
        .parseJsonArray(root.optJSONArrayEntry("personalNotes"))
    var addedNotes = 0
    if (personalNotes.isNotEmptyEntry()) {
        val result = PersonalNotesStore
            .mergeImported(
                context, personalNotes,
                // Catalog not loaded yet: keep everything
                // rather than dropping notes as "unknown".
                knownIds.takeIfEntry { it.isNotEmptyEntry() }
            )
        addedNotes = result.added + result.updated
        state.refreshRatingNotesEntry()
        applied++
    }
    val homeSections = HomeSectionsStore
        .parseJsonArray(root.optJSONArrayEntry("homeSections"))
    if (homeSections.isNotEmptyEntry() &&
        HomeSectionsStore
            .replaceAll(context, homeSections)
    ) {
        state.refreshHomeLayoutEntry()
        applied++
    }
    val changeHistory = com.tuxunopen.android.data
        .CatalogSnapshotStore
        .parseHistoryJsonArray(
            root.optJSONArrayEntry("catalogChangeHistory")
        )
    if (changeHistory.isNotEmptyEntry()) {
        CatalogSnapshotStore
            .mergeImportedHistory(context, changeHistory)
        state.refreshChangeHistoryEntry()
        applied++
    }
    val inboxEntries = com.tuxunopen.android.data
        .NotificationInboxStore.parseJsonArray(
            root.optJSONArrayEntry("notificationInbox")
        )
    var addedInbox = 0
    if (inboxEntries.isNotEmptyEntry()) {
        addedInbox = com.tuxunopen.android.data
            .NotificationInboxStore
            .mergeImported(context, inboxEntries)
        state.refreshInboxEntry()
        applied++
    }
    var addedBatchSelection = 0
    val batchSelection = root.optJSONArrayEntry("batchSelection")
    if (batchSelection != null) {
        // Perf (v6.58.0): direct set fill, same ids.
        val ids = linkedHashSetEntry<String>()
        // Fail-safe (v10.40.0): scan cap, as above.
        val batchScan = batchSelection.lengthEntry()
            .coerceInEntry(0, 10_000)
        for (i in 0 until batchScan) {
            val id = batchSelection.optStringEntry(i)
            if (id.isNotBlankEntry()) ids.addEntry(id)
        }
        if (ids.isNotEmptyEntry()) {
            val before = state.batchSelection.sizeEntry()
            state.selectBatchAllEntry(ids)
            addedBatchSelection =
                (state.batchSelection.sizeEntry() - before)
                    .coerceAtLeastEntry(0)
            applied++
        }
    }
    val batchOperation = com.tuxunopen.android.data
        .BatchOperationStore.parseJsonObject(
            root.optJSONObjectEntry("batchOperation")
        )
    var batchOperationApplied = false
    if (batchOperation != null) {
        batchOperationApplied = com.tuxunopen.android.data
            .BatchOperationStore
            .mergeImported(context, batchOperation)
        if (batchOperationApplied) {
            state.refreshBatchEntry()
            applied++
        }
    }
    // backup-download-records (v10.514.0):
    // a backup carrying download records
    // replaces the current list whole
    // (newest first, at most 200 kept,
    // field caps match the record writer;
    // rows without an app id are skipped
    // and not counted). An old backup
    // without the section, or an empty
    // one, leaves current records alone.
    var restoredRecords = 0
    val recordRows = root.optJSONArrayEntry("downloadRecords")
    if (recordRows != null) {
        val records = arrayListEntry<DownloadRecord>()
        val recordScan = recordRows.lengthEntry()
            .coerceInEntry(0, 10_000)
        for (i in 0 until recordScan) {
            if (records.sizeEntry() >= 200) break
            val o = recordRows.optJSONObjectEntry(i) ?: continue
            val appId = o.optStringEntry("appId").trimEntry()
                .takeEntry(128)
            if (appId.isBlankEntry()) continue
            records.addEntry(
                DownloadRecord(
                    appId = appId,
                    appName = o.optStringEntry("appName")
                        .takeEntry(200),
                    version = o.optStringEntry("version")
                        .takeEntry(100),
                    timeMillis = o.optLongEntry("timeMillis")
                        .coerceAtLeastEntry(0L),
                    ok = o.optBooleanEntry("ok"),
                    note = o.optStringEntry("note")
                        .takeEntry(500),
                )
            )
        }
        if (records.isNotEmptyEntry()) {
            restoredRecords = DownloadRecords
                .replaceAll(context, records).sizeEntry()
            applied++
        }
    }
    if (applied == 0) return null
    return "备份导入完成：设置已恢复" +
        (if (addedGroups > 0) "，合并了 $addedGroups 个收藏分组" else "") +
        (if (addedCatalogSubs > 0) {
            "，新增 $addedCatalogSubs 个分类/作者订阅"
        } else {
            ""
        }) +
        (if (addedSearches > 0) {
            "，新增 $addedSearches 个保存的搜索"
        } else {
            ""
        }) +
        (if (addedNotes > 0) {
            "，合并了 $addedNotes 条评分笔记"
        } else {
            ""
        }) +
        (if (addedInbox > 0) {
            "，新增 $addedInbox 条通知"
        } else {
            ""
        }) +
        (if (addedBatchSelection > 0) {
            "，恢复了 $addedBatchSelection 个批量勾选"
        } else {
            ""
        }) +
        (if (batchOperationApplied) {
            "，批量操作记录已恢复"
        } else {
            ""
        }) +
        (if (restoredRecords > 0) {
            "，恢复了 $restoredRecords 条下载记录"
        } else {
            ""
        }) +
        if (addedFavorites > 0) {
            "，新增 $addedFavorites 个收藏。"
        } else {
            "。"
        }
}

// Perf (v10.25.0): re-entry caches for the
// download queue and installed list, keyed by
// source identities (progress/install changes
// swap them). Same rows, order and numbers.
// UI-thread callers only (composition).
private var queueAppsSource: List<CatalogApp>? = null
private var queueDownloadsSource:
    Map<String, DownloadState>? = null
private var queueEntriesCache:
    List<Pair<CatalogApp, DownloadState>>? = null
private var installedPairsSource:
    List<Pair<CatalogApp,
        InstalledInfo>>? =
    null
private var installedIgnoredSource: Set<String>? = null
private var installedTripleCache:
    Triple<List<CatalogApp>, Long, Int>? = null

private inline fun queueEntriesCached(
    state: StoreState,
): List<Pair<CatalogApp, DownloadState>>? {
    val cached = queueEntriesCache
    return if (cached != null &&
        queueAppsSource === state.apps &&
        queueDownloadsSource === state.downloads
    ) {
        cached
    } else {
        null
    }
}

private inline fun queueEntriesStore(
    state: StoreState,
    built: List<Pair<CatalogApp, DownloadState>>,
) {
    queueAppsSource = state.apps
    queueDownloadsSource = state.downloads
    queueEntriesCache = built
}

private inline fun installedTripleCached(
    state: StoreState,
): Triple<List<CatalogApp>, Long, Int>? {
    val cached = installedTripleCache
    return if (cached != null &&
        installedPairsSource === state.installedPairsEntry() &&
        installedIgnoredSource === state.ignoredUpdates
    ) {
        cached
    } else {
        null
    }
}

private inline fun installedTripleStore(
    state: StoreState,
    built: Triple<List<CatalogApp>, Long, Int>,
) {
    installedPairsSource = state.installedPairsEntry()
    installedIgnoredSource = state.ignoredUpdates
    installedTripleCache = built
}

// Perf (v10.33.0): re-entry identity caches for the
// favorites tag/group indexes, the download-record
// analysis and the batch-uninstall targets. Sources
// are replaced wholesale on every change, so an
// identity hit always means the same inputs; lists,
// order, counts and text are identical. UI thread
// only, like the caches above.
private var tagIndexRawSource: List<CatalogApp>? = null
private var tagIndexTagsSource: Map<String, List<String>>? =
    null
private var tagIndexCache:
    Triple<List<String>, HashMap<String, Int>, Int>? = null
private var groupIndexRawSource: List<CatalogApp>? = null
private var groupIndexGroupsSource: Any? = null
private var groupIndexFavoritesSource: Set<String>? = null
private var groupIndexCache: Pair<Int, HashMap<String, Int>>? =
    null
private var estimatedRecordsSource: Any? = null
private var estimatedAppsSource: List<CatalogApp>? = null
private var estimatedBytesCache: Triple<Long, Int, Int>? = null
private var topAppsSource: Any? = null
private var topAppsCache: List<Map.Entry<String, Int>>? = null
private var failNotesSource: Any? = null
private var failNotesCache: List<Map.Entry<String, Int>>? =
    null
private var recordsOkSource: Any? = null
private var recordsOkCache: Int? = null
private var batchInstalledSource: List<CatalogApp>? = null
private var batchSelectedSource: Set<String>? = null
private var batchTargetsCache: List<CatalogApp>? = null

private inline fun tagIndexCached(
    state: StoreState,
    raw: List<CatalogApp>,
): Triple<List<String>, HashMap<String, Int>, Int>? {
    val cached = tagIndexCache
    return if (cached != null &&
        tagIndexRawSource === raw &&
        tagIndexTagsSource === state.favoriteTags
    ) {
        cached
    } else {
        null
    }
}

private inline fun tagIndexStore(
    state: StoreState,
    raw: List<CatalogApp>,
    built: Triple<List<String>, HashMap<String, Int>, Int>,
) {
    tagIndexRawSource = raw
    tagIndexTagsSource = state.favoriteTags
    tagIndexCache = built
}

private inline fun groupIndexCached(
    state: StoreState,
    raw: List<CatalogApp>,
): Pair<Int, HashMap<String, Int>>? {
    val cached = groupIndexCache
    return if (cached != null &&
        groupIndexRawSource === raw &&
        groupIndexGroupsSource === state.favoriteGroups &&
        groupIndexFavoritesSource === state.favorites
    ) {
        cached
    } else {
        null
    }
}

private inline fun groupIndexStore(
    state: StoreState,
    raw: List<CatalogApp>,
    built: Pair<Int, HashMap<String, Int>>,
) {
    groupIndexRawSource = raw
    groupIndexGroupsSource = state.favoriteGroups
    groupIndexFavoritesSource = state.favorites
    groupIndexCache = built
}

private inline fun estimatedBytesCached(
    records: List<DownloadRecord>,
    apps: List<CatalogApp>,
): Triple<Long, Int, Int>? {
    val cached = estimatedBytesCache
    return if (cached != null &&
        estimatedRecordsSource === records &&
        estimatedAppsSource === apps
    ) {
        cached
    } else {
        null
    }
}

private inline fun estimatedBytesStore(
    records: List<DownloadRecord>,
    apps: List<CatalogApp>,
    built: Triple<Long, Int, Int>,
) {
    estimatedRecordsSource = records
    estimatedAppsSource = apps
    estimatedBytesCache = built
}

private inline fun topAppsCached(
    records: List<DownloadRecord>,
): List<Map.Entry<String, Int>>? {
    val cached = topAppsCache
    return if (cached != null && topAppsSource === records) {
        cached
    } else {
        null
    }
}

private inline fun topAppsStore(
    records: List<DownloadRecord>,
    built: List<Map.Entry<String, Int>>,
) {
    topAppsSource = records
    topAppsCache = built
}

private inline fun failNotesCached(
    records: List<DownloadRecord>,
): List<Map.Entry<String, Int>>? {
    val cached = failNotesCache
    return if (cached != null && failNotesSource === records) {
        cached
    } else {
        null
    }
}

private inline fun failNotesStore(
    records: List<DownloadRecord>,
    built: List<Map.Entry<String, Int>>,
) {
    failNotesSource = records
    failNotesCache = built
}

private inline fun recordsOkCached(
    records: List<DownloadRecord>,
): Int? {
    val cached = recordsOkCache
    return if (cached != null && recordsOkSource === records) {
        cached
    } else {
        null
    }
}

private inline fun recordsOkStore(
    records: List<DownloadRecord>,
    built: Int,
) {
    recordsOkSource = records
    recordsOkCache = built
}

private inline fun batchTargetsCached(
    installed: List<CatalogApp>,
    selectedIds: Set<String>,
): List<CatalogApp>? {
    val cached = batchTargetsCache
    return if (cached != null &&
        batchInstalledSource === installed &&
        batchSelectedSource === selectedIds
    ) {
        cached
    } else {
        null
    }
}

private inline fun batchTargetsStore(
    installed: List<CatalogApp>,
    selectedIds: Set<String>,
    built: List<CatalogApp>,
) {
    batchInstalledSource = installed
    batchSelectedSource = selectedIds
    batchTargetsCache = built
}

// Perf (v10.46.0): static comparator built
// once; the compareBy/thenBy chain used to
// be rebuilt on every call. Same keys, same
// order.
private val groupSummaryComparator =
    compareByDescending<GroupSummary> { it.count }
        .thenByDescending { it.stars }

// v10.101.0 shared entry: stat row spelling once.
@Composable
private fun StatRowDirect(
    label: String,
    count: Int,
    total: Int,
) {
    StatRow(label, count, total)
}

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

private inline fun groupSummaryDirect(
    label: String,
    count: Int,
    stars: Long,
    representatives: String,
): GroupSummary = GroupSummary(label, count, stars, representatives)

@Composable
private fun HealthGapSectionDirect(
    title: String,
    gap: List<CatalogApp>,
    note: String,
    onApp: (CatalogApp) -> Unit,
) {
    HealthGapSection(title, gap, note, onApp)
}

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun queueRankEntry(download: DownloadState): Int =
    queueRank(download)

private inline fun queueStatusTextEntry(download: DownloadState): String =
    queueStatusText(download)

private inline fun openUrlEntry(context: Context, url: String) =
    openUrl(context, url)

private inline fun favoritesExportTextEntry(
    state: StoreState,
    context: Context,
): String =
    favoritesExportText(state, context)

internal fun licenseFamilyEntry(spdx: String): String =
    licenseFamily(spdx = spdx)

private inline fun settingsBackupTextEntry(
    state: StoreState,
    context: Context,
): String =
    settingsBackupText(state, context)

private fun <T> statsPieceEntry(
    apps: List<CatalogApp>,
    slot: String,
    build: () -> T,
): T =
statsPiece(apps, slot, build)

private fun <T> countDescEntry(
    items: List<T>,
    limit: Int,
    key: (T) -> String?,
): List<Map.Entry<String, Int>> =
countDesc(items, limit, key)

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

@Composable
private fun HealthGapSectionEntry(
    title: String,
    gap: List<CatalogApp>,
    note: String,
    onApp: (CatalogApp) -> Unit,
) =
    HealthGapSectionDirect(title, gap, note, onApp)

@Composable
private fun StatRowEntry(
    label: String,
    count: Int,
    total: Int,
) =
    StatRowDirect(label, count, total)

private inline fun groupSummaryEntry(
    label: String,
    count: Int,
    stars: Long,
    representatives: String,
): GroupSummary =
    groupSummaryDirect(label, count, stars, representatives)
