package io.legado.app.ui.main.bookshelf

import android.content.Context
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.help.book.isLocal
import io.legado.app.help.coroutine.Coroutine
import io.legado.app.model.ReadAloud
import io.legado.app.model.ReadBook
import io.legado.app.model.localBook.LocalBook
import io.legado.app.model.webBook.WebBook
import io.legado.app.service.BaseReadAloudService
import io.legado.app.ui.book.read.page.provider.ChapterProvider
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 书架直接朗读，不打开阅读界面
 */
object BookshelfReadAloud {

    fun start(context: Context, book: Book) {
        // 冷启动还没进过阅读页时，排版宽高还是 0；此时朗读会按 0 尺寸排版，
        // 之后再进书就会正文空白。这里直接拦住，书架按钮也会同步置灰。
        if (ChapterProvider.viewWidth <= 0 || ChapterProvider.viewHeight <= 0) {
            return
        }
        // 同一本书正在播：按钮 = 播放/暂停切换
        if (BaseReadAloudService.isRun && ReadBook.book?.bookUrl == book.bookUrl) {
            if (BaseReadAloudService.isPlay()) {
                ReadAloud.pause(context)
            } else {
                ReadAloud.resume(context)
            }
            return
        }
        ReadBook.resetData(book)
        ReadBook.clearTextChapter()
        // 必须在 resetData 之后，才能拿到这本书自己的 TTS 引擎
        ReadAloud.upReadAloudClass()
        if (ReadBook.chapterSize > 0) {
            loadAndPlay(context)
        } else {
            upTocThenPlay(context, book)
        }
    }

    private fun loadAndPlay(context: Context) {
        ReadBook.loadContent(resetPageOffset = true) {
            MainScope().launch {
                var waited = 0
                while (ReadBook.curTextChapter?.isCompleted != true && waited < 15000) {
                    delay(200)
                    waited += 200
                }
                if (ReadBook.curTextChapter?.isCompleted == true) {
                    ReadBook.readAloud()
                } else {
                    context.toastOnUi("正文还没加载完，未开始朗读")
                }
            }
        }
    }

    /**
     * 目录还没缓存的书：先拉目录再朗读
     */
    private fun upTocThenPlay(context: Context, book: Book) {
        Coroutine.async {
            val chapters = if (book.isLocal) {
                LocalBook.getChapterList(book)
            } else {
                val source = ReadBook.bookSource ?: throw IllegalStateException("没有书源")
                WebBook.getChapterListAwait(source, book, true).getOrThrow()
            }
            appDb.bookChapterDao.delByBook(book.bookUrl)
            appDb.bookChapterDao.insert(*chapters.toTypedArray())
            appDb.bookDao.update(book)
            ReadBook.onChapterListUpdated(book, loadContent = false)
            loadAndPlay(context)
        }.onError {
            context.toastOnUi("加载目录失败：${it.localizedMessage}")
        }
    }
}
