package com.fantasyoverlay.tv.net;

import java.io.IOException;

/**
 * Fetches the body of a URL as text. Providers depend on this instead of on HTTP directly,
 * so unit tests can feed them recorded fixtures.
 */
public interface JsonSource {
    String get(String url) throws IOException;
}
