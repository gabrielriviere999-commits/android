package com.gabriel.serveurhttp;

import java.io.*;
import java.net.*;
import java.util.StringTokenizer;

public abstract class NanoHTTPD {

    public static final String MIME_PLAINTEXT = "text/plain";

    private final String hostname;
    private final int port;
    private ServerSocket serverSocket;
    private Thread mainThread;

    public NanoHTTPD(int port) {
        this(null, port);
    }

    public NanoHTTPD(String hostname, int port) {
        this.hostname = hostname;
        this.port = port;
    }

    public void start() throws IOException {
        if (hostname == null) {
            serverSocket = new ServerSocket(port);
        } else {
            serverSocket = new ServerSocket();
            serverSocket.bind(new InetSocketAddress(hostname, port));
        }

        mainThread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    while (!serverSocket.isClosed()) {
                        Socket socket = serverSocket.accept();
                        handleClient(socket);
                    }
                } catch (Exception ignored) {}
            }
        });

        mainThread.setDaemon(true);
        mainThread.start();
    }

    public void stop() {
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (Exception ignored) {}
    }

    private void handleClient(final Socket socket) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    InputStream is = socket.getInputStream();
                    BufferedReader reader = new BufferedReader(new InputStreamReader(is));

                    String requestLine = reader.readLine();
                    if (requestLine == null) {
                        socket.close();
                        return;
                    }

                    StringTokenizer st = new StringTokenizer(requestLine);
                    st.nextToken(); // méthode HTTP (GET)
                    String uri = st.nextToken();

                    Response response = serve(uri);

                    OutputStream out = socket.getOutputStream();
                    response.send(out);

                    socket.close();

                } catch (Exception ignored) {}
            }
        }).start();
    }

    public abstract Response serve(String uri);

    // -------------------------
    // Response class
    // -------------------------
    public static class Response {
        private final String mimeType;
        private final byte[] data;

        public Response(String mimeType, byte[] data) {
            this.mimeType = mimeType;
            this.data = data;
        }

        public static Response newText(String text) {
            return new Response(MIME_PLAINTEXT, text.getBytes());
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
}
