package com.rojasdev.apprecconproject.ui.reports

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import com.rojasdev.apprecconproject.ui.components.NoticeKind
import com.rojasdev.apprecconproject.ui.components.RecconSnackbarHost
import com.rojasdev.apprecconproject.ui.components.noticeKindFor
import com.rojasdev.apprecconproject.ui.components.showNotice
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.ReportKind
import com.rojasdev.apprecconproject.ui.common.MIME_PDF
import com.rojasdev.apprecconproject.ui.common.monthYear
import com.rojasdev.apprecconproject.ui.common.shareFile
import com.rojasdev.apprecconproject.ui.common.weekRange
import com.rojasdev.apprecconproject.ui.components.ErrorState
import com.rojasdev.apprecconproject.ui.components.LoadingState
import com.rojasdev.apprecconproject.ui.components.RecconTopBar
import com.rojasdev.apprecconproject.ui.theme.Outfit
import com.rojasdev.apprecconproject.ui.theme.RecconGreen
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import kotlinx.coroutines.launch
import java.io.File

/** "Informe semanal · 23 al 29 nov" from the stored file name; the raw name when it is not one of ours. */
@Composable
internal fun reportTitle(name: String): String {
    val parsed = parseReportFileName(name) ?: return name
    val end = parsed.end.toString()
    return when (parsed.kind) {
        ReportKind.Weekly -> weekRange(parsed.end.minusDays(6).toString(), end, "d MMM").let {
            stringResource(R.string.reports_title_weekly, it.first, it.second)
        }
        ReportKind.Monthly -> stringResource(R.string.reports_title_monthly, monthYear(end))
        ReportKind.Annual -> stringResource(R.string.reports_title_annual, end.take(4))
    }
}

@Composable
fun ReportViewerScreen(onBack: () -> Unit, viewModel: ReportViewerViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val colors = RecconTheme.colors.accounting
    val ready = state as? ViewerState.Ready
    val savedMsg = stringResource(R.string.reports_saved)
    val saveErrorMsg = stringResource(R.string.reports_save_error)
    val chooserTitle = stringResource(R.string.reports_share_chooser)

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MIME_PDF)) { uri ->
        val out = uri?.let { context.contentResolver.openOutputStream(it) }
        if (ready != null && uri != null) scope.launch {
            val ok = out != null && viewModel.saveCopy(ready.file, out)
            snackbar.showNotice(if (ok) savedMsg else saveErrorMsg, if (ok) NoticeKind.Success else NoticeKind.Error)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { RecconSnackbarHost(snackbar, colors.accent, colors.onAccent) },
        topBar = {
            RecconTopBar(
                // The period is printed in the PDF itself: the bar keeps only the kind so it fits one line.
                title = ready?.let { reportTitle(it.file.name).substringBefore(" · ") } ?: stringResource(R.string.reports_title),
                accent = RecconTheme.colors.accounting.accent,
                onBack = onBack,
                actions = {
                    if (ready != null) {
                        IconButton(onClick = { save.launch(ready.file.name) }) {
                            Icon(painterResource(R.drawable.ic_download), contentDescription = stringResource(R.string.reports_save_cd))
                        }
                        IconButton(onClick = { shareFile(context, ready.file, MIME_PDF, chooserTitle) }) {
                            Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.reports_share_cd))
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val s = state) {
                ViewerState.Loading -> LoadingState(Modifier.align(Alignment.Center), stringResource(R.string.reports_viewer_loading))
                ViewerState.Failed -> ErrorState(stringResource(R.string.reports_viewer_error), Modifier.align(Alignment.Center))
                is ViewerState.Ready -> Pages(viewModel, s.pages)
            }
        }
    }
}

@Composable
private fun Pages(viewModel: ReportViewerViewModel, pages: Int) {
    val listState = rememberLazyListState()
    val current by remember { derivedStateOf { listState.firstVisibleItemIndex + 1 } }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewPx = constraints.maxWidth.toFloat()
        // Pages are drawn at 1.5x the screen width so zoomed text stays sharp without large bitmaps on old phones.
        val widthPx = (with(LocalDensity.current) { (maxWidth - 24.dp).roundToPx() } * 1.5f).toInt()
        val zoom = rememberTransformableState { change, pan, _ ->
            scale = (scale * change).coerceIn(1f, 4f)
            val maxX = (scale - 1f) * viewPx / 2f
            offsetX = (offsetX + pan.x).coerceIn(-maxX, maxX)
            if (scale > 1f) listState.dispatchRawDelta(-pan.y / scale)
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize()
                // Pinch to zoom, double tap to switch between 2.5x and the whole page.
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { if (scale > 1f) { scale = 1f; offsetX = 0f } else scale = 2.5f })
                }
                .transformable(zoom, canPan = { scale > 1f })
                .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offsetX },
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items((0 until pages).toList(), key = { it }) { index ->
                val bitmap by produceState<android.graphics.Bitmap?>(null, index, widthPx) { value = viewModel.page(index, widthPx) }
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth().shadow(2.dp, RoundedCornerShape(4.dp))
                ) {
                    val b = bitmap
                    if (b != null) {
                        Image(b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth())
                    } else {
                        // A4 placeholder until the page is drawn, so the list does not jump.
                        Box(Modifier.fillMaxWidth().aspectRatio(0.707f))
                    }
                }
            }
        }
        Surface(
            color = RecconGreen, contentColor = Color.White, shape = RoundedCornerShape(50),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
        ) {
            Text(
                stringResource(R.string.reports_viewer_page, current.coerceAtMost(pages), pages),
                fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}
