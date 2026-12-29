package pitheguy.mcsrcdesktop.javadoc;

import com.google.gson.annotations.SerializedName;
import pitheguy.mcsrcdesktop.cef.LocalFileServer;

import java.io.File;

public record RuntimeLibrary(
        @SerializedName("name")
        String name,
        @SerializedName("url")
        String url
) {
    public RuntimeLibrary(File file) {
        this(file.getName(), LocalFileServer.getFileUrl(file, "application/java-archive"));
    }
}
