package hu.atlas.mentor;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import org.json.JSONArray;
import org.json.JSONObject;

/** Opcionális AI chat saját kulccsal: Claude (sk-ant…) vagy OpenAI-kompatibilis szolgáltató. */
final class Ai {
    static String ask(Store s) throws Exception {
        String key = s.p.getString("key", "");
        boolean claude = key.startsWith("sk-ant");
        String base = s.p.getString("base", "https://api.openai.com/v1");
        String model = s.p.getString("model", "");
        if (model.isEmpty()) {
            if (!claude) throw new Exception("add meg a modell nevét a Beállításokban");
            model = "claude-haiku-5-5";
        }
        String system = "Te ATLAS vagy, egy szellemes, motiváló magyar tanulómentor. Magyarul, tömören válaszolj. A felhasználó az emelt szintű töri és angol írásbelire készül (szóbeli nem érdekes). "
            + "Adatok: streak " + s.streak() + " nap; töri " + s.daysLeft(0) + " nap, angol " + s.daysLeft(1) + " nap. Eredmények elemzése:\n" + s.analysis()
            + "\nHa a felhasználó rosszul van lelkileg, komolyan veszed, és megbízható felnőtthöz vagy segítő vonalhoz irányítod.";
        JSONArray messages = new JSONArray();
        if (!claude) messages.put(new JSONObject().put("role", "system").put("content", system));
        // az utolsó pár üzenet, hogy emlékezzen a beszélgetésre (az első mindig a felhasználóé)
        JSONArray chat = s.chat();
        boolean started = false;
        for (int i = Math.max(0, chat.length() - 10); i < chat.length(); i++) {
            JSONObject m = chat.getJSONObject(i);
            if (!started && !m.getBoolean("me")) continue;
            started = true;
            messages.put(new JSONObject().put("role", m.getBoolean("me") ? "user" : "assistant").put("content", m.getString("t")));
        }
        JSONObject body = new JSONObject().put("model", model).put("messages", messages);
        if (claude) body.put("system", system).put("max_tokens", 1024);

        URL url = new URL(claude ? "https://api.anthropic.com/v1/messages" : base.replaceAll("/+$", "") + "/chat/completions");
        if (!url.getProtocol().equals("https")) throw new Exception("csak https cím használható");
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(60000);
        c.setDoOutput(true);
        c.setRequestProperty("content-type", "application/json");
        if (claude) {
            c.setRequestProperty("x-api-key", key);
            c.setRequestProperty("anthropic-version", "2023-06-01");
        } else c.setRequestProperty("authorization", "Bearer " + key);
        try (OutputStream o = c.getOutputStream()) { o.write(body.toString().getBytes(StandardCharsets.UTF_8)); }
        int code = c.getResponseCode();
        if (code != 200) throw new Exception("hibakód " + code);
        try (InputStream in = c.getInputStream(); Scanner sc = new Scanner(in, "UTF-8")) {
            JSONObject r = new JSONObject(sc.useDelimiter("\\A").next());
            if (!claude) return r.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
            JSONArray parts = r.getJSONArray("content");
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < parts.length(); i++) out.append(parts.getJSONObject(i).optString("text"));
            return out.toString();
        }
    }
}
