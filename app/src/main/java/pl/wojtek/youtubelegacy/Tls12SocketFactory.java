package pl.wojtek.youtubelegacy;

import android.content.Context;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

/** TLS 1.2 for Android 4.4, adding ISRG Root X1 without disabling certificate checks. */
public final class Tls12SocketFactory extends SSLSocketFactory {
    private final SSLSocketFactory delegate;

    public Tls12SocketFactory(Context context) {
        SSLSocketFactory selected;
        try {
            TrustManager[] trustManagers = buildTrustManagers(context);
            SSLContext tls;
            try {
                tls = SSLContext.getInstance("TLS", org.conscrypt.Conscrypt.newProvider());
            } catch (Exception unavailable) {
                tls = SSLContext.getInstance("TLS");
            }
            tls.init(null, trustManagers, null);
            selected = tls.getSocketFactory();
        } catch (Exception unavailable) {
            selected = (SSLSocketFactory) SSLSocketFactory.getDefault();
        }
        delegate = selected;
    }

    private static TrustManager[] buildTrustManagers(Context context) throws Exception {
        TrustManagerFactory systemFactory = TrustManagerFactory.getInstance(
                TrustManagerFactory.getDefaultAlgorithm());
        systemFactory.init((KeyStore) null);
        X509TrustManager system = findX509(systemFactory.getTrustManagers());

        CertificateFactory certificates = CertificateFactory.getInstance("X.509");
        X509Certificate root;
        InputStream input = context.getResources().openRawResource(R.raw.isrg_root_x1);
        try {
            root = (X509Certificate) certificates.generateCertificate(input);
        } finally {
            input.close();
        }

        KeyStore extraStore = KeyStore.getInstance(KeyStore.getDefaultType());
        extraStore.load(null, null);
        extraStore.setCertificateEntry("isrg-root-x1", root);
        TrustManagerFactory extraFactory = TrustManagerFactory.getInstance(
                TrustManagerFactory.getDefaultAlgorithm());
        extraFactory.init(extraStore);
        X509TrustManager extra = findX509(extraFactory.getTrustManagers());
        return new TrustManager[] { new CombinedTrustManager(system, extra) };
    }

    private static X509TrustManager findX509(TrustManager[] managers) throws Exception {
        for (TrustManager manager : managers) {
            if (manager instanceof X509TrustManager) return (X509TrustManager) manager;
        }
        throw new IllegalStateException("Brak X509TrustManager");
    }

    private static final class CombinedTrustManager implements X509TrustManager {
        private final X509TrustManager system;
        private final X509TrustManager bundled;
        CombinedTrustManager(X509TrustManager system, X509TrustManager bundled) {
            this.system = system;
            this.bundled = bundled;
        }
        @Override public void checkClientTrusted(X509Certificate[] chain, String authType)
                throws java.security.cert.CertificateException {
            system.checkClientTrusted(chain, authType);
        }
        @Override public void checkServerTrusted(X509Certificate[] chain, String authType)
                throws java.security.cert.CertificateException {
            try {
                system.checkServerTrusted(chain, authType);
            } catch (java.security.cert.CertificateException first) {
                try {
                    bundled.checkServerTrusted(chain, authType);
                } catch (java.security.cert.CertificateException second) {
                    second.addSuppressed(first);
                    throw second;
                }
            }
        }
        @Override public X509Certificate[] getAcceptedIssuers() {
            X509Certificate[] a = system.getAcceptedIssuers();
            X509Certificate[] b = bundled.getAcceptedIssuers();
            X509Certificate[] all = new X509Certificate[a.length + b.length];
            System.arraycopy(a, 0, all, 0, a.length);
            System.arraycopy(b, 0, all, a.length, b.length);
            return all;
        }
    }

    private Socket configure(Socket socket) {
        if (socket instanceof SSLSocket) {
            SSLSocket ssl = (SSLSocket) socket;
            for (String protocol : ssl.getSupportedProtocols()) {
                if ("TLSv1.2".equals(protocol)) {
                    ssl.setEnabledProtocols(new String[] {"TLSv1.2"});
                    break;
                }
            }
        }
        return socket;
    }
    @Override public String[] getDefaultCipherSuites() { return delegate.getDefaultCipherSuites(); }
    @Override public String[] getSupportedCipherSuites() { return delegate.getSupportedCipherSuites(); }
    @Override public Socket createSocket(Socket s, String host, int port, boolean autoClose)
            throws IOException { return configure(delegate.createSocket(s, host, port, autoClose)); }
    @Override public Socket createSocket(String host, int port) throws IOException {
        return configure(delegate.createSocket(host, port));
    }
    @Override public Socket createSocket(String host, int port, InetAddress localHost, int localPort)
            throws IOException { return configure(delegate.createSocket(host, port, localHost, localPort)); }
    @Override public Socket createSocket(InetAddress host, int port) throws IOException {
        return configure(delegate.createSocket(host, port));
    }
    @Override public Socket createSocket(InetAddress address, int port, InetAddress localAddress,
                                         int localPort) throws IOException {
        return configure(delegate.createSocket(address, port, localAddress, localPort));
    }
    @Override public Socket createSocket() throws IOException { return configure(delegate.createSocket()); }
}
