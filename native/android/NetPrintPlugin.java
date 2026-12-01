package tn.zai.oopos.smartorder;

import android.util.Base64;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * Impression brute (ESC/POS) vers une imprimante ticket réseau : TCP, port 9100 en général.
 * JS : NetPrint.send({ host, port, data (base64), timeout })
 */
@CapacitorPlugin(name = "NetPrint")
public class NetPrintPlugin extends Plugin {

    @PluginMethod
    public void send(final PluginCall call) {
        final String host = call.getString("host");
        final Integer port = call.getInt("port", 9100);
        final String data = call.getString("data");
        final Integer timeout = call.getInt("timeout", 5000);
        if (host == null || host.isEmpty() || data == null) {
            call.reject("Adresse ou données manquantes");
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                Socket socket = new Socket();
                try {
                    socket.connect(new InetSocketAddress(host, port), timeout);
                    socket.setSoTimeout(timeout);
                    OutputStream out = socket.getOutputStream();
                    out.write(Base64.decode(data, Base64.DEFAULT));
                    out.flush();
                    Thread.sleep(200);
                    JSObject ret = new JSObject();
                    ret.put("ok", true);
                    call.resolve(ret);
                } catch (Exception e) {
                    String m = e.getMessage();
                    call.reject(m == null ? e.toString() : m);
                } finally {
                    try { socket.close(); } catch (Exception ignored) { }
                }
            }
        }).start();
    }
}
