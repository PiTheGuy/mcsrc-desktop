package pitheguy.mcsrcdesktop.cef.query;

import pitheguy.mcsrcdesktop.download.MinecraftDownloader;
import pitheguy.mcsrcdesktop.index.MinecraftIndexer;
import pitheguy.mcsrcdesktop.javadoc.JavaRuntimeExtractor;

public interface CefQueryContext {
    MinecraftDownloader downloader();

    MinecraftIndexer indexer();

    JavaRuntimeExtractor javaRuntimeExtractor();

    void setIndexer(MinecraftIndexer indexer);
}
