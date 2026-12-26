package app.maya.live;

import android.util.Base64;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import org.json.JSONArray;
import org.json.JSONObject;

public class GeminiLiveClient {
    public interface Listener {
        void onConnected();
        void onAudioChunk(byte[] pcm24k);
        void onTextChunk(String text);
        void onError(String err);
        void onClosed();
    }

    private final OkHttpClient client = new OkHttpClient();
    private WebSocket ws;
    private final Listener listener;

    public GeminiLiveClient(Listener listener) {
        this.listener = listener;
    }

    public void connect(String apiKey) {
        String url = "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1alpha.GenerativeService.BidiGenerateContent?key=" + apiKey.trim();
        Request req = new Request.Builder().url(url).build();
        ws = client.newWebSocket(req, new WebSocketListener() {
            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                try {
                    JSONObject setup = new JSONObject();
                    JSONObject modelCfg = new JSONObject();
                    modelCfg.put("model", "models/gemini-2.0-flash-exp");

                    JSONObject genCfg = new JSONObject();
                    JSONArray mods = new JSONArray();
                    mods.put("AUDIO");
                    genCfg.put("response_modalities", mods);

                    JSONObject voiceCfg = new JSONObject();
                    JSONObject prebuilt = new JSONObject();
                    prebuilt.put("voice_name", "Aoede"); // Default female voice
                    voiceCfg.put("prebuilt_voice_config", prebuilt);

                    JSONObject speechCfg = new JSONObject();
                    speechCfg.put("voice_config", voiceCfg);
                    genCfg.put("speech_config", speechCfg);

                    modelCfg.put("generation_config", genCfg);
                    setup.put("setup", modelCfg);
                    webSocket.send(setup.toString());
                    if (listener != null) listener.onConnected();
                } catch (Exception e) {
                    if (listener != null) listener.onError("Setup error: " + e.getMessage());
                }
            }

            @Override
            public void onMessage(WebSocket webSocket, String text) {
                try {
                    JSONObject obj = new JSONObject(text);
                    if (obj.has("serverContent")) {
                        JSONObject sc = obj.getJSONObject("serverContent");
                        if (sc.has("modelTurn")) {
                            JSONArray parts = sc.getJSONObject("modelTurn").getJSONArray("parts");
                            for (int i = 0; i < parts.length(); i++) {
                                JSONObject p = parts.getJSONObject(i);
                                if (p.has("text") && listener != null) {
                                    listener.onTextChunk(p.getString("text"));
                                }
                                if (p.has("inlineData")) {
                                    String b64 = p.getJSONObject("inlineData").optString("data", "");
                                    if (!b64.isEmpty() && listener != null) {
                                        listener.onAudioChunk(Base64.decode(b64, Base64.DEFAULT));
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception ignored) {}
            }

            @Override
            public void onFailure(WebSocket webSocket, Throwable t, Response response) {
                if (listener != null) listener.onError(t.getMessage());
            }

            @Override
            public void onClosed(WebSocket webSocket, int code, String reason) {
                if (listener != null) listener.onClosed();
            }
        });
    }

    public void sendTextPrompt(String prompt) {
        if (ws == null) return;
        try {
            JSONObject msg = new JSONObject();
            JSONObject cc = new JSONObject();
            JSONArray turns = new JSONArray();
            JSONObject t = new JSONObject();
            t.put("role", "user");
            JSONArray parts = new JSONArray();
            JSONObject p = new JSONObject();
            p.put("text", prompt);
            parts.put(p);
            t.put("parts", parts);
            turns.put(t);
            cc.put("turns", turns);
            cc.put("turn_complete", true);
            msg.put("client_content", cc);
            ws.send(msg.toString());
        } catch (Exception ignored) {}
    }

    public void close() {
        if (ws != null) {
            ws.close(1000, "closed");
            ws = null;
        }
    }
}
