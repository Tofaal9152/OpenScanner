package io.github.chayanforyou.rescanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.chayanforyou.rescanner.core.ui.ReScannerTheme
import io.github.chayanforyou.rescanner.feature.camera.CameraScreen
import io.github.chayanforyou.rescanner.feature.camera.ScanTarget
import io.github.chayanforyou.rescanner.feature.crop.CropScreen
import io.github.chayanforyou.rescanner.feature.documents.DocumentsScreen
import io.github.chayanforyou.rescanner.feature.enhance.EnhanceScreen
import io.github.chayanforyou.rescanner.feature.enhance.EnhanceViewModel
import io.github.chayanforyou.rescanner.feature.export.ExportScreen
import io.github.chayanforyou.rescanner.feature.settings.SettingsScreen
import io.github.chayanforyou.rescanner.feature.viewer.DocumentScreen
import io.github.chayanforyou.rescanner.feature.viewer.PageEditScreen
import io.github.chayanforyou.rescanner.feature.viewer.PageScreen
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private const val NEW_PAGES = "newPages"

@Serializable
private data object HomeRoute

@Serializable
private data class FolderRoute(val folderId: String)

@Serializable
private data class CameraRoute(
    val intoDocument: String? = null,
    val folderId: String? = null,
    val replacesPage: String? = null,
    /** The screen below keeps the pages it shows and only gets the new ones. */
    val returnsPages: Boolean = false,
)

@Serializable
private data class CropRoute(val pageId: String, val afterImport: Boolean = false)

@Serializable
private data class EnhanceRoute(val documentId: String, val pageIds: List<String>, val afterImport: Boolean, val fromCamera: Boolean = false)

@Serializable
private data class DocumentRoute(val documentId: String)

@Serializable
private data class PageRoute(val documentId: String, val index: Int)

@Serializable
private data class PageEditRoute(val documentId: String, val index: Int)

@Serializable
private data class ExportRoute(val documentId: String)

