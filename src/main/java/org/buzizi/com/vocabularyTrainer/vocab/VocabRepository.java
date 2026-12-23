package org.buzizi.com.vocabularyTrainer.vocab;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

/**
 * Loads JSONL word books from a directory. Supports both the KyleBing
 * "full" schema and the simplified "simple" schema.
 *
 * Loading is done off the main thread by the caller (see plugin bootstrap).
 */
public final class VocabRepository {
    private final Map<String, VocabBook> books = new LinkedHashMap<>();

    public void loadFromDirectory(Path dir, Set<String> extensions, BiConsumer<String, Map<String, String>> log) {
        synchronized (books) {
            books.clear();
        }
        if (!Files.isDirectory(dir)) {
            log.accept("log.book-dir-missing", Map.of("path", dir.toAbsolutePath().toString()));
            return;
        }
        List<Path> files;
        try (Stream<Path> stream = Files.walk(dir, 1)) {
            files = stream.filter(Files::isRegularFile)
                    .filter(p -> {
                        String name = p.getFileName().toString().toLowerCase();
                        return extensions.stream().anyMatch(name::endsWith);
                    })
                    .sorted()
                    .toList();
        } catch (IOException e) {
            log.accept("log.book-scan-failed", Map.of("reason", String.valueOf(e.getMessage())));
            return;
        }

        for (Path file : files) {
            try {
                VocabBook book = loadFile(file);
                if (book != null && book.size() > 0) {
                    synchronized (books) {
                        books.put(book.id(), book);
                    }
                    log.accept("log.book-loaded", Map.of("book", book.displayName(),
                            "count", String.valueOf(book.size())));
                }
            } catch (Exception e) {
                log.accept("log.book-load-failed", Map.of("file", String.valueOf(file.getFileName()),
                        "reason", String.valueOf(e.getMessage())));
            }
        }
    }

    private VocabBook loadFile(Path file) throws IOException {
        String fileName = file.getFileName().toString();
        String id = fileName.contains(".") ? fileName.substring(0, fileName.lastIndexOf('.')) : fileName;
        List<VocabEntry> entries = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                try {
                    VocabEntry entry = parseLine(line, id);
                    if (entry != null) entries.add(entry);
                } catch (Exception ignored) {
                    // Skip malformed lines in a huge word book.
                }
            }
        }
        return entries.isEmpty() ? null : new VocabBook(id, id, entries);
    }

    /**
     * Parse a single JSONL line. Handles both schemas used by english-vocabulary.
     */
    public static VocabEntry parseLine(String line, String bookId) {
        JsonElement parsed = JsonParser.parseString(line);
        if (!parsed.isJsonObject()) return null;
        JsonObject root = parsed.getAsJsonObject();

        // Schema 1: "simple" - {"word":"talk","translations":[{"translation":"...","type":"v"}]}
        if (root.has("word") && root.has("translations")) {
            String word = root.get("word").getAsString();
            JsonArray translations = root.getAsJsonArray("translations");
            if (translations == null || translations.isEmpty()) return null;
            JsonObject first = translations.get(0).getAsJsonObject();
            String meaning = first.has("translation") ? first.get("translation").getAsString() : "";
            String pos = first.has("type") ? first.get("type").getAsString() : "";
            return new VocabEntry(word, "", meaning, pos, "", "", bookId);
        }

        // Schema 2: "full" - nested content.word.content
        JsonObject content = root.getAsJsonObject("content");
        if (content == null) return null;
        JsonObject wordObj = content.getAsJsonObject("word");
        if (wordObj == null) return null;
        String word = root.has("headWord") ? root.get("headWord").getAsString()
                : (wordObj.has("wordHead") ? wordObj.get("wordHead").getAsString() : "");
        JsonObject inner = wordObj.getAsJsonObject("content");
        if (inner == null) return null;

        String phonetic = firstString(inner, "usphone", "ukphone", "phone");
        String meaning = "";
        String pos = "";
        JsonArray trans = inner.getAsJsonArray("trans");
        if (trans != null && !trans.isEmpty()) {
            JsonObject t = trans.get(0).getAsJsonObject();
            meaning = t.has("tranCn") ? t.get("tranCn").getAsString() : "";
            pos = t.has("pos") ? t.get("pos").getAsString() : "";
        }
        String example = "";
        String exampleCn = "";
        JsonObject sentence = inner.getAsJsonObject("sentence");
        if (sentence != null) {
            JsonArray sentences = sentence.getAsJsonArray("sentences");
            if (sentences != null && !sentences.isEmpty()) {
                JsonObject s = sentences.get(0).getAsJsonObject();
                example = s.has("sContent") ? s.get("sContent").getAsString() : "";
                exampleCn = s.has("sCn") ? s.get("sCn").getAsString() : "";
            }
        }
        return new VocabEntry(word, phonetic, meaning, pos, example, exampleCn, bookId);
    }

    private static String firstString(JsonObject obj, String... keys) {
        for (String key : keys) {
            JsonElement el = obj.get(key);
            if (el != null && el.isJsonPrimitive()) return el.getAsString();
        }
        return "";
    }

    public VocabBook get(String id) {
        synchronized (books) {
            return books.get(id);
        }
    }

    public List<VocabBook> all() {
        synchronized (books) {
            return new ArrayList<>(books.values());
        }
    }

    public List<String> bookIds() {
        synchronized (books) {
            return new ArrayList<>(books.keySet());
        }
    }

    public boolean isEmpty() {
        synchronized (books) {
            return books.isEmpty();
        }
    }
}
