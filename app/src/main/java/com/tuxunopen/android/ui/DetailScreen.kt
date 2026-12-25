@file:OptIn(
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.tuxunopen.android.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tuxunopen.android.data.HistoryEntry

import com.tuxunopen.android.data.formatAgeEntry

import com.tuxunopen.android.data.todayEpochDayEntry
import com.tuxunopen.android.data.formatStarsEntry
import com.tuxunopen.android.data.formatDateEntry
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.detailGroupButtonText
import com.tuxunopen.android.data.detailRecommendHideButtonText
import com.tuxunopen.android.data.detailRecommendHideFeedbackText
import com.tuxunopen.android.data.detailTagButtonText
import com.tuxunopen.android.data.detailTagDialogText
import com.tuxunopen.android.data.detailTagFeedbackText
import com.tuxunopen.android.data.detailIgnoreUpdateButtonText
import com.tuxunopen.android.data.detailIgnoreUpdateFeedbackText
import com.tuxunopen.android.data.detailPinShortcutFeedbackText
import com.tuxunopen.android.data.detailPrintChipText
import com.tuxunopen.android.data.detailPrintFeedbackText
import com.tuxunopen.android.data.detailPrintHtml
import com.tuxunopen.android.data.detailPrintJobName
import com.tuxunopen.android.data.AppShareCards
import com.tuxunopen.android.data.qrCodeDetailCaption
import com.tuxunopen.android.data.qrCodeNoLinkText
import com.tuxunopen.android.data.readAloudButtonText
import com.tuxunopen.android.data.readAloudChunks
import com.tuxunopen.android.data.readAloudFeedbackText
import androidx.compose.runtime.DisposableEffect
import com.tuxunopen.android.data.categorySubscribeChipText
import com.tuxunopen.android.data.categorySubscribeFeedbackText
import com.tuxunopen.android.data.detailUpdateSubFeedbackText
import com.tuxunopen.android.data.detailAuthorSubFeedbackText
import com.tuxunopen.android.data.detailCompareFeedbackText
import com.tuxunopen.android.data.saveAllShotsButtonText
import com.tuxunopen.android.data.saveAllShotsBusyText
import com.tuxunopen.android.data.saveAllShotsFeedbackText
import com.tuxunopen.android.data.splitTagEntry
import com.tuxunopen.android.data.listOfEntry
import com.tuxunopen.android.data.detailGroupDialogText
import com.tuxunopen.android.data.detailGroupRowText
import com.tuxunopen.android.data.favoriteGroupCapText
import com.tuxunopen.android.data.detailGroupFeedbackText
import com.tuxunopen.android.data.groupMoveFullText
import com.tuxunopen.android.data.sameAuthorDownloadButtonText
import com.tuxunopen.android.data.sameAuthorDownloadConfirmText
import com.tuxunopen.android.data.sameAuthorDownloadFeedbackText
import com.tuxunopen.android.data.relatedTitleText
import com.tuxunopen.android.data.relatedPoolNoteText
import com.tuxunopen.android.data.relatedExpandText
import com.tuxunopen.android.data.detailLinkHealthText
import com.tuxunopen.android.data.detailPermissionDiffText
import com.tuxunopen.android.data.historyCadenceText
import com.tuxunopen.android.data.historyInstalledMatchIndex
import com.tuxunopen.android.data.historyInstalledText
import com.tuxunopen.android.data.historySizeTrendText
import com.tuxunopen.android.data.historyNoteExpandButtonText
import com.tuxunopen.android.data.DownloadRecords
import com.tuxunopen.android.data.listDownloadRecordsEntry
import com.tuxunopen.android.data.detailDownloadHistoryText
import com.tuxunopen.android.data.detailInstalledTimesText
import com.tuxunopen.android.data.detailInstalledTimesHelpText
import com.tuxunopen.android.data.detailUpdateSizeText
import com.tuxunopen.android.data.detailUpdateSizeHelpText
import com.tuxunopen.android.data.detailUpdateVerdictText
import com.tuxunopen.android.data.detailUpdateVerdictHelpText
import com.tuxunopen.android.data.detailPermissionTitleText
import com.tuxunopen.android.data.detailPermissionUnknownText
import com.tuxunopen.android.data.detailCategorySizeText
import com.tuxunopen.android.data.detailCategorySizeHelpText
import com.tuxunopen.android.data.detailCompletenessText
import com.tuxunopen.android.data.detailCompletenessHelpText
import com.tuxunopen.android.data.detailCategoryChipText
import com.tuxunopen.android.data.detailLicenseChipText
import com.tuxunopen.android.data.installedApkShareButtonText
import com.tuxunopen.android.data.installedApkShareConfirmText
import com.tuxunopen.android.data.installedApkShareDoneText
import com.tuxunopen.android.data.installedApkShareFailedText
import com.tuxunopen.android.data.SharedIntentFlagGrantRead
import androidx.core.content.FileProvider
import com.tuxunopen.android.data.detailCopyDigestText
import com.tuxunopen.android.data.detailCopyCertText
import com.tuxunopen.android.data.detailDigestCopiedText
import com.tuxunopen.android.data.detailCertCopiedText
import com.tuxunopen.android.data.hasUpdateEntry
import com.tuxunopen.android.data.messageEntry
import com.tuxunopen.android.data.SharedDownloadIdle
import com.tuxunopen.android.data.SharedDownloadQueued

import com.tuxunopen.android.data.hashMapEntry
import com.tuxunopen.android.data.keysEntry
import com.tuxunopen.android.data.lastIndexEntry

import com.tuxunopen.android.data.arrayListEntry
import com.tuxunopen.android.data.intentEntry

import com.tuxunopen.android.data.dpEntry
import com.tuxunopen.android.data.firstEntry
import com.tuxunopen.android.data.secondEntry
import com.tuxunopen.android.data.appendLineEntry
import com.tuxunopen.android.data.sizeEntry
import com.tuxunopen.android.data.lengthEntry
import com.tuxunopen.android.data.indicesEntry

import com.tuxunopen.android.data.SharedIntentExtraText
import com.tuxunopen.android.data.SharedIntentExtraSubject
import com.tuxunopen.android.data.SharedIntentActionSend
import com.tuxunopen.android.data.createChooserEntry
import com.tuxunopen.android.data.getOrNullEntry
import com.tuxunopen.android.data.addEntry
import com.tuxunopen.android.data.clearEntry
import com.tuxunopen.android.data.appendEntry
import com.tuxunopen.android.data.removeEntry
import com.tuxunopen.android.data.toDoubleEntry

import com.tuxunopen.android.data.toStringEntry
import android.content.Context
import android.content.pm.PackageManager
import com.tuxunopen.android.data.mutableStateEntry
import com.tuxunopen.android.data.withIoEntry
import com.tuxunopen.android.data.launchEntry
import com.tuxunopen.android.data.showEntry

import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.joinEntry
import com.tuxunopen.android.data.takeEntry
import com.tuxunopen.android.data.CatalogSubscriptionKind
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.formatAge
import com.tuxunopen.android.data.trimEntry
import com.tuxunopen.android.data.trimEndEntry
import com.tuxunopen.android.data.stripMdLinksEntry
import com.tuxunopen.android.data.stripMdBulletEntry
import com.tuxunopen.android.data.replaceEntry
import com.tuxunopen.android.data.isBlankEntry
import com.tuxunopen.android.data.isNotBlankEntry
import com.tuxunopen.android.data.isNullOrBlankEntry
import com.tuxunopen.android.data.isNotEmptyEntry
import com.tuxunopen.android.data.startsWithEntry
import com.tuxunopen.android.data.removePrefixEntry
import com.tuxunopen.android.data.equalsIgnoreCaseEntry
import com.tuxunopen.android.data.ifBlankDirect
import com.tuxunopen.android.data.coerceInEntry
import com.tuxunopen.android.data.coerceAtLeastEntry
import com.tuxunopen.android.data.coerceAtMostEntry
import com.tuxunopen.android.data.minEntry
import com.tuxunopen.android.data.maxEntry
import com.tuxunopen.android.data.containsEntry
import com.tuxunopen.android.data.linesEntry
import com.tuxunopen.android.data.letEntry
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.getOrPutEntry
import com.tuxunopen.android.data.removeAtEntry
import com.tuxunopen.android.data.mutableListOfEntry
import com.tuxunopen.android.data.alsoEntry
import com.tuxunopen.android.data.runEntry

// Perf (v10.12.0): same-author + related scanned
// the whole catalog on every detail open, so
// backing out and re-entering (or hopping between
// recommendations and back) paid it again. The
// last eight details are kept, keyed by the
// catalog list's identity; a refresh clears them.
// Same rows, same order, same caps.
private object DetailRelatedCache {
    private var source: List<CatalogApp>? = null
    private val entries = LinkedHashMap<
        String,
        Triple<
            List<CatalogApp>,
            List<Pair<CatalogApp, Int>>,
            Int,
        >,
    >()

    fun get(
        apps: List<CatalogApp>,
        id: String,
    ): Triple<
        List<CatalogApp>,
        List<Pair<CatalogApp, Int>>,
        Int,
    >? {
        if (source !== apps) {
            source = apps
            entries.clearEntry()
            return null
        }
        return entries[id]
    }

    fun put(
        apps: List<CatalogApp>,
        id: String,
        value: Triple<
            List<CatalogApp>,
            List<Pair<CatalogApp, Int>>,
            Int,
        >,
    ) {
        if (source !== apps) {
            source = apps
            entries.clearEntry()
        }
        entries[id] = value
        while (entries.sizeEntry() > 8) {
            entries.removeEntry(entries.keysEntry().first())
        }
    }
}

/**
 * Detail page, written for people who have never heard of GitHub:
 * big icon, plain words, one obvious install button, and the technical
 * source/license facts tucked into a friendly expandable card.
 * Whole page is one scrollable column.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DetailScreen(
    state: StoreState,
    app: CatalogApp,
    onApp: (CatalogApp) -> Unit,
    onCompare: () -> Unit = {},
    onCategory: (String) -> Unit = {},
    onLicense: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val installed = state.installedEntry(app)
    val download = state.downloads[app.id] ?: SharedDownloadIdle
    // State restore (v7.7.0): expanded 技术细节/版本历史
    // survive back and process restore, per app.
    var techExpanded by rememberSaveableFalseStateEntry(app.id)
    var historyExpanded by rememberSaveableFalseStateEntry(app.id)
    // history-note-expand (v10.449.0):
    // which long history note is open;
    // the value carries the app id, so
    // another app never matches it.
    var historyNoteExpandedKey by
        rememberSaveableEmptyStringStateEntry()
    var sameAuthorExpanded by rememberSaveableFalseStateEntry(app.id)
    var relatedExpanded by rememberSaveableFalseStateEntry(app.id)
    var showShareCard by rememberFalseStateEntry(app.id)
    // detail-uninstall (v10.305.0)
    var showUninstallConfirm by
        rememberFalseStateEntry(app.id)
    // detail-favorite-group (v10.333.0)
    var showDetailGroupMove by
        rememberFalseStateEntry(app.id)
    var detailGroupNameText by
        rememberEmptyStringStateEntry()
    var detailGroupError by
        rememberNullState<String>()
    var detailGroupFeedback by
        rememberNullState<String>()
    // same-author-download-missing
    // (v10.353.0)
    var showSameAuthorDownloadConfirm by
        rememberFalseStateEntry(app.id)
    var sameAuthorDownloadFeedback by
        rememberNullState<String>()
    // detail-recommend-hide (v10.425.0):
    // feedback keyed by app so it never
    // leaks onto the next detail page.
    var detailRecommendHideFeedback by
        rememberNullState<String>(app.id)
    // detail-ignore-update (v10.428.0):
    // feedback keyed by app so it never
    // leaks onto the next detail page.
    var detailIgnoreUpdateFeedback by
        rememberNullState<String>(app.id)
    // detail-favorite-tag (v10.427.0):
    // dialog + feedback keyed by app
    // so neither leaks onto the next
    // detail page.
    var showDetailTagEdit by
        rememberFalseStateEntry(app.id)
    var detailTagEditText by
        rememberEmptyStringStateEntry()
    var detailTagFeedback by
        rememberNullState<String>(app.id)
    // detail-pin-shortcut (v10.444.0):
    // feedback keyed by app so it never
    // leaks onto the next detail page.
    var detailPinFeedback by
        rememberNullState<String>(app.id)
    // detail-print (v10.528.0): busy and
    // feedback keyed by app so neither
    // leaks onto the next detail page.
    var detailPrintBusy by
        rememberFalseStateEntry(app.id)
    var detailPrintFeedback by
        rememberNullState<String>(app.id)
    // qr-code (v10.529.0): dialog and
    // no-link feedback keyed by app so
    // neither leaks onto the next
    // detail page.
    var showDetailQr by
        rememberFalseStateEntry(app.id)
    var detailQrFeedback by
        rememberNullState<String>(app.id)
    // read-aloud (v10.527.0): one system
    // text-to-speech engine shared by the
    // intro and release-notes buttons, so
    // the two never speak over each other.
    // Kind 0 intro, 1 notes, -1 none; phase
    // 0 idle, 1 preparing, 2 speaking. The
    // feedback keeps its own kind so the
    // done/stopped line stays under the
    // button it belongs to. Leaving this
    // detail page stops and releases it.
    var readAloudKind by rememberEntry(app.id) {
        mutableStateEntry(-1)
    }
    var readAloudPhase by rememberEntry(app.id) {
        mutableStateEntry(0)
    }
    var readAloudFeedbackKind by
        rememberEntry(app.id) {
            mutableStateEntry(-1)
        }
    var readAloudFeedback by
        rememberNullState<String>(app.id)
    val readAloudContext = appContextEntry()
    val readAloud = rememberEntry(app.id) {
        DetailReadAloud()
    }
    DisposableEffect(app.id) {
        onDispose { readAloud.shutdown() }
    }
    readAloud.onEvent = { kind, event ->
        if (event == 1) {
            readAloudKind = kind
            readAloudPhase = 2
        } else {
            readAloudKind = -1
            readAloudPhase = 0
        }
        readAloudFeedbackKind = kind
        readAloudFeedback =
            readAloudFeedbackText(kind, event)
    }
    fun toggleReadAloud(kind: Int, text: String) {
        hapticsTickEntry()
        if (readAloudKind == kind &&
            readAloudPhase != 0
        ) {
            readAloud.stop()
            readAloudKind = -1
            readAloudPhase = 0
            readAloudFeedbackKind = kind
            readAloudFeedback =
                readAloudFeedbackText(kind, 3)
            return
        }
        readAloudFeedback = null
        val chunks = readAloudChunks(text)
        if (chunks.isEmpty()) {
            readAloudKind = -1
            readAloudPhase = 0
            readAloudFeedbackKind = kind
            readAloudFeedback =
                readAloudFeedbackText(kind, 7)
            return
        }
        readAloudKind = kind
        readAloudPhase = 1
        readAloudFeedbackKind = kind
        readAloudFeedback =
            readAloudFeedbackText(kind, 0)
        readAloud.start(readAloudContext, kind, chunks)
    }
    // detail-category-subscribe
    // (v10.471.0): feedback keyed
    // by app so it never leaks
    // onto the next detail page.
    var detailCatSubFeedback by
        rememberNullState<String>(app.id)
    // detail-sub-feedback
    // (v10.476.0): shared by the
    // update-reminder and
    // follow-author chips,
    // keyed by app so it never
    // leaks onto the next
    // detail page.
    var detailSubFeedback by
        rememberNullState<String>(app.id)
    // detail-compare-feedback
    // (v10.477.0): keyed by app
    // so it never leaks onto
    // the next detail page.
    var detailCompareFeedback by
        rememberNullState<String>(app.id)
    // installed-apk-share (v10.523.0): confirm,
    // busy and feedback keyed by app so none of
    // them leaks onto the next detail page.
    var showInstalledApkShareConfirm by
        rememberFalseStateEntry(app.id)
    var installedApkShareBusy by
        rememberFalseStateEntry(app.id)
    var installedApkShareFeedback by
        rememberNullState<String>(app.id)
    var installedApkSplitCount by
        rememberEntry(app.id) { mutableStateEntry(-1) }
    val detailContext = appContextEntry()
    // third-party-components (v10.549.0):
    // scan result + done flag keyed by app
    // so neither leaks onto the next detail
    // page; a null result with done=true is
    // the honest "could not read" state,
    // never shown as "none found". The old
    // result is cleared before each scan.
    var thirdPartyScan by rememberEntry(app.id) {
        mutableStateEntry<ThirdPartyScan?>(null)
    }
    var thirdPartyScanDone by
        rememberFalseStateEntry(app.id)
    launchedEffectEntry(
        app.packageName,
        installed?.versionCode,
    ) {
        thirdPartyScan = null
        thirdPartyScanDone = false
        if (installed == null) {
            return@launchedEffectEntry
        }
        thirdPartyScan = withIoEntry {
            scanThirdPartyComponents(
                detailContext,
                app.packageName,
            )
        }
        thirdPartyScanDone = true
    }

    AppColumnFillMaxSize {
        // Small top bar (v3.4.0): the medium collapsing bar
        // squashed the intro text under the title on device.
        AppTopAppBarEntry(
            // 大换新 (v6.98.0): long names ellipsize in
            // the top bar instead of squeezing controls.
            title = {
                AppBoldTextEntry(app.name, maxLines = 1, overflow = SharedOverflowEllipsis)
            },
            navigationIcon = {
                AppIconButtonEntry( onClick = onBack) {
                    AppDescribedIconEntry(IconMirroredArrowBack, contentDescription = "返回")
                }
            },
            windowInsets = appTopAppBarWindowInsetsEntry()
        )
        // Landscape / wide two-pane (v1.1.0): summary + install
        // pinned left, details scroll right. Portrait keeps the
        // single scroll column exactly as before.
        BoxWithConstraints(modifier = SharedFillMaxSize) {
            val wide = maxWidth >= 720.dpEntry()
            AppColumnEntry(modifier = SharedFillMaxSize) {
            AppRowEntry(modifier = Modifier.weight(1f)) {
                if (wide) {
                    AppColumnSpaced14(modifier = sharedWeightEntry(0.38f)
                            .thenEntry(SharedFillMaxHeight)
                            .verticalScrollWithScrollbarEntry()
                            .thenEntry(SharedPaddingStart16End4Top12Bottom12)) {
                        AppCardEntry(
                            modifier = SharedFillMaxWidth,
                            shape = appExtraLargeShapeEntry(),
                            containerColor = appSurfaceContainerColorEntry(),
                        ) {
                            AppColumnPadding22 {
                                AppIconEntry(app, size = 96)
                                SpacerH14Entry()
                                AppHeadlineMediumBoldTextEntry(app.name, color = appOnSurfaceColorEntry())
                                AppLargeTextEntry(
                                    "作者：${app.author}",
                                    color = appOnSurfaceColorEntry()
                                )
                                SourceBadge(app)
                                AppLargeTextEntry(
                                    app.intro.ifBlankDirect {
                                        app.description
                                    },
                                    color = appOnSurfaceColorEntry()
                                )
                                SpacerH18Entry()
                                InstallButtonEntry(
                                    app,
                                    installed,
                                    download,
                                    onDownload = {
                                        state.downloadEntry(app)
                                    },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = {
                                        state.cancelDownloadEntry(app)
                                    },
                                    modifier = SharedFillMaxWidth
                                )
                                if (state.pausedAll &&
                                    (download is
                                        DownloadState.Downloading ||
                                        download ==
                                        SharedDownloadQueued)
                                ) {
                                    SpacerH10Entry()
                                    AppBodySemiBoldTextEntry(
                                        "已全部暂停，进度保留着，" +
                                            "去下载队列点「继续全部」" +
                                            "接着下。",
                                        color = appOnSurfaceColorEntry()
                                    )
                                }
                                if (installed != null) {
                                    SpacerH10Entry()
                                    AppOutlinedButtonEntry(
                                        modifier =
                                            SharedFillMaxWidth,
                                        onClick = {
                                            showUninstallConfirm =
                                                true
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppIconEntry(IconDelete)
                                        SpacerW6Entry()
                                        AppPlainTextEntry(
                                            "卸载这个 App"
                                        )
                                    }
                                    // detail-app-settings
                                    // (v10.309.0)
                                    SpacerH10Entry()
                                    AppOutlinedButtonEntry(
                                        modifier =
                                            SharedFillMaxWidth,
                                        onClick = {
                                            hapticsTickEntry()
                                            openAppSettings(
                                                detailContext,
                                                app.packageName
                                            )
                                        },
                                    ) {
                                        AppIconEntry(IconSettings)
                                        SpacerW6Entry()
                                        AppPlainTextEntry(
                                            "应用设置"
                                        )
                                    }
                                }
                                SpacerH8Entry()
                                AppCenterRowEntry(
                                ) {
                                    AppIconButtonEntry(
                                        onClick = {
                                            state.toggleFavoriteEntry(app)
                                        },
                                    ) {
                                        AppDescribedIconEntry(
                                            if (app.id in
                                                state.favorites
                                            ) {
                                                IconFavorite
                                            } else {
                                                IconFavoriteBorder
                                            },
                                            contentDescription =
                                                if (app.id in
                                                    state.favorites
                                                ) {
                                                    "取消收藏"
                                                } else {
                                                    "收藏"
                                                },
                                            tint = appPrimaryColorEntry()
                                        )
                                    }
                                    AppBodyTextEntry(
                                        if (app.id in state.favorites) {
                                            "已收藏"
                                        } else {
                                            "收藏这个 App"
                                        },
                                        color = appOnSurfaceColorEntry()
                                    )
                                }
                                // detail-favorite-group
                                // (v10.333.0)
                                SpacerH10Entry()
                                DetailFavoriteGroupEntry(
                                    state = state,
                                    app = app,
                                    feedback =
                                        detailGroupFeedback,
                                    onOpen = {
                                        showDetailGroupMove =
                                            true
                                        detailGroupError =
                                            null
                                    },
                                )
                                // detail-favorite-tag
                                // (v10.427.0)
                                SpacerH10Entry()
                                DetailFavoriteTagEntry(
                                    state = state,
                                    app = app,
                                    feedback =
                                        detailTagFeedback,
                                    onOpen = {
                                        detailTagEditText =
                                            state
                                                .tagsOfEntry(
                                                    app
                                                )
                                                .joinEntry(
                                                    "，"
                                                )
                                        showDetailTagEdit =
                                            true
                                    },
                                )
                                // detail-recommend-hide
                                // (v10.425.0)
                                SpacerH10Entry()
                                DetailRecommendHideEntry(
                                    state = state,
                                    app = app,
                                    feedback =
                                        detailRecommendHideFeedback,
                                    onToggle = {
                                        detailRecommendHideFeedback =
                                            detailRecommendHideFeedbackText(
                                                toggleDetailRecommendHide(
                                                    state, app,
                                                )
                                            )
                                    },
                                )
                                // detail-ignore-update
                                // (v10.428.0)
                                if (installed != null &&
                                    hasUpdateEntry(
                                        app, installed
                                    )
                                ) {
                                    SpacerH10Entry()
                                    DetailIgnoreUpdateEntry(
                                        state = state,
                                        app = app,
                                        feedback =
                                            detailIgnoreUpdateFeedback,
                                        onToggle = {
                                            detailIgnoreUpdateFeedback =
                                                detailIgnoreUpdateFeedbackText(
                                                    toggleDetailIgnoreUpdate(
                                                        state, app,
                                                    )
                                                )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
        AppColumnSpaced14(modifier = Modifier
                .weight(if (wide) 0.62f else 1f)
                .thenEntry(SharedFillMaxHeight)
                .verticalScrollWithScrollbarEntry()
                .thenEntry(SharedPaddingH16V12)) {
            if (!wide) {
            // Hero: who this app is, at a glance.
            AppCardEntry(
                modifier = SharedFillMaxWidth,
                shape = appExtraLargeShapeEntry(),
                containerColor = appSurfaceContainerColorEntry(),
            ) {
                AppColumnPadding22 {
                    AppCenterRowEntry() {
                        AppIconEntry(app, size = 96)
                        SpacerW18Entry()
                        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                            AppHeadlineMediumBoldTextEntry(app.name, color = appOnSurfaceColorEntry())
                            SpacerH2Entry()
                            AppLargeTextEntry(
                                "作者：${app.author}",
                                color = appOnSurfaceColorEntry()
                            )
                            SourceBadge(app)
                        }
                    }
                    SpacerH14Entry()
                    AppLargeTextEntry(
                        app.intro.ifBlankDirect { app.description },
                        color = appOnSurfaceColorEntry()
                    )
                    SpacerH18Entry()
                    AppCenterRowEntry() {
                        InstallButtonEntry(
                            app,
                            installed,
                            download,
                            onDownload = { state.downloadEntry(app) },
                            onInstall = { state.installEntry(app) },
                            onOpen = { state.openEntry(app) },
                            onCancel = { state.cancelDownloadEntry(app) },
                            modifier = sharedWeightEntry(1f)
                        )
                        SpacerW4Entry()
                        val shareContext =
                            appContextEntry()
                        AppIconButtonEntry( onClick = {
                            hapticsTickEntry()
                            shareContext.safeStartActivityEntry(
                                createChooserEntry(
                                    intentEntry(
                                        SharedIntentActionSend,
                                    ).applyEntry {
                                        type = "text/plain"
                                        putExtra(
                                            SharedIntentExtraSubject,
                                            app.name + " · 开源 App"
                                        )
                                        putExtra(
                                            SharedIntentExtraText,
                                            shareText(app)
                                        )
                                    },
                                    "分享 ${app.name}",
                                )
                            )
                        }) {
                            AppDescribedIconEntry(
                                IconShare,
                                contentDescription = "分享 ${app.name}",
                                tint = appPrimaryColorEntry()
                            )
                        }
                        AppIconButtonEntry( onClick = { state.toggleFavoriteEntry(app) }) {
                            AnimatedContentEntry(
                                targetState = app.id in state.favorites,
                                label = "favorite",
                            transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null },
                            ) { fav ->
                                AppDescribedIconEntry(
                                    if (fav) {
                                        IconFavorite
                                    } else {
                                        IconFavoriteBorder
                                    },
                                    contentDescription = if (fav) {
                                        "取消收藏"
                                    } else {
                                        "收藏"
                                    },
                                    tint = appPrimaryColorEntry()
                                )
                            }
                        }
                    }
                    // detail-favorite-group
                    // (v10.333.0)
                    SpacerH10Entry()
                    DetailFavoriteGroupEntry(
                        state = state,
                        app = app,
                        feedback = detailGroupFeedback,
                        onOpen = {
                            showDetailGroupMove = true
                            detailGroupError = null
                        },
                    )
                    // detail-favorite-tag
                    // (v10.427.0)
                    SpacerH10Entry()
                    DetailFavoriteTagEntry(
                        state = state,
                        app = app,
                        feedback =
                            detailTagFeedback,
                        onOpen = {
                            detailTagEditText =
                                state.tagsOfEntry(app)
                                    .joinEntry("，")
                            showDetailTagEdit = true
                        },
                    )
                    // detail-recommend-hide
                    // (v10.425.0)
                    SpacerH10Entry()
                    DetailRecommendHideEntry(
                        state = state,
                        app = app,
                        feedback =
                            detailRecommendHideFeedback,
                        onToggle = {
                            detailRecommendHideFeedback =
                                detailRecommendHideFeedbackText(
                                    toggleDetailRecommendHide(
                                        state, app,
                                    )
                                )
                        },
                    )
                    // detail-ignore-update
                    // (v10.428.0)
                    if (installed != null &&
                        hasUpdateEntry(app, installed)
                    ) {
                        SpacerH10Entry()
                        DetailIgnoreUpdateEntry(
                            state = state,
                            app = app,
                            feedback =
                                detailIgnoreUpdateFeedback,
                            onToggle = {
                                detailIgnoreUpdateFeedback =
                                    detailIgnoreUpdateFeedbackText(
                                        toggleDetailIgnoreUpdate(
                                            state, app,
                                        )
                                    )
                            },
                        )
                    }
                    if (download is DownloadState.Failed) {
                        SpacerH10Entry()
                        AppCenterRowEntry() {
                            AppIconEntry(
                                IconErrorOutline,
                                tint = appErrorColorEntry()
                            )
                            SpacerW6Entry()
                            AppBodyTextEntry(
                                download.reason,
                                color = appErrorColorEntry()
                            )
                        }
                    }
                    if (installed != null || app.isExternal) {
                        SpacerH10Entry()
                        AppBodyTextEntry(
                            if (installed != null) {
                                "已装 ${installed.versionName ?: "一个版本"}"
                            } else {
                                "许可证不允许店内下载，去官方页面获取"
                            },
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                    if (installed != null) {
                        SpacerH10Entry()
                        AppOutlinedButtonEntry(
                            modifier = SharedFillMaxWidth,
                            onClick = {
                                showUninstallConfirm = true
                                hapticsTickEntry()
                            },
                        ) {
                            AppIconEntry(IconDelete)
                            SpacerW6Entry()
                            AppPlainTextEntry("卸载这个 App")
                        }
                        // detail-app-settings (v10.309.0)
                        SpacerH10Entry()
                        AppOutlinedButtonEntry(
                            modifier = SharedFillMaxWidth,
                            onClick = {
                                hapticsTickEntry()
                                openAppSettings(
                                    detailContext,
                                    app.packageName
                                )
                            },
                        ) {
                            AppIconEntry(IconSettings)
                            SpacerW6Entry()
                            AppPlainTextEntry("应用设置")
                        }
                        // installed-apk-share
                        // (v10.523.0): share the
                        // installed copy's APK,
                        // not only a package the
                        // store downloaded. The
                        // license-blocked external
                        // tier never gets this
                        // button; its download
                        // stays on the official
                        // page.
                        if (!app.isExternal) {
                            val installedApkShareScope =
                                appCoroutineScopeEntry()
                            SpacerH10Entry()
                            AppOutlinedButtonEntry(
                                modifier = SharedFillMaxWidth,
                                enabled = !installedApkShareBusy,
                                onClick = {
                                    installedApkShareFeedback =
                                        null
                                    installedApkSplitCount =
                                        installedApkSplitCount(
                                            detailContext,
                                            app.packageName,
                                        )
                                    showInstalledApkShareConfirm =
                                        true
                                    hapticsTickEntry()
                                },
                            ) {
                                AppIconEntry(IconShare)
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    installedApkShareButtonText(
                                        installedApkShareBusy
                                    )
                                )
                            }
                            val installedApkShareNote =
                                installedApkShareFeedback
                            if (installedApkShareNote != null) {
                                SpacerH6Entry()
                                AppSmallTextEntry(
                                    installedApkShareNote,
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                            if (showInstalledApkShareConfirm) {
                                AppAlertDialogEntry(
                                    onDismissRequest = {
                                        showInstalledApkShareConfirm =
                                            false
                                    },
                                    title = {
                                        AppPlainTextEntry(
                                            "分享已装的安装包？"
                                        )
                                    },
                                    text = {
                                        AppPlainTextEntry(
                                            installedApkShareConfirmText(
                                                app.name,
                                                installed.versionName,
                                                if (installed.apkBytes > 0) {
                                                    formatSizeEntry(
                                                        installed.apkBytes
                                                    )
                                                } else {
                                                    ""
                                                },
                                                installedApkSplitCount,
                                            )
                                        )
                                    },
                                    confirmButton = {
                                        AppButtonEntry(
                                            onClick = {
                                                showInstalledApkShareConfirm =
                                                    false
                                                installedApkShareBusy =
                                                    true
                                                installedApkShareFeedback =
                                                    null
                                                hapticsTickEntry()
                                                val shareAppName =
                                                    app.name
                                                val sharePackage =
                                                    app.packageName
                                                val shareVersion =
                                                    installed.versionName
                                                installedApkShareScope
                                                    .launchEntry {
                                                        val copied =
                                                            copyInstalledApkForShare(
                                                                detailContext,
                                                                sharePackage,
                                                                shareVersion,
                                                            )
                                                        installedApkShareBusy =
                                                            false
                                                        val copiedFile =
                                                            copied.first
                                                        if (copiedFile == null) {
                                                            installedApkShareFeedback =
                                                                installedApkShareFailedText(
                                                                    copied.second
                                                                )
                                                        } else {
                                                            try {
                                                                val uri =
                                                                    FileProvider
                                                                        .getUriForFile(
                                                                            detailContext,
                                                                            detailContext
                                                                                .packageName +
                                                                                ".fileprovider",
                                                                            copiedFile,
                                                                        )
                                                                val intent =
                                                                    intentEntry(
                                                                        SharedIntentActionSend,
                                                                    ).applyEntry {
                                                                        type =
                                                                            "application/vnd.android.package-archive"
                                                                        putExtra(
                                                                            android.content.Intent.EXTRA_STREAM,
                                                                            uri,
                                                                        )
                                                                        addFlags(
                                                                            SharedIntentFlagGrantRead
                                                                        )
                                                                    }
                                                                detailContext
                                                                    .safeStartActivityEntry(
                                                                        createChooserEntry(
                                                                            intent,
                                                                            "分享 " +
                                                                                shareAppName +
                                                                                " 安装包",
                                                                        )
                                                                    )
                                                                installedApkShareFeedback =
                                                                    installedApkShareDoneText(
                                                                        shareAppName
                                                                    )
                                                            } catch (_: Exception) {
                                                                installedApkShareFeedback =
                                                                    installedApkShareFailedText(
                                                                        "安装包复制好了，但系统分享面板没打开。再点一次试试。"
                                                                    )
                                                            }
                                                        }
                                                    }
                                            },
                                        ) {
                                            AppPlainTextEntry(
                                                "复制并分享"
                                            )
                                        }
                                    },
                                    dismissButton = {
                                        AppTextButtonEntry(
                                            onClick = {
                                                showInstalledApkShareConfirm =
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
            }

            // Perf (v6.32.0): date chip text is a pure
            // function of the catalog entry; remember it
            // instead of re-formatting on every
            // recomposition (download progress recomposes
            // this page often). Text unchanged.
            val dateChip = rememberEntry(app) {
                // Perf (v10.32.0): re-entry cache
                // keyed by app identity + day bucket
                // (the age text rolls at midnight);
                // same text.
                detailDateChipCached(app)
            }
            // Plain facts as info chips: version / size / updated /
            // category. FlowRow wraps long version names instead of
            // squeezing them off-screen (v1.8.0 audit).
            AppFlowRowFillSpaced8 {
                InfoChipEntry("版本 ${app.versionName}", IconNewReleases)
                // No 官方外链 chip (v4.1.0): the hero button and
                // license note already say it; a third copy only
                // wrapped the chip row on narrow screens.
                if (!app.isExternal) {
                    InfoChipEntry(formatSizeEntry(app.apkSize), IconScale)
                }
                InfoChipEntry(
                    dateChip,
                    IconCalendarMonth
                )
                // detail-category-chip
                // (v10.382.0): the category
                // chip used to be a dead
                // label; tapping it jumps
                // straight to that category
                // (same categoryJump road as
                // the home grid). Blank
                // category, no chip at all.
                if (app.category.isNotBlankEntry()) {
                    AppAssistChipEntry(
                        onClick = {
                            onCategory(app.category)
                            hapticsTickEntry()
                        },
                        label = {
                            AppPlainTextEntry(
                                detailCategoryChipText(
                                    app.category
                                )
                            )
                        }
                    )
                }
                app.stars?.letEntry {
                    InfoChipEntry(
                        "★ " + formatStarsEntry(it),
                        IconStar
                    )
                }
                // detail-license-chip
                // (v10.518.0): the license
                // chip used to be a dead
                // label next to the tappable
                // category chip; tapping it
                // jumps to the licenses page
                // with this license first and
                // expanded. Blank license,
                // no chip at all.
                if (app.license.isNotBlankEntry()) {
                    AppAssistChipEntry(
                        onClick = {
                            onLicense(app.license)
                            hapticsTickEntry()
                        },
                        label = {
                            AppPlainTextEntry(
                                detailLicenseChipText(
                                    app.license
                                )
                            )
                        }
                    )
                }
            }

            }
            // GitHub star (v6.85.0): GitHub-sourced apps only,
            // the button hides itself for other sources.
            GitHubStarButton(app, state.offlineMode)
            // Screenshots before 介绍 (v10.253.0, Play/Aurora
            // order): see what the app looks like first, read
            // the long description after. No screenshots = no
            // section at all, as before.
            if (app.screenshots.isNotEmptyEntry()) {
                SectionTitleEntry(
                    "截图 · " +
                        app.screenshots.sizeEntry() + " 张"
                )
                var viewerIndex by rememberEntry(app.id) {
                    mutableStateEntry<Int?>(null)
                }
                // Slim (v5.9.0): lazy row instead of an eager
                // Row, so opening a detail page only composes
                // the screenshots on screen, not all of them.
                // Look, spacing and tap-to-fullscreen unchanged.
                ScrollbarLazyRowEntry(
                    modifier = SharedFillMaxWidth,
                    horizontalArrangement = PageSpacedBy10,
                ) {
                    itemsEntry(
                        app.screenshots.sizeEntry(),
                        key = { "shot-$it" },
                        contentType = { "shot" },
                    ) { index ->
                        val shot = app.screenshots[index]
                        AppCardEntry(
                            onClick = {
                                viewerIndex = index
                                hapticsTickEntry()
                            },
                            shape = appExtraLargeShapeEntry(),
                            containerColor = appSurfaceContainerColorEntry(),
                        ) {
                            RemoteImage(
                                url = shot,
                                // Fit, not Crop (v2.4.0): landscape
                                // screenshots were cropped into a
                                // portrait strip; show them whole.
                                modifier = Modifier
                                    .widthInEntry(min = 180.dpEntry(), max = 240.dpEntry())
                                    .heightInEntry(min = 180.dpEntry(), max = 300.dpEntry()),
                                contentScale = SharedContentScaleFit,
                                contentDescription = app.name +
                                    " 截图 ${index + 1}，点按全屏看"
                            )
                        }
                    }
                }
                // save-all-shots (v10.474.0):
                // one tap saves every
                // screenshot to the
                // gallery, reusing the
                // fullscreen save path
                // and its guards. Only
                // when there are at
                // least two; a single
                // shot saves from the
                // fullscreen view.
                if (app.screenshots.sizeEntry() > 1) {
                    var savingAllShots by
                        rememberFalseStateEntry(app.id)
                    var saveAllShotsDone by
                        rememberEntry(app.id) {
                            mutableStateEntry(0)
                        }
                    var saveAllShotsFeedback by
                        rememberNullState<String>(app.id)
                    val saveAllShotsScope =
                        appCoroutineScopeEntry()
                    val saveAllShotsContext =
                        appContextEntry()
                    SpacerH10Entry()
                    AppOutlinedButtonEntry(
                        onClick = {
                            if (!savingAllShots) {
                                hapticsTickEntry()
                                savingAllShots = true
                                saveAllShotsDone = 0
                                saveAllShotsFeedback = null
                                val shots = app.screenshots
                                val shotAppName = app.name
                                saveAllShotsScope
                                    .launchEntry {
                                        var saved = 0
                                        var firstFailure:
                                            String? = null
                                        var index = 0
                                        for (shot in shots) {
                                            index++
                                            val msg =
                                                if (shot
                                                    .isBlankEntry()
                                                ) {
                                                    "有一张截图" +
                                                        "没有链接，" +
                                                        "没法保存。"
                                                } else {
                                                    saveScreenshotToGallery(
                                                        saveAllShotsContext,
                                                        shot,
                                                        shotAppName,
                                                        index,
                                                    )
                                                }
                                            if (msg
                                                .startsWithEntry(
                                                    "已存到相册"
                                                )
                                            ) {
                                                saved++
                                            } else if (
                                                firstFailure ==
                                                null
                                            ) {
                                                firstFailure =
                                                    msg
                                            }
                                            saveAllShotsDone =
                                                index
                                        }
                                        savingAllShots = false
                                        saveAllShotsFeedback =
                                            saveAllShotsFeedbackText(
                                                saved,
                                                shots
                                                    .sizeEntry(),
                                                firstFailure,
                                            )
                                    }
                            }
                        },
                        modifier = SharedFillMaxWidth,
                        enabled = !savingAllShots,
                    ) {
                        AppIconEntry(IconSave)
                        SpacerW6Entry()
                        AppPlainTextEntry(
                            if (savingAllShots) {
                                saveAllShotsBusyText(
                                    saveAllShotsDone,
                                    app.screenshots
                                        .sizeEntry(),
                                )
                            } else {
                                saveAllShotsButtonText(
                                    app.screenshots
                                        .sizeEntry()
                                )
                            }
                        )
                    }
                    val saveAllShotsNote =
                        saveAllShotsFeedback
                    if (saveAllShotsNote != null) {
                        SpacerH6Entry()
                        AppSmallTextEntry(
                            saveAllShotsNote,
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
                viewerIndex?.letEntry { startIndex ->
                    ScreenshotGallery(
                        screenshots = app.screenshots,
                        startIndex = startIndex,
                        appName = app.name,
                        onDismiss = { viewerIndex = null }
                    )
                }
            }
            // No screenshots = no section at all (v4.1.0): a
            // title-less "官方暂时没放截图。" line only took
            // space on 19 of 56 detail pages.
            // Intro already shown at the top; the 介绍 section
            // only carries what the intro does not repeat.
            // Perf (v6.32.0): long descriptions were
            // re-trimmed and re-compared on every
            // recomposition; pure function of the entry,
            // compute once. Text unchanged.
            val restDescription = rememberEntry(app) {
                // Perf (v10.32.0): re-entry cache
                // keyed by app identity; same text.
                detailRestCached(app)
            }
            if (restDescription.isNotBlankEntry()) {
                SectionTitleEntry("介绍")
                var introExpanded by rememberFalseStateEntry(app.id)
                ReadAloudRow(
                    kind = 0,
                    phase = if (readAloudKind == 0) {
                        readAloudPhase
                    } else {
                        0
                    },
                    enabled = readAloudPhase != 1 ||
                        readAloudKind == 0,
                    feedback = if (
                        readAloudFeedbackKind == 0
                    ) {
                        readAloudFeedback
                    } else {
                        null
                    },
                ) {
                    toggleReadAloud(0, restDescription)
                }
                AppSelectableTextEntry {
                    AppLargeTextEntry(
                        if (introExpanded ||
                            restDescription.lengthEntry() <= 600
                        ) {
                            restDescription
                        } else {
                            restDescription.takeEntry(600)
                                .trimEndEntry() + "…"
                        }
                    )
                }
                if (restDescription.lengthEntry() > 600) {
                    AppTextButtonEntry(
                        onClick = {
                            introExpanded = !introExpanded
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            if (introExpanded) {
                                "收起介绍"
                            } else {
                                "展开介绍全文"
                            }
                        )
                        AppIconEntry(
                            if (introExpanded) {
                                IconExpandLess
                            } else {
                                IconExpandMore
                            }
                        )
                    }
                }
            }
            // Compact actions (v3.4.0 redesign): compare and
            // subscriptions as small chips, not essay cards.
            AppFlowRowFillSpaced8 {
                AppFilterChipEntry(
                    selected = app.id in state.compareIds,
                    onClick = {
                        if (app.id in state.compareIds &&
                            state.compareIds.sizeEntry() >= 2
                        ) {
                            onCompare()
                        } else {
                            val wasIn =
                                app.id in state.compareIds
                            var evictedName: String? =
                                null
                            if (!wasIn &&
                                state.compareIds
                                    .sizeEntry() >= 2
                            ) {
                                val evictedId =
                                    state.compareIds[0]
                                evictedName = ""
                                for (other in state.apps) {
                                    if (other.id ==
                                        evictedId
                                    ) {
                                        evictedName =
                                            other.name
                                        break
                                    }
                                }
                            }
                            state.toggleCompareEntry(app)
                            detailCompareFeedback =
                                detailCompareFeedbackText(
                                    app.name,
                                    !wasIn,
                                    state.compareIds
                                        .sizeEntry(),
                                    evictedName,
                                )
                        }
                        hapticsTickEntry()
                    },
                    label = {
                        AppPlainTextEntry(
                            when {
                                app.id in state.compareIds &&
                                    state.compareIds.sizeEntry() >= 2 ->
                                    "看对比"
                                app.id in state.compareIds ->
                                    "已加入对比"
                                else -> "加入对比"
                            }
                        )
                    }, border = appFilterChipBorderEntry(true, app.id in state.compareIds)
                )
                AppFilterChipEntry(
                    selected = app.id in state.subscriptions,
                    onClick = {
                        state.toggleSubscriptionEntry(app)
                        detailSubFeedback =
                            detailUpdateSubFeedbackText(
                                app.name,
                                app.id in
                                    state.subscriptions,
                            )
                        hapticsTickEntry()
                    },
                    label = { AppPlainTextEntry("更新提醒") }, border = appFilterChipBorderEntry(true, app.id in state.subscriptions)
                )
                AppFilterChipEntry(
                    selected = state.isCatalogSubscribedEntry(
                        CatalogSubscriptionKind.AUTHOR, app.author,
                    ),
                    onClick = {
                        val wasOn = state
                            .isCatalogSubscribedEntry(
                                CatalogSubscriptionKind
                                    .AUTHOR,
                                app.author,
                            )
                        val nowOn = state
                            .toggleCatalogSubscriptionEntry(
                                CatalogSubscriptionKind
                                    .AUTHOR,
                                app.author,
                            )
                        detailSubFeedback =
                            detailAuthorSubFeedbackText(
                                app.author, nowOn,
                                wasOn,
                            )
                        hapticsTickEntry()
                    },
                    label = { AppPlainTextEntry("关注作者") }, border = appFilterChipBorderEntry(true, state.isCatalogSubscribedEntry(
                        CatalogSubscriptionKind.AUTHOR, app.author,
                    ))
                )
                // detail-category-subscribe
                // (v10.471.0): same category
                // subscription as the
                // category page chip, same
                // store and wording; the
                // app always has a real
                // category, never the
                // pseudo-category.
                val detailCatSubscribed =
                    state.isCatalogSubscribedEntry(
                        CatalogSubscriptionKind.CATEGORY,
                        app.category,
                    )
                AppFilterChipEntry(
                    selected = detailCatSubscribed,
                    onClick = {
                        val nowOn = state
                            .toggleCatalogSubscriptionEntry(
                                CatalogSubscriptionKind
                                    .CATEGORY,
                                app.category,
                            )
                        detailCatSubFeedback =
                            categorySubscribeFeedbackText(
                                app.category, nowOn,
                                detailCatSubscribed,
                            )
                        hapticsTickEntry()
                    },
                    label = {
                        AppPlainTextEntry(
                            categorySubscribeChipText(
                                detailCatSubscribed,
                            )
                        )
                    }, border = appFilterChipBorderEntry(
                        true, detailCatSubscribed,
                    )
                )
                AppFilterChipEntry(
                    selected = false,
                    onClick = {
                        showShareCard = true
                        hapticsTickEntry()
                    },
                    label = { AppPlainTextEntry("分享卡片") }, border = appFilterChipBorderEntry(true, false)
                )
                // detail-pin-shortcut
                // (v10.444.0): one-shot
                // action chip, never a
                // selected toggle; the
                // launcher confirms the
                // placement, feedback
                // below says what really
                // happened.
                AppFilterChipEntry(
                    selected = false,
                    onClick = {
                        detailPinFeedback =
                            detailPinShortcutFeedbackText(
                                app.name,
                                requestPinAppShortcut(
                                    detailContext,
                                    app,
                                ),
                            )
                        hapticsTickEntry()
                    },
                    label = { AppPlainTextEntry("固定到桌面") }, border = appFilterChipBorderEntry(true, false)
                )
                // detail-print (v10.528.0):
                // one-shot action chip like
                // share-card and pin above,
                // never a selected toggle;
                // busy disables it so a
                // double tap cannot queue
                // two print previews, and
                // the feedback below says
                // what really happened.
                AppFilterChipEntry(
                    selected = false,
                    enabled = !detailPrintBusy,
                    onClick = {
                        detailPrintFeedback =
                            detailPrintFeedbackText(0)
                        detailPrintBusy = true
                        startDetailPrint(
                            detailContext,
                            app,
                        ) { event ->
                            detailPrintBusy = false
                            detailPrintFeedback =
                                detailPrintFeedbackText(
                                    event
                                )
                        }
                        hapticsTickEntry()
                    },
                    label = {
                        AppPlainTextEntry(
                            detailPrintChipText(
                                detailPrintBusy
                            )
                        )
                    }, border = appFilterChipBorderEntry(true, false)
                )
                // qr-code (v10.529.0):
                // one-shot action chip like
                // share-card, pin and print
                // above; encodes the same
                // official link the share
                // card carries, external
                // apps included (the scan
                // lands on the official
                // page). No recorded link
                // says so in place instead
                // of showing a fake code.
                AppFilterChipEntry(
                    selected = false,
                    onClick = {
                        detailQrFeedback = null
                        if (AppShareCards
                                .officialUrl(app) ==
                            null
                        ) {
                            detailQrFeedback =
                                qrCodeNoLinkText(
                                    app.name
                                )
                        } else {
                            showDetailQr = true
                        }
                        hapticsTickEntry()
                    },
                    label = {
                        AppPlainTextEntry("二维码")
                    }, border = appFilterChipBorderEntry(true, false)
                )
            }
            if (detailPinFeedback != null) {
                SpacerH8Entry()
                AppBodyTextEntry(
                    detailPinFeedback ?: "",
                    color = appPrimaryColorEntry()
                )
            }
            if (detailPrintFeedback != null) {
                SpacerH8Entry()
                AppBodyTextEntry(
                    detailPrintFeedback ?: "",
                    color = appPrimaryColorEntry()
                )
            }
            if (detailQrFeedback != null) {
                SpacerH8Entry()
                AppBodyTextEntry(
                    detailQrFeedback ?: "",
                    color = appPrimaryColorEntry()
                )
            }
            if (detailCatSubFeedback != null) {
                SpacerH8Entry()
                AppBodyTextEntry(
                    detailCatSubFeedback ?: "",
                    color = appPrimaryColorEntry()
                )
            }
            if (detailSubFeedback != null) {
                SpacerH8Entry()
                AppBodyTextEntry(
                    detailSubFeedback ?: "",
                    color = appPrimaryColorEntry()
                )
            }
            if (detailCompareFeedback != null) {
                SpacerH8Entry()
                AppBodyTextEntry(
                    detailCompareFeedback ?: "",
                    color = appPrimaryColorEntry()
                )
            }
            if (showShareCard) {
                ShareCardDialog(state, app) { showShareCard = false }
            }
            if (showDetailQr) {
                val qrLink =
                    AppShareCards.officialUrl(app)
                if (qrLink != null) {
                    QrCodeDialog(
                        title = "扫码打开官方页",
                        content = qrLink,
                        caption = qrCodeDetailCaption(
                            app.name,
                            app.isExternal,
                        ),
                        copyLabel = "复制链接",
                        isLink = true,
                        fileName = "tuxunopen-qr-" +
                            app.id + ".png",
                        tooLongText = "这个链接太长，" +
                            "二维码生成不了。" +
                            "改用下面的复制链接" +
                            "发给朋友。",
                        onDismiss = {
                            showDetailQr = false
                        },
                    )
                }
            }

            // Source & license in plain words; technical details expandable.
            AppCardEntry(
                modifier = SharedFillMaxWidth,
                shape = appExtraLargeShapeEntry(),
                containerColor = appSurfaceContainerColorEntry(),
            ) {
                AppColumnPadding18 {
                    AppCenterRowEntry() {
                        AppIconEntry(
                            IconVerifiedUser,
                            tint = appPrimaryColorEntry()
                        )
                        SpacerW8Entry()
                        AppHeadlineBoldTextEntry(
                            "信息"
                        )
                    }
                    SpacerH4Entry()
                    HelpRowEntry(
                        label = "开源许可证",
                        value = app.licenseName +
                            if (app.license.isNotBlankEntry()) "（${app.license}）" else "",
                        helpTitle = app.licenseName,
                        helpBody = licenseExplanationEntry(app.license)
                    )
                    if (app.stars != null) {
                        HelpRowEntry(
                            label = "星标",
                            value = "★ ${formatStarsEntry(app.stars)}" +
                                (app.forks?.letEntry { " · 被复制 ${formatStarsEntry(it)} 次" } ?: ""),
                            helpTitle = "星标是什么？",
                            helpBody = "星标就是 GitHub 上的点赞收藏：多少人给这个项目点过星。" +
                                "星越多，通常说明用的人越多、越受认可；" +
                                "但星多不等于绝对安全，所以商店还会核对来源、许可证和安装包。"
                        )
                    }
                    HelpRowEntry(
                        label = "官方来源",
                        value = app.sourceLabel,
                        helpTitle = "什么是官方来源？",
                        helpBody = "GitHub 是全球最大的开源代码托管平台，作者在那里发布源代码和安装包；" +
                            "F-Droid 是专门收录开源安卓 App 的官方仓库。" +
                            "本店只从作者自己的官方渠道拿包，不从第三方网站转存，" +
                            "这样能保证包没被别人动过手脚。"
                    )
                    // detail-link-health (v10.344.0):
                    // catalog link-check flags were
                    // never shown; say them in plain
                    // words before download is tapped.
                    // No flags, no row.
                    if (app.healthFlags.isNotEmptyEntry()) {
                        HelpRowEntry(
                            label = "链接状态",
                            value = detailLinkHealthText(
                                app.healthFlags
                            ),
                            helpTitle = "链接状态是什么？",
                            helpBody = "商店每天检查目录时会"
                                + "顺手看一遍每个 App 的链接，"
                                + "这行就是上次检查发现的问题。"
                                + "现在可能已经恢复了，所以下载"
                                + "按钮照旧能点：店内 App 还是"
                                + "从官方链接下，外链还是去官方"
                                + "页。要是真下不成，下载队列里"
                                + "会写清原因。"
                        )
                    }
                    // detail-download-history
                    // (v10.348.0): your own
                    // download record for this
                    // app, same list as the
                    // records page. No record,
                    // no row.
                    val downloadHistoryText =
                        rememberEntry(app.id, download) {
                            detailDownloadHistoryText(
                                DownloadRecords
                                    .listDownloadRecordsEntry(
                                        detailContext
                                    ),
                                app.id,
                            )
                        }
                    if (downloadHistoryText != null) {
                        HelpRowEntry(
                            label = "你下过这个",
                            value = downloadHistoryText,
                            helpTitle = "「你下过这个」是什么？",
                            helpBody = "这是你在这台手机上用本店下载这个 App 的记录，写的是最近一次的时间、版本和下成没下成。"
                                + "下载记录只留最近 200 条，清过记录、或者下得太早被挤掉的，就不在里面了，所以没有这一行也不代表你从没下过。"
                                + "想看全部，去「我的 → 下载记录」。"
                        )
                    }
                    // detail-installed-times
                    // (v10.380.0): system install
                    // record for this app on this
                    // phone. Not installed, or no
                    // times recorded, no row --
                    // never a made-up date.
                    val installedTimesText =
                        installed?.letEntry {
                            detailInstalledTimesText(
                                it.firstInstallMillis,
                                it.lastUpdateMillis,
                            )
                        }
                    if (installedTimesText != null) {
                        HelpRowEntry(
                            label = "装在你手机上",
                            value = installedTimesText,
                            helpTitle =
                                "「装在你手机上」是什么？",
                            helpBody =
                                detailInstalledTimesHelpText()
                        )
                    }
                    // detail-update-size
                    // (v10.392.0): pending
                    // in-store update only,
                    // same gate as the
                    // permission diff
                    // (in-store + hasUpdate +
                    // not ignored; external
                    // never counted). Either
                    // size unrecorded, no row
                    // -- never a made-up diff.
                    val updateSizeText =
                        if (installed != null &&
                            !app.isExternal &&
                            app.id !in
                                state.ignoredUpdates &&
                            hasUpdateEntry(
                                app, installed
                            )
                        ) {
                            detailUpdateSizeText(
                                installed.apkBytes,
                                app.apkSize,
                            )
                        } else {
                            null
                        }
                    if (updateSizeText != null) {
                        HelpRowEntry(
                            label = "新版包大小",
                            value = updateSizeText,
                            helpTitle =
                                "「新版包大小」是什么？",
                            helpBody =
                                detailUpdateSizeHelpText()
                        )
                    }
                    // detail-update-verdict
                    // (v10.402.0): installed only;
                    // the basis behind the update
                    // verdict, same hasUpdate road
                    // as the updates page. Not
                    // installed, no row.
                    if (installed != null) {
                        HelpRowEntry(
                            label = "更新怎么判",
                            value =
                                detailUpdateVerdictText(
                                    app.versionCode,
                                    installed.versionCode,
                                    app.version,
                                    installed.versionName,
                                    hasUpdateEntry(
                                        app, installed
                                    ),
                                    app.id in
                                        state.ignoredUpdates,
                                ),
                            helpTitle =
                                "「更新怎么判」是什么？",
                            helpBody =
                                detailUpdateVerdictHelpText()
                        )
                    }
                    // detail-category-size
                    // (v10.405.0): where this
                    // package size stands in
                    // its category; external
                    // or unsized, no row.
                    val categorySizeText =
                        rememberEntry(app, state.apps) {
                            detailCategorySizeText(
                                app, state.apps
                            )
                        }
                    if (categorySizeText != null) {
                        HelpRowEntry(
                            label = "同分类里算大算小",
                            value = categorySizeText,
                            helpTitle =
                                "「同分类里算大算小」是什么？",
                            helpBody =
                                detailCategorySizeHelpText()
                        )
                    }
                    // detail-completeness
                    // (v10.406.0): how complete
                    // the catalog record is and
                    // what is still missing;
                    // unscored, no row.
                    val completenessText =
                        detailCompletenessText(app)
                    if (completenessText != null) {
                        HelpRowEntry(
                            label = "资料完整度",
                            value = completenessText,
                            helpTitle =
                                "「资料完整度」是什么？",
                            helpBody =
                                detailCompletenessHelpText()
                        )
                    }
                    SpacerH6Entry()
                    val linkContext =
                        appContextEntry()
                    val linkClipboard = androidx.compose.ui.platform
                        .LocalClipboardManager.current
                    AppFlowRowSpaced8 {
                        val repoUrl = app.sourceRepo
                            ?.letEntry { "https://github.com/$it" }
                        if (repoUrl != null) {
                            AppAssistChipEntry(
                                onClick = {
                                    linkContext.safeOpenUrlEntry(repoUrl)
                                },
                                label = { AppPlainTextEntry("官方仓库") }
                            )
                        }
                        if (app.sourceUrl != null) {
                            AppAssistChipEntry(
                                onClick = {
                                    linkContext.safeOpenUrlEntry(app.sourceUrl)
                                },
                                label = { AppPlainTextEntry("发布页面") }
                            )
                        }
                        if (!app.isExternal && app.downloadUrl.isNotBlankEntry()) {
                            AppAssistChipEntry(
                                onClick = {
                                    linkContext.safeCopyText(
                                        linkClipboard,
                                        app.downloadUrl,
                                        "官方下载链接已复制"
                                    )
                                },
                                label = { AppPlainTextEntry("复制官方下载链接") }
                            )
                        }
                    }
                    AppTextButtonEntry( onClick = { techExpanded = !techExpanded }) {
                        AppPlainTextEntry(if (techExpanded) "收起技术细节" else "看技术细节")
                        AppIconEntry(
                            if (techExpanded) IconExpandLess
                            else IconExpandMore
                        )
                    }
                    AppFadeVisibilityEntry(techExpanded) {
                        Column {
                            InfoRowEntry("包名", app.packageName)
                            val clipboard = androidx.compose.ui.platform
                                .LocalClipboardManager.current
                            TextButton(
                                onClick = {
                                    linkContext.safeCopyText(
                                        clipboard,
                                        app.packageName,
                                        "包名已复制"
                                    )
                                },
                                shapes = appButtonShapesEntry(),
                                contentPadding = SharedButtonContentPadding,
                                colors = appTextButtonColorsEntry(),
                            ) { AppPlainTextEntry("复制包名") }
                            // External apps have no in-store file
                            // (v4.1.0): a blank 下载文件 row and an
                            // install-time 校验值 note only mislead.
                            if (!app.isExternal &&
                                app.apkName.isNotBlankEntry()
                            ) {
                                InfoRowEntry("下载文件", app.apkName)
                                InfoRowEntry(
                                    "校验值",
                                    app.digest
                                        ?: "官方没提供，安装前核对包名与签名"
                                )
                                // detail-copy-digest-cert
                                // (v10.383.0): one-tap
                                // copy for the digest,
                                // same road as package
                                // name. No digest from
                                // the source, no button
                                // (the note above is not
                                // worth copying).
                                val digestText = app.digest
                                if (digestText != null) {
                                    TextButton(
                                        onClick = {
                                            linkContext.safeCopyText(
                                                clipboard,
                                                digestText,
                                                detailDigestCopiedText()
                                            )
                                        },
                                        shapes = appButtonShapesEntry(),
                                        contentPadding = SharedButtonContentPadding,
                                        colors = appTextButtonColorsEntry(),
                                    ) {
                                        AppPlainTextEntry(
                                            detailCopyDigestText()
                                        )
                                    }
                                }
                            }
                            val certText = installed?.certSha256
                            if (certText != null) {
                                InfoRowEntry("已装版签名指纹", certText)
                                // detail-copy-digest-cert
                                // (v10.383.0): same
                                // one-tap copy for the
                                // installed cert
                                // fingerprint.
                                TextButton(
                                    onClick = {
                                        linkContext.safeCopyText(
                                            clipboard,
                                            certText,
                                            detailCertCopiedText()
                                        )
                                    },
                                    shapes = appButtonShapesEntry(),
                                    contentPadding = SharedButtonContentPadding,
                                    colors = appTextButtonColorsEntry(),
                                ) {
                                    AppPlainTextEntry(
                                        detailCopyCertText()
                                    )
                                }
                            }
                        }
                    }
                }
            }
            // detail-permission-unknown
            // (v10.403.0): not installed and the
            // catalog has no permission list yet
            // used to hide this whole section;
            // empty means not collected, never
            // "asks for nothing", so say so.
            SectionTitleEntry(
                detailPermissionTitleText(
                    (installed?.permissions
                        ?: app.permissions).sizeEntry(),
                    installed == null &&
                        app.permissions.sizeEntry() == 0,
                )
            )
            GroupCard {
                AppColumnPadding18 {
                    // detail-permission-diff
                    // (v10.346.0): pending
                    // in-store update only
                    // (updates-tab road:
                    // in-store + hasUpdate +
                    // not ignored; external
                    // never counted). Catalog
                    // permissions empty means
                    // not collected, never
                    // "asks for nothing", so
                    // no line then. Plain
                    // names from the same
                    // grouping as the rows
                    // below, deduped; counts
                    // and names one list.
                    if (installed != null &&
                        !app.isExternal &&
                        app.permissions.isNotEmptyEntry() &&
                        app.id !in state.ignoredUpdates &&
                        hasUpdateEntry(app, installed)
                    ) {
                        val permDiffText =
                            rememberEntry(
                                app.permissions,
                                installed.permissions,
                            ) {
                                val addedRaw =
                                    arrayListEntry<String>()
                                for (name in
                                    app.permissions) {
                                    if (name !in
                                        installed.permissions
                                    ) {
                                        addedRaw
                                            .addEntry(name)
                                    }
                                }
                                val removedRaw =
                                    arrayListEntry<String>()
                                for (name in
                                    installed.permissions) {
                                    if (name !in
                                        app.permissions
                                    ) {
                                        removedRaw
                                            .addEntry(name)
                                    }
                                }
                                val addedNames =
                                    arrayListEntry<String>()
                                for (group in
                                    groupPermissionsEntry(
                                        addedRaw
                                    )) {
                                    for (item in
                                        group.items) {
                                        if (item !in
                                            addedNames
                                        ) {
                                            addedNames
                                                .addEntry(item)
                                        }
                                    }
                                }
                                val removedNames =
                                    arrayListEntry<String>()
                                for (group in
                                    groupPermissionsEntry(
                                        removedRaw
                                    )) {
                                    for (item in
                                        group.items) {
                                        if (item !in
                                            removedNames
                                        ) {
                                            removedNames
                                                .addEntry(item)
                                        }
                                    }
                                }
                                detailPermissionDiffText(
                                    addedNames,
                                    removedNames,
                                )
                            }
                        AppBodySemiBoldTextEntry(
                            permDiffText
                        )
                        SpacerH6Entry()
                    }
                    if (installed != null &&
                        installed.permissions.isNotEmptyEntry()
                    ) {
                        val installedGroups = rememberEntry(
                            installed.permissions,
                        ) {
                            // Perf (v10.25.0): re-entry
                            // cache; same groups.
                            permissionGroupsCachedEntry(
                                installed.permissions
                            )
                        }
                        PermissionWatchSummary(installedGroups)
                        for (group in installedGroups) {
                            PermissionGroupRow(group)
                        }
                    } else if (installed != null) {
                        AppBodyTextEntry(
                            "已装版本没有声明任何权限。"
                        )
                    } else if (
                        app.permissions.sizeEntry() == 0
                    ) {
                        AppBodyTextEntry(
                            detailPermissionUnknownText()
                        )
                    } else {
                        val catalogGroups = rememberEntry(
                            app.permissions,
                        ) {
                            // Perf (v10.25.0): re-entry
                            // cache; same groups.
                            permissionGroupsCachedEntry(
                                app.permissions
                            )
                        }
                        PermissionWatchSummary(catalogGroups)
                        for (group in catalogGroups) {
                            PermissionGroupRow(group)
                        }
                    }
                }
            }
            // third-party-components
            // (v10.549.0): which known
            // analytics / ads / crash /
            // push SDKs the installed copy
            // declares, read locally from
            // its component list. Counts
            // and rows come from this one
            // scan; each SDK sits in one
            // category only.
            if (installed != null) {
                SectionTitleEntry("第三方组件")
                GroupCard {
                    AppColumnPadding18 {
                        val scan = thirdPartyScan
                        if (!thirdPartyScanDone) {
                            AppBodyTextEntry(
                                "正在查已装版的组件清单…"
                            )
                        } else if (scan == null) {
                            AppBodyTextEntry(
                                "查不了：读不到这个应用在系统里声明的组件清单（可能刚被卸载）。这不代表它没有第三方组件。"
                            )
                        } else if (
                            scan.hits.sizeEntry() == 0
                        ) {
                            AppBodySemiBoldTextEntry(
                                "没发现已知的第三方组件"
                            )
                            SpacerH6Entry()
                            AppBodyTextEntry(
                                "查了已装版声明的 " +
                                    scan.scanned +
                                    " 个组件（活动、服务、接收器、内容提供者），没有对上已知的统计分析、广告、崩溃上报或推送 SDK。只查了组件名：SDK 把组件藏起来或改了名就认不出，查不到不等于绝对没有。"
                            )
                        } else {
                            AppBodySemiBoldTextEntry(
                                "发现 " +
                                    scan.hits.sizeEntry() +
                                    " 个已知第三方 SDK"
                            )
                            SpacerH6Entry()
                            AppBodyTextEntry(
                                "查了已装版声明的 " +
                                    scan.scanned +
                                    " 个组件（活动、服务、接收器、内容提供者），下面这些对上了已知的统计分析、广告、崩溃上报或推送 SDK。只查了组件名，没对上的不代表没有。"
                            )
                            for (hit in scan.hits) {
                                SpacerH6Entry()
                                AppBodyTextEntry(
                                    hit.name + " · " +
                                        hit.category +
                                        " · " +
                                        hit.components +
                                        " 个组件"
                                )
                            }
                        }
                    }
                }
            }

            if (app.releaseNotes.isNotBlankEntry()) {
                SectionTitleEntry("更新说明")
                AppCardEntry(
                    modifier = SharedFillMaxWidth,
                    shape = appExtraLargeShapeEntry(),
                    containerColor = appSurfaceContainerLowColorEntry(),
                ) {
                    // Long notes fold (v4.2.0): up to ~1500 chars
                    // used to stretch the whole detail page.
                    val notes = rememberEntry(app.releaseNotes) {
                        // Perf (v10.25.0): re-entry
                        // cache; same cleaned text.
                        cleanNotesCached(app.releaseNotes)
                    }
                    // release-notes-styled
                    // (v10.553.0): the card shows
                    // the author's own headings,
                    // bold and links; the plain
                    // notes above still drive
                    // read-aloud and the 600-char
                    // fold threshold.
                    val styledNotes =
                        rememberStyledReleaseNotesEntry(
                            app.releaseNotes
                        )
                    var notesExpanded by rememberFalseStateEntry(app.id)
                    AppColumnPadding18 {
                        ReadAloudRow(
                            kind = 1,
                            phase = if (readAloudKind == 1) {
                                readAloudPhase
                            } else {
                                0
                            },
                            enabled = readAloudPhase != 1 ||
                                readAloudKind == 1,
                            feedback = if (
                                readAloudFeedbackKind == 1
                            ) {
                                readAloudFeedback
                            } else {
                                null
                            },
                        ) {
                            toggleReadAloud(1, notes)
                        }
                        if (notes.lengthEntry() > 600) {
                            AppTextButtonEntry(
                                onClick = {
                                    notesExpanded = !notesExpanded
                                    hapticsTickEntry()
                                },
                            ) {
                                AppPlainTextEntry(
                                    if (notesExpanded) {
                                        "收起更新说明"
                                    } else {
                                        "展开全文"
                                    }
                                )
                                AppIconEntry(
                                    if (notesExpanded) {
                                        IconExpandLess
                                    } else {
                                        IconExpandMore
                                    }
                                )
                            }
                        }
                        AppSelectableTextEntry {
                            AppBodyTextEntry(
                                text = if (notesExpanded ||
                                    notes.lengthEntry() <= 600
                                ) {
                                    styledNotes
                                } else {
                                    styledNotesCutEntry(
                                        styledNotes, 600,
                                    )
                                }
                            )
                        }
                        if (notes.lengthEntry() > 600) {
                            AppTextButtonEntry(
                                onClick = {
                                    notesExpanded = !notesExpanded
                                    hapticsTickEntry()
                                },
                            ) {
                                AppPlainTextEntry(
                                    if (notesExpanded) {
                                        "收起更新说明"
                                    } else {
                                        "展开全文"
                                    }
                                )
                                AppIconEntry(
                                    if (notesExpanded) {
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

            // Version history (v3.7.0 slim): current version/size/date
            // already live in the info card above, so this section only
            // appears when the catalog really has older entries, and
            // lists just those plus one official releases button.
            // History dedupe (v4.2.0): for most apps the first
            // history entry IS the current version, already
            // shown in the info chips and release notes above.
            // Perf (v6.59.0): older versions and their
            // notes were two passes in two remembers;
            // collect both in one pass. Same rows, same
            // notes, same order.
            val historyPair = rememberEntry(
                app.history, app.versionName, app.releaseNotes,
            ) {
                // Perf (v10.25.0): re-entry cache
                // keyed by history identity plus
                // version/notes; same rows/notes.
                historyPairCached(app) ?: runEntry {
                val current = app.versionName.trimEntry()
                    .removePrefixEntry('v').removePrefixEntry('V')
                val older =
                    ArrayList<com.tuxunopen.android.data
                        .HistoryEntry>(app.history.sizeEntry())
                val notes = arrayListEntry<String>(app.history.sizeEntry())
                for (entry in app.history) {
                    if (entry.version.trimEntry().removePrefixEntry('v')
                            .removePrefixEntry('V') == current
                    ) continue
                    older.addEntry(entry)
                    notes.addEntry(
                        if (entry.notes.isBlankEntry() ||
                            app.releaseNotes.containsEntry(
                                entry.notes.takeEntry(80)
                            )
                        ) {
                            ""
                        } else {
                            // history-note-expand
                            // (v10.449.0): keep the
                            // full note; the row
                            // shows the same
                            // 300-char cut as
                            // before until expanded.
                            // release-notes-styled
                            // (v10.553.0): keep it
                            // raw so the row can
                            // show the author's
                            // headings and links;
                            // the styled plain text
                            // is the cleaned text
                            // this list held before.
                            entry.notes
                        }
                    )
                }
                val built = older to notes
                historyPairStore(app, built)
                built
                }
            }
            val olderHistory = historyPair.firstEntry()
            if (olderHistory.isNotEmptyEntry()) {
                val historyNotes = historyPair.secondEntry()
                SectionTitleEntry(
                    "版本历史 · " +
                        olderHistory.sizeEntry() + " 条" +
                        if (state.catalogState?.catalog?.historyDepth == 3) {
                            "（离线目录只留最近 3 条，联网刷新后看完整历史）"
                        } else {
                            ""
                        }
                )
                val historyContext =
                    appContextEntry()
                GroupCard {
                    AppColumnPadding18 {
                        // detail-history-installed
                        // (v10.432.0): mark where the
                        // installed version sits in
                        // this same list; -2 (not
                        // installed, blank, or
                        // already catalog version)
                        // shows nothing, card
                        // unchanged.
                        val installedMatchIndex =
                            rememberEntry(
                                installed?.versionName,
                                app.versionName,
                                olderHistory,
                            ) {
                                historyInstalledMatchIndex(
                                    installed?.versionName,
                                    app.versionName,
                                    olderHistory,
                                )
                            }
                        val installedVersionName =
                            installed?.versionName
                        if (installedMatchIndex != -2 &&
                            installedVersionName != null
                        ) {
                            AppBodySemiBoldTextEntry(
                                historyInstalledText(
                                    installedVersionName,
                                    installedMatchIndex,
                                    historyExpanded,
                                )
                            )
                            SpacerH10Entry()
                        }
                        // detail-history-cadence
                        // (v10.400.0): rhythm summary
                        // from the same dates the rows
                        // below show; null (fewer than
                        // two dated releases) shows
                        // nothing, card unchanged.
                        val cadenceText = rememberEntry(
                            app.publishedAt, olderHistory,
                            state.catalogState?.catalog
                                ?.historyDepth,
                        ) {
                            historyCadenceText(
                                app.publishedAt,
                                olderHistory,
                                state.catalogState?.catalog
                                    ?.historyDepth == 3,
                            )
                        }
                        if (cadenceText != null) {
                            AppBodySemiBoldTextEntry(
                                cadenceText
                            )
                            SpacerH10Entry()
                        }
                        // detail-history-size-trend
                        // (v10.414.0): size trend
                        // from the same sizes the
                        // rows below show; null
                        // (no current size or no
                        // dated sized baseline)
                        // shows nothing.
                        val sizeTrendText =
                            rememberEntry(
                                app.apkSize,
                                olderHistory,
                                state.catalogState
                                    ?.catalog
                                    ?.historyDepth,
                            ) {
                                historySizeTrendText(
                                    app.apkSize,
                                    olderHistory,
                                    state.catalogState
                                        ?.catalog
                                        ?.historyDepth == 3,
                                )
                            }
                        if (sizeTrendText != null) {
                            AppBodySemiBoldTextEntry(
                                sizeTrendText
                            )
                            SpacerH10Entry()
                        }
                        if (olderHistory.sizeEntry() > 3) {
                            AppTextButtonEntry(
                                onClick = {
                                    historyExpanded =
                                        !historyExpanded
                                    hapticsTickEntry()
                                },
                            ) {
                                AppIconEntry(
                                    if (historyExpanded) {
                                        IconExpandLess
                                    } else {
                                        IconExpandMore
                                    },
                                    modifier = SharedSize18
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    if (historyExpanded) {
                                        "收起，只看最近三条"
                                    } else {
                                        "展开全部 " +
                                            olderHistory.sizeEntry() + " 条"
                                    }
                                )
                            }
                        }
                        // Slim (v4.9.0): default the three
                        // newest older entries; the rest sit
                        // behind one expand toggle instead of
                        // burying the detail body.
                        val shownHistory = if (historyExpanded) {
                            olderHistory
                        } else {
                            // Perf (v10.32.0): first-three
                            // cache keyed by the history
                            // list identity; same rows.
                            detailShownHistoryCached(
                                olderHistory
                            )
                        }
                        for (index in
                            shownHistory.indicesEntry()) {
                            val entry =
                                shownHistory[index]
                            if (index > 0) {
                                SpacerH10Entry()
                            }
                            AppTextEntry(
                                entry.version + " · " +
                                    formatDateEntry(entry.publishedAt) +
                                    if (entry.apkSize > 0) {
                                        " · ${formatSizeEntry(entry.apkSize)}"
                                    } else {
                                        ""
                                    } +
                                    if (index ==
                                        installedMatchIndex
                                    ) {
                                        " · 你装的是这一版"
                                    } else {
                                        ""
                                    },
                                style = sharedTextStyleEntry(1, SharedFontWeightMedium)
                            )
                            if (historyNotes[index].isNotBlankEntry()) {
                                // history-note-expand
                                // (v10.449.0): long
                                // notes show the same
                                // 300-char cut as
                                // before, with a
                                // button to read the
                                // rest in place.
                                val historyNote =
                                    historyNotes[index]
                                val styledHistoryNote =
                                    rememberStyledReleaseNotesEntry(
                                        historyNote
                                    )
                                val historyNoteLong =
                                    styledHistoryNote.length > 300
                                val historyNoteKey =
                                    app.id + "|" +
                                        entry.version + "|" +
                                        index.toStringEntry()
                                val historyNoteOpen =
                                    historyNoteLong &&
                                        historyNoteExpandedKey ==
                                            historyNoteKey
                                AppSelectableTextEntry {
                                    AppSmallTextEntry(
                                        if (historyNoteLong &&
                                            !historyNoteOpen
                                        ) {
                                            styledNotesCutEntry(
                                                styledHistoryNote,
                                                300,
                                            )
                                        } else {
                                            styledHistoryNote
                                        },
                                        color = appOnSurfaceVariantColorEntry()
                                    )
                                }
                                if (historyNoteLong) {
                                    AppTextButtonEntry(
                                        onClick = {
                                            historyNoteExpandedKey =
                                                if (historyNoteOpen) {
                                                    ""
                                                } else {
                                                    historyNoteKey
                                                }
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppPlainTextEntry(
                                            historyNoteExpandButtonText(
                                                historyNoteOpen
                                            )
                                        )
                                        AppIconEntry(
                                            if (historyNoteOpen) {
                                                IconExpandLess
                                            } else {
                                                IconExpandMore
                                            },
                                            modifier = SharedSize18
                                        )
                                    }
                                }
                            }
                        }
                        if (olderHistory.sizeEntry() > 3) {
                            AppTextButtonEntry(
                                onClick = {
                                    historyExpanded =
                                        !historyExpanded
                                },
                            ) {
                                AppIconEntry(
                                    if (historyExpanded) {
                                        IconExpandLess
                                    } else {
                                        IconExpandMore
                                    },
                                    modifier = SharedSize18
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    if (historyExpanded) {
                                        "收起，只看最近三条"
                                    } else {
                                        "展开全部 " +
                                            olderHistory.sizeEntry() + " 条"
                                    }
                                )
                            }
                        }
                        val releasesUrl = app.sourceRepo
                            ?.letEntry { "https://github.com/$it/releases" }
                            ?: app.sourceUrl
                        if (releasesUrl != null) {
                            SpacerH6Entry()
                            AppTextButtonEntry(
                                onClick = {
                                    historyContext
                                        .safeOpenUrlEntry(releasesUrl)
                                },
                            ) {
                                AppIconEntry(
                                    IconOpenInNew,
                                    modifier = SharedSize18
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    if (app.sourceRepo != null) {
                                        "查看官方发布页"
                                    } else {
                                        "查看官方页面"
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Slim (v6.6.0): same-author and related used to
            // be two remembers each scanning the catalog,
            // related chaining filter+map+filter and
            // recomputing this app's license family per
            // candidate. One remembered pass now splits
            // both; scoring, order and the 4-row caps
            // (v4.4.0) are unchanged.
            val detailRelated = rememberEntry(state.apps, app.id) {
                DetailRelatedCache.get(
                    state.apps, app.id,
                ) ?: runEntry {
                val authorBlank = app.author.isBlankEntry()
                val appFamily = licenseFamilyEntry(app.license)
                val sameAuthor = mutableListOfEntry<CatalogApp>()
                // Slim (v6.89.0): only the top 4 related
                // rows ever show; bounded insertion keeps
                // just those instead of collecting every
                // hit and full-sorting. Strict comparison
                // keeps the stable-sort tie order (catalog
                // order), as on the home sections.
                // related-pool-honest
                // (v10.496.0): pool holds
                // the top twenty-four and
                // the same scan counts every
                // match, so the title can
                // state the real total
                // instead of the capped pool.
                val scored = arrayListEntry<Pair<CatalogApp, Int>>(24)
                var relatedMatched = 0
                // Perf (v6.89.0): license family cached per
                // license string within this pass; the
                // catalog has few distinct licenses.
                val familyCache = hashMapEntry<String, String>(64)
                for (rel in state.apps) {
                    if (rel.id == app.id) continue
                    if (!authorBlank &&
                        rel.author == app.author
                    ) {
                        sameAuthor.addEntry(rel)
                        continue
                    }
                    var score = 0
                    if (rel.category == app.category) {
                        score += 3
                    }
                    if (rel.license.isNotBlankEntry() &&
                        rel.license.equalsIgnoreCaseEntry(
                            app.license, ignoreCase = true
                        )
                    ) {
                        score += 2
                    } else if (
                        familyCache.getOrPutEntry(rel.license) {
                            licenseFamilyEntry(rel.license)
                        } == appFamily &&
                        app.license.isNotBlankEntry()
                    ) {
                        score += 1
                    }
                    if (app.apkSize > 0 && rel.apkSize > 0) {
                        val ratio = maxEntry(app.apkSize, rel.apkSize)
                            .toDoubleEntry() /
                            minEntry(app.apkSize, rel.apkSize)
                        when {
                            ratio <= 1.5 -> {
                                score += 2
                            }
                            ratio <= 3.0 -> {
                                score += 1
                            }
                        }
                    }
                    if (score > 0) {
                        relatedMatched++
                        var pos = scored.sizeEntry()
                        while (pos > 0) {
                            val prev = scored[pos - 1]
                            val better = score > prev.secondEntry() ||
                                (score == prev.secondEntry() &&
                                    (rel.quality >
                                        prev.firstEntry().quality ||
                                        (rel.quality ==
                                            prev.firstEntry().quality &&
                                            (rel.stars ?: 0L) >
                                            (prev.firstEntry().stars
                                                ?: 0L))))
                            if (!better) break
                            pos--
                        }
                        if (pos < 24) {
                            scored.addEntry(pos, rel to score)
                            if (scored.sizeEntry() > 24) {
                                scored.removeAtEntry(
                                    scored.lastIndexEntry()
                                )
                            }
                        }
                    }
                }
                Triple(
                    sameAuthor, scored, relatedMatched
                ).alsoEntry { built ->
                    DetailRelatedCache.put(
                        state.apps, app.id, built
                    )
                }
                }
            }
            val sameAuthor = detailRelated.first
            // same-author-download-missing
            // (v10.353.0): one pass, buckets
            // mutually exclusive and summing
            // to the shelf total.
            val sameAuthorMissing =
                arrayListEntry<CatalogApp>()
            var sameAuthorInstalled = 0
            var sameAuthorExternal = 0
            var sameAuthorBusy = 0
            var sameAuthorMissingBytes = 0L
            for (rel in sameAuthor) {
                val relDownload =
                    state.downloads[rel.id]
                if (state.installedEntry(rel) != null) {
                    sameAuthorInstalled++
                } else if (rel.isExternal) {
                    sameAuthorExternal++
                } else if (relDownload == null ||
                    relDownload ==
                        DownloadState.Idle ||
                    relDownload is
                        DownloadState.Failed
                ) {
                    sameAuthorMissing.addEntry(rel)
                    if (rel.apkSize > 0) {
                        sameAuthorMissingBytes +=
                            rel.apkSize
                    }
                } else {
                    sameAuthorBusy++
                }
            }
            if (sameAuthor.isNotEmptyEntry()) {
                SectionTitleEntry(
                    "同一作者 · " +
                        sameAuthor.sizeEntry() + " 个"
                )
                GroupCard {
                    Column {
                        val shownSameAuthor =
                            if (sameAuthorExpanded) {
                                sameAuthor
                            } else {
                                sameAuthor.takeEntry(4)
                            }
                        for (rel in shownSameAuthor) {
                            // row-favorite-rest
                            // (v10.517.0): same
                            // heart as home rows.
                            AppRowEntry(
                                app = rel,
                                favorite = rel.id in state.favorites,
                                compareSelected = rel.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(rel) },
                                onToggleFavorite = { state.toggleFavoriteEntry(rel) },
                                installed = state.installedEntry(rel),
                                download = state.downloads[rel.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(rel) },
                                onDownload = { state.downloadEntry(rel) },
                                onInstall = { state.installEntry(rel) },
                                onOpen = { state.openEntry(rel) },
                                onCancel = { state.cancelDownloadEntry(rel) }
                            )
                        }
                    }
                }
            }
            if (sameAuthorMissing.isNotEmptyEntry()) {
                AppButtonEntry(
                    onClick = {
                        showSameAuthorDownloadConfirm =
                            true
                        hapticsTickEntry()
                    },
                ) {
                    AppIconEntry(IconDownload)
                    SpacerW8Entry()
                    AppPlainTextEntry(
                        sameAuthorDownloadButtonText(
                            sameAuthorMissing.sizeEntry()
                        )
                    )
                }
            }
            if (sameAuthorDownloadFeedback != null) {
                AppBodySemiBoldTextEntry(
                    sameAuthorDownloadFeedback ?: "",
                    color = appPrimaryColorEntry(),
                )
            }
            if (showSameAuthorDownloadConfirm) {
                AppAlertDialogEntry(
                    onDismissRequest = {
                        showSameAuthorDownloadConfirm =
                            false
                    },
                    title = {
                        AppPlainTextEntry(
                            "下载同一作者还没装的？"
                        )
                    },
                    text = {
                        AppPlainTextEntry(
                            sameAuthorDownloadConfirmText(
                                app.author,
                                sameAuthorMissing
                                    .sizeEntry(),
                                if (sameAuthorMissingBytes > 0) {
                                    formatSizeEntry(
                                        sameAuthorMissingBytes
                                    )
                                } else {
                                    ""
                                },
                                sameAuthorInstalled,
                                sameAuthorExternal,
                                sameAuthorBusy,
                            )
                        )
                    },
                    confirmButton = {
                        AppButtonEntry(
                            onClick = {
                                showSameAuthorDownloadConfirm =
                                    false
                                for (rel in
                                    sameAuthorMissing) {
                                    state.downloadEntry(rel)
                                }
                                sameAuthorDownloadFeedback =
                                    sameAuthorDownloadFeedbackText(
                                        sameAuthorMissing
                                            .sizeEntry(),
                                        app.author,
                                    )
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry("开始下载")
                        }
                    },
                    dismissButton = {
                        AppTextButtonEntry(
                            onClick = {
                                showSameAuthorDownloadConfirm =
                                    false
                            },
                        ) { AppPlainTextEntry("先不") }
                    }
                )
            }
            if (sameAuthor.sizeEntry() > 4) {
                AppTextButtonEntry(
                    onClick = {
                        sameAuthorExpanded = !sameAuthorExpanded
                        hapticsTickEntry()
                    },
                ) {
                    AppIconEntry(
                        if (sameAuthorExpanded) {
                            IconExpandLess
                        } else {
                            IconExpandMore
                        },
                        modifier = SharedSize18
                    )
                    SpacerW6Entry()
                    AppPlainTextEntry(
                        if (sameAuthorExpanded) {
                            "收起，只看前四个"
                        } else {
                            "展开全部 " +
                    sameAuthor.sizeEntry() + " 个"
                        }
                    )
                }
            }
            // Related apps: scored by same category, same
            // license and similar size (v3.4.0: no reason
            // narration under rows). Same-author apps are
            // already listed above, not repeated.
            val related = detailRelated.second
            val relatedMatched = detailRelated.third
            if (related.isNotEmptyEntry()) {
                SectionTitleEntry(
                    relatedTitleText(relatedMatched)
                )
                val relatedNote = relatedPoolNoteText(
                    relatedMatched,
                    related.sizeEntry(),
                    sameAuthor.isNotEmptyEntry(),
                )
                if (relatedNote.isNotEmptyEntry()) {
                    AppBodyTextEntry(
                        relatedNote,
                        color = appOnSurfaceVariantColorEntry()
                    )
                    SpacerH6Entry()
                }
                GroupCard {
                    Column {
                        val shownRelated =
                            if (relatedExpanded) {
                                related
                            } else {
                                related.takeEntry(4)
                            }
                        for ((rel, _) in shownRelated) {
                            // row-favorite-rest
                            // (v10.517.0): same
                            // heart as home rows.
                            AppRowEntry(
                                app = rel,
                                favorite = rel.id in state.favorites,
                                compareSelected = rel.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(rel) },
                                onToggleFavorite = { state.toggleFavoriteEntry(rel) },
                                installed = state.installedEntry(rel),
                                download = state.downloads[rel.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(rel) },
                                onDownload = { state.downloadEntry(rel) },
                                onInstall = { state.installEntry(rel) },
                                onOpen = { state.openEntry(rel) },
                                onCancel = { state.cancelDownloadEntry(rel) }
                            )
                        }
                    }
                }
            }

            if (related.sizeEntry() > 4) {
                AppTextButtonEntry(
                    onClick = {
                        relatedExpanded = !relatedExpanded
                        hapticsTickEntry()
                    },
                ) {
                    AppIconEntry(
                        if (relatedExpanded) {
                            IconExpandLess
                        } else {
                            IconExpandMore
                        },
                        modifier = SharedSize18
                    )
                    SpacerW6Entry()
                    AppPlainTextEntry(
                        relatedExpandText(
                            relatedMatched,
                            related.sizeEntry(),
                            relatedExpanded,
                        )
                    )
                }
            }
            RatingNoteCard(state, app)
            SpacerH24Entry()
        }
            }
            // detail-sticky-install (v10.272.0):
            // portrait detail keeps the main action
            // reachable at the bottom while reading
            // screenshots/intro/history; same button,
            // same state and callbacks as the hero.
            // Wide layout already pins install in the
            // left pane, so no bar there.
            if (!wide) {
                AppBoxEntry(
                    modifier = SharedFillMaxWidth
                        .backgroundEntry(
                            color =
                                appSurfaceContainerColorEntry()
                        )
                        .navigationBarsPadding()
                        .thenEntry(SharedPaddingH16V10)
                ) {
                    InstallButtonEntry(
                        app,
                        installed,
                        download,
                        onDownload = {
                            state.downloadEntry(app)
                        },
                        onInstall = {
                            state.installEntry(app)
                        },
                        onOpen = { state.openEntry(app) },
                        onCancel = {
                            state.cancelDownloadEntry(app)
                        },
                        modifier = SharedFillMaxWidth
                    )
                }
            }
            }
        }
    }
    if (showUninstallConfirm) {
        AppAlertDialogEntry(
            onDismissRequest = {
                showUninstallConfirm = false
            },
            title = {
                AppPlainTextEntry("卸载 ${app.name}？")
            },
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
                        showUninstallConfirm = false
                        val intent =
                            uninstallIntentOrNullEntry(
                                app.packageName
                            )
                        if (intent == null) {
                            toastMakeTextEntry(
                                detailContext,
                                "这个 App 记录的包名不对，" +
                                    "调不起卸载，可以去系统" +
                                    "设置里手动卸。",
                                SharedToastLengthShort,
                            ).showEntry()
                        } else {
                            detailContext
                                .safeStartActivityEntry(
                                    intent,
                                    "调不起系统卸载界面，" +
                                        "可以去系统设置里手动卸。"
                                )
                        }
                    },
                ) { AppPlainTextEntry("去卸载") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        showUninstallConfirm = false
                    },
                ) { AppPlainTextEntry("取消") }
            }
        )
    }
    // detail-favorite-tag (v10.427.0):
    // same editor as the favorites page
    // (split on comma/space, preset chips,
    // caps in the clean step); saving a
    // non-empty set on an unfavorited app
    // also favorites it like a group move,
    // clearing keeps favorite and group.
    // Feedback reads the saved tags back.
    if (showDetailTagEdit) {
        val tagWasFavorited = app.id in state.favorites
        AppAlertDialogEntry(
            onDismissRequest = {
                showDetailTagEdit = false
            },
            title = {
                AppPlainTextEntry(
                    "给「" + app.name + "」打标签"
                )
            },
            text = {
                AppColumnEntry(
                    modifier = Modifier
                        .verticalScrollWithScrollbarEntry(),
                ) {
                    AppBodyTextEntry(
                        detailTagDialogText(
                            tagWasFavorited
                        )
                    )
                    SpacerH10Entry()
                    AppOutlinedTextFieldEntry(
                        value = detailTagEditText,
                        onValueChange = {
                            detailTagEditText =
                                it.takeEntry(400)
                        },
                        placeholder = {
                            AppPlainTextEntry("常用，待试")
                        },
                        singleLine = true,
                        shape = appLargeShapeEntry(),
                        modifier = SharedFillMaxWidth
                    )
                    SpacerH8Entry()
                    AppFlowRowSpaced8 {
                        val tagParts =
                            detailTagEditText
                                .splitTagEntry()
                        for (preset in DETAIL_TAG_PRESETS) {
                            AppFilterChipEntry(
                                selected =
                                    preset in tagParts,
                                onClick = {
                                    detailTagEditText =
                                        toggleDetailTagPreset(
                                            tagParts,
                                            preset,
                                        )
                                    hapticsTickEntry()
                                },
                                label = {
                                    AppPlainTextEntry(
                                        preset
                                    )
                                },
                                border =
                                    appFilterChipBorderEntry(
                                        true,
                                        preset in tagParts,
                                    )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        state.setFavoriteTagsEntry(
                            app,
                            detailTagEditText
                                .splitTagEntry(),
                        )
                        val savedTags =
                            state.tagsOfEntry(app)
                        var autoFavorited = false
                        if (savedTags.isNotEmptyEntry() &&
                            !tagWasFavorited
                        ) {
                            state.toggleFavoriteEntry(app)
                            autoFavorited = true
                        }
                        detailTagFeedback =
                            detailTagFeedbackText(
                                savedTags,
                                autoFavorited,
                            )
                        showDetailTagEdit = false
                    },
                ) { AppPlainTextEntry("保存") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        showDetailTagEdit = false
                    },
                ) { AppPlainTextEntry("取消") }
            }
        )
    }
    // detail-favorite-group (v10.333.0): tap a
    // group to put this app into it (moveApp
    // auto-favorites and removes from any other
    // group, same road as favorites move-group
    // and 331 batch group), ungrouped keeps /
    // starts the favorite only, or create a
    // new group inline; a bad group name
    // errors in place.
    if (showDetailGroupMove) {
        val currentGroup = state.groupOfEntry(app)
        val wasFavorited = app.id in state.favorites
        AppAlertDialogEntry(
            onDismissRequest = {
                showDetailGroupMove = false
                detailGroupError = null
            },
            title = {
                AppPlainTextEntry(
                    "把「" + app.name + "」放进哪个组？"
                )
            },
            text = {
                AppColumnEntry(
                    modifier = Modifier
                        .verticalScrollWithScrollbarEntry(),
                ) {
                    AppBodyTextEntry(
                        detailGroupDialogText(
                            app.name,
                            wasFavorited,
                            currentGroup?.name,
                            state.favoriteGroups
                                .sizeEntry(),
                        )
                    )
                    SpacerH8Entry()
                    AppCenterRowEntry(
                        modifier = SharedFillMaxWidth
                            .clickableEntry(
                                role =
                                    SharedRoleRadioButton
                            ) {
                                if (wasFavorited) {
                                    state
                                        .moveFavoriteToGroupEntry(
                                            app, null
                                        )
                                } else {
                                    state
                                        .toggleFavoriteEntry(
                                            app
                                        )
                                }
                                detailGroupFeedback =
                                    detailGroupFeedbackText(
                                        app.name,
                                        null,
                                        wasFavorited,
                                        false,
                                    )
                                showDetailGroupMove =
                                    false
                                detailGroupError = null
                            }
                            .thenEntry(
                                SharedPaddingVertical6
                            ),
                    ) {
                        AppRadioButton(
                            selected = wasFavorited &&
                                currentGroup == null,
                            onClick = {
                                if (wasFavorited) {
                                    state
                                        .moveFavoriteToGroupEntry(
                                            app, null
                                        )
                                } else {
                                    state
                                        .toggleFavoriteEntry(
                                            app
                                        )
                                }
                                detailGroupFeedback =
                                    detailGroupFeedbackText(
                                        app.name,
                                        null,
                                        wasFavorited,
                                        false,
                                    )
                                showDetailGroupMove =
                                    false
                                detailGroupError = null
                            }
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry(
                            if (wasFavorited) {
                                "未分组"
                            } else {
                                "只收藏，不进组"
                            }
                        )
                    }
                    for (group in state.favoriteGroups) {
                        val isCurrent =
                            currentGroup?.id == group.id
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth
                                .clickableEntry(
                                    role =
                                        SharedRoleRadioButton
                                ) {
                                    val landed = state
                                        .moveFavoriteToGroupEntry(
                                            app, group.id
                                        )
                                    detailGroupFeedback =
                                        if (landed) {
                                            detailGroupFeedbackText(
                                                app.name,
                                                group.name,
                                                wasFavorited,
                                                isCurrent,
                                            )
                                        } else {
                                            groupMoveFullText(
                                                app.name,
                                                group.name,
                                                currentGroup?.name,
                                                wasFavorited,
                                            )
                                        }
                                    showDetailGroupMove =
                                        false
                                    detailGroupError =
                                        null
                                }
                                .thenEntry(
                                    SharedPaddingVertical6
                                ),
                        ) {
                            AppRadioButton(
                                selected = isCurrent,
                                onClick = {
                                    val landed = state
                                        .moveFavoriteToGroupEntry(
                                            app, group.id
                                        )
                                    detailGroupFeedback =
                                        if (landed) {
                                            detailGroupFeedbackText(
                                                app.name,
                                                group.name,
                                                wasFavorited,
                                                isCurrent,
                                            )
                                        } else {
                                            groupMoveFullText(
                                                app.name,
                                                group.name,
                                                currentGroup?.name,
                                                wasFavorited,
                                            )
                                        }
                                    showDetailGroupMove =
                                        false
                                    detailGroupError =
                                        null
                                }
                            )
                            SpacerW8Entry()
                            AppIconEntry(
                                IconFolder,
                                tint =
                                    appPrimaryColorEntry(),
                                modifier = SharedSize18
                            )
                            SpacerW6Entry()
                            AppPlainTextEntry(
                                detailGroupRowText(
                                    group.name,
                                    group.appIds
                                        .sizeEntry(),
                                    isCurrent,
                                )
                            )
                        }
                    }
                    SpacerH8Entry()
                    AppBodyTextEntry(
                        favoriteGroupCapText(
                            state.favoriteGroups
                                .sizeEntry()
                        ),
                        color = appOnSurfaceVariantColorEntry()
                    )
                    SpacerH8Entry()
                    AppOutlinedTextFieldEntry(
                        value = detailGroupNameText,
                        onValueChange = {
                            detailGroupNameText =
                                it.takeEntry(100)
                            detailGroupError = null
                        },
                        placeholder = {
                            AppPlainTextEntry(
                                "新分组名字，比如：常用"
                            )
                        },
                        singleLine = true,
                        shape = appLargeShapeEntry(),
                        modifier = SharedFillMaxWidth
                    )
                    AppFadeVisibilityEntry(
                        detailGroupError != null
                    ) {
                        AppBodyTextEntry(
                            detailGroupError ?: "",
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
                            val created = state
                                .createFavoriteGroupEntry(
                                    detailGroupNameText
                                )
                            state.moveFavoriteToGroupEntry(
                                app, created.id
                            )
                            detailGroupFeedback =
                                detailGroupFeedbackText(
                                    app.name,
                                    created.name,
                                    wasFavorited,
                                    false,
                                )
                            detailGroupNameText = ""
                            detailGroupError = null
                            showDetailGroupMove = false
                        } catch (
                            e: IllegalArgumentException
                        ) {
                            detailGroupError =
                                e.messageEntry()
                        }
                    },
                    enabled = detailGroupNameText
                        .trimEntry().isNotEmptyEntry(),
                ) {
                    AppPlainTextEntry("建组并放进去")
                }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        showDetailGroupMove = false
                        detailGroupError = null
                    },
                ) { AppPlainTextEntry("取消") }
            }
        )
    }
}

/**
 * detail-favorite-group (v10.333.0): full-width
 * outlined button under the favorite row, in
 * both the portrait hero and the wide left
 * pane. The label states the current group;
 * feedback from the last move shows under it.
 */
@Composable
private fun DetailFavoriteGroupEntry(
    state: StoreState,
    app: CatalogApp,
    feedback: String?,
    onOpen: () -> Unit,
) {
    AppOutlinedButtonEntry(
        modifier = SharedFillMaxWidth,
        onClick = {
            hapticsTickEntry()
            onOpen()
        },
    ) {
        AppIconEntry(IconFolder)
        SpacerW6Entry()
        AppPlainTextEntry(
            detailGroupButtonText(
                app.id in state.favorites,
                state.groupOfEntry(app)?.name,
            )
        )
    }
    if (feedback != null) {
        SpacerH6Entry()
        AppBodyTextEntry(
            feedback,
            color = appOnSurfaceVariantColorEntry()
        )
    }
}

/**
 * detail-favorite-tag (v10.427.0):
 * full-width outlined button under the
 * favorite-group button, in both the
 * portrait hero and the wide left pane,
 * same shape as the group button. The
 * label lists the tags this app really
 * carries; tapping opens the same tag
 * editor the favorites page uses and
 * the feedback line under it reports
 * the tags as saved.
 */
@Composable
private fun DetailFavoriteTagEntry(
    state: StoreState,
    app: CatalogApp,
    feedback: String?,
    onOpen: () -> Unit,
) {
    AppOutlinedButtonEntry(
        modifier = SharedFillMaxWidth,
        onClick = {
            hapticsTickEntry()
            onOpen()
        },
    ) {
        AppPlainTextEntry(
            detailTagButtonText(
                state.tagsOfEntry(app)
            )
        )
    }
    if (feedback != null) {
        SpacerH6Entry()
        AppBodyTextEntry(
            feedback,
            color = appOnSurfaceVariantColorEntry()
        )
    }
}

// detail-favorite-tag (v10.427.0): same
// preset chips as the favorites page
// tag editor, same order.
private val DETAIL_TAG_PRESETS = listOfEntry(
    "常用", "待试", "工具", "影音", "游戏"
)

// detail-favorite-tag (v10.427.0): flip
// one preset in the editor text, same
// result as the favorites page editor:
// present presets come out, absent
// ones go on the end, blanks dropped.
private fun toggleDetailTagPreset(
    parts: List<String>,
    preset: String,
): String {
    var hasPreset = false
    for (part in parts) {
        if (part == preset) {
            hasPreset = true
            break
        }
    }
    var text = ""
    var first = true
    for (part in parts) {
        if (part.isBlankEntry()) {
            continue
        }
        if (hasPreset && part == preset) {
            continue
        }
        if (!first) {
            text += "，"
        }
        first = false
        text += part
    }
    if (!hasPreset) {
        if (!first) {
            text += "，"
        }
        text += preset
    }
    return text
}

/**
 * detail-ignore-update (v10.428.0):
 * full-width outlined button under the
 * recommend-hide button, in both the
 * portrait hero and the wide left pane,
 * shown only while installed with a
 * real update (same hasUpdate road as
 * the updates page). The label follows
 * the one fact of whether this app is
 * in the ignoredUpdates set the
 * updates page uses; tapping flips it
 * on that same set and the feedback
 * line under it says what happened.
 * Reversible, so no confirm.
 */
@Composable
private fun DetailIgnoreUpdateEntry(
    state: StoreState,
    app: CatalogApp,
    feedback: String?,
    onToggle: () -> Unit,
) {
    AppOutlinedButtonEntry(
        modifier = SharedFillMaxWidth,
        onClick = {
            hapticsTickEntry()
            onToggle()
        },
    ) {
        AppPlainTextEntry(
            detailIgnoreUpdateButtonText(
                app.id in state.ignoredUpdates,
            )
        )
    }
    if (feedback != null) {
        SpacerH6Entry()
        AppBodyTextEntry(
            feedback,
            color = appOnSurfaceVariantColorEntry()
        )
    }
}

// detail-ignore-update (v10.428.0):
// flip this app on the same ignored
// set the updates page uses and
// report the membership after the
// flip, so the feedback words match
// reality.
private fun toggleDetailIgnoreUpdate(
    state: StoreState,
    app: CatalogApp,
): Boolean {
    state.toggleIgnoredEntry(app)
    return app.id in state.ignoredUpdates
}

/**
 * detail-recommend-hide (v10.425.0):
 * full-width outlined button under the
 * favorite-group button, in both the
 * portrait hero and the wide left pane,
 * same shape as the group button. The
 * label follows the one fact of whether
 * this app is in the hidden-recommend
 * set the recommend page uses; tapping
 * flips it on that same set and the
 * feedback line under it says what
 * happened. Reversible, so no confirm.
 */
@Composable
private fun DetailRecommendHideEntry(
    state: StoreState,
    app: CatalogApp,
    feedback: String?,
    onToggle: () -> Unit,
) {
    AppOutlinedButtonEntry(
        modifier = SharedFillMaxWidth,
        onClick = {
            hapticsTickEntry()
            onToggle()
        },
    ) {
        AppPlainTextEntry(
            detailRecommendHideButtonText(
                app.id in state.hiddenRecommendIds,
            )
        )
    }
    if (feedback != null) {
        SpacerH6Entry()
        AppBodyTextEntry(
            feedback,
            color = appOnSurfaceVariantColorEntry()
        )
    }
}

// detail-recommend-hide (v10.425.0):
// flip this app on the same hidden set
// the recommend page uses and report
// the membership after the flip, so
// the feedback words match reality.
private fun toggleDetailRecommendHide(
    state: StoreState,
    app: CatalogApp,
): Boolean {
    if (app.id in state.hiddenRecommendIds) {
        state.unhideRecommend(app.id)
    } else {
        state.hideRecommend(app)
    }
    return app.id in state.hiddenRecommendIds
}

/** One plain-language permission group with a ? explanation. */
/**
 * Fullscreen screenshot gallery (v0.8.0): tap a thumbnail, swipe
 * sideways through every screenshot, page dots + "n / total" tell
 * you where you are, close button / back / tap outside exits.
 * Fit (not Crop) so nothing of the screenshot is cut off.
 */
@OptIn(
    ExperimentalFoundationApi::class
)
@Composable
private fun ScreenshotGallery(
    screenshots: List<String>,
    startIndex: Int,
    appName: String,
    onDismiss: () -> Unit,
) {
    val pagerState = androidx.compose.foundation.pager
        .rememberPagerState(
            initialPage = startIndex.coerceInEntry(
                0, (screenshots.sizeEntry() - 1).coerceAtLeastEntry(0),
            ),
            pageCount = { screenshots.sizeEntry() }
        )
    // Zoom (v8.2.0): pinch or double-tap to read small
    // text in a screenshot; pan while zoomed, pager locks
    // until back at 1x, zoom resets on page change.
    var zoomScale by rememberEntry { mutableFloatStateOf(1f) }
    var zoomOffset by rememberEntry { mutableStateEntry(SharedOffsetZero) }
    // screenshot-wallpaper (v10.534.0):
    // confirm dialog, busy flag and the
    // in-place result line for setting
    // the shot on this page as wallpaper.
    var showWallpaperConfirm by
        rememberFalseStateEntry()
    var wallpaperBusy by rememberEntry {
        mutableStateEntry(false)
    }
    var wallpaperFeedback by
        rememberNullState<String>()
    val transformState = rememberTransformableState {
        zoomChange, panChange, _ ->
        zoomScale = (zoomScale * zoomChange)
            .coerceInEntry(1f, 4f)
        zoomOffset = if (zoomScale <= 1f) {
            SharedOffsetZero
        } else {
            offsetEntry(
                (zoomOffset.x + panChange.x)
                    .coerceInEntry(-1200f, 1200f),
                (zoomOffset.y + panChange.y)
                    .coerceInEntry(-1200f, 1200f)
            )
        }
    }
    launchedEffectEntry(pagerState.currentPage) {
        hapticsTickEntry()
        zoomScale = 1f
        zoomOffset = SharedOffsetZero
        wallpaperFeedback = null
    }
    val galleryScope = appCoroutineScopeEntry()
    // screenshot-save-gallery (v10.356.0)
    var savingScreenshot by rememberEntry {
        mutableStateEntry(false)
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
        ),
    ) {
        AppBoxEntry(
            modifier = SharedFillMaxSize
                .thenEntry(sharedBackgroundModifierEntry(appBackgroundColorEntry())),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = SharedFillMaxSize,
                userScrollEnabled = zoomScale <= 1.01f,
            ) { page ->
                val pageScale = if (
                    page == pagerState.currentPage
                ) {
                    zoomScale
                } else {
                    1f
                }
                val pageOffset = if (
                    page == pagerState.currentPage
                ) {
                    zoomOffset
                } else {
                    SharedOffsetZero
                }
                RemoteImage(
                    url = screenshots[page],
                    modifier = SharedFillMaxSizePaddingH8V64
                        .graphicsLayer {
                            scaleX = pageScale
                            scaleY = pageScale
                            translationX = pageOffset.x
                            translationY = pageOffset.y
                        }
                        .transformable(transformState)
                        .pointerInput(page) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (zoomScale > 1.01f) {
                                        zoomScale = 1f
                                        zoomOffset = SharedOffsetZero
                                    } else {
                                        zoomScale = 2.5f
                                    }
                                }
                            )
                        },
                    contentScale = SharedContentScaleFit,
                    contentDescription = appName +
                        " 截图 ${page + 1}，共 ${screenshots.sizeEntry()} 张"
                )
            }
            AppCenterRowEntry(
                modifier = SharedFillMaxWidth
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .thenEntry(SharedPaddingH12V10),
            ) {
                AppTitleBoldTextEntry(
                    text = appName,
                    color = appOnSurfaceColorEntry(),
                    maxLines = 2,
                    overflow = SharedOverflowEllipsis,
                    modifier = sharedWeightEntry(1f)
                )
                // screenshot-share-copy (v10.310.0):
                // share / copy the shot on this page;
                // paging retargets both buttons.
                val galleryContext = appContextEntry()
                val galleryClipboard =
                    androidx.compose.ui.platform
                        .LocalClipboardManager.current
                AppIconButtonEntry( onClick = {
                    hapticsTickEntry()
                    val shot = screenshots
                        .getOrNullEntry(pagerState.currentPage)
                    if (shot == null ||
                        shot.isBlankEntry()
                    ) {
                        toastMakeTextEntry(
                            galleryContext,
                            "这张截图没有链接，没法分享。",
                            SharedToastLengthShort,
                        ).showEntry()
                    } else {
                        galleryContext
                            .safeStartActivityEntry(
                                createChooserEntry(
                                    intentEntry(
                                        SharedIntentActionSend,
                                    ).applyEntry {
                                        type = "text/plain"
                                        putExtra(
                                            SharedIntentExtraSubject,
                                            appName + " 的截图"
                                        )
                                        putExtra(
                                            SharedIntentExtraText,
                                            appName + " 截图 " +
                                                (pagerState
                                                    .currentPage + 1) +
                                                "/" +
                                                screenshots
                                                    .sizeEntry() +
                                                "\n" + shot
                                        )
                                    },
                                    "分享这张截图",
                                )
                            )
                    }
                }) {
                    AppDescribedIconEntry(
                        IconShare,
                        contentDescription = "分享这张截图",
                        tint = appPrimaryColorEntry()
                    )
                }
                AppIconButtonEntry( onClick = {
                    hapticsTickEntry()
                    val shot = screenshots
                        .getOrNullEntry(pagerState.currentPage)
                    if (shot == null ||
                        shot.isBlankEntry()
                    ) {
                        toastMakeTextEntry(
                            galleryContext,
                            "这张截图没有链接，没法复制。",
                            SharedToastLengthShort,
                        ).showEntry()
                    } else {
                        galleryContext.safeCopyText(
                            galleryClipboard,
                            shot,
                            "截图链接已复制"
                        )
                    }
                }) {
                    AppDescribedIconEntry(
                        IconContentCopy,
                        contentDescription = "复制截图链接",
                        tint = appPrimaryColorEntry()
                    )
                }
                // screenshot-save-gallery
                // (v10.356.0): save the shot
                // on this page to the gallery;
                // paging retargets it like
                // share/copy. Disabled while
                // a save is running.
                AppIconButtonEntry(
                    onClick = {
                        hapticsTickEntry()
                        val shot = screenshots
                            .getOrNullEntry(pagerState.currentPage)
                        if (shot == null ||
                            shot.isBlankEntry()
                        ) {
                            toastMakeTextEntry(
                                galleryContext,
                                "这张截图没有链接，没法保存。",
                                SharedToastLengthShort,
                            ).showEntry()
                        } else if (!savingScreenshot) {
                            savingScreenshot = true
                            val page = pagerState.currentPage
                            galleryScope.launchEntry {
                                val msg =
                                    saveScreenshotToGallery(
                                        galleryContext,
                                        shot,
                                        appName,
                                        page + 1,
                                    )
                                savingScreenshot = false
                                toastMakeTextEntry(
                                    galleryContext,
                                    msg,
                                    SharedToastLengthShort,
                                ).showEntry()
                            }
                        }
                    },
                    enabled = !savingScreenshot,
                ) {
                    AppDescribedIconEntry(
                        IconSave,
                        contentDescription = "保存这张截图到相册",
                        tint = appPrimaryColorEntry()
                    )
                }
                AppIconButtonEntry( onClick = onDismiss) {
                    AppDescribedIconEntry(
                        IconClose,
                        contentDescription = "关闭截图"
                    )
                }
            }
            AppColumnCenteredEntry(modifier = Modifier.align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .thenEntry(SharedPaddingBottom22)) {
                if (screenshots.sizeEntry() > 1) {
                    AppCenterRowEntry(
                        horizontalArrangement =
                            SpacedBy6,
                    ) {
                        for (i in screenshots.indicesEntry()) {
                            AppBoxEntry(
                                modifier = Modifier
                                    .clickableEntry {
                                        galleryScope.launchEntry {
                                            pagerState
                                                .animateScrollToPage(i)
                                        }
                                    }
                                    .thenEntry(SharedPaddingH2V8)
                                    .sizeEntry(
                                    width = if (
                                        i == pagerState.currentPage
                                    ) {
                                        18.dpEntry()
                                    } else {
                                        8.dpEntry()
                                    },
                                    height = 8.dpEntry(),
                                ).backgroundEntry(
                                    color = if (
                                        i == pagerState.currentPage
                                    ) {
                                        appPrimaryColorEntry()
                                    } else {
                                        appOnSurfaceVariantColorEntry()
                                    },
                                    shape = appExtraSmallShapeEntry(),
                                )
                            )
                        }
                    }
                    SpacerH8Entry()
                }
                if (screenshots.sizeEntry() > 1) {
                    AppCenterRowEntry(
                        horizontalArrangement =
                            SpacedBy16,
                    ) {
                        AppIconButtonEntry(
                            onClick = {
                                galleryScope.launchEntry {
                                    pagerState.animateScrollToPage(
                                        (pagerState.currentPage - 1)
                                            .coerceAtLeastEntry(0)
                                    )
                                }
                            },
                            enabled = pagerState.currentPage > 0,
                        ) {
                            AppDescribedIconEntry(
                                IconMirroredKeyboardArrowLeft,
                                contentDescription = "上一张截图"
                            )
                        }
                        AppSmallTextEntry(
                            "左右滑换图 · 双指或双击放大",
                            color = appOnSurfaceVariantColorEntry()
                        )
                        AppIconButtonEntry(
                            onClick = {
                                galleryScope.launchEntry {
                                    pagerState.animateScrollToPage(
                                        (pagerState.currentPage + 1)
                                            .coerceAtMostEntry(
                                                screenshots.sizeEntry() - 1,
                                            )
                                    )
                                }
                            },
                            enabled = pagerState.currentPage <
                                screenshots.sizeEntry() - 1,
                        ) {
                            AppDescribedIconEntry(
                                IconMirroredKeyboardArrowRight,
                                contentDescription = "下一张截图"
                            )
                        }
                    }
                    SpacerH4Entry()
                }
                AppTextEntry(
                    text = "${pagerState.currentPage + 1} / " +
                        "${screenshots.sizeEntry()}",
                    style = sharedTextStyleEntry(7, SharedFontWeightSemiBold),
                    color = appOnSurfaceVariantColorEntry()
                )
                // screenshot-wallpaper
                // (v10.534.0): set the shot on
                // this page as wallpaper; the
                // result line sits above the
                // button and clears on paging
                // or a new tap.
                val wallpaperText = wallpaperFeedback
                if (wallpaperText != null) {
                    SpacerH4Entry()
                    AppSmallTextEntry(
                        wallpaperText,
                        modifier = SharedPaddingH12V10,
                        color = appOnSurfaceVariantColorEntry(),
                        textAlign = SharedTextAlignCenter,
                    )
                }
                AppTextButtonEntry(
                    onClick = {
                        hapticsTickEntry()
                        wallpaperFeedback = null
                        val shot = screenshots
                            .getOrNullEntry(
                                pagerState.currentPage
                            )
                        if (shot == null ||
                            shot.isBlankEntry()
                        ) {
                            wallpaperFeedback =
                                "这张截图没有链接，" +
                                    "没法设为壁纸。"
                        } else {
                            showWallpaperConfirm = true
                        }
                    },
                    enabled = !wallpaperBusy,
                ) {
                    AppPlainTextEntry(
                        if (wallpaperBusy) {
                            "正在设置壁纸…"
                        } else {
                            "把这张设为壁纸"
                        }
                    )
                }
            }
        }
    }
    if (showWallpaperConfirm) {
        val wallpaperContext = appContextEntry()
        AppAlertDialogEntry(
            onDismissRequest = {
                showWallpaperConfirm = false
            },
            title = {
                AppPlainTextEntry(
                    "把这张截图设为壁纸？"
                )
            },
            text = {
                AppColumnSpaced8 {
                    AppPlainTextEntry(
                        "这是第 " +
                            (pagerState.currentPage + 1) +
                            " 张，共 " +
                            screenshots.sizeEntry() +
                            " 张。设好会换掉现在的壁纸；" +
                            "截图是竖版界面图，系统会按" +
                            "屏幕比例居中裁切。要联网拉" +
                            "原图，离线模式开着设不了，" +
                            "先关掉或先保存到相册。" +
                            "不会往相册里存副本。"
                    )
                    AppOutlinedButtonEntry(
                        modifier = SharedFillMaxWidth,
                        onClick = {
                            showWallpaperConfirm = false
                            wallpaperBusy = true
                            wallpaperFeedback = null
                            hapticsTickEntry()
                            val shot = screenshots
                                .getOrNullEntry(
                                    pagerState.currentPage
                                )
                            if (shot == null ||
                                shot.isBlankEntry()
                            ) {
                                wallpaperBusy = false
                                wallpaperFeedback =
                                    "这张截图没有链接，" +
                                        "没法设为壁纸。"
                            } else {
                                galleryScope.launchEntry {
                                    val msg =
                                        setScreenshotWallpaper(
                                            wallpaperContext,
                                            shot,
                                            android.app
                                                .WallpaperManager
                                                .FLAG_SYSTEM,
                                        )
                                    wallpaperBusy = false
                                    wallpaperFeedback = msg
                                    toastMakeTextEntry(
                                        wallpaperContext,
                                        msg,
                                        SharedToastLengthShort,
                                    ).showEntry()
                                }
                            }
                        },
                    ) {
                        AppPlainTextEntry("只设主屏幕")
                    }
                    AppOutlinedButtonEntry(
                        modifier = SharedFillMaxWidth,
                        onClick = {
                            showWallpaperConfirm = false
                            wallpaperBusy = true
                            wallpaperFeedback = null
                            hapticsTickEntry()
                            val shot = screenshots
                                .getOrNullEntry(
                                    pagerState.currentPage
                                )
                            if (shot == null ||
                                shot.isBlankEntry()
                            ) {
                                wallpaperBusy = false
                                wallpaperFeedback =
                                    "这张截图没有链接，" +
                                        "没法设为壁纸。"
                            } else {
                                galleryScope.launchEntry {
                                    val msg =
                                        setScreenshotWallpaper(
                                            wallpaperContext,
                                            shot,
                                            android.app
                                                .WallpaperManager
                                                .FLAG_LOCK,
                                        )
                                    wallpaperBusy = false
                                    wallpaperFeedback = msg
                                    toastMakeTextEntry(
                                        wallpaperContext,
                                        msg,
                                        SharedToastLengthShort,
                                    ).showEntry()
                                }
                            }
                        },
                    ) {
                        AppPlainTextEntry("只设锁屏")
                    }
                    AppOutlinedButtonEntry(
                        modifier = SharedFillMaxWidth,
                        onClick = {
                            showWallpaperConfirm = false
                            wallpaperBusy = true
                            wallpaperFeedback = null
                            hapticsTickEntry()
                            val shot = screenshots
                                .getOrNullEntry(
                                    pagerState.currentPage
                                )
                            if (shot == null ||
                                shot.isBlankEntry()
                            ) {
                                wallpaperBusy = false
                                wallpaperFeedback =
                                    "这张截图没有链接，" +
                                        "没法设为壁纸。"
                            } else {
                                galleryScope.launchEntry {
                                    val msg =
                                        setScreenshotWallpaper(
                                            wallpaperContext,
                                            shot,
                                            android.app
                                                .WallpaperManager
                                                .FLAG_SYSTEM or
                                                android.app
                                                    .WallpaperManager
                                                    .FLAG_LOCK,
                                        )
                                    wallpaperBusy = false
                                    wallpaperFeedback = msg
                                    toastMakeTextEntry(
                                        wallpaperContext,
                                        msg,
                                        SharedToastLengthShort,
                                    ).showEntry()
                                }
                            }
                        },
                    ) {
                        AppPlainTextEntry(
                            "主屏幕和锁屏都设"
                        )
                    }
                }
            },
            confirmButton = {
                AppTextButtonEntry(
                    onClick = {
                        showWallpaperConfirm = false
                    },
                ) {
                    AppPlainTextEntry("取消")
                }
            },
        )
    }
}

