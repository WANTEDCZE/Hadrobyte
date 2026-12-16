package cz.belohoubek.hadrobyte.game;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/** Portable, bounded settings and high-score backup. No object deserialization or arbitrary keys. */
public final class Backup {
    private static final String MAGIC = "HADROBYTE-BACKUP-1\n";
    private static final int LIMIT = 16384;
    private Backup() { }

    private static Map<String,Object> schema() {
        Map<String,Object> fields = new TreeMap<>();
        for (String key : new String[]{"sound","haptics","responsive_turns","turn_sounds","lcd_grid"}) fields.put(key,true);
        for (String key : new String[]{"raised_controls","gesture_only","full_screen"}) fields.put(key,false);
        fields.put("language","cs"); fields.put("theme","classic"); fields.put("mode","WRAP");
        fields.put("skin",0); fields.put("pattern",0);
        fields.put("swipe_sensitivity",1); fields.put("control_size",1); fields.put("control_hand",0);
        fields.put("level",3); fields.put("sound_volume",70);
        for (SnakeEngine.Mode m : SnakeEngine.Mode.values()) {
            for (int i=1;i<=9;i++) fields.put("best_"+m.name()+"_"+i,0);
        }
        return fields;
    }

    public static byte[] encode(Map<String,?> prefs) {
        StringBuilder text = new StringBuilder(MAGIC);
        for (Map.Entry<String,Object> field : schema().entrySet()) {
            String key = field.getKey();
            Object value = prefs.containsKey(key) ? prefs.get(key) : field.getValue();
            text.append(key).append('=').append(value).append('\n');
        }
        String payload = text.toString();
        return (payload + digest(payload) + "\n").getBytes(StandardCharsets.UTF_8);
    }

    public static Map<String,Object> read(InputStream stream) throws IOException {
        if (stream == null) throw new IOException("Missing file");
        byte[] chunk = new byte[1024];
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        int n;
        while ((n = stream.read(chunk)) != -1) {
            if (n == 0 || data.size()+n > LIMIT) throw new IOException("Invalid size");
            data.write(chunk,0,n);
        }
        return decode(data.toByteArray());
    }

    public static Map<String,Object> decode(byte[] bytes) {
        if (bytes == null || bytes.length > LIMIT) throw new IllegalArgumentException();
        String text = new String(bytes,StandardCharsets.UTF_8).replace("\r\n","\n");
        if (!text.startsWith(MAGIC) || !text.endsWith("\n") || text.length() <= MAGIC.length()+65)
            throw new IllegalArgumentException();
        String payload = text.substring(0,text.length()-65);
        if (!text.equals(payload + digest(payload) + "\n")) throw new IllegalArgumentException();
        Map<String,Object> fields = schema();
        Map<String,Object> result = new LinkedHashMap<>();
        for (String row : payload.substring(MAGIC.length()).split("\n",-1)) {
            if (row.isEmpty()) continue;
            int separator = row.indexOf('=');
            if (separator <= 0) throw new IllegalArgumentException();
            String key = row.substring(0,separator), value = row.substring(separator+1);
            Object type = fields.get(key);
            if (type == null || result.containsKey(key)) throw new IllegalArgumentException();
            if (type instanceof Boolean) {
                if (!"true".equals(value) && !"false".equals(value)) throw new IllegalArgumentException();
                result.put(key, Boolean.valueOf(value));
            } else if (type instanceof Integer) {
                int i = Integer.parseInt(value);
                if (key.startsWith("best_")) {
                    int level = key.charAt(key.length()-1)-'0';
                    SnakeEngine.Mode mode = SnakeEngine.Mode.valueOf(key.split("_")[1]);
                    int max = 573 - mode.obstacles();
                    if (i < 0 || i % (10*level) != 0 || i > (max + (mode.arcade() ? 2*(max/4) : 0))*10*level)
                        throw new IllegalArgumentException();
                } else {
                    int max = key.equals("level") ? 9 : key.equals("sound_volume") ? 100 : 2;
                    if (i < (key.equals("level") ? 1 : 0) || i > max) throw new IllegalArgumentException();
                }
                result.put(key, i);
            } else {
                if (key.equals("mode")) SnakeEngine.Mode.valueOf(value);
                if (key.equals("language") && !value.matches("cs|en")) throw new IllegalArgumentException();
                if (key.equals("theme") && !value.matches("classic|amber|dark|ice")) throw new IllegalArgumentException();
                result.put(key,value);
            }
        }
        if (!result.keySet().equals(fields.keySet())) throw new IllegalArgumentException();
        return result;
    }

    private static String digest(String text) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(64);
            for (byte b : bytes) result.append(Integer.toHexString((b & 255) + 256).substring(1));
            return result.toString();
        } catch (NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
