package pitheguy.mcsrcdesktop.cef.query;

import pitheguy.mcsrcdesktop.download.MinecraftDownloader;
import pitheguy.mcsrcdesktop.index.MinecraftIndexer;

public class CefQueryContext {
    public final MinecraftDownloader downloader;
    public MinecraftIndexer indexer;

    public CefQueryContext(MinecraftDownloader downloader) {
        this.downloader = downloader;
    }
}