// third-party-components (v10.549.0): one
// known SDK found in the installed copy,
// with how many declared components matched
// it. Each SDK belongs to one category.
private class ThirdPartySdkHit(
    val name: String,
    val category: String,
    val components: Int,
)

// third-party-components (v10.549.0): the
// whole scan: how many declared components
// were read, and the deduped SDK hits.
// The section header count and the rows
// both come from this one result.
private class ThirdPartyScan(
    val scanned: Int,
    val hits: List<ThirdPartySdkHit>,
)

// third-party-components (v10.549.0): known
// SDK class-name prefixes, grouped by what
// they do. A component matches when its
// class name equals the prefix or starts
// with the prefix plus a dot, so a lookalike
// package is never claimed. Specific
// prefixes sit before broader ones.
private val THIRD_PARTY_SDK_PREFIXES = listOfEntry(
    Triple("com.google.firebase.analytics", "Firebase 统计", "统计分析"),
    Triple("com.google.android.gms.measurement", "Google Analytics", "统计分析"),
    Triple("com.google.android.gms.analytics", "Google Analytics", "统计分析"),
    Triple("com.google.android.gms.tagmanager", "Google Tag Manager", "统计分析"),
    Triple("com.facebook.appevents", "Meta 应用事件", "统计分析"),
    Triple("com.umeng", "友盟", "统计分析"),
    Triple("com.baidu.mobstat", "百度统计", "统计分析"),
    Triple("com.sensorsdata", "神策数据", "统计分析"),
    Triple("com.growingio", "GrowingIO", "统计分析"),
    Triple("com.zhugeio", "诸葛 io", "统计分析"),
    Triple("com.talkingdata", "TalkingData", "统计分析"),
    Triple("com.appsflyer", "AppsFlyer", "统计分析"),
    Triple("com.adjust.sdk", "Adjust", "统计分析"),
    Triple("com.amplitude", "Amplitude", "统计分析"),
    Triple("com.mixpanel", "Mixpanel", "统计分析"),
    Triple("com.segment.analytics", "Segment", "统计分析"),
    Triple("com.flurry", "Flurry", "统计分析"),
    Triple("com.kochava", "Kochava", "统计分析"),
    Triple("com.singular", "Singular", "统计分析"),
    Triple("io.branch", "Branch", "统计分析"),
    Triple("io.appmetrica", "AppMetrica", "统计分析"),
    Triple("com.yandex.metrica", "AppMetrica", "统计分析"),
    Triple("com.my.tracker", "MyTracker", "统计分析"),
    Triple("com.clevertap", "CleverTap", "统计分析"),
    Triple("com.moengage", "MoEngage", "统计分析"),
    Triple("com.webengage", "WebEngage", "统计分析"),
    Triple("com.leanplum", "Leanplum", "统计分析"),
    Triple("com.microsoft.clarity", "Microsoft Clarity", "统计分析"),
    Triple("com.datadog", "Datadog", "统计分析"),
    Triple("com.google.android.gms.ads", "AdMob", "广告"),
    Triple("com.facebook.ads", "Meta 广告", "广告"),
    Triple("com.bytedance.sdk.openadsdk", "穿山甲广告", "广告"),
    Triple("com.qq.e", "优量汇广告", "广告"),
    Triple("com.baidu.mobads", "百度联盟广告", "广告"),
    Triple("com.kwad.sdk", "快手广告联盟", "广告"),
    Triple("com.sigmob", "Sigmob 广告", "广告"),
    Triple("com.huawei.hms.ads", "华为广告", "广告"),
    Triple("com.unity3d.ads", "Unity 广告", "广告"),
    Triple("com.applovin", "AppLovin", "广告"),
    Triple("com.mintegral", "Mintegral", "广告"),
    Triple("com.mbridge", "Mintegral", "广告"),
    Triple("com.chartboost", "Chartboost", "广告"),
    Triple("com.vungle", "Vungle", "广告"),
    Triple("com.ironsource", "ironSource", "广告"),
    Triple("com.inmobi", "InMobi", "广告"),
    Triple("com.mopub", "MoPub", "广告"),
    Triple("com.startapp", "StartApp", "广告"),
    Triple("com.tapjoy", "Tapjoy", "广告"),
    Triple("com.adcolony", "AdColony", "广告"),
    Triple("com.fyber", "Fyber", "广告"),
    Triple("com.my.target", "myTarget 广告", "广告"),
    Triple("com.yandex.mobile.ads", "Yandex 广告", "广告"),
    Triple("com.google.firebase.crashlytics", "Firebase Crashlytics", "崩溃上报"),
    Triple("com.crashlytics", "Crashlytics", "崩溃上报"),
    Triple("com.tencent.bugly", "Bugly", "崩溃上报"),
    Triple("io.sentry", "Sentry", "崩溃上报"),
    Triple("com.bugsnag", "Bugsnag", "崩溃上报"),
    Triple("com.microsoft.appcenter", "App Center", "崩溃上报"),
    Triple("com.newrelic", "New Relic", "崩溃上报"),
    Triple("cn.jpush", "极光推送", "推送"),
    Triple("com.igexin", "个推", "推送"),
    Triple("com.getui", "个推", "推送"),
    Triple("com.xiaomi.mipush", "小米推送", "推送"),
    Triple("com.huawei.hms.push", "华为推送", "推送"),
    Triple("com.vivo.push", "vivo 推送", "推送"),
    Triple("com.heytap.msp", "OPPO 推送", "推送"),
    Triple("com.meizu.cloud.pushsdk", "魅族推送", "推送"),
    Triple("com.onesignal", "OneSignal", "推送"),
    Triple("com.pushwoosh", "Pushwoosh", "推送"),
    Triple("com.airship", "Airship", "推送"),
)

