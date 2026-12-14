package pitheguy.mcsrcdesktop.util;

import com.google.gson.*;
import mcsrc.ClassData;
import mcsrc.Entry;
import mcsrc.MemberData;

import java.lang.reflect.Type;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;

public class ExtraTypeAdapters {
    public static Object INSTANT = new InstantAdapter();
    public static Object CLASS_DATA = new ClassDataAdapter();
    public static Object MEMBER_DATA = new MemberDataAdapter();
    public static Object PATH = new PathAdapter();

    private static class InstantAdapter implements JsonSerializer<Instant>, JsonDeserializer<Instant> {
        @Override
        public Instant deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
            return Instant.parse(json.getAsString());
        }

        @Override
        public JsonElement serialize(Instant src, Type typeOfSrc, JsonSerializationContext context) {
            return new JsonPrimitive(src.toString());
        }
    }

    private static class ClassDataAdapter implements JsonSerializer<ClassData>, JsonDeserializer<ClassData> {
        @Override
        public ClassData deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
            String[] parts = json.getAsString().split("\\|", -1);
            return new ClassData(parts[0],
                    parts[1].isEmpty() ? null : parts[1],
                    parts[3].isEmpty() ? List.of() : Arrays.asList(parts[3].split(",")),
                    Integer.parseInt(parts[2]));
        }

        @Override
        public JsonElement serialize(ClassData src, Type typeOfSrc, JsonSerializationContext context) {
            String str = "%s|%s|%d|%s".formatted(
                    src.name(),
                    src.superName() == null ? "" : src.superName(),
                    src.access(),
                    String.join(",", src.interfaces()));
            return new JsonPrimitive(str);
        }
    }

    private static class MemberDataAdapter implements JsonSerializer<MemberData>, JsonDeserializer<MemberData> {
        @Override
        public MemberData deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
            String[] parts = json.getAsString().split("\\|", -1);
            Set<Entry.Method> methods = new HashSet<>();
            Set<Entry.Field> fields = new HashSet<>();

            String owner = parts[0];
            if (!parts[1].isEmpty()) {
                for (String method : parts[1].split(",")) {
                    int separator = method.indexOf(':');
                    String name = method.substring(0, separator);
                    String descriptor = method.substring(separator + 1, method.lastIndexOf(':'));
                    methods.add(new Entry.Method(owner, name, descriptor));
                }
            }

            if (!parts[2].isEmpty()) {
                for (String field : parts[2].split(",")) {
                    int separator = field.indexOf(':');
                    fields.add(new Entry.Field(owner, field.substring(0, separator), field.substring(separator + 1)));
                }
            }

            return new MemberData(owner, methods, fields);
        }

        @Override
        public JsonElement serialize(MemberData src, Type typeOfSrc, JsonSerializationContext context) {
            StringBuilder result = new StringBuilder(src.className()).append('|');
            String separator = "";
            for (Entry.Method method : src.methods()) {
                result.append(separator)
                        .append(method.name()).append(':')
                        .append(method.desc()).append(':')
                        .append(src.methodAccess().get(method).intValue());
                separator = ",";
            }

            result.append('|');
            separator = "";
            for (Entry.Field field : src.fields()) {
                result.append(separator).append(field.name()).append(':').append(field.desc());
                separator = ",";
            }

            result.append('|');
            separator = "";
            for (Map.Entry<Entry.Method, Entry.Method> entry : src.methodBridges().entrySet()) {
                result.append(separator).append(entry.getKey().str()).append('=').append(entry.getValue().str());
                separator = ",";
            }

            return new JsonPrimitive(result.toString());
        }
    }

    private static class PathAdapter implements JsonSerializer<Path>, JsonDeserializer<Path> {
        @Override
        public Path deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
            return Path.of(json.getAsString());
        }

        @Override
        public JsonElement serialize(Path src, Type typeOfSrc, JsonSerializationContext context) {
            return new JsonPrimitive(src.toString());
        }
    }
}
