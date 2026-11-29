package com.gabriel.serveurhttp;

import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.IOException;

public class Response {

    private final String mimeType;
    private final byte[] data;

    public Response(String mimeType, byte[] data) {
        this.mimeType = mimeType;
        this.data = data;
    }

    public static Response newText(String text) {
        return new Response("text/plain", text.getBytes());
    }

    public static Response newBinary(String mime, byte[] data) {
        return new Response(mime, data);
    }

    public void send(OutputStream out) throws IOException {
        PrintWriter pw = new PrintWriter(out);

        pw.print("HTTP/1.1 200 OK\r\n");
        pw.print("Content-Type: " + mimeType + "\r\n");
        pw.print("Content-Length: " + data.length + "\r\n");
        pw.print("\r\n");
        pw.flush();

        out.write(data);
        out.flush();
    }
}