// third-party-components (v10.549.0): read
// the installed copy's declared components
// (activities, services, receivers,
// providers) and match class names against
// the known-SDK table. Local read only:
// nothing is started or called, no app
// data is touched, no network. Returns
// null when the component list cannot be
// read, so the page can say so instead of
// claiming none were found.
private fun scanThirdPartyComponents(
    context: Context,
    packageName: String,
): ThirdPartyScan? {
    val flags = PackageManager.GET_ACTIVITIES or
        PackageManager.GET_SERVICES or
        PackageManager.GET_RECEIVERS or
        PackageManager.GET_PROVIDERS
    val pkg = try {
        context.packageManager
            .getPackageInfo(packageName, flags)
    } catch (e: Exception) {
        return null
    }
    val classNames = ArrayList<String>()
    val activities = pkg.activities
    if (activities != null) {
        for (info in activities) {
            classNames.add(info.name)
        }
    }
    val services = pkg.services
    if (services != null) {
        for (info in services) {
            classNames.add(info.name)
        }
    }
    val receivers = pkg.receivers
    if (receivers != null) {
        for (info in receivers) {
            classNames.add(info.name)
        }
    }
    val providers = pkg.providers
    if (providers != null) {
        for (info in providers) {
            classNames.add(info.name)
        }
    }
    val counts = LinkedHashMap<String, Int>()
    val categories = HashMap<String, String>()
    for (className in classNames) {
        for (entry in THIRD_PARTY_SDK_PREFIXES) {
            val prefix = entry.first
            if (className == prefix ||
                className.startsWith(prefix + ".")
            ) {
                val name = entry.second
                counts[name] = (counts[name] ?: 0) + 1
                categories[name] = entry.third
                break
            }
        }
    }
    val hits = ArrayList<ThirdPartySdkHit>()
    val categoryOrder = listOfEntry(
        "统计分析", "广告", "崩溃上报", "推送",
    )
    for (category in categoryOrder) {
        val names = ArrayList<String>()
        for (name in counts.keys) {
            if (categories[name] == category) {
                names.add(name)
            }
        }
        names.sort()
        for (name in names) {
            hits.add(
                ThirdPartySdkHit(
                    name,
                    category,
                    counts[name] ?: 0,
                )
            )
        }
    }
    return ThirdPartyScan(classNames.size, hits)
}

