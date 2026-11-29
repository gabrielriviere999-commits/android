package com.gabriel.serveurhttp;

import java.util.Map;

public interface IHTTPSession {

    String getUri();

    Method getMethod();

    Map<String, String> getParms();

    enum Method {
        GET, POST, PUT, DELETE, HEAD, OPTIONS
		}
}
