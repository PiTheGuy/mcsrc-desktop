package pitheguy.mcsrcdesktop.cef;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.cef.browser.CefBrowser;
import org.cef.browser.CefFrame;
import org.cef.callback.CefCallback;
import org.cef.callback.CefResourceReadCallback;
import org.cef.callback.CefResourceSkipCallback;
import org.cef.handler.*;
import org.cef.misc.BoolRef;
import org.cef.misc.IntRef;
import org.cef.misc.LongRef;
import org.cef.misc.StringRef;
import org.cef.network.CefRequest;
import org.cef.network.CefResponse;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

public class LocalFileServer extends CefRequestHandlerAdapter {
    private static final Logger LOGGER = LogManager.getLogger(LocalFileServer.class);
    public static final String PREFIX = "/__file/";
    private static final Map<String, FileEntry> FILES = new HashMap<>();

    public static String getFileUrl(File file, String mimeType) {
        String id = file.getName() + "+" + Integer.toHexString(file.hashCode());
        FILES.put(id, new FileEntry(file, mimeType));
        return PREFIX + id;
    }

    @Override
    public CefResourceRequestHandler getResourceRequestHandler(CefBrowser browser, CefFrame frame, CefRequest request, boolean isNavigation, boolean isDownload, String requestInitiator, BoolRef disableDefaultHandling) {
        String url = request.getURL();
        if (url.contains(PREFIX)) {
            int idx = url.indexOf(PREFIX);
            String id = url.substring(idx + PREFIX.length());
            FileEntry fileEntry = FILES.get(id);
            if (fileEntry != null) {
                return new CefResourceRequestHandlerAdapter() {
                    @Override
                    public CefResourceHandler getResourceHandler(CefBrowser browser, CefFrame frame, CefRequest request) {
                        return new FileHandler(fileEntry.file(), fileEntry.mimeType());
                    }
                };
            }
        }
        return null;
    }

    private record FileEntry(File file, String mimeType) {}

    public static class FileHandler extends CefResourceHandlerAdapter {
        private final File file;
        private final String mimeType;
        private FileInputStream stream;
        private long size;

        public FileHandler(File file, String mimeType) {
            this.file = file;
            this.mimeType = mimeType;
        }

        @Override
        public boolean open(CefRequest request, BoolRef handleRequest, CefCallback callback) {
            handleRequest.set(true);
            try {
                stream = new FileInputStream(file);
                size = Files.size(file.toPath());
                return true;
            } catch (IOException e) {
                LOGGER.error("Failed to open file {}", file.getAbsolutePath(), e);
                return false;
            }
        }

        @Override
        public void getResponseHeaders(CefResponse response, IntRef responseLength, StringRef redirectUrl) {
            response.setStatus(200);
            response.setMimeType(mimeType);
            responseLength.set(Math.toIntExact(size));
        }

        @Override
        public boolean read(byte[] dataOut, int bytesToRead, IntRef bytesRead, CefResourceReadCallback callback) {
            try {
                int count = stream.read(dataOut, 0, bytesToRead);
                if (count > 0) {
                    bytesRead.set(count);
                    return true;
                }
                bytesRead.set(0);
            } catch (IOException e) {
                LOGGER.error("Failed to read stream", e);
                bytesRead.set(-2);
            }
            close();
            return false;
        }

        @Override
        public boolean skip(long bytesToSkip, LongRef bytesSkipped, CefResourceSkipCallback callback) {
            return false;
        }

        @Override
        public void cancel() {
            close();
        }

        public void close() {
            try {
                stream.close();
            } catch (IOException _) {}
        }
    }
}