@Composable
private fun PermissionWatchSummary(
    groups: List<PermissionGroup>
) {
    // v10.289.0 permission-watch-summary: the
    // permissions worth a second look, named up
    // front instead of buried across the groups.
    // Same groups as the rows below; the count
    // and the names come from this one list.
    val watch = arrayListEntry<String>(8)
    for (group in groups) {
        for (item in group.items) {
            when (item) {
                "管理全部文件", "用相机", "用麦克风录音",
                "精确位置", "后台位置", "安装应用",
                "查看已装应用", "读通讯录", "改通讯录",
                "读日历", "改日历", "读短信", "发短信",
                "打电话", "悬浮窗", "身体传感器",
                "BIND_ACCESSIBILITY_SERVICE",
                "BIND_NOTIFICATION_LISTENER_SERVICE",
                "REQUEST_DELETE_PACKAGES",
                "ACCESS_MEDIA_LOCATION",
                "READ_PHONE_NUMBERS", "GET_ACCOUNTS" ->
                    watch.addEntry(item)
                else -> Unit
            }
        }
    }
    if (watch.isNotEmptyEntry()) {
        AppBodySemiBoldTextEntry(
            "要留意的 " + watch.sizeEntry() + " 项：" +
                watch.joinEntry("、")
        )
    } else {
        AppBodyTextEntry(
            "没有要特别留意的权限。",
            color = appOnSurfaceVariantColorEntry()
        )
    }
    SpacerH6Entry()
}

