package pitheguy.mcsrcdesktop.cef.query;

import pitheguy.mcsrcdesktop.download.MinecraftDownloader;
import pitheguy.mcsrcdesktop.index.MinecraftIndexer;

import java.nio.file.Path;

public class CefQueryContext {
    public final MinecraftDownloader downloader;
    public MinecraftIndexer indexer;
    public Path openAnnotaterProject;

    public CefQueryContext(MinecraftDownloader downloader) {
        this.downloader = downloader;
    }
}
