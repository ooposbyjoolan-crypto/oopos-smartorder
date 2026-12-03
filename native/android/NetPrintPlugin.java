package tn.zai.oopos.smartorder;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.Context;
import android.os.Build;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.util.Base64;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Set;
import java.util.UUID;

/**
 * Impression des tickets :
 *  - send      : imprimante réseau (TCP, port 9100, ESC/POS)
 *  - btList    : imprimantes Bluetooth appairées à la tablette (dont l'imprimante intégrée « InnerPrinter » des terminaux Sunmi…)
 *  - btSend    : impression ESC/POS sur une imprimante Bluetooth (profil série SPP)
 *  - printHtml : impression par le système Android (services d'impression installés sur la tablette)
 */
@CapacitorPlugin(
    name = "NetPrint",
    permissions = { @Permission(strings = { Manifest.permission.BLUETOOTH_CONNECT }, alias = "bt") }
)
public class NetPrintPlugin extends Plugin {

    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private WebView printView;

    // ---------- Réseau ----------
    @PluginMethod
    public void send(final PluginCall call) {
        final String host = call.getString("host");
        final Integer port = call.getInt("port", 9100);
        final String data = call.getString("data");
        final Integer timeout = call.getInt("timeout", 5000);
        if (host == null || host.isEmpty() || data == null) { call.reject("Adresse ou données manquantes"); return; }
        new Thread(new Runnable() {
            @Override public void run() {
                Socket socket = new Socket();
                try {
                    socket.connect(new InetSocketAddress(host, port), timeout);
                    socket.setSoTimeout(timeout);
                    OutputStream out = socket.getOutputStream();
                    out.write(Base64.decode(data, Base64.DEFAULT));
                    out.flush();
                    Thread.sleep(200);
                    JSObject ret = new JSObject(); ret.put("ok", true); call.resolve(ret);
                } catch (Exception e) {
                    String m = e.getMessage(); call.reject(m == null ? e.toString() : m);
                } finally { try { socket.close(); } catch (Exception ignored) { } }
            }
        }).start();
    }

    // ---------- Bluetooth ----------
    private boolean needBtPermission() {
        return Build.VERSION.SDK_INT >= 31 && getPermissionState("bt") != PermissionState.GRANTED;
    }

    @PluginMethod
    public void btList(PluginCall call) {
        if (needBtPermission()) { requestPermissionForAlias("bt", call, "btListCallback"); return; }
        listBonded(call);
    }

    @PermissionCallback
    private void btListCallback(PluginCall call) {
        if (getPermissionState("bt") == PermissionState.GRANTED) listBonded(call);
        else call.reject("Autorisation Bluetooth refusée : autorisez « Appareils à proximité » pour SmartOrder dans les réglages Android.");
    }

    @SuppressWarnings("MissingPermission")
    private void listBonded(PluginCall call) {
        BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
        if (ad == null) { call.reject("Cet appareil n'a pas de Bluetooth."); return; }
        if (!ad.isEnabled()) { call.reject("Le Bluetooth est désactivé : activez-le dans les réglages Android."); return; }
        JSArray arr = new JSArray();
        try {
            Set<BluetoothDevice> set = ad.getBondedDevices();
            if (set != null) for (BluetoothDevice d : set) {
                JSObject o = new JSObject();
                o.put("name", d.getName() == null ? d.getAddress() : d.getName());
                o.put("address", d.getAddress());
                arr.put(o);
            }
        } catch (SecurityException e) { call.reject("Autorisation Bluetooth refusée."); return; }
        JSObject r = new JSObject(); r.put("devices", arr); call.resolve(r);
    }

    @PluginMethod
    public void btSend(PluginCall call) {
        if (needBtPermission()) { requestPermissionForAlias("bt", call, "btSendCallback"); return; }
        doBtSend(call);
    }

    @PermissionCallback
    private void btSendCallback(PluginCall call) {
        if (getPermissionState("bt") == PermissionState.GRANTED) doBtSend(call);
        else call.reject("Autorisation Bluetooth refusée.");
    }

    @SuppressWarnings("MissingPermission")
    private void doBtSend(final PluginCall call) {
        final String address = call.getString("address");
        final String data = call.getString("data");
        if (address == null || data == null) { call.reject("Imprimante ou données manquantes"); return; }
        final BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
        if (ad == null) { call.reject("Cet appareil n'a pas de Bluetooth."); return; }
        if (!ad.isEnabled()) { call.reject("Le Bluetooth est désactivé."); return; }
        new Thread(new Runnable() {
            @Override public void run() {
                BluetoothSocket sock = null;
                try {
                    BluetoothDevice dev = ad.getRemoteDevice(address);
                    try { ad.cancelDiscovery(); } catch (Exception ignored) { }
                    try {
                        sock = dev.createRfcommSocketToServiceRecord(SPP);
                        sock.connect();
                    } catch (Exception first) {
                        try { if (sock != null) sock.close(); } catch (Exception ignored) { }
                        Method m = dev.getClass().getMethod("createRfcommSocket", int.class);   // repli pour certaines imprimantes
                        sock = (BluetoothSocket) m.invoke(dev, 1);
                        sock.connect();
                    }
                    OutputStream out = sock.getOutputStream();
                    out.write(Base64.decode(data, Base64.DEFAULT));
                    out.flush();
                    Thread.sleep(500);
                    JSObject ret = new JSObject(); ret.put("ok", true); call.resolve(ret);
                } catch (Exception e) {
                    String m = e.getMessage(); call.reject(m == null ? e.toString() : m);
                } finally { try { if (sock != null) sock.close(); } catch (Exception ignored) { } }
            }
        }).start();
    }

    // ---------- Système Android (services d'impression installés) ----------
    @PluginMethod
    public void printHtml(final PluginCall call) {
        final String html = call.getString("html", "");
        final String name = call.getString("name", "Ticket");
        getActivity().runOnUiThread(new Runnable() {
            @Override public void run() {
                try {
                    WebView wv = new WebView(getContext());
                    printView = wv;
                    wv.setWebViewClient(new WebViewClient() {
                        @Override public void onPageFinished(WebView view, String url) {
                            try {
                                PrintManager pm = (PrintManager) getActivity().getSystemService(Context.PRINT_SERVICE);
                                PrintDocumentAdapter adapter = view.createPrintDocumentAdapter(name);
                                pm.print(name, adapter, new PrintAttributes.Builder().build());
                                JSObject ret = new JSObject(); ret.put("ok", true); call.resolve(ret);
                            } catch (Exception e) { call.reject(e.getMessage() == null ? e.toString() : e.getMessage()); }
                        }
                    });
                    wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
                } catch (Exception e) { call.reject(e.getMessage() == null ? e.toString() : e.getMessage()); }
            }
        });
    }
}