@Composable
private fun PermissionGroupRow(group: PermissionGroup) {
    var show by rememberFalseStateEntry()
    // Slim (v4.6.0): a group can hold dozens of items; show
    // the first six plus a count until expanded. The title
    // count and the help dialog are unchanged.
    var itemsExpanded by rememberFalseStateEntry(group)
    val itemsText = rememberEntry(group, itemsExpanded) {
        if (itemsExpanded || group.items.sizeEntry() <= 6) {
            group.items.joinEntry("、")
        } else {
            group.items.takeEntry(6).joinEntry("、") +
                " 等 ${group.items.sizeEntry()} 项"
        }
    }
    AppRowTop(modifier = SharedFillMaxWidthPaddingV5) {
        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
            AppTitleSmallSemiBoldTextEntry(text = group.title + "（${group.items.sizeEntry()}" + " 项）")
            AppBodyTextEntry(
                text = itemsText,
                color = appOnSurfaceVariantColorEntry()
            )
            if (group.items.sizeEntry() > 6) {
                AppTextButtonEntry(
                    onClick = {
                        itemsExpanded = !itemsExpanded
                        hapticsTickEntry()
                    },
                ) {
                    AppPlainTextEntry(
                        if (itemsExpanded) {
                            "收起"
                        } else {
                            "展开全部 ${group.items.sizeEntry()} 项"
                        }
                    )
                }
            }
        }
        AppIconButtonEntry( onClick = { show = true }) {
            AppDescribedIconEntry(
                IconHelpOutline,
                contentDescription = group.title + "权限是什么？",
                tint = appPrimaryColorEntry()
            )
        }
    }
    if (show) {
        AppAlertDialogEntry(
            onDismissRequest = { show = false },
            title = { AppPlainTextEntry(group.title + "权限") },
            text = {
                AppColumnEntry(
                    modifier = Modifier.verticalScrollWithScrollbarEntry(),
                ) {
                    AppBodyTextEntry(
                        group.explanation
                    )
                }
            },
            confirmButton = {
                AppTextButtonEntry( onClick = { show = false }) {
                    AppPlainTextEntry("知道了")
                }
            }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    // Stacked (v2.4.0): the fixed 110dp label column squeezed
    // long values into a narrow strip at large font sizes.
    AppColumnFillMaxWidthPaddingV5 {
        AppTextEntry(
            label,
            style = appLabelLargeStyleEntry(),
            color = appOnSurfaceVariantColorEntry()
        )
        AppBodyTextEntry(
            value,
            modifier = SharedFillMaxWidth
        )
    }
}

@Composable
private fun HelpRow(label: String, value: String, helpTitle: String, helpBody: String) {
    var show by rememberFalseStateEntry()
    // Stacked (v2.4.0): fixed 96dp label + value + help button
    // in one row squeezed the value at large font sizes.
    // Slim (v4.3.0): the ? sits beside the label instead of a
    // full-width "X 是什么？" button under every row; the
    // explanation dialog is unchanged.
    AppColumnFillMaxWidthPaddingV4 {
        AppCenterRowEntry() {
            AppTextEntry(
                label,
                style = appLabelLargeStyleEntry(),
                color = appOnSurfaceVariantColorEntry(),
                modifier = sharedWeightEntry(1f)
            )
            AppIconButtonEntry( onClick = { show = true }) {
                AppDescribedIconEntry(
                    IconHelpOutline,
                    contentDescription = label + "是什么？",
                    tint = appPrimaryColorEntry(),
                    modifier = SharedSize20
                )
            }
        }
        AppBodySemiBoldTextEntry(
            value,
            modifier = SharedFillMaxWidth
        )
    }
    if (show) {
        AppAlertDialogEntry(
            onDismissRequest = { show = false },
            title = { AppPlainTextEntry(helpTitle) },
            text = {
                AppColumnEntry(
                    modifier = Modifier.verticalScrollWithScrollbarEntry(),
                ) { AppBodyTextEntry(helpBody) }
            },
            confirmButton = {
                AppTextButtonEntry( onClick = { show = false }) { AppPlainTextEntry("知道了") }
            }
        )
    }
}

/** Plain-language license explanations for every allowlisted license. */
/**
 * Rich plain-text share card (v0.9.0): everything a friend needs
 * to judge the app without opening the store — what it is, who
 * made it, version/size/license/source, and the official link.
 * Only facts the catalog actually carries; blanks are omitted,
 * never invented.
 */
internal inline fun shareText(app: CatalogApp): String {
    val link = app.sourceUrl
        ?: app.sourceRepo?.letEntry { "https://github.com/$it" }
    return buildString(512) {
        appendLineEntry("【${app.name}" + "】${app.intro}")
        if (app.description.isNotBlankEntry() &&
            app.description.trimEntry() != app.intro.trimEntry()
        ) {
            appendLineEntry(app.description.trimEntry().takeEntry(300))
        }
        appendLineEntry()
        appendLineEntry("作者：${app.author}")
        appendLineEntry("分类：${app.category}")
        appendLineEntry(
            "版本：${app.versionName}" +
                if (app.apkSize > 0) {
                    " · 安装包 ${formatSizeEntry(app.apkSize)}"
                } else {
                    ""
                }
        )
        appendLineEntry(
            "更新：${formatAgeEntry(app.publishedAt)}" +
                "（${formatDateEntry(app.publishedAt)}" + "）"
        )
        appendLineEntry(
            "许可证：${app.licenseName}" +
                if (app.license.isNotBlankEntry() &&
                    app.license != app.licenseName
                ) {
                    "（${app.license}" + "）"
                } else {
                    ""
                }
        )
        appendLineEntry("官方来源：${app.sourceLabel}")
        app.stars?.letEntry {
            appendLineEntry("GitHub 星标：${formatStarsEntry(it)}")
        }
        if (app.packageName.isNotBlankEntry()) {
            appendLineEntry("包名：${app.packageName}")
        }
        appendLineEntry()
        if (app.isExternal) {
            appendLineEntry(
                "这个项目许可证不允许商店内下载，" +
                    "去作者官方页面获取："
            )
        } else {
            appendLineEntry(
                "在 TuxunOpen 图寻开源商店里可以直接下载，" +
                    "安装包直连作者官方渠道，装之前会核对包名与校验值。"
            )
            appendLineEntry("官方页面：")
        }
        if (!link.isNullOrBlankEntry()) appendLineEntry(link)
        appendEntry("—— 来自 TuxunOpen · GitHub 与 F-Droid 开源 App 精选")
    }
}

private inline fun licenseExplanation(spdx: String): String {
    val noWarranty = "作者不提供任何担保，出了问题不能找作者索赔。"
    return when {
        spdx.startsWithEntry("AGPL") ->
            "这是最严格的开源许可证之一。你可以免费使用、复制、修改，甚至拿去商用；" +
                "但只要你把改过的版本给别人用（哪怕只是放在网上让人用），" +
                "就必须把源代码也公开，并且继续用同一个许可证。$noWarranty"
        spdx.startsWithEntry("GPL") ->
            "最常见的开源许可证。你可以免费使用、复制、修改、商用；" +
                "但如果你把改过的版本分发给别人，必须同时公开源代码，" +
                "并继续用同一个许可证，不能改成闭源。$noWarranty"
        spdx.startsWithEntry("LGPL") ->
            "GPL 的宽松版。你可以免费使用、复制、修改、商用；" +
                "如果只是调用这个库做自己的 App，你的 App 可以闭源；" +
                "但改了这个库本身并分发，就要公开库的源代码。$noWarranty"
        spdx.startsWithEntry("MPL") ->
            "你可以免费使用、复制、修改、商用。改过的文件要公开源代码并保留许可证，" +
                "但你自己新写的文件可以闭源。$noWarranty"
        spdx.startsWithEntry("EPL") ->
            "你可以免费使用、复制、修改、商用。分发改过的版本时要公开源代码，" +
                "并保留版权声明。$noWarranty"
        spdx.startsWithEntry("EUPL") ->
            "欧盟的开源许可证。你可以免费使用、复制、修改、商用；" +
                "分发改过的版本要公开源代码并用兼容的开源许可证。$noWarranty"
        spdx == "Apache-2.0" ->
            "很宽松的许可证。你可以免费使用、复制、修改、商用，甚至闭源出售；" +
                "只需保留版权声明、说明你改了什么。作者还把相关专利也授权给你用。$noWarranty"
        spdx == "MIT" || spdx == "ISC" ->
            "最宽松的许可证之一。随便用、随便改、可以商用也可以闭源，" +
                "只要保留作者的版权声明就行。$noWarranty"
        spdx.startsWithEntry("BSD") ->
            "很宽松的许可证。可以免费使用、复制、修改、商用、闭源；" +
                "保留版权声明即可，不能拿作者名字给你的产品打广告。$noWarranty"
        spdx == "Zlib" ->
            "很宽松的许可证。可以免费使用、复制、修改、商用；" +
                "不能谎称软件是你写的，改过的版本要标明。$noWarranty"
        spdx == "Unlicense" || spdx == "CC0-1.0" ->
            "作者把权利基本都放弃了，等于公共领域。随便用、随便改、可以商用，" +
                "连署名都不强制。$noWarranty"
        spdx.isBlankEntry() ->
            "这个 App 没有标注明确的开源许可证，所以商店不会在店内提供下载，" +
                "只能跳到作者的官方页面，由你自己判断。"
        else ->
            "这个许可证（$spdx）不在商店认定的开源许可证名单里，" +
                "所以商店不会在店内提供下载，只能跳到作者的官方页面。" +
                "具体能做什么、不能做什么，以作者官方页面写的条款为准。"
    }
}

/** Strip markdown noise so release notes read like plain text. */
private inline fun cleanReleaseNotes(raw: String): String {
    // Perf (v6.57.0): map + filter + take + join was
    // four passes; clean line by line straight into
    // the output and stop at 60 lines. Same output.
    val out = StringBuilder(1024)
    var kept = 0
    for (line in raw.linesEntry()) {
        val cleaned = line.trimEntry()
            .removePrefixEntry("##").removePrefixEntry('#').trimEntry()
            .stripMdLinksEntry()
            .replaceEntry("**", "").replaceEntry("`", "")
            .stripMdBulletEntry()
        if (cleaned.isBlankEntry()) continue
        if (kept > 0) out.appendEntry('\n')
        out.appendEntry(cleaned)
        kept++
        if (kept >= 60) break
    }
    return out.toStringEntry()
}

// Perf (v10.25.0): re-entry caches for the
// detail page, keyed by list/text identity
// (a different app or a catalog refresh swaps
// them). Same groups, text, rows and order.
// UI-thread callers only (composition).
private var permGroupsSource: List<String>? = null
private var permGroupsCache: List<PermissionGroup>? = null
private var cleanNotesSource: String? = null
private var cleanNotesCache: String? = null
private var historySource:
    List<HistoryEntry>? = null
private var historyVersion: String? = null
private var historyNotes: String? = null
private var historyCache: Pair<
    List<HistoryEntry>,
    List<String>,
    >? = null

private inline fun permissionGroupsCached(
    raw: List<String>,
): List<PermissionGroup> {
    val cached = permGroupsCache
    if (cached != null && permGroupsSource === raw) {
        return cached
    }
    val built = groupPermissionsEntry(raw)
    permGroupsSource = raw
    permGroupsCache = built
    return built
}

private inline fun cleanNotesCached(raw: String): String {
    val cached = cleanNotesCache
    if (cached != null && cleanNotesSource === raw) {
        return cached
    }
    val built = cleanReleaseNotesEntry(raw)
    cleanNotesSource = raw
    cleanNotesCache = built
    return built
}

private inline fun historyPairCached(
    app: CatalogApp,
): Pair<
    List<HistoryEntry>,
    List<String>,
    >? {
    val cached = historyCache
    return if (cached != null &&
        historySource === app.history &&
        historyVersion == app.versionName &&
        historyNotes === app.releaseNotes
    ) {
        cached
    } else {
        null
    }
}

private inline fun historyPairStore(
    app: CatalogApp,
    built: Pair<
        List<HistoryEntry>,
        List<String>,
        >,
) {
    historySource = app.history
    historyVersion = app.versionName
    historyNotes = app.releaseNotes
    historyCache = built
}

// Perf (v10.32.0): re-entry caches for the
// detail date chip (app identity + day bucket,
// the age text rolls at midnight), the intro-
// trimmed description and the first-three
// history rows. Same text, same rows.
// UI-thread callers only (composition).
private var dateChipApp:
    CatalogApp? = null
private var dateChipDay = -1L
private var dateChipCache: String? = null
private var restApp:
    CatalogApp? = null
private var restCache: String? = null
private var shownHistorySource: List<
    HistoryEntry>? = null
private var shownHistoryCache: List<
    HistoryEntry>? = null

private inline fun detailDateChipCached(
    app: CatalogApp,
): String {
    val day = todayEpochDayEntry()
    val cached = dateChipCache
    if (cached != null && dateChipApp === app &&
        dateChipDay == day
    ) {
        return cached
    }
    val built = formatDateEntry(app.publishedAt) + " · " +
        com.tuxunopen.android.data
            .formatAge(app.publishedAt)
    dateChipApp = app
    dateChipDay = day
    dateChipCache = built
    return built
}

private inline fun detailRestCached(
    app: CatalogApp,
): String {
    val cached = restCache
    if (cached != null && restApp === app) {
        return cached
    }
    val built = app.description.trimEntry()
        .removePrefixEntry(app.intro.trimEntry())
        .trimEntry()
    restApp = app
    restCache = built
    return built
}

private inline fun detailShownHistoryCached(
    olderHistory: List<
        HistoryEntry>,
): List<HistoryEntry> {
    val cached = shownHistoryCache
    if (cached != null &&
        shownHistorySource === olderHistory
    ) {
        return cached
    }
    // Perf (v6.63.0): take copied per
    // recomposition; cap-stop collect.
    val out = ArrayList<
        HistoryEntry>()
    for (entry in olderHistory) {
        if (out.sizeEntry() >= 3) break
        out.addEntry(entry)
    }
    shownHistorySource = olderHistory
    shownHistoryCache = out
    return out
}

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

@Composable
private fun InfoRowDirect(label: String, value: String) {
    InfoRow(label, value)
}

@Composable
private fun HelpRowDirect(label: String, value: String, helpTitle: String, helpBody: String) {
    HelpRow(label, value, helpTitle, helpBody)
}

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun licenseExplanationEntry(spdx: String): String =
    licenseExplanation(spdx)

internal inline fun cleanReleaseNotesEntry(raw: String): String =
    cleanReleaseNotes(raw)

private inline fun permissionGroupsCachedEntry(
    raw: List<String>,
): List<PermissionGroup> =
    permissionGroupsCached(raw)

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

@Composable
private fun HelpRowEntry(label: String, value: String, helpTitle: String, helpBody: String) =
    HelpRowDirect(label, value, helpTitle, helpBody)

@Composable
private fun InfoRowEntry(label: String, value: String) =
    InfoRowDirect(label, value)

// detail-pin-shortcut (v10.444.0): ask
// the launcher to pin this app's detail
// page to the home screen. Returns the
// feedback code detailPinShortcut-
// FeedbackText speaks: 0 request sent
// (launcher still confirms with the
// user), 1 launcher cannot pin, 2 the
// request itself failed. The icon is
// the real catalog icon already loaded
// for this page when it is in memory;
// otherwise the store's own icon, never
// a redrawn stand-in for the app.
private fun requestPinAppShortcut(
    context: android.content.Context,
    app: CatalogApp,
): Int {
    return try {
        val manager = context.getSystemService(
            android.content.pm.ShortcutManager::class.java,
        ) ?: return 1
        if (!manager.isRequestPinShortcutSupported) {
            return 1
        }
        val target = intentEntry(
            context,
            com.tuxunopen.android.MainActivity::class.java,
        ).applyEntry {
            action = android.content.Intent.ACTION_VIEW
            putExtra(
                com.tuxunopen.android.MainActivity
                    .EXTRA_SHORTCUT,
                "app:" + app.id,
            )
        }
        var icon: android.graphics.drawable.Icon? = null
        val iconUrl = app.iconUrl
        if (iconUrl != null && iconUrl.isNotBlankEntry()) {
            val bitmap = peekImageCacheEntry(iconUrl, 512)
            if (bitmap != null) {
                icon = try {
                    android.graphics.drawable.Icon
                        .createWithBitmap(
                            bitmap.asAndroidBitmap()
                        )
                } catch (_: Exception) {
                    null
                }
            }
        }
        if (icon == null) {
            icon = android.graphics.drawable.Icon
                .createWithResource(
                    context,
                    com.tuxunopen.android.R.drawable.app_icon,
                )
        }
        val info = android.content.pm.ShortcutInfo
            .Builder(context, "pin-" + app.id)
            .setShortLabel(app.name)
            .setLongLabel(app.name)
            .setIcon(icon)
            .setIntent(target)
            .build()
        if (manager.requestPinShortcut(info, null)) {
            0
        } else {
            2
        }
    } catch (_: Exception) {
        2
    }
}

// read-aloud (v10.527.0): one button plus
// its in-place feedback line, shared by
// the intro and release-notes sections.
// The button says what a tap does now:
// start reading, preparing (tap stops),
// or stop. Feedback wraps, never clips.
@Composable
private fun ReadAloudRow(
    kind: Int,
    phase: Int,
    enabled: Boolean,
    feedback: String?,
    onTap: () -> Unit,
) {
    AppTextButtonEntry(
        onClick = onTap,
        enabled = enabled,
    ) {
        AppIconEntry(
            if (phase == 2) IconClose else IconPlayArrow
        )
        SpacerW6Entry()
        AppPlainTextEntry(
            readAloudButtonText(kind, phase)
        )
    }
    if (feedback != null) {
        AppSmallTextEntry(
            feedback,
            color = appOnSurfaceVariantColorEntry()
        )
    }
}

// read-aloud (v10.527.0): the system
// text-to-speech engine behind the two
// buttons. Created on first tap, kept for
// this detail page, stopped and released
// when the page leaves. A generation
// counter makes late callbacks from a
// stopped or replaced reading harmless.
// Events go to onEvent as (kind, event)
// with the readAloudFeedbackText codes.
private class DetailReadAloud {
    var onEvent: ((Int, Int) -> Unit)? = null
    private var tts:
        android.speech.tts.TextToSpeech? = null
    private var ready = false
    private var generation = 0
    private var pendingKind = -1
    private var pendingChunks: List<String> =
        emptyList()
    private var failedGeneration = -1

    fun start(
        context: android.content.Context,
        kind: Int,
        chunks: List<String>,
    ) {
        generation++
        val gen = generation
        pendingKind = kind
        pendingChunks = chunks
        val existing = tts
        if (existing != null && ready) {
            speakNow(existing, gen, kind, chunks)
            return
        }
        if (existing != null) {
            // Still preparing from an earlier
            // tap; the newest pending reading
            // is the one that will speak.
            return
        }
        try {
            tts = android.speech.tts.TextToSpeech(
                context.applicationContext,
                object :
                    android.speech.tts.TextToSpeech
                        .OnInitListener {
                    override fun onInit(status: Int) {
                if (status !=
                    android.speech.tts.TextToSpeech.SUCCESS
                ) {
                    val failedKind = pendingKind
                    shutdownEngine()
                    if (gen == generation &&
                        failedKind >= 0
                    ) {
                        onEvent?.invoke(failedKind, 4)
                    }
                    return
                }
                val engine = tts
                if (engine == null) {
                    return
                }
                val lang = try {
                    engine.setLanguage(
                        java.util.Locale.CHINA
                    )
                } catch (_: Exception) {
                    android.speech.tts.TextToSpeech
                        .LANG_NOT_SUPPORTED
                }
                if (lang ==
                    android.speech.tts.TextToSpeech
                        .LANG_MISSING_DATA ||
                    lang ==
                    android.speech.tts.TextToSpeech
                        .LANG_NOT_SUPPORTED
                ) {
                    val failedKind = pendingKind
                    shutdownEngine()
                    if (gen == generation &&
                        failedKind >= 0
                    ) {
                        onEvent?.invoke(failedKind, 5)
                    }
                    return
                }
                ready = true
                engine.setOnUtteranceProgressListener(
                    object :
                        android.speech.tts
                            .UtteranceProgressListener() {
                        override fun onStart(
                            utteranceId: String?,
                        ) {
                            val id = utteranceId ?: return
                            if (id.endsWith("-0")) {
                                val idGen = id
                                    .removePrefix("read-")
                                    .removeSuffix("-0")
                                    .toIntOrNull()
                                if (idGen == generation &&
                                    pendingKind >= 0
                                ) {
                                    onEvent?.invoke(
                                        pendingKind, 1
                                    )
                                }
                            }
                        }

                        override fun onDone(
                            utteranceId: String?,
                        ) {
                            val id = utteranceId ?: return
                            if (id == lastUtteranceId &&
                                pendingKind >= 0
                            ) {
                                val doneKind = pendingKind
                                pendingKind = -1
                                onEvent?.invoke(doneKind, 2)
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(
                            utteranceId: String?,
                        ) {
                            reportError(utteranceId)
                        }

                        override fun onError(
                            utteranceId: String?,
                            errorCode: Int,
                        ) {
                            reportError(utteranceId)
                        }
                    }
                )
                if (gen == generation &&
                    pendingKind >= 0
                ) {
                    speakNow(
                        engine, gen,
                        pendingKind, pendingChunks,
                    )
                }
                    }
                },
            )
        } catch (_: Exception) {
            shutdownEngine()
            if (gen == generation) {
                onEvent?.invoke(kind, 4)
            }
        }
    }

    private var lastUtteranceId: String? = null

    private fun reportError(utteranceId: String?) {
        val id = utteranceId ?: return
        val idGen = id.removePrefix("read-")
            .substringBefore("-")
            .toIntOrNull() ?: return
        if (idGen != generation) return
        if (failedGeneration == idGen) return
        failedGeneration = idGen
        val failedKind = pendingKind
        pendingKind = -1
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        if (failedKind >= 0) {
            onEvent?.invoke(failedKind, 6)
        }
    }

    private fun speakNow(
        engine: android.speech.tts.TextToSpeech,
        gen: Int,
        kind: Int,
        chunks: List<String>,
    ) {
        try {
            engine.stop()
            var index = 0
            for (chunk in chunks) {
                val id = "read-" + gen + "-" + index
                lastUtteranceId = id
                val mode = if (index == 0) {
                    android.speech.tts.TextToSpeech
                        .QUEUE_FLUSH
                } else {
                    android.speech.tts.TextToSpeech
                        .QUEUE_ADD
                }
                val result = engine.speak(
                    chunk, mode, null, id
                )
                if (result ==
                    android.speech.tts.TextToSpeech.ERROR
                ) {
                    if (gen == generation) {
                        pendingKind = -1
                        onEvent?.invoke(kind, 6)
                    }
                    return
                }
                index++
            }
        } catch (_: Exception) {
            if (gen == generation) {
                pendingKind = -1
                onEvent?.invoke(kind, 6)
            }
        }
    }

    fun stop() {
        generation++
        pendingKind = -1
        pendingChunks = emptyList()
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun shutdown() {
        generation++
        pendingKind = -1
        pendingChunks = emptyList()
        shutdownEngine()
    }

    private fun shutdownEngine() {
        val engine = tts
        tts = null
        ready = false
        try {
            engine?.stop()
        } catch (_: Exception) {
        }
        try {
            engine?.shutdown()
        } catch (_: Exception) {
        }
    }
}

// detail-print (v10.528.0): hand the sheet
// to the system print preview, where the
// user picks a printer or saves as PDF.
// The WebView only lays the sheet out
// locally (scripting off, nothing fetched);
// it is kept in a holder so it cannot be
// collected while the preview is open.
// Events go to onDone with the
// detailPrintFeedbackText codes: 1 preview
// opened, 2 could not open. Printing is
// never claimed done here; the preview is
// where the user confirms.
private var detailPrintWebView:
    android.webkit.WebView? = null

private fun startDetailPrint(
    context: android.content.Context,
    app: CatalogApp,
    onDone: (Int) -> Unit,
) {
    try {
        val manager = context.getSystemService(
            android.print.PrintManager::class.java,
        )
        if (manager == null) {
            onDone(2)
            return
        }
        val webView = android.webkit.WebView(context)
        detailPrintWebView = webView
        webView.settings.javaScriptEnabled = false
        var settled = false
        webView.webViewClient =
            object : android.webkit.WebViewClient() {
                override fun onPageFinished(
                    view: android.webkit.WebView,
                    url: String,
                ) {
                    if (settled) return
                    settled = true
                    try {
                        val jobName =
                            detailPrintJobName(app.name)
                        val adapter = view
                            .createPrintDocumentAdapter(
                                jobName
                            )
                        manager.print(
                            jobName,
                            adapter,
                            null,
                        )
                        onDone(1)
                    } catch (_: Exception) {
                        onDone(2)
                    }
                }
            }
        webView.loadDataWithBaseURL(
            null,
            detailPrintHtml(app),
            "text/html",
            "UTF-8",
            null,
        )
    } catch (_: Exception) {
        onDone(2)
    }
}
