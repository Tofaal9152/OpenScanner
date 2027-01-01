package io.github.chayanforyou.rescanner.data

import androidx.room3.RoomDatabase
import io.github.chayanforyou.rescanner.core.common.formatNewDocumentTitle
import io.github.chayanforyou.rescanner.core.ui.MakeMarkFills
import io.github.chayanforyou.rescanner.core.ui.MatchLetters
import io.github.chayanforyou.rescanner.data.db.ReScannerDatabase
import io.github.chayanforyou.rescanner.data.db.open
import io.github.chayanforyou.rescanner.domain.engine.MarkPainter
import io.github.chayanforyou.rescanner.domain.engine.SheetPainter
import io.github.chayanforyou.rescanner.domain.repository.AppClock
import io.github.chayanforyou.rescanner.domain.repository.DocumentRepository
import io.github.chayanforyou.rescanner.domain.repository.FolderRepository
import io.github.chayanforyou.rescanner.domain.repository.IdGenerator
import io.github.chayanforyou.rescanner.domain.repository.ImageStore
import io.github.chayanforyou.rescanner.domain.repository.SettingsRepository
import io.github.chayanforyou.rescanner.domain.repository.SignatureRepository
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import okio.FileSystem
import okio.SYSTEM
import org.koin.core.module.Module
import org.koin.dsl.module

expect val platformDataModule: Module

@OptIn(ExperimentalUuidApi::class)
internal object UuidGenerator : IdGenerator {
    override fun newId(): String = Uuid.random().toHexString()
}

internal object SystemClock : AppClock {
    override fun now(): Long = Clock.System.now().toEpochMilliseconds()
    override fun newDocumentTitle(name: String): String = formatNewDocumentTitle(now(), name)
}

val dataModule = module {
    includes(platformDataModule)
    single<CoroutineDispatcher> { Dispatchers.IO }
    single<IdGenerator> { UuidGenerator }
    single<AppClock> { SystemClock }
    single { get<RoomDatabase.Builder<ReScannerDatabase>>().open(get()) }
    single { get<ReScannerDatabase>().documentDao() }
    single { get<ReScannerDatabase>().folderDao() }
    single { get<ReScannerDatabase>().settingDao() }
    single { FileImageStore(get(), FileSystem.SYSTEM, get()) }
    single<ImageStore> { get<FileImageStore>() }
    single<DocumentRepository> { RoomDocumentRepository(get(), get(), get(), get(), get()) }
    single<FolderRepository> { RoomFolderRepository(get(), get(), get()) }
    single<SignatureRepository> { RoomSignatureRepository(get()) }
    single<MarkPainter> { ComposeMarkPainter(get(), get(), get(), get()) }
    single { MakeMarkFills(get(), get()) }
    single { MatchLetters(get(), get()) }
    single<SheetPainter> { ComposeSheetPainter(get(), get()) }
    single<SettingsRepository> { RoomSettingsRepository(get()) }
}
