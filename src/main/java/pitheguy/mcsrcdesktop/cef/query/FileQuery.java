package pitheguy.mcsrcdesktop.cef.query;

import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;
import org.cef.callback.CefQueryCallback;
import pitheguy.mcsrcdesktop.cef.ErrorCodes;
import pitheguy.mcsrcdesktop.cef.LocalFileServer;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;

import static pitheguy.mcsrcdesktop.util.SharedConstants.GSON;

public interface FileQuery extends CefQuery {
    CefQueryType<FileQuery> TYPE = CefQueryType.of(FileQuery::deserialize);

    @Override
    default CefQueryType<? extends CefQuery> type() {
        return TYPE;
    }

    static FileQuery deserialize(JsonObject json) {
        FileQuery.Action action = GSON.fromJson(json.get("action"), FileQuery.Action.class);
        return GSON.fromJson(json, action.queryClass());
    }

    String path();

    static void checkPath(CefQueryContext context, String path) throws IOException {
        Path target = Path.of(path).toAbsolutePath();
        if (context.openAnnotaterProject == null || !target.startsWith(context.openAnnotaterProject)) {
            throw new AccessDeniedException(path);
        }
    }

    default void handle(CefQueryCallback callback, CefQueryContext context) throws Exception {
        try {
            handleAction(callback, context);
        } catch (NoSuchFileException | FileNotFoundException e) {
            callback.failure(ErrorCodes.FILE_NOT_FOUND, "File not found: " + path());
        } catch (DirectoryNotEmptyException e) {
            callback.failure(ErrorCodes.DIRECTORY_NOT_EMPTY, "Directory not empty: " + path());
        } catch (AccessDeniedException e) {
            callback.failure(ErrorCodes.ACCESS_DENIED, "Access denied");
        }
    }

    void handleAction(CefQueryCallback callback, CefQueryContext context) throws Exception;

    enum Action {
        @SerializedName("read")
        READ(Read.class),
        @SerializedName("write")
        WRITE(Write.class),
        @SerializedName("delete")
        DELETE(Delete.class),
        @SerializedName("directory_contents")
        DIRECTORY_CONTENTS(DirectoryContents.class),
        @SerializedName("get_entry")
        GET_ENTRY(GetEntry.class);

        private final Class<? extends FileQuery> queryClass;

        Action(Class<? extends FileQuery> queryClass) {
            this.queryClass = queryClass;
        }

        public Class<? extends FileQuery> queryClass() {
            return queryClass;
        }
    }

    record Read(
            @SerializedName("path")
            String path
    ) implements FileQuery {
        @Override
        public void handleAction(CefQueryCallback callback, CefQueryContext context) throws Exception {
            checkPath(context, path);
            String url = LocalFileServer.getFileUrl(new File(path), "unknown");
            callback.success(GSON.toJson(url));
        }
    }

    record Write(
            @SerializedName("path")
            String path,
            @SerializedName("bytes")
            byte[] bytes
    ) implements FileQuery {
        @Override
        public void handleAction(CefQueryCallback callback, CefQueryContext context) throws Exception {
            checkPath(context, path);
            Files.write(Path.of(path), bytes);
            callback.success(GSON.toJson(null));
        }
    }

    record Delete(
            @SerializedName("path")
            String path,
            @SerializedName("recursive")
            boolean recursive
    ) implements FileQuery {
        @Override
        public void handleAction(CefQueryCallback callback, CefQueryContext context) throws Exception {
            checkPath(context, path);
            Path target = Path.of(path);
            if (recursive) {
                try (var stream = Files.walk(target)) {
                    List<Path> paths = stream.toList();
                    for (Path path : paths.reversed()) Files.delete(path);
                }
            } else {
                Files.delete(target);
            }
            callback.success(GSON.toJson(null));
        }
    }

    record DirectoryContents(
            @SerializedName("path")
            String path
    ) implements FileQuery {
        @Override
        public void handleAction(CefQueryCallback callback, CefQueryContext context) throws Exception {
            checkPath(context, path);
            try (var stream = Files.list(Path.of(path))) {
                callback.success(GSON.toJson(stream.map(DirectoryEntry::new).toList()));
            }
        }
    }

    record GetEntry(
            @SerializedName("path")
            String path,
            @SerializedName("kind")
            DirectoryEntryKind kind,
            @SerializedName("create")
            boolean create
    ) implements FileQuery {
        @Override
        public void handleAction(CefQueryCallback callback, CefQueryContext context) throws Exception {
            checkPath(context, path);
            Path target = Path.of(path);
            boolean wantDirectory = kind == DirectoryEntryKind.DIRECTORY;
            if (!Files.exists(target)) {
                if (!create) throw new FileNotFoundException(path);
                if (wantDirectory) {
                    Files.createDirectories(target);
                } else {
                    Files.createFile(target);
                }
            } else if (Files.isDirectory(target) != wantDirectory) {
                callback.failure(ErrorCodes.TYPE_MISMATCH, "Type mismatch: " + path);
            }
            DirectoryEntry entry = new DirectoryEntry(kind, path);
            callback.success(GSON.toJson(entry));
        }
    }

    enum DirectoryEntryKind {
        @SerializedName("file")
        FILE,
        @SerializedName("directory")
        DIRECTORY
    }

    record DirectoryEntry(
            @SerializedName("kind")
            DirectoryEntryKind kind,
            @SerializedName("path")
            String path
    ) {
        public DirectoryEntry(Path path) {
            this(Files.isDirectory(path) ? DirectoryEntryKind.DIRECTORY : DirectoryEntryKind.FILE, path.toString().replace(File.separatorChar, '/'));
        }
    }
}
