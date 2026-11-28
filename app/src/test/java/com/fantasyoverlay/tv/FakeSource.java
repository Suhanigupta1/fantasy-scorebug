package com.fantasyoverlay.tv;

import com.fantasyoverlay.tv.net.JsonSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A {@link JsonSource} that answers from test fixtures and records every URL requested. */
public final class FakeSource implements JsonSource {
    private final Map<String, String> bodies = new HashMap<>();
    public final List<String> requested = new ArrayList<>();

    /** Answer {@code url} with the contents of {@code fixtures/<fixture>}. */
    public FakeSource route(String url, String fixture) {
        bodies.put(url, read(fixture));
        return this;
    }

    /** Answer {@code url} with a literal body. */
    public FakeSource body(String url, String body) {
        bodies.put(url, body);
        return this;
    }

    @Override
    public String get(String url) throws IOException {
        requested.add(url);
        String body = bodies.get(url);
        if (body == null) {
            throw new IOException("No fixture for " + url);
        }
        return body;
    }

    public static String read(String fixture) {
        try (InputStream in = FakeSource.class.getClassLoader().getResourceAsStream("fixtures/" + fixture)) {
            if (in == null) {
                throw new IllegalArgumentException("Missing fixture " + fixture);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