@Composable
fun App() {
    ReScannerTheme {
        val nav = rememberNavController()

        // A second tap during a transition would otherwise navigate twice, or pop one screen too many.
        fun NavBackStackEntry.once(action: () -> Unit) {
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) action()
        }

        // Results can arrive while the entry is not resumed, for example under a system dialog.
        fun back(entry: NavBackStackEntry) {
            if (nav.currentBackStackEntry?.id == entry.id) nav.popBackStack()
        }

        NavHost(nav, HomeRoute, Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            composable<HomeRoute> { entry ->
                DocumentsScreen(
                    koinViewModel { parametersOf(null) },
                    onOpenDocument = { entry.once { nav.navigate(DocumentRoute(it)) } },
                    onOpenFolder = { entry.once { nav.navigate(FolderRoute(it)) } },
                    onOpenCamera = { entry.once { nav.navigate(CameraRoute()) } },
                    onReviewPages = { documentId, pageIds -> nav.navigate(EnhanceRoute(documentId, pageIds, afterImport = true)) },
                    onExportDocument = { entry.once { nav.navigate(ExportRoute(it)) } },
                    onBack = null,
                    me = { SettingsScreen(koinViewModel(), Modifier.padding(bottom = it.calculateBottomPadding())) },
                )
            }
            composable<FolderRoute> { entry ->
                val route = entry.toRoute<FolderRoute>()
                DocumentsScreen(
                    koinViewModel { parametersOf(route.folderId) },
                    onOpenDocument = { entry.once { nav.navigate(DocumentRoute(it)) } },
                    onOpenFolder = {},
                    onOpenCamera = { entry.once { nav.navigate(CameraRoute(folderId = route.folderId)) } },
                    onReviewPages = { documentId, pageIds -> nav.navigate(EnhanceRoute(documentId, pageIds, afterImport = true)) },
                    onExportDocument = {},
                    onBack = { back(entry) },
                )
            }
            composable<CameraRoute> { entry ->
                val route = entry.toRoute<CameraRoute>()
                CameraScreen(
                    koinViewModel { parametersOf(ScanTarget(route.intoDocument, route.folderId, route.replacesPage)) },
                    onReviewPages = { documentId, pageIds ->
                        if (route.returnsPages) {
                            nav.previousBackStackEntry?.savedStateHandle?.set(NEW_PAGES, pageIds)
                            back(entry)
                        } else {
                            nav.navigate(EnhanceRoute(documentId, pageIds, afterImport = true, fromCamera = true)) {
                                popUpTo<CameraRoute> { inclusive = true }
                            }
                        }
                    },
                    onBack = { back(entry) },
                )
            }
            composable<CropRoute> { entry ->
                val route = entry.toRoute<CropRoute>()
                CropScreen(
                    koinViewModel { parametersOf(route.pageId) },
                    afterImport = route.afterImport,
                    onSaved = { back(entry) },
                    onBack = { back(entry) },
                )
            }
            composable<EnhanceRoute> { entry ->
                val route = entry.toRoute<EnhanceRoute>()
                val viewModel = koinViewModel<EnhanceViewModel> { parametersOf(route.documentId, route.pageIds) }
                val newPages by entry.savedStateHandle.getStateFlow(NEW_PAGES, emptyList<String>()).collectAsStateWithLifecycle()
                LaunchedEffect(newPages) { viewModel.includePages(newPages) }
                EnhanceScreen(
                    viewModel,
                    afterImport = route.afterImport,
                    fromCamera = route.fromCamera,
                    onAdd = { entry.once { nav.navigate(CameraRoute(route.documentId, returnsPages = true)) } },
                    onRetake = { entry.once { nav.navigate(CameraRoute(route.documentId, replacesPage = it, returnsPages = true)) } },
                    onCrop = { entry.once { nav.navigate(CropRoute(it, route.afterImport)) } },
                    onSaved = {
                        back(entry)
                        // Pages added from an open document return to it instead of stacking a second copy.
                        val open = nav.currentBackStackEntry?.takeIf { route.afterImport }
                        if (open != null && !nav.popBackStack(DocumentRoute(route.documentId), inclusive = false)) {
                            nav.navigate(DocumentRoute(route.documentId))
                        }
                    },
                    onBack = { back(entry) },
                )
            }
            composable<DocumentRoute> { entry ->
                val documentId = entry.toRoute<DocumentRoute>().documentId
                DocumentScreen(
                    koinViewModel { parametersOf(documentId) },
                    onOpenPage = { entry.once { nav.navigate(PageRoute(documentId, it)) } },
                    onEdit = { entry.once { nav.navigate(PageEditRoute(documentId, index = 0)) } },
                    onAddPages = { entry.once { nav.navigate(CameraRoute(intoDocument = documentId)) } },
                    onShare = { entry.once { nav.navigate(ExportRoute(documentId)) } },
                    onBack = { back(entry) },
                )
            }
            composable<PageRoute> { entry ->
                val route = entry.toRoute<PageRoute>()
                PageScreen(
                    koinViewModel { parametersOf(route.documentId) },
                    startIndex = route.index,
                    onEdit = { entry.once { nav.navigate(PageEditRoute(route.documentId, it)) } },
                    onShare = { entry.once { nav.navigate(ExportRoute(route.documentId)) } },
                    onBack = { back(entry) },
                )
            }
            composable<PageEditRoute> { entry ->
                val route = entry.toRoute<PageEditRoute>()
                PageEditScreen(
                    koinViewModel { parametersOf(route.documentId) },
                    startIndex = route.index,
                    onRetake = { entry.once { nav.navigate(CameraRoute(route.documentId, replacesPage = it, returnsPages = true)) } },
                    onCrop = { entry.once { nav.navigate(CropRoute(it)) } },
                    onFilter = { entry.once { nav.navigate(EnhanceRoute(route.documentId, listOf(it), afterImport = false)) } },
                    onShare = { entry.once { nav.navigate(ExportRoute(route.documentId)) } },
                    onClose = { back(entry) },
                )
            }
            composable<ExportRoute> { entry ->
                ExportScreen(koinViewModel { parametersOf(entry.toRoute<ExportRoute>().documentId) }, onBack = { back(entry) })
            }
        }
    }
}
