package com.fantasyoverlay.tv.net;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Minimal HTTPS helpers built on {@link HttpURLConnection}; no third-party libraries. */
public final class Http implements JsonSource {
    private static final int CONNECT_TIMEOUT_MS = 10_000;
    private static final int READ_TIMEOUT_MS = 15_000;
    private static final int IMAGE_TIMEOUT_MS = 5_000;
    private static final int BUFFER_SIZE = 8_192;

    @Override
    public String get(String url) throws IOException {
        HttpURLConnection connection = open(url, CONNECT_TIMEOUT_MS, READ_TIMEOUT_MS);
        try {
            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + code + " from " + new URL(url).getHost());
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder body = new StringBuilder();
                char[] buffer = new char[BUFFER_SIZE];
                int read;
                while ((read = reader.read(buffer)) != -1) {
                    body.append(buffer, 0, read);
                }
                return body.toString();
            }
        } finally {
            connection.disconnect();
        }
    }

    /** Downloads {@code url} into {@code destination}, replacing it only on success. */
    public static void download(String url, File destination) throws IOException {
        HttpURLConnection connection = open(url, IMAGE_TIMEOUT_MS, IMAGE_TIMEOUT_MS);
        File partial = new File(destination.getPath() + ".part");
        try {
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + connection.getResponseCode());
            }
            try (InputStream in = connection.getInputStream();
                 OutputStream out = new FileOutputStream(partial)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
            }
            if (!partial.renameTo(destination)) {
                throw new IOException("Could not save " + destination.getName());
            }
        } finally {
            connection.disconnect();
            if (partial.exists() && !partial.delete()) {
                partial.deleteOnExit();
            }
        }
    }

    private static HttpURLConnection open(String url, int connectMs, int readMs) throws IOException {
        if (!url.startsWith("https://")) {
            throw new IOException("Only HTTPS URLs are allowed");
        }
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(connectMs);
        connection.setReadTimeout(readMs);
        connection.setRequestProperty("Accept", "application/json, image/*");
        return connection;
    }
}
