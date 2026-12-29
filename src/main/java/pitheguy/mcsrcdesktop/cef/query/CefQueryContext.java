package pitheguy.mcsrcdesktop.cef.query;

import pitheguy.mcsrcdesktop.download.MinecraftDownloader;
import pitheguy.mcsrcdesktop.index.MinecraftIndexer;

public class CefQueryContext {
    private final MinecraftDownloader downloader;
    private MinecraftIndexer indexer;

    public CefQueryContext(MinecraftDownloader downloader) {
        this.downloader = downloader;
    }

    public MinecraftDownloader downloader() {
        return downloader;
    }

    public MinecraftIndexer indexer() {
        return indexer;
    }

    public void setIndexer(MinecraftIndexer indexer) {
        this.indexer = indexer;
    }
}
