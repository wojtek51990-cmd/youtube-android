package pl.wojtek.youtubelegacy;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * TLS 1.2 socket factory for legacy Android (API 19).
 *
 * Android 4.4's bundled TLS provider has an old cipher-suite set. Conscrypt
 * supplies a modern TLS implementation while retaining normal certificate
 * and hostname verification performed by HttpsURLConnection.
 */
public final class Tls12SocketFactory extends SSLSocketFactory {
    private final SSLSocketFactory delegate;

    public Tls12SocketFactory() {
        SSLSocketFactory selected;
        try {
            SSLContext context = SSLContext.getInstance(
                    "TLS", org.conscrypt.Conscrypt.newProvider());
            context.init(null, null, null);
            selected = context.getSocketFactory();
        } catch (Exception unavailable) {
            // Keep a secure platform fallback; never disable certificate checks.
            selected = (SSLSocketFactory) SSLSocketFactory.getDefault();
        }
        delegate = selected;
    }

    private Socket configure(Socket socket) {
        if (socket instanceof SSLSocket) {
            SSLSocket ssl = (SSLSocket) socket;
            String[] supported = ssl.getSupportedProtocols();
            boolean hasTls12 = false;
            for (String protocol : supported) {
                if ("TLSv1.2".equals(protocol)) {
                    hasTls12 = true;
                    break;
                }
            }
            if (hasTls12) {
                ssl.setEnabledProtocols(new String[] {"TLSv1.2"});
            }
        }
        return socket;
    }

    @Override public String[] getDefaultCipherSuites() {
        return delegate.getDefaultCipherSuites();
    }

    @Override public String[] getSupportedCipherSuites() {
        return delegate.getSupportedCipherSuites();
    }

    @Override public Socket createSocket(Socket s, String host, int port, boolean autoClose)
            throws IOException {
        return configure(delegate.createSocket(s, host, port, autoClose));
    }

    @Override public Socket createSocket(String host, int port) throws IOException {
        return configure(delegate.createSocket(host, port));
    }

    @Override public Socket createSocket(String host, int port, InetAddress localHost,
                                         int localPort) throws IOException {
        return configure(delegate.createSocket(host, port, localHost, localPort));
    }

    @Override public Socket createSocket(InetAddress host, int port) throws IOException {
        return configure(delegate.createSocket(host, port));
    }

    @Override public Socket createSocket(InetAddress address, int port, InetAddress localAddress,
                                         int localPort) throws IOException {
        return configure(delegate.createSocket(address, port, localAddress, localPort));
    }

    @Override public Socket createSocket() throws IOException {
        return configure(delegate.createSocket());
    }
}
